import { Component, Input, Output, EventEmitter, OnChanges, SimpleChanges, ChangeDetectionStrategy, ChangeDetectorRef, OnInit, OnDestroy, NgZone, ElementRef, Inject, Optional } from '@angular/core';
import { trigger, state, style, transition, animate } from '@angular/animations';
import { TacticalGridController, copyTacticalContext, getCellGeometry, getGridDimensions, getNeighbors, normalizeLayout,
  type TacticalGridIntent, type TacticalInteractionMode, type TacticalLayout,
  type TacticalRequest, type TacticalSubject } from '@elthoria/tactical-grid';
import { createTacticalRenderState, type TacticalGridRenderState } from '@elthoria/tactical-grid-view';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Grid, Position, Room, Passage, Trap, Puzzle, Entity, LootContainer, Marker, EntityStatBlock, GridType } from '../models/grid.model';
import { MarkerDragDropService } from '../services/marker-drag-drop.service';
import { HexCoordinateService } from '../services/hex-coordinate.service';
import { GridService } from '../services/grid.service';
import { ClipboardService } from '../services/clipboard.service';
import { BrowserTextFileReaderService } from '../services/browser-text-file-reader.service';
import { BrowserImageService } from '../services/browser-image.service';
import { BrowserWindowService } from '../services/browser-window.service';
import { BrowserDocumentService } from '../services/browser-document.service';
import { ELTHORIA_GRID_DISPLAY_HOST, type ElthoriaGridDisplayHost } from '../tokens';

export interface ExtraToolButton {
  id: string;
  icon: string;
  tooltip: string;
  active?: boolean;
  disabled?: boolean;
  color?: 'primary' | 'accent' | 'warn';
}

interface GridHistoryState {
  timestamp: number;
  entities: { [id: string]: Entity };
  markers: { [id: string]: Marker };
  revealedTraps: { [id: string]: boolean };
  revealedSecrets: { [id: string]: boolean };
  visibleCells: Set<string>;
  accessPoints: Array<Position & {passageId?: string}>;
  currentRoom: string | null;
  playerPosition: Position | null;
  loot: { [id: string]: LootContainer };
  traps: { [id: string]: Trap };
  puzzles: { [id: string]: Puzzle };
  obstacles: { [id: string]: any };
}

@Component({
  selector: 'app-grid-display',
  templateUrl: './grid-display.component.html',
  styleUrls: ['./grid-display.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush,
  animations: [
    trigger('expandCollapse', [
      transition(':enter', [
        style({ height: '0', opacity: 0, overflow: 'hidden' }),
        animate('150ms ease-out', style({ height: '*', opacity: 1 }))
      ]),
      transition(':leave', [
        style({ height: '*', opacity: 1, overflow: 'hidden' }),
        animate('150ms ease-in', style({ height: '0', opacity: 0 }))
      ])
    ])
  ]
})
export class GridDisplayComponent implements OnChanges, OnInit, OnDestroy {
  private keydownListener: ((event: KeyboardEvent) => void) | null = null;
  private removeKeydownListener?: () => void;
  @Input() grid: Grid | null = null;
  /** Legacy remains the default; controlled hosts own all canonical changes and revisions. */
  private currentInteractionMode: TacticalInteractionMode = 'legacy';
  @Input()
  get interactionMode(): TacticalInteractionMode { return this.currentInteractionMode; }
  set interactionMode(value: TacticalInteractionMode) {
    if (value !== this.currentInteractionMode) {
      this.invalidateViewOperations();
      this.cancelDrag();
      this.tacticalController.setContext(null);
    }
    this.currentInteractionMode = value;
  }
  @Input() tacticalRevision: string | null = null;
  @Input() tacticalLayout: TacticalLayout | null = null;
  /** Square side length, or hex circumradius, in controlled/read-only pixel layout. */
  @Input() tacticalCellSize = 18;
  @Output() tacticalIntent = new EventEmitter<TacticalGridIntent>();
  @Output() tacticalInteractionError = new EventEmitter<string>();
  tacticalViewError = '';
  private readonly tacticalController = new TacticalGridController();
  private legacyDragActive = false;
  private legacyDragState: unknown = null;
  private viewGeneration = 0;
  private viewDestroyed = false;
  private readonly viewTimers = new Set<ReturnType<typeof setTimeout>>();
  private readonly viewSubscriptions = new Set<{ unsubscribe(): void; closed?: boolean }>();
  private readonly viewDialogs = new Set<{ close(): void }>();
  @Input() gridCells: string[][] = [];
  @Input() fogOfWarEnabled: boolean = false;
  @Input() isMobile: boolean = false;
  @Input() selectedPosition: Position | null = null;
  @Input() showCoordinates: boolean = false;
  @Input() revealedTraps: { [id: string]: boolean } = {};
  @Input() revealedSecrets: { [id: string]: boolean } = {};
  @Input() exploredPassages: Set<string> = new Set();

  // Getter/setter for accessPoints to expose internalAccessPoints
  @Input()
  get accessPoints(): Array<Position & {passageId?: string}> {
    return this.internalAccessPoints;
  }
  set accessPoints(value: Array<Position & {passageId?: string}>) {
    this.internalAccessPoints = value;
  }

  // Getter/setter for currentRoom to expose internalCurrentRoom
  @Input()
  get currentRoom(): string | null {
    return this.internalCurrentRoom;
  }
  set currentRoom(value: string | null) {
    this.internalCurrentRoom = value;
  }

  // Getter/setter for visibleCells to expose internalVisibleCells
  @Input()
  get visibleCells(): Set<string> {
    return this.internalVisibleCells;
  }
  set visibleCells(value: Set<string>) {
    this.internalVisibleCells = value;
  }

  // Getter/setter for playerPosition to expose internalPlayerPosition
  @Input()
  get playerPosition(): Position | null {
    return this.internalPlayerPosition;
  }
  set playerPosition(value: Position | null) {
    this.internalPlayerPosition = value;
  }
  @Input() trapSecretGridExpanded: boolean = false;
  @Input() visualizationGridExpanded: boolean = false;
  @Input() showExpandButton: boolean = true;
  @Input() questMarkers: Map<string, { position: Position; type: string; status: string }> = new Map();
  @Input() showQuestMarkers: boolean = true;
  @Input() playerEntities: Map<number, Entity> = new Map();
  @Input() showMovementRange: boolean = false;
  @Input() movementRange: Position[] = [];
  @Input() cellContentMode: 'default' | 'trap-secret' | 'full' = 'default';
  @Input() clickMode: 'default' | 'trap-secret' | 'visualization' = 'default';
  @Input() backgroundImageUrl: string | null = null;
  @Input() backgroundImageOpacity: number = 1.0; // Changed from 0.3 to 1.0 for better visibility
  @Input() customMarkerImages: Map<string, string> = new Map(); // Map marker name/type to image URL
  @Input() fogOfWarOpacity: number = 1.0; // Fog of war opacity (0 = fully transparent, 1 = fully opaque)
  @Input() playerCharacterNames: string[] = []; // Known player character names for fog of war name matching
  @Input() extraToolButtons: ExtraToolButton[] = []; // Extra buttons injected by parent (e.g., random-grid)
  @Input() antlrRepresentation: string | null = null; // Original ANTLR DSL text from backend (preserves all sections)
  @Input() hexNotes: { hexName: string; coordinates: string; dmNotes: string; playerNotes: string } | null = null;
  @Output() extraToolButtonClicked = new EventEmitter<string>(); // Emits button id when extra button clicked
  @Output() hexNotesChanged = new EventEmitter<{ dmNotes: string; playerNotes: string }>();

  backgroundImageSize: 'contain' | 'cover' = 'contain'; // Background image sizing mode

  // Inline hex notes editing state
  hexNotesDmNotes: string = '';
  hexNotesPlayerNotes: string = '';
  hexNotesDirty: boolean = false;

  showGridLines: boolean = true;
  gridCellOpacity: number = 0.6; // Cell opacity when background image is present

  // Internal fullscreen state (used when not controlled by parent)
  internalIsExpanded: boolean = false;

  // Background image loading states
  backgroundImageLoading: boolean = false;
  backgroundImageError: boolean = false;

  @Output() cellClicked = new EventEmitter<{position: Position, cellInfo: any}>();
  @Output() customMarkerImagesChanged = new EventEmitter<Map<string, string>>();
  @Output() accessPointClicked = new EventEmitter<Position>();
  @Output() expandToggled = new EventEmitter<boolean>();
  @Output() fogOfWarStateChanged = new EventEmitter<{
    visibleCells: Set<string>;
    accessPoints: Array<Position & {passageId?: string}>;
    currentRoom: string | null;
    playerPosition: Position | null;
  }>();
  @Output() markerDragStarted = new EventEmitter<{marker: Marker, position: Position}>();
  @Output() markerDropped = new EventEmitter<{marker: Marker, fromPosition: Position, toPosition: Position}>();
  @Output() markerDragCancelled = new EventEmitter<void>();
  @Output() undoPerformed = new EventEmitter<void>();

  private draggingMarkerPosition: Position | null = null;
  private dragOverPosition: Position | null = null;
  private internalVisibleCells: Set<string> = new Set();
  private internalAccessPoints: Array<Position & {passageId?: string}> = [];
  private internalCurrentRoom: string | null = null;
  private internalPlayerPosition: Position | null = null;

  selectedCell: any = null;
  cellInfo: any = null;

  // Mobile marker list with precomputed details for performance
  mobileMarkerList: Array<{
    marker: Marker,
    position: Position,
    contentType: string,
    details?: any  // Precomputed details to avoid template method calls
  }> = [];

  // Undo history
  private historyStack: GridHistoryState[] = [];
  private readonly MAX_HISTORY_SIZE = 50;

  markerColors: { [key: string]: string } = {
    'note': '#2196F3', 'danger': '#8B0000', 'treasure': '#DAA520',
    'key': '#CD853F', 'secret': '#4B0082', 'monster': '#2E7D32',
    'npc': '#1565C0', 'entrance': '#556B2F', 'exit': '#8B008B',
    'custom': '#607D8B', 'entity': '#8B0000', 'trap': '#B22222',
    'puzzle': '#4B0082', 'loot': '#B8860B', 'obstacle': '#4A4A4A',
    'furniture': '#6D4C41'
  };

  // Fantasy-themed Unicode symbols for marker types
  markerSymbols: { [key: string]: string } = {
    'note': '\u270E',      // Pencil
    'danger': '\u2620',    // Skull and crossbones
    'treasure': '\u2666',  // Diamond
    'key': '\u26B7',       // Key-like
    'secret': '\u2726',    // Star
    'monster': '\u2694',   // Crossed swords
    'npc': '\u263A',       // Smiley (friendly)
    'entrance': '\u25B2',  // Triangle up (entry)
    'exit': '\u25BC',      // Triangle down (exit)
    'entity': '\u2694',    // Crossed swords
    'trap': '\u26A0',      // Warning
    'puzzle': '\u2749',    // Sparkle
    'loot': '\u2618',      // Clover (lucky find)
    'obstacle': '\u25A0',  // Filled square
    'furniture': '\u2302', // House/shelter
  };

  // Marker highlight/focus state
  highlightedMarkerTypes: Set<string> = new Set();
  highlightedMarkers: Set<string> = new Set(); // Track individual markers by ID
  showOnlyHighlighted: boolean = false;
  availableMarkerTypes: string[] = [];

  // Marker expansion state - limit to max 3 expanded at once for performance
  expandedMarkers: Set<string> = new Set();
  private readonly MAX_EXPANDED_MARKERS = 3;

  // Full details expansion - separate from summary expansion
  fullDetailsExpanded: Set<string> = new Set();

  // Long-press state for touch devices
  private longPressTimer: any = null;
  private longPressThreshold = 500; // milliseconds

  // Quick marker focus menu
  showQuickMarkerMenu = false;

  // Visible markers drawer state
  isVisibleMarkersExpanded = false;

  // Background image handling
  backgroundImageUrlInput: string = '';

  // Custom marker image handling
  customMarkerImageInput: string = '';
  selectedMarkerForImage: string | null = null;
  availableMarkerNames: string[] = [];
  loadedMarkerImages: Map<string, HTMLImageElement> = new Map();
  webpSupported: boolean = true;

  // ANTLR text viewing
  antlrText: string = '';
  loadingAntlrText = false;

  // Toolbar state
  activeTool: string = 'none';
  toolPanelExpanded: boolean = false;
  panelPosition: { x: number; y: number } = { x: 70, y: 10 };
  private isDraggingPanel: boolean = false;
  private dragOffset: { x: number; y: number } = { x: 0, y: 0 };
  private boundOnPanelDragMove: ((event: MouseEvent) => void) | null = null;
  private boundOnPanelDragEnd: (() => void) | null = null;
  private removePanelDragMove?: () => void;
  private removePanelDragEnd?: () => void;

  // Toolbar drag state
  toolbarPosition: { x: number; y: number } = { x: 10, y: 10 };
  isDraggingToolbar: boolean = false;
  private toolbarDragOffset: { x: number; y: number } = { x: 0, y: 0 };
  private boundOnToolbarDragMove: ((event: MouseEvent) => void) | null = null;
  private boundOnToolbarDragEnd: (() => void) | null = null;
  private removeToolbarDragMove?: () => void;
  private removeToolbarDragEnd?: () => void;

  get hasAssetLibrary(): boolean {
    return !!this.gridHost?.openAssetLibrary;
  }

  get hasTableRoller(): boolean {
    return !!this.gridHost?.hasTableRoller;
  }

  constructor(
    private markerDragService: MarkerDragDropService,
    private hexCoordService: HexCoordinateService,
    private cdr: ChangeDetectorRef,
    private dialog: MatDialog,
    private gridService: GridService,
    private clipboardService: ClipboardService,
    private snackBar: MatSnackBar,
    private ngZone: NgZone,
    private browserTextFileReader: BrowserTextFileReaderService,
    private browserImageService: BrowserImageService,
    private browserWindow: BrowserWindowService,
    private browserDocument: BrowserDocumentService,
    private elementRef: ElementRef<HTMLElement>,
    @Optional() @Inject(ELTHORIA_GRID_DISPLAY_HOST) private gridHost?: ElthoriaGridDisplayHost
  ) {
    this.checkWebPSupport();
  }

  ngOnInit(): void {
    this.setupKeyboardShortcuts();
  }

  ngOnDestroy(): void {
    this.viewDestroyed = true;
    this.invalidateViewOperations();
    this.cancelDrag();
    this.tacticalController.setContext(null);
    // Clean up keyboard listener
    this.removeKeydownListener?.();
    this.removeKeydownListener = undefined;
    this.keydownListener = null;
    // Clean up drag listeners
    this.onPanelDragEnd();
    this.onToolbarDragEnd();
  }

  /**
   * Set up keyboard shortcuts outside Angular zone to prevent change detection
   * on every keystroke. Only re-enters zone when action is needed.
   */
  private setupKeyboardShortcuts(): void {
    this.ngZone.runOutsideAngular(() => {
      this.keydownListener = (event: KeyboardEvent) => {
        // Don't trigger shortcuts if user is typing in an input/textarea
        const target = event.target as HTMLElement;
        if (target.tagName === 'INPUT' || target.tagName === 'TEXTAREA') return;

        let needsZone = false;

        // Press 'M' to toggle quick marker focus menu
        if (event.key === 'm' || event.key === 'M') {
          event.preventDefault();
          needsZone = true;
          this.ngZone.run(() => {
            this.showQuickMarkerMenu = !this.showQuickMarkerMenu;
            if (this.showQuickMarkerMenu) {
              this.updateAvailableMarkerTypes();
            }
            this.cdr.markForCheck();
          });
        }

        // Press 'F' to toggle fullscreen
        if ((event.key === 'f' || event.key === 'F') && this.showExpandButton && !needsZone) {
          event.preventDefault();
          this.ngZone.run(() => {
            this.onExpandButtonClick();
          });
          needsZone = true;
        }

        // Press ESC to close menu, tool panel, or exit fullscreen
        if (event.key === 'Escape' && !needsZone) {
          if (this.toolPanelExpanded) {
            this.ngZone.run(() => {
              this.closeToolPanel();
            });
          } else if (this.showQuickMarkerMenu) {
            this.ngZone.run(() => {
              this.showQuickMarkerMenu = false;
              this.cdr.markForCheck();
            });
          } else if (this.isGridExpanded()) {
            event.preventDefault();
            this.ngZone.run(() => {
              this.onExpandButtonClick();
            });
          }
        }
      };
      this.removeKeydownListener = this.browserWindow.listen('keydown', this.keydownListener as EventListener);
    });
  }

  private checkWebPSupport(): void {
    this.webpSupported = this.browserImageService.supportsFormat('image/webp');

    if (!this.webpSupported) {
      console.warn('WebP format is not supported in this browser. WebP images may not display correctly.');
    } else {
      console.log('WebP format is supported');
    }
  }

  // Keyboard shortcuts are now set up in setupKeyboardShortcuts() outside Angular zone

  get gridType(): GridType {
    if (this.interactionMode !== 'legacy' && this.tacticalLayout) return this.tacticalLayout.gridType;
    return this.grid?.gridType || 'square';
  }

  get isHexGrid(): boolean {
    return this.gridType === 'hex-pointy' || this.gridType === 'hex-flat';
  }

  getGridTypeLabel(): string {
    switch (this.gridType) {
      case 'square': return 'Square';
      case 'hex-pointy': return 'Hex (Pointy)';
      case 'hex-flat': return 'Hex (Flat)';
      default: return 'Square';
    }
  }

  getGridTypeIcon(): string {
    switch (this.gridType) {
      case 'square': return 'grid_on';
      case 'hex-pointy': return 'hexagon';
      case 'hex-flat': return 'change_history';
      default: return 'grid_on';
    }
  }

  private invalidateViewOperations(): void {
    this.viewGeneration++;
    this.cellRowsCache = null;
    this.viewTimers.forEach(timer => clearTimeout(timer));
    this.viewTimers.clear();
    this.viewSubscriptions.forEach(subscription => subscription.unsubscribe());
    this.viewSubscriptions.clear();
    this.viewDialogs.forEach(dialog => dialog.close());
    this.viewDialogs.clear();
    if (this.longPressTimer) clearTimeout(this.longPressTimer);
    this.longPressTimer = null;
    this.backgroundImageLoading = false;
    this.loadingAntlrText = false;
  }

  private viewOperation(): { generation: number; grid: Grid | null } {
    return { generation: this.viewGeneration, grid: this.grid };
  }

  private viewOperationCurrent(operation: { generation: number; grid: Grid | null }, legacy = true): boolean {
    return !this.viewDestroyed && operation.generation === this.viewGeneration && operation.grid === this.grid
      && (!legacy || this.interactionMode === 'legacy');
  }

  private trackViewSubscription(subscription: { unsubscribe(): void; closed?: boolean }): void {
    this.viewSubscriptions.forEach(current => { if (current.closed) this.viewSubscriptions.delete(current); });
    if (!subscription.closed) this.viewSubscriptions.add(subscription);
  }

  private rememberDialog<T extends { close(): void }>(dialog: T): T {
    this.viewDialogs.add(dialog);
    return dialog;
  }

  private scheduleViewTask(action: () => void, delay: number): void {
    const operation = this.viewOperation();
    const timer = setTimeout(() => {
      this.viewTimers.delete(timer);
      if (this.viewOperationCurrent(operation)) action();
    }, delay);
    this.viewTimers.add(timer);
  }

  private controlledLayout(): TacticalLayout {
    return normalizeLayout(this.tacticalLayout ?? {
      gridType: this.gridType, offsetType: this.grid?.gridConfig?.offsetType
    });
  }

  private renderStateCache: { keys: readonly unknown[]; state: TacticalGridRenderState | null } | null = null;

  /** The application editor adapts inputs; the package owns nonlegacy board rendering. */
  get tacticalRenderState(): TacticalGridRenderState | null {
    if (this.interactionMode === 'legacy' || !this.canRenderTacticalGrid || !this.grid) return null;
    const keys = [this.grid, this.grid.cells, this.gridCells, this.viewGeneration, this.tacticalRevision,
      this.tacticalLayout, this.gridType, this.tacticalCellSize, this.interactionMode,
      this.fogOfWarEnabled, this.visibleCells, this.showCoordinates, this.selectedPosition,
      this.revealedTraps, this.revealedSecrets, this.accessPoints, this.playerPosition, this.playerEntities,
      this.movementRange, this.showMovementRange, this.questMarkers, this.showQuestMarkers,
      [...this.highlightedMarkers].join('\u0000'), this.showOnlyHighlighted, this.customMarkerImages,
      this.backgroundImageUrl, this.backgroundImageOpacity, this.gridCellOpacity, this.fogOfWarOpacity,
      this.showGridLines, this.isMobile, this.clickMode];
    const cached = this.renderStateCache;
    if (cached && keys.length === cached.keys.length && keys.every((key, i) => key === cached.keys[i])) return cached.state;
    try {
      const state = createTacticalRenderState({
        grid: { ...this.grid, cells: this.gridCells2D.map(row => row.join('')).join('\n') },
        revision: this.tacticalRevision ?? '', layout: this.controlledLayout(),
        mode: this.interactionMode, cellSize: this.tacticalCellSize,
        presentation: {
          fogOfWarEnabled: this.fogOfWarEnabled, visibleCells: [...this.visibleCells],
          showCoordinates: this.showCoordinates, selectedPosition: this.selectedPosition,
          revealedTraps: this.revealedTraps, revealedSecrets: this.revealedSecrets,
          accessPoints: this.accessPoints, playerPosition: this.playerPosition,
          playerEntities: Object.fromEntries([...this.playerEntities].map(([id, entity]) => [String(id),
            {id: entity.id, name: entity.name, type: entity.type, position: entity.position}])),
          movementRange: this.movementRange,
          showMovementRange: this.showMovementRange, questMarkers: Object.fromEntries(this.questMarkers),
          showQuestMarkers: this.showQuestMarkers, highlightedMarkers: [...this.highlightedMarkers],
          showOnlyHighlighted: this.showOnlyHighlighted, customMarkerImages: Object.fromEntries(this.customMarkerImages),
          backgroundImageUrl: this.backgroundImageUrl, backgroundImageOpacity: this.backgroundImageOpacity,
          gridCellOpacity: this.gridCellOpacity, fogOfWarOpacity: this.fogOfWarOpacity,
          showGridLines: this.showGridLines, isMobile: this.isMobile, clickMode: this.clickMode
        }
      });
      this.tacticalViewError = '';
      this.renderStateCache = {keys, state};
      return state;
    } catch (error) {
      this.renderStateCache = {keys, state: null};
      this.tacticalViewError = error instanceof Error ? error.message : 'Invalid tactical render state';
      return null;
    }
  }

  onTacticalViewIntent(intent: TacticalGridIntent): void {
    if (this.viewDestroyed || this.interactionMode === 'legacy' || !this.grid
      || intent.gridId !== this.grid.id || intent.revision !== this.tacticalRevision
      || (this.interactionMode === 'read-only' && intent.type !== 'select')) return;
    if (intent.type === 'select' || intent.type === 'explore') {
      const {x, y} = intent.position;
      if (this.fogOfWarEnabled && !this.isCellVisible(x, y)) return;
      this.selectedCell = {x, y, cellType: this.getCellTypeDescription(x, y)};
      this.cellInfo = this.getCellInfo(x, y);
    }
    this.tacticalIntent.emit(intent);
  }

  private refreshTacticalContext(): boolean {
    if (this.viewDestroyed || !this.grid) {
      this.tacticalController.setContext(null);
      return false;
    }
    try {
      this.tacticalController.setContext({ gridId: this.grid.id, revision: this.tacticalRevision ?? '',
        width: this.grid.width, height: this.grid.height, layout: this.controlledLayout() });
      if (!this.canRenderTacticalGrid) throw new Error('Tactical cells, size or layout do not match the host context');
      this.tacticalViewError = '';
      return true;
    } catch (error) {
      this.tacticalController.setContext(null);
      this.tacticalViewError = error instanceof Error ? error.message : 'Invalid tactical view context';
      this.tacticalInteractionError.emit(this.tacticalViewError);
      return false;
    }
  }

  private emitTacticalRequest(request: TacticalRequest): void {
    if (this.interactionMode === 'legacy' || !this.refreshTacticalContext()) return;
    if (this.interactionMode !== 'controlled' && request.type !== 'select') return;
    try {
      const intent = this.tacticalController.request(request);
      if (intent) this.tacticalIntent.emit(intent);
    } catch (error) {
      this.tacticalInteractionError.emit(error instanceof Error ? error.message : 'Invalid tactical request');
    }
  }

  get canRenderTacticalGrid(): boolean {
    if (this.viewDestroyed) return false;
    if (this.interactionMode === 'legacy') return true;
    if (!this.grid || !['controlled', 'read-only'].includes(this.interactionMode)) return false;
    try {
      copyTacticalContext({ gridId: this.grid.id, revision: this.tacticalRevision ?? '',
        width: this.grid.width, height: this.grid.height, layout: this.controlledLayout() });
      getGridDimensions(this.grid.width, this.grid.height, this.controlledLayout(), this.tacticalCellSize);
      return this.gridCells2D.length === this.grid.height;
    } catch { return false; }
  }

  getGridWrapperStyle(): any {
    const styles = this.getBackgroundStyle();
    if (this.interactionMode === 'legacy' || !this.grid) return styles;
    try {
      const dimensions = getGridDimensions(this.grid.width, this.grid.height, this.controlledLayout(), this.tacticalCellSize);
      return { ...styles, display: 'block', position: 'relative', padding: '0px',
        width: `${dimensions.width}px`, height: `${dimensions.height}px` };
    } catch { return { display: 'none' }; }
  }

  private beginControlledDrag(subject: TacticalSubject, from: Position): void {
    if (this.interactionMode !== 'controlled' || !this.refreshTacticalContext()
      || (this.fogOfWarEnabled && !this.isCellVisible(from.x, from.y))) return;
    try {
      if (this.tacticalController.beginDrag(subject, from)) {
        this.draggingMarkerPosition = { ...from };
        this.addGlobalDragListeners();
      }
    } catch (error) {
      this.tacticalInteractionError.emit(error instanceof Error ? error.message : 'Invalid drag source');
    }
  }

  private controlledSubject(kind: TacticalSubject['kind'], x: number, y: number): TacticalSubject {
    const item = kind === 'entity' ? this.getEntityAt(x, y) : kind === 'loot' ? this.getLootAt(x, y)
      : kind === 'trap' ? this.getTrapAt(x, y) : kind === 'puzzle' ? this.getPuzzleAt(x, y)
      : kind === 'obstacle' ? this.getObstacleAt(x, y) : this.getMarkerAt(x, y);
    const id: unknown = item?.id;
    return { kind, id: typeof id === 'string' && id.trim() ? id
      : typeof id === 'number' && Number.isSafeInteger(id) ? String(id) : null };
  }

  private previewControlledDrop(x: number, y: number): TacticalGridIntent | null {
    if (this.interactionMode !== 'controlled' || !this.refreshTacticalContext()) return null;
    if (this.fogOfWarEnabled && !this.isCellVisible(x, y)) return null;
    if (!this.gridCells2D[y]?.[x] || this.gridCells2D[y][x] === '#') return null;
    try { return this.tacticalController.previewDrop({ x, y }); }
    catch { return null; }
  }

  getBackgroundStyle(): any {
    if (!this.backgroundImageUrl) {
      return {};
    }

    return {
      'background-image': `url("${this.backgroundImageUrl}")`,
      'background-size': '100% 100%', // Stretch to fill entire grid
      'background-position': 'center',
      'background-repeat': 'no-repeat',
      'background-color': 'transparent'
    };
  }

  getFogOfWarStyle(x: number, y: number): any {
    const styles: any = {};
    if (this.interactionMode !== 'legacy') {
      try {
        const cell = getCellGeometry({ x, y }, this.controlledLayout(), this.tacticalCellSize);
        Object.assign(styles, { position: 'absolute', left: `${cell.left}px`, top: `${cell.top}px`,
          width: `${cell.width}px`, height: `${cell.height}px`, margin: '0px',
          'box-sizing': 'border-box', 'clip-path': cell.clipPath });
      } catch { return { display: 'none' }; }
    }

    // Apply fog of war opacity as CSS variable - actual background is set in SCSS
    // Using CSS variable avoids the !important specificity problem with inline styles
    if (this.shouldHideCell(x, y)) {
      styles['--fog-opacity'] = this.fogOfWarOpacity.toString();
    }

    // Apply cell opacity CSS variable when background image is present
    if (this.backgroundImageUrl) {
      styles['--cell-opacity'] = this.gridCellOpacity.toString();
    }

    return styles;
  }

  // Deprecated - merged into getFogOfWarStyle
  getGridCellStyle(x: number, y: number): any {
    return this.getFogOfWarStyle(x, y);
  }

  setGridType(type: GridType): void {
    if (this.interactionMode !== 'legacy') {
      if (this.interactionMode === 'controlled') this.emitTacticalRequest({ type: 'set-layout', layout: { gridType: type } });
      return;
    }
    if (!this.grid) return;

    this.saveStateToHistory();

    this.grid.gridType = type;

    this.grid.gridConfig = {
      ...this.grid.gridConfig, gridType: type,
      hexOrientation: type === 'square' ? undefined : type === 'hex-flat' ? 'flat' : 'pointy',
      offsetType: type === 'square' ? undefined : type === 'hex-flat' ? 'odd-q' : 'odd-r'
    };

    console.log('Grid type changed to:', type);
  }

  toggleGridLines(): void {
    this.showGridLines = !this.showGridLines;
  }

  setBackgroundImage(): void {
    if (this.interactionMode !== 'legacy') return;
    if (this.backgroundImageUrlInput) {
      // For URLs, set directly without validation (validation only for uploaded files)
      this.backgroundImageUrl = this.backgroundImageUrlInput;
      this.backgroundImageUrlInput = '';
      this.cdr.markForCheck();
    }
  }

  clearBackgroundImage(): void {
    if (this.interactionMode !== 'legacy') return;
    this.backgroundImageUrl = null;
    this.backgroundImageUrlInput = '';
    this.backgroundImageLoading = false;
    this.backgroundImageError = false;
    this.cdr.markForCheck();
  }

  /**
   * Open asset library dialog to select a map from the library
   */
  openMapLibrary(): void {
    if (this.interactionMode !== 'legacy' || this.viewDestroyed) return;
    if (!this.gridHost?.openAssetLibrary) {
      this.snackBar.open('Asset library is not configured in this host', 'Close', { duration: 3000 });
      return;
    }
    const operation = this.viewOperation();
    const dialogData = {
      assetType: 'MAP',
      title: 'Select Map from Library',
      allowUpload: true,
      mode: 'select'
    };

    this.trackViewSubscription(this.gridHost.openAssetLibrary(dialogData).subscribe((selectedAsset: any) => {
      if (!this.viewOperationCurrent(operation)) return;
      if (selectedAsset && selectedAsset.data) {
        this.backgroundImageUrl = selectedAsset.data;
        this.backgroundImageUrlInput = `Library: ${selectedAsset.name}`;
        this.cdr.markForCheck();
        console.log('Loaded map from library:', selectedAsset.name);
      }
    }));
  }

  /**
   * Save current background image to the asset library
   */
  saveMapToLibrary(): void {
    if (this.interactionMode !== 'legacy' || this.viewDestroyed) return;
    if (!this.gridHost?.openSaveAsset || !this.gridHost?.createContentAsset) {
      this.snackBar.open('Asset library saving is not configured in this host', 'Close', { duration: 3000 });
      return;
    }
    const operation = this.viewOperation();
    if (!this.backgroundImageUrl) {
      this.snackBar.open('No background image to save', 'Close', { duration: 3000 });
      return;
    }

    const image = this.backgroundImageUrl;
    const dialogData = {
      assetType: 'MAP',
      defaultName: 'Map'
    };

    this.trackViewSubscription(this.gridHost.openSaveAsset(dialogData).subscribe((result: any) => {
      if (!this.viewOperationCurrent(operation)) return;
      if (!result) {
        return; // User cancelled
      }

      this.backgroundImageLoading = true;
      this.cdr.markForCheck();

      this.browserImageService.getImageDimensions(image).then(dimensions => {
        if (!this.viewOperationCurrent(operation)) return;
        return this.browserImageService.createThumbnail(image, 200).then(thumbnail => {
          if (!this.viewOperationCurrent(operation)) return;
          const uploadRequest = {
            name: result.name,
            type: 'MAP',
            fileName: `${result.name}.png`,
            contentType: 'image/png',
            data: image,
            thumbnail: thumbnail,
            width: dimensions.width,
            height: dimensions.height,
            fileSize: Math.round(image.length * 0.75),
            description: result.description || undefined,
            tags: result.tags || undefined
          };

          this.trackViewSubscription(this.gridHost!.createContentAsset!(uploadRequest).subscribe({
            next: (createdAsset) => {
              if (!this.viewOperationCurrent(operation)) return;
              console.log('Map saved to library:', createdAsset);
              this.snackBar.open(`Map "${result.name}" saved to library!`, 'Close', { duration: 3000 });
              this.backgroundImageLoading = false;
              this.cdr.markForCheck();
            },
            error: (error) => {
              if (!this.viewOperationCurrent(operation)) return;
              console.error('Error saving map to library:', error);
              this.snackBar.open('Failed to save map to library', 'Close', { duration: 5000 });
              this.backgroundImageLoading = false;
              this.cdr.markForCheck();
            }
          }));
        });
      }).catch(error => {
        if (!this.viewOperationCurrent(operation)) return;
        console.error('Error processing image for library:', error);
        this.snackBar.open('Failed to process image', 'Close', { duration: 5000 });
        this.backgroundImageLoading = false;
        this.cdr.markForCheck();
      });
    }));
  }

  /**
   * Pre-load and validate an image before applying it as background
   * This prevents crashes from invalid or oversized images
   */
  private preloadAndValidateImage(url: string): void {
    if (this.interactionMode !== 'legacy' || this.viewDestroyed) return;
    const operation = this.viewOperation();
    this.backgroundImageLoading = true;
    this.backgroundImageError = false;
    this.cdr.markForCheck();

    this.browserImageService.loadImage(url).then(img => {
      if (!this.viewOperationCurrent(operation)) return;
      // Check image dimensions to prevent memory issues
      const maxDimension = 4096; // Max 4K resolution
      if (img.width > maxDimension || img.height > maxDimension) {
        console.warn(`Image dimensions (${img.width}x${img.height}) exceed maximum (${maxDimension}x${maxDimension}). Consider using a smaller image.`);
        // Still allow it but warn the user
      }

      // Apply the validated image
      this.backgroundImageUrl = url;
      this.backgroundImageLoading = false;
      this.applyBackgroundImage();
      this.cdr.markForCheck();
    }).catch(() => {
      if (!this.viewOperationCurrent(operation)) return;
      console.error('Failed to load background image:', url);
      this.backgroundImageLoading = false;
      this.backgroundImageError = true;
      alert('Failed to load background image. Please check the URL and try again.');
      this.cdr.markForCheck();
    });
  }

  onFileSelected(event: Event): void {
    if (this.interactionMode !== 'legacy' || this.viewDestroyed) return;
    const operation = this.viewOperation();
    const input = event.target as HTMLInputElement;
    if (input.files && input.files[0]) {
      const file = input.files[0];

      // Validate file type
      if (!file.type.startsWith('image/')) {
        console.error('Selected file is not an image:', file.type);
        alert('Please select a valid image file (PNG, JPG, GIF, WebP, or SVG)');
        return;
      }

      // Check file size (limit to 10MB)
      const maxSize = 10 * 1024 * 1024; // 10MB
      if (file.size > maxSize) {
        console.error('Image file is too large. Maximum size is 10MB.');
        alert('Image file is too large. Maximum size is 10MB.');
        return;
      }

      this.backgroundImageLoading = true;
      this.cdr.markForCheck();

      this.browserTextFileReader.readDataUrl(file).then(imageUrl => {
        if (!this.viewOperationCurrent(operation)) return;
        // Compress and resize image before applying
        this.compressAndResizeImage(imageUrl, file.name);
      }).catch(error => {
        if (!this.viewOperationCurrent(operation)) return;
        console.error('Error reading file:', file.name, error);
        alert('Error reading image file. Please try again.');
        this.backgroundImageLoading = false;
        this.cdr.markForCheck();
      });

      // Reset the input so the same file can be selected again
      input.value = '';
    }
  }

  /**
   * Compress and resize large images to prevent crashes
   * Converts to PNG format with transparency support
   * Maximum dimensions: 2048x2048
   */
  private compressAndResizeImage(dataUrl: string, fileName: string): void {
    if (this.interactionMode !== 'legacy' || this.viewDestroyed) return;
    const operation = this.viewOperation();
    this.browserImageService.resizeToBlob(dataUrl, 2048, 'image/png')
      .then(blob => this.viewOperationCurrent(operation) ? this.browserTextFileReader.readDataUrl(blob) : null)
      .then(result => {
        if (!this.viewOperationCurrent(operation) || result === null) return;
        this.backgroundImageUrl = result;
        this.backgroundImageUrlInput = `Uploaded: ${fileName}`;
        this.backgroundImageLoading = false;

        // Apply the background image
        this.applyBackgroundImage();

        console.log('Background image uploaded and converted to PNG successfully:', fileName);
        this.cdr.markForCheck();
      })
      .catch(error => {
        if (!this.viewOperationCurrent(operation)) return;
        console.error('Failed to process image for conversion:', error);
        this.backgroundImageLoading = false;
        alert('Failed to process image. Please try again.');
        this.cdr.markForCheck();
      });
  }

  private applyBackgroundImage(): void {
    if (this.backgroundImageUrl) {
      // Trigger change detection to update the background style
      this.cdr.markForCheck();
    }
  }

  // ===== TOOLBAR PANEL METHODS =====

  setActiveTool(tool: string): void {
    if (this.activeTool === tool) {
      this.closeToolPanel();
    } else {
      this.activeTool = tool;
      this.toolPanelExpanded = true;
      // Auto-load ANTLR text when opening that panel
      if (tool === 'antlr') {
        this.loadAntlrText();
      }
      // Update marker names when opening marker images panel
      if (tool === 'markerImages') {
        this.updateAvailableMarkerNames();
      }
      this.cdr.markForCheck();
    }
  }

  closeToolPanel(): void {
    this.activeTool = 'none';
    this.toolPanelExpanded = false;
    this.cdr.markForCheck();
  }

  getToolTitle(): string {
    switch (this.activeTool) {
      case 'gridType': return 'Grid Type';
      case 'background': return 'Background Image';
      case 'markerImages': return 'Custom Marker Images';
      case 'fogSettings': return 'Fog of War Settings';
      case 'cellOpacity': return 'Grid Cell Opacity';
      case 'markers': return 'Highlight Markers';
      case 'antlr': return 'ANTLR Text';
      case 'tableRoller': return 'Table Roller';
      case 'hexNotes': return 'Hex Notes';
      default: return '';
    }
  }

  onPanelDragStart(event: MouseEvent): void {
    // Don't drag on button clicks
    if ((event.target as HTMLElement).closest('button')) return;
    event.preventDefault();
    this.isDraggingPanel = true;
    this.dragOffset = {
      x: event.clientX - this.panelPosition.x,
      y: event.clientY - this.panelPosition.y
    };

    this.boundOnPanelDragMove = (e: MouseEvent) => this.onPanelDragMove(e);
    this.boundOnPanelDragEnd = () => this.onPanelDragEnd();

    this.removePanelDragMove = this.browserDocument.listen('mousemove', this.boundOnPanelDragMove as EventListener);
    this.removePanelDragEnd = this.browserDocument.listen('mouseup', this.boundOnPanelDragEnd as EventListener);
  }

  onPanelDragMove(event: MouseEvent): void {
    if (!this.isDraggingPanel) return;
    this.panelPosition = {
      x: event.clientX - this.dragOffset.x,
      y: event.clientY - this.dragOffset.y
    };
    this.cdr.markForCheck();
  }

  onPanelDragEnd(): void {
    this.isDraggingPanel = false;
    this.removePanelDragMove?.();
    this.removePanelDragEnd?.();
    this.removePanelDragMove = undefined;
    this.removePanelDragEnd = undefined;
    this.boundOnPanelDragMove = null;
    this.boundOnPanelDragEnd = null;
  }

  // Toolbar drag methods
  onToolbarDragStart(event: MouseEvent): void {
    // Don't drag on button clicks
    if ((event.target as HTMLElement).closest('button')) return;
    event.preventDefault();
    this.isDraggingToolbar = true;
    this.toolbarDragOffset = {
      x: event.clientX - this.toolbarPosition.x,
      y: event.clientY - this.toolbarPosition.y
    };

    this.boundOnToolbarDragMove = (e: MouseEvent) => this.onToolbarDragMove(e);
    this.boundOnToolbarDragEnd = () => this.onToolbarDragEnd();

    this.removeToolbarDragMove = this.browserDocument.listen('mousemove', this.boundOnToolbarDragMove as EventListener);
    this.removeToolbarDragEnd = this.browserDocument.listen('mouseup', this.boundOnToolbarDragEnd as EventListener);
  }

  onToolbarDragMove(event: MouseEvent): void {
    if (!this.isDraggingToolbar) return;
    this.toolbarPosition = {
      x: event.clientX - this.toolbarDragOffset.x,
      y: event.clientY - this.toolbarDragOffset.y
    };
    this.cdr.markForCheck();
  }

  onToolbarDragEnd(): void {
    this.isDraggingToolbar = false;
    this.removeToolbarDragMove?.();
    this.removeToolbarDragEnd?.();
    this.removeToolbarDragMove = undefined;
    this.removeToolbarDragEnd = undefined;
    this.boundOnToolbarDragMove = null;
    this.boundOnToolbarDragEnd = null;
  }

  // Custom marker image methods
  getMarkerImageUrl(marker: Marker): string | null {
    // Try to find image by marker label first, then type, then id
    if (marker.label && this.customMarkerImages.has(marker.label)) {
      return this.customMarkerImages.get(marker.label) || null;
    }
    if (marker.type && this.customMarkerImages.has(marker.type)) {
      return this.customMarkerImages.get(marker.type) || null;
    }
    if (this.customMarkerImages.has(marker.id)) {
      return this.customMarkerImages.get(marker.id) || null;
    }
    return null;
  }

  hasMarkerImage(marker: Marker): boolean {
    return this.getMarkerImageUrl(marker) !== null;
  }

  setCustomMarkerImage(markerName: string, imageUrl: string): void {
    if (this.interactionMode !== 'legacy') return;
    if (!this.customMarkerImages) {
      this.customMarkerImages = new Map();
    }
    this.customMarkerImages.set(markerName, imageUrl);
    this.preloadMarkerImage(imageUrl);
    this.customMarkerImagesChanged.emit(this.customMarkerImages);
    this.cdr.markForCheck();
  }

  removeCustomMarkerImage(markerName: string): void {
    if (this.interactionMode !== 'legacy') return;
    if (this.customMarkerImages) {
      this.customMarkerImages.delete(markerName);
      this.customMarkerImagesChanged.emit(this.customMarkerImages);
      this.cdr.markForCheck();
    }
  }

  preloadMarkerImage(imageUrl: string): void {
    if (this.viewDestroyed) return;
    const operation = this.viewOperation();
    if (!this.loadedMarkerImages.has(imageUrl)) {
      this.browserImageService.loadImage(imageUrl).then(img => {
        if (!this.viewOperationCurrent(operation, false)) return;
        this.loadedMarkerImages.set(imageUrl, img);
        this.cdr.markForCheck();
      }).catch(() => {
        if (!this.viewOperationCurrent(operation, false)) return;
        console.error('Failed to load marker image:', imageUrl);
        // Check if it might be a format issue
        if (imageUrl.toLowerCase().endsWith('.webp')) {
          console.warn('WebP image failed to load. Browser may not support WebP format.');
        }
      });
    }
  }

  validateImageUrl(url: string): boolean {
    // Check if URL looks like an image
    const imageExtensions = ['.jpg', '.jpeg', '.png', '.gif', '.webp', '.svg'];
    const lowerUrl = url.toLowerCase();
    return imageExtensions.some(ext => lowerUrl.includes(ext)) ||
           lowerUrl.startsWith('data:image/');
  }

  onMarkerImageFileSelected(event: Event): void {
    if (this.interactionMode !== 'legacy' || this.viewDestroyed) return;
    const operation = this.viewOperation();
    const input = event.target as HTMLInputElement;
    if (input.files && input.files[0] && this.selectedMarkerForImage) {
      const file = input.files[0];
      const markerName = this.selectedMarkerForImage;

      // Validate file type
      if (!file.type.startsWith('image/')) {
        console.error('Selected file is not an image:', file.type);
        return;
      }

      // Check file size (limit to 5MB for markers - smaller than backgrounds)
      const maxSize = 5 * 1024 * 1024; // 5MB
      if (file.size > maxSize) {
        console.error('Marker image file is too large. Maximum size is 5MB.');
        return;
      }

      this.browserTextFileReader.readDataUrl(file).then(imageUrl => {
        if (!this.viewOperationCurrent(operation) || this.selectedMarkerForImage !== markerName) return;
        if (markerName) {
          this.setCustomMarkerImage(markerName, imageUrl);
          this.customMarkerImageInput = `Uploaded ${file.name} (${file.type})`;

          // Log WebP support info
          if (file.type === 'image/webp') {
            console.log('WebP marker image uploaded successfully');
          }
        }
      }).catch(error => {
        if (!this.viewOperationCurrent(operation)) return;
        console.error('Error reading marker image file:', file.name, error);
      });
    }
  }

  applyCustomMarkerImage(): void {
    if (this.interactionMode !== 'legacy') return;
    if (this.selectedMarkerForImage && this.customMarkerImageInput) {
      this.setCustomMarkerImage(this.selectedMarkerForImage, this.customMarkerImageInput);
    }
  }

  updateAvailableMarkerNames(): void {
    const names = new Set<string>();

    // Collect unique marker labels and types from current grid
    if (this.grid?.markers) {
      Object.values(this.grid.markers).forEach(marker => {
        if (marker.label) names.add(marker.label);
        if (marker.type) names.add(marker.type);
      });
    }

    this.availableMarkerNames = Array.from(names).sort();
  }

  private cellRowsCache: { grid: Grid | null; cells: string | undefined; explicit: string[][];
    width: number | undefined; height: number | undefined; mode: TacticalInteractionMode;
    revision: string | null; rows: string[][] } | null = null;

  get gridCells2D(): string[][] {
    const cached = this.cellRowsCache;
    if (cached && cached.grid === this.grid && cached.cells === this.grid?.cells && cached.explicit === this.gridCells
      && cached.width === this.grid?.width && cached.height === this.grid?.height
      && cached.mode === this.interactionMode && cached.revision === this.tacticalRevision) return cached.rows;
    const rows = this.parseGridCells();
    this.cellRowsCache = { grid: this.grid, cells: this.grid?.cells, explicit: this.gridCells,
      width: this.grid?.width, height: this.grid?.height, mode: this.interactionMode, revision: this.tacticalRevision, rows };
    return rows;
  }

  private parseGridCells(): string[][] {
    if (this.interactionMode !== 'legacy') {
      if (!this.grid || !Number.isSafeInteger(this.grid.width) || !Number.isSafeInteger(this.grid.height)
        || this.grid.width < 1 || this.grid.height < 1 || this.grid.width > 512 || this.grid.height > 512
        || this.grid.width * this.grid.height > 65536) return [];
      let rows = this.gridCells;
      if (!rows.length && typeof this.grid.cells === 'string') {
        if (this.grid.cells.length > this.grid.width * this.grid.height + this.grid.height) return [];
        const lines = this.grid.cells.split('\n');
        if (lines.length === this.grid.height + 1 && lines[lines.length - 1] === '') lines.pop();
        rows = lines.map(line => line.split(''));
      }
      return rows.length === this.grid.height && rows.every(row => Array.isArray(row)
        && row.length === this.grid!.width && row.every(cell => typeof cell === 'string' && cell.length === 1)) ? rows : [];
    }
    if (this.gridCells && this.gridCells.length > 0) return this.gridCells;
    if (!this.grid) return [];
    if (this.grid.cells) {
      const rows = this.grid.cells.trim().split('\n');
      return rows.map(row => row.split(''));
    }
    const cells: string[][] = [];
    for (let y = 0; y < this.grid.height; y++) {
      cells[y] = [];
      for (let x = 0; x < this.grid.width; x++) {
        cells[y][x] = '.';
      }
    }
    return cells;
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (this.viewDestroyed) return;
    if (changes['grid'] || changes['gridCells'] || changes['interactionMode'] || changes['tacticalRevision']
      || changes['tacticalLayout'] || changes['tacticalCellSize'] || changes['visibleCells']
      || changes['fogOfWarEnabled'] || changes['backgroundImageUrl'] || changes['customMarkerImages'] || changes['hexNotes']) {
      this.invalidateViewOperations();
    }
    if (this.interactionMode !== 'legacy' && (changes['grid'] || changes['gridCells']
      || changes['tacticalRevision'] || changes['interactionMode'] || changes['visibleCells']
      || changes['fogOfWarEnabled'] || changes['revealedTraps'] || changes['revealedSecrets'])) {
      this.selectedCell = null;
      this.cellInfo = null;
      this.expandedMarkers.clear();
      this.fullDetailsExpanded.clear();
    }
    if (changes['interactionMode'] || changes['tacticalRevision'] || changes['tacticalLayout']
      || changes['tacticalCellSize'] || changes['grid'] || changes['gridCells']
      || changes['fogOfWarEnabled'] || changes['visibleCells'] || changes['revealedTraps'] || changes['revealedSecrets']) {
      this.cancelDrag();
      if (this.interactionMode !== 'legacy') {
        if (!this.refreshTacticalContext() || !this.canRenderTacticalGrid) {
          this.mobileMarkerList = [];
          return;
        }
      } else this.tacticalController.setContext(null);
    }
    if (changes['interactionMode'] || (changes['grid']
      && changes['grid'].previousValue?.id !== changes['grid'].currentValue?.id)) this.historyStack = [];
    if (changes['grid'] || changes['gridCells']) {
      this.initializeTerrainMapIfMissing();
      this.updateAvailableMarkerTypes();
      this.updateAvailableMarkerNames();
      // Always update marker list for all viewports
      this.updateMobileMarkerList();

      // Only reset ANTLR text if the grid ID actually changed (not just a reference update)
      if (changes['grid'] && changes['grid'].previousValue?.id !== changes['grid'].currentValue?.id) {
        this.antlrText = '';
      }
      // Don't pre-generate - wait until user opens the menu
    }
    if (changes['fogOfWarEnabled'] && this.fogOfWarEnabled &&
        changes['fogOfWarEnabled'].previousValue === false && this.grid) {
      this.scheduleViewTask(() => this.initializeFogOfWar(), 0);
    }
    // Update when visible cells change (markers revealed)
    if (changes['visibleCells'] || changes['revealedTraps'] || changes['revealedSecrets']) {
      this.updateAvailableMarkerTypes();
      this.updateMobileMarkerList();
    }
    // Preload custom marker images
    if (changes['customMarkerImages'] && this.customMarkerImages) {
      this.customMarkerImages.forEach((imageUrl) => {
        this.preloadMarkerImage(imageUrl);
      });
    }
    // Sync local hex notes state when a different hex is selected
    if (changes['hexNotes'] && this.hexNotes) {
      const prev = changes['hexNotes'].previousValue;
      const isNewHex = !prev || prev.coordinates !== this.hexNotes.coordinates;
      if (isNewHex) {
        this.hexNotesDmNotes = this.hexNotes.dmNotes || '';
        this.hexNotesPlayerNotes = this.hexNotes.playerNotes || '';
        this.hexNotesDirty = false;
      }
    }
    // Invalidate player name cache when relevant inputs change
    if (changes['playerCharacterNames'] || changes['playerEntities']) {
      this._playerNameSetCache = null;
    }
    // When player entities, player names, or grid entities change, reveal fog around players
    if (this.fogOfWarEnabled && (changes['playerEntities'] || changes['playerCharacterNames'] || changes['grid'])) {
      this.revealAroundAllPlayerEntities();
      this.updateAccessPoints();
    }
    // Resolve validation/recovery before Angular checks the error alert or child.
    if (this.interactionMode !== 'legacy') void this.tacticalRenderState;
  }

  // ===== UNDO FUNCTIONALITY =====

  private captureCurrentState(): GridHistoryState {
    if (!this.grid) {
      return {
        timestamp: Date.now(), entities: {}, markers: {},
        revealedTraps: {}, revealedSecrets: {}, visibleCells: new Set(),
        accessPoints: [], currentRoom: null, playerPosition: null,
        loot: {}, traps: {}, puzzles: {}, obstacles: {}
      };
    }
    return {
      timestamp: Date.now(),
      entities: this.deepClone(this.grid.entities || {}),
      markers: this.deepClone(this.grid.markers || {}),
      revealedTraps: { ...this.revealedTraps },
      revealedSecrets: { ...this.revealedSecrets },
      visibleCells: new Set(this.internalVisibleCells),
      accessPoints: this.internalAccessPoints.map(p => ({ ...p })),
      currentRoom: this.internalCurrentRoom,
      playerPosition: this.internalPlayerPosition ? { ...this.internalPlayerPosition } : null,
      loot: this.deepClone(this.grid.loot || {}),
      traps: this.deepClone(this.grid.traps || {}),
      puzzles: this.deepClone(this.grid.puzzles || {}),
      obstacles: this.deepClone(this.grid.obstacles || {})
    };
  }

  private deepClone<T>(obj: T): T {
    return JSON.parse(JSON.stringify(obj));
  }

  private saveStateToHistory(): void {
    if (this.interactionMode !== 'legacy') return;
    const state = this.captureCurrentState();
    this.historyStack.push(state);
    if (this.historyStack.length > this.MAX_HISTORY_SIZE) {
      this.historyStack.shift();
    }
    console.log('State saved to history. Stack size:', this.historyStack.length);
  }

  private restoreState(state: GridHistoryState): void {
    if (this.interactionMode !== 'legacy' || !this.grid) return;

    this.grid.entities = this.deepClone(state.entities);
    this.grid.markers = this.deepClone(state.markers);
    this.grid.loot = this.deepClone(state.loot);
    this.grid.traps = this.deepClone(state.traps);
    this.grid.puzzles = this.deepClone(state.puzzles);
    this.grid.obstacles = this.deepClone(state.obstacles);

    this.revealedTraps = { ...state.revealedTraps };
    this.revealedSecrets = { ...state.revealedSecrets };
    this.internalVisibleCells = new Set(state.visibleCells);
    this.internalAccessPoints = state.accessPoints.map(p => ({ ...p }));
    this.internalCurrentRoom = state.currentRoom;
    this.internalPlayerPosition = state.playerPosition ? { ...state.playerPosition } : null;

    this.fogOfWarStateChanged.emit({
      visibleCells: new Set(this.internalVisibleCells),
      accessPoints: [...this.internalAccessPoints],
      currentRoom: this.internalCurrentRoom,
      playerPosition: this.internalPlayerPosition
    });

    console.log('State restored from history');
  }

  canUndo(): boolean {
    return this.historyStack.length > 0;
  }

  onUndoClick(): void {
    if (this.interactionMode !== 'legacy') {
      if (this.interactionMode === 'controlled') this.emitTacticalRequest({ type: 'undo' });
      return;
    }
    if (!this.canUndo()) {
      console.log('Cannot undo: no history available');
      return;
    }
    const previousState = this.historyStack.pop();
    if (previousState) {
      this.restoreState(previousState);
      this.undoPerformed.emit();
      console.log('Undo performed. Remaining history:', this.historyStack.length);
    }
  }

  // ===== CELL INTERACTION =====

  onCellClick(x: number, y: number): void {
    if (this.viewDestroyed) return;
    if (this.interactionMode !== 'legacy') {
      if (!this.grid || !Number.isSafeInteger(x) || !Number.isSafeInteger(y)
        || x < 0 || y < 0 || x >= this.grid.width || y >= this.grid.height
        || (this.fogOfWarEnabled && !this.isCellVisible(x, y))) return;
      this.selectedCell = { x, y, cellType: this.getCellTypeDescription(x, y) };
      this.cellInfo = this.getCellInfo(x, y);
      this.emitTacticalRequest({ type: this.interactionMode === 'controlled' && this.isAccessPoint(x, y)
        ? 'explore' : 'select', position: { x, y } });
      return;
    }
    console.log(`=== onCellClick called: (${x},${y}) ===`);
    const position = { x, y };
    const cellInfo = this.getCellInfo(x, y);

    if (cellInfo.entities && cellInfo.entities.length > 0) {
      if (!cellInfo.contents) cellInfo.contents = [];
      cellInfo.contents.push(...cellInfo.entities);
    }
    this.cellInfo = cellInfo;

    if (this.fogOfWarEnabled && this.clickMode === 'trap-secret') {
      this.handleAccessPointClick(position);
      if (this.isCellVisible(x, y)) {
        this.cellClicked.emit({ position, cellInfo });
      }
      return;
    }

    if (this.fogOfWarEnabled && this.isAccessPoint(x, y)) {
      this.handleAccessPointClick(position);
      this.accessPointClicked.emit(position);
      if (this.clickMode !== 'trap-secret') return;
    }

    this.cellClicked.emit({ position, cellInfo });
    this.selectedCell = { x, y, cellType: this.getCellTypeDescription(x, y) };
  }

  onExpandButtonClick(): void {
    // If parent is controlling expansion via inputs, emit event
    if (this.trapSecretGridExpanded || this.visualizationGridExpanded) {
      const newState = false;
      this.expandToggled.emit(newState);
    } else {
      // Otherwise, manage internal state
      this.internalIsExpanded = !this.internalIsExpanded;
      this.expandToggled.emit(this.internalIsExpanded);
    }
  }

  getExpandButtonClass(): string {
    const isExpanded = this.trapSecretGridExpanded || this.visualizationGridExpanded || this.internalIsExpanded;
    return isExpanded ? 'expanded' : '';
  }

  // Helper to check if grid is expanded (from any source)
  isGridExpanded(): boolean {
    return this.trapSecretGridExpanded || this.visualizationGridExpanded || this.internalIsExpanded;
  }

  closeModal(): void {
    this.selectedCell = null;
    this.cellInfo = null;
  }

  // ===== FOG OF WAR =====

  private initializeFogOfWar(): void {
    if (this.interactionMode !== 'legacy' || !this.grid) return;
    this.saveStateToHistory();

    this.internalVisibleCells.clear();
    this.internalAccessPoints = [];

    const startPos = this.grid.entrance || { x: 0, y: 0 };
    this.internalPlayerPosition = startPos;

    this.revealAreaAroundPosition(startPos);
    this.revealAroundAllPlayerEntities();
    this.updateAccessPoints();

    // Update available marker types for initially visible area
    this.updateAvailableMarkerTypes();
    this.updateMobileMarkerList();

    this.fogOfWarStateChanged.emit({
      visibleCells: new Set(this.internalVisibleCells),
      accessPoints: [...this.internalAccessPoints],
      currentRoom: this.internalCurrentRoom,
      playerPosition: this.internalPlayerPosition
    });
  }

  private handleAccessPointClick(position: Position): void {
    if (this.interactionMode !== 'legacy') {
      if (this.interactionMode === 'controlled') this.emitTacticalRequest({ type: 'explore', position });
      return;
    }
    if (!this.grid || !this.fogOfWarEnabled) return;
    this.saveStateToHistory();

    this.internalPlayerPosition = position;
    this.revealAreaAroundPosition(position);
    this.revealAroundAllPlayerEntities();
    this.updateAccessPoints();

    // Update available marker types when new area is revealed
    this.updateAvailableMarkerTypes();
    this.updateMobileMarkerList();

    this.fogOfWarStateChanged.emit({
      visibleCells: new Set(this.internalVisibleCells),
      accessPoints: [...this.internalAccessPoints],
      currentRoom: this.internalCurrentRoom,
      playerPosition: this.internalPlayerPosition
    });
  }

  private revealAreaAroundPosition(position: Position): void {
    if (this.interactionMode !== 'legacy' || !this.grid) return;
    const room = this.findRoomByPosition(position);

    if (room) {
      this.internalCurrentRoom = room.id;
      room.positions.forEach(pos => this.internalVisibleCells.add(`${pos.x},${pos.y}`));
    } else {
      const radius = 3;
      for (let dy = -radius; dy <= radius; dy++) {
        for (let dx = -radius; dx <= radius; dx++) {
          const x = position.x + dx;
          const y = position.y + dy;
          if (x >= 0 && x < this.grid.width && y >= 0 && y < this.grid.height) {
            this.internalVisibleCells.add(`${x},${y}`);
          }
        }
      }
    }
  }

  /**
   * Checks if an entity is a player character by type, ID prefix, attitude, or name matching.
   */
  private isPlayerEntity(entityId: string, entity: any): boolean {
    if (entity.type === 'player' || entity.type === 'player_character') return true;
    if (entityId.startsWith('pc_') || entityId.startsWith('player_')) return true;
    if (entity.attitude === 'friendly') return true;

    // Plain name matching fallback: check entity name against known player character names
    if (entity.name && this.getPlayerNameSet().has(entity.name.toLowerCase())) return true;

    return false;
  }

  /**
   * Builds a set of lowercase player character names from playerCharacterNames input
   * and playerEntities Map for fog of war name matching.
   */
  private _playerNameSetCache: Set<string> | null = null;
  private _playerNameSetKey: string = '';
  private getPlayerNameSet(): Set<string> {
    // Simple cache key based on input lengths to avoid rebuilding every call
    const key = `${this.playerCharacterNames.length}:${this.playerEntities.size}`;
    if (this._playerNameSetCache && this._playerNameSetKey === key) {
      return this._playerNameSetCache;
    }
    const names = new Set<string>();
    for (const name of this.playerCharacterNames) {
      if (name) names.add(name.toLowerCase());
    }
    for (const [, entity] of this.playerEntities) {
      if (entity.name) names.add(entity.name.toLowerCase());
    }
    this._playerNameSetCache = names;
    this._playerNameSetKey = key;
    return names;
  }

  /**
   * Reveals fog of war around all player entities on the grid.
   * Checks the playerEntities input Map, grid.entities by type/ID/attitude.
   */
  private revealAroundAllPlayerEntities(): void {
    if (this.interactionMode !== 'legacy' || !this.grid) return;

    // Track already-revealed positions to avoid redundant calls
    const revealedPositions = new Set<string>();

    // Reveal around entities in the playerEntities Map
    for (const [, entity] of this.playerEntities) {
      if (entity.position) {
        const key = `${entity.position.x},${entity.position.y}`;
        if (!revealedPositions.has(key)) {
          revealedPositions.add(key);
          this.revealAreaAroundPosition(entity.position);
        }
      }
    }

    // Also reveal around grid entities that are player characters
    if (this.grid.entities) {
      for (const entityId of Object.keys(this.grid.entities)) {
        const entity = this.grid.entities[entityId] as any;
        if (entity.position && this.isPlayerEntity(entityId, entity)) {
          const key = `${entity.position.x},${entity.position.y}`;
          if (!revealedPositions.has(key)) {
            revealedPositions.add(key);
            this.revealAreaAroundPosition(entity.position);
          }
        }
      }
    }
  }

  private updateAccessPoints(): void {
    if (this.interactionMode !== 'legacy' || !this.grid) return;
    this.internalAccessPoints = [];

    this.internalVisibleCells.forEach(cellKey => {
      const [x, y] = cellKey.split(',').map(Number);
      if (this.gridCells2D && this.gridCells2D[y] && this.gridCells2D[y][x]) {
        const cell = this.gridCells2D[y][x];
        if (cell === '+' || cell === '/' || cell === '.') {
          const adjacent = this.hexCoordService.getNeighbors({x, y}, this.gridType);
          for (const adj of adjacent) {
            if (adj.x >= 0 && adj.x < this.grid!!.width &&
                adj.y >= 0 && adj.y < this.grid!!.height &&
                !this.internalVisibleCells.has(`${adj.x},${adj.y}`)) {
              this.internalAccessPoints.push({x, y});
              break;
            }
          }
        }
      }
    });
  }

  isCellVisible(x: number, y: number): boolean {
    if (!this.fogOfWarEnabled) return true;
    if (this.interactionMode === 'legacy' && this.isCellNearPlayerEntity(x, y)) return true;
    const cells = this.internalVisibleCells.size > 0 ? this.internalVisibleCells : this.visibleCells;
    return cells.has(`${x},${y}`);
  }

  shouldHideCell(x: number, y: number): boolean {
    return this.fogOfWarEnabled && !this.isCellVisible(x, y);
  }

  /**
   * Checks if a cell is within reveal radius of any player entity.
   * This is checked at render time so it works regardless of fog initialization timing.
   */
  private isCellNearPlayerEntity(x: number, y: number): boolean {
    const radius = 3;

    // Check playerEntities Map
    for (const [, entity] of this.playerEntities) {
      if (entity.position &&
          Math.abs(entity.position.x - x) <= radius &&
          Math.abs(entity.position.y - y) <= radius) {
        return true;
      }
    }

    // Check grid entities
    if (this.grid?.entities) {
      for (const entityId of Object.keys(this.grid.entities)) {
        const entity = this.grid.entities[entityId] as any;
        if (entity.position && this.isPlayerEntity(entityId, entity) &&
            Math.abs(entity.position.x - x) <= radius &&
            Math.abs(entity.position.y - y) <= radius) {
          return true;
        }
      }
    }

    return false;
  }

  isCellOnFogEdge(x: number, y: number): boolean {
    if (!this.fogOfWarEnabled || !this.isCellVisible(x, y)) return false;

    let adjacentPositions: Position[];
    if (this.interactionMode === 'legacy') {
      adjacentPositions = [
        {x: x - 1, y}, {x: x + 1, y}, {x, y: y - 1}, {x, y: y + 1},
        {x: x - 1, y: y - 1}, {x: x + 1, y: y - 1}, {x: x - 1, y: y + 1}, {x: x + 1, y: y + 1}
      ];
    } else {
      try {
        const layout = this.controlledLayout();
        adjacentPositions = getNeighbors({ x, y }, layout.gridType, layout.offsetType);
      } catch { return false; }
    }

    return adjacentPositions.some(pos => {
      if (this.grid && pos.x >= 0 && pos.x < this.grid.width &&
          pos.y >= 0 && pos.y < this.grid.height) {
        return !this.isCellVisible(pos.x, pos.y);
      }
      return false;
    });
  }

  isAccessPoint(x: number, y: number): boolean {
    if (!this.fogOfWarEnabled || !this.isCellVisible(x, y)) return false;
    if (this.clickMode === 'trap-secret') return false;
    const points = this.internalAccessPoints.length > 0 ? this.internalAccessPoints : this.accessPoints;
    return points.some(point => point.x === x && point.y === y);
  }

  // ===== CELL DISPLAY =====

  getGridCellClasses(x: number, y: number): string {
    const baseClass = this.getCellClass(x, y);
    if (this.isHexGrid) {
      const hexClass = this.gridType === 'hex-pointy' ? 'hex-cell hex-pointy' : 'hex-cell hex-flat';
      return `${baseClass} ${hexClass}`;
    }
    return baseClass;
  }

  getCellClass(x: number, y: number): string {
    const classes: string[] = ['grid-cell'];
    const cellValue = this.getCellValue(x, y);

    // Check terrain map first - biome terrain overrides symbol-based classes
    // to prevent biome symbols (%, ", *, z, etc.) from being misinterpreted as NPCs/entities
    const terrainClass = this.getTerrainClass(x, y);
    if (terrainClass) {
      classes.push('floor');
      classes.push(terrainClass);
    } else {
      const cellTypeClass = this.getCellTypeClass(cellValue);
      if (cellTypeClass) classes.push(cellTypeClass);

      if (cellValue === 'O') classes.push('portal');
      if (cellValue === '>' || cellValue === '<') classes.push('stairway');
    }

    if (this.isInRoom(x, y)) classes.push('room');

    if (this.hasPassage(x, y)) {
      const passage = this.getPassageAt(x, y);
      if (passage && passage.status === 'hidden') classes.push('secret');
    }

    if (this.hasTrap(x, y)) {
      classes.push('trap');
      classes.push(this.isTrapRevealed(x, y) ? 'trap-revealed' : 'trap-hidden');
    }

    if (this.hasSecret(x, y)) {
      classes.push(this.isSecretRevealed(x, y) ? 'secret-revealed' : 'secret-hidden');
    }

    if (this.hasEntity(x, y)) {
      const entity = this.getEntityAt(x, y);
      if (entity) {
        classes.push('entity');
        if (entity.type) classes.push(entity.type.toLowerCase().replace(/\s+/g, '-'));
        if (entity.creatureType) classes.push(entity.creatureType.toLowerCase());
        const cr = typeof entity.challengeRating === 'string' ? parseFloat(entity.challengeRating) : entity.challengeRating;
        if (cr && cr >= 10) classes.push('boss');
      }
    }

    if (this.isPlayerCharacterAt(x, y)) classes.push('player-character');

    if (this.hasObstacle(x, y)) {
      const obstacle = this.getObstacleAt(x, y);
      if (obstacle) {
        classes.push('obstacle');
        if (this.isObstacleMainPosition(x, y)) {
          classes.push('obstacle-main');
        } else {
          classes.push('obstacle-part');
        }

        const furniture = this.getFurnitureAt(x, y);
        if (furniture) {
          classes.push('furniture');
          if (furniture.category) {
            classes.push(`furniture-${furniture.category.toLowerCase().replace(/\s+/g, '-')}`);
          }
        }
      }
    }

    if (this.hasLoot(x, y)) classes.push('loot');
    if (this.selectedPosition && this.selectedPosition.x === x && this.selectedPosition.y === y) {
      classes.push('selected');
    }
    if (this.showMovementRange && this.isInMovementRange(x, y)) classes.push('movement-range');

    if (this.hasQuestMarker(x, y)) {
      const marker = this.getQuestMarkerAt(x, y);
      if (marker) {
        classes.push('quest-marker', `quest-${marker.type}`, `quest-${marker.status}`);
      }
    }

    if (this.fogOfWarEnabled) {
      if (!this.isCellVisible(x, y)) {
        classes.push('fog-of-war-hidden');
      } else if (this.isCellOnFogEdge(x, y)) {
        classes.push('fog-of-war-edge');
      }
    }

    if (this.isAccessPoint(x, y)) classes.push('access-point');
    if (this.isEntrance(x, y)) classes.push('entrance');
    if (this.isExit(x, y)) classes.push('exit');

    const magicalFeature = this.getMagicalFeatureAt(x, y);
    if (magicalFeature) {
      classes.push('magical');
      if (magicalFeature.subType) {
        classes.push(`magical-${magicalFeature.subType.toLowerCase().replace(/\s+/g, '-')}`);
      }
    }

    const naturalFeature = this.getNaturalFeatureAt(x, y);
    if (naturalFeature) {
      classes.push('natural');
      if (naturalFeature.subType) {
        classes.push(`natural-${naturalFeature.subType.toLowerCase().replace(/\s+/g, '-')}`);
      }
    }

    const resourceNode = this.getResourceNodeAt(x, y);
    if (resourceNode) {
      classes.push('resource');
      if (resourceNode.subType) {
        classes.push(`resource-${resourceNode.subType.toLowerCase().replace(/\s+/g, '-')}`);
      }
    }

    return classes.join(' ');
  }

  getCellContent(x: number, y: number): string {
    if (this.fogOfWarEnabled && !this.isCellVisible(x, y)) return '';
    // All cell types are handled by CSS styling and ::after icons - no raw characters displayed
    return '';
  }

  getCellTitle(x: number, y: number): string {
    const parts: string[] = [`(${x},${y})`];

    if (this.fogOfWarEnabled && !this.isCellVisible(x, y)) {
      parts.push('Hidden by Fog of War');
      return parts.join(' - ');
    }

    const cellType = this.getCellTypeDescription(x, y);
    if (cellType && cellType !== 'Unknown' && cellType !== 'Floor' && cellType !== 'Wall') {
      parts.push(cellType);
    }

    if (this.isEntrance(x, y)) parts.push('Entrance');
    if (this.isExit(x, y)) parts.push('Exit');

    if (this.hasTrap(x, y)) {
      const trap = this.getTrapAt(x, y);
      if (trap) {
        parts.push(`Trap: ${trap.type || trap.id}`);
        if (!this.isTrapRevealed(x, y)) parts.push('(Hidden)');
      }
    }

    if (this.hasSecret(x, y)) {
      const puzzle = this.getPuzzleAt(x, y);
      if (puzzle) {
        parts.push(`Secret: ${puzzle.type || puzzle.id}`);
        if (!this.isSecretRevealed(x, y)) parts.push('(Hidden)');
      }
    }

    if (this.hasEntity(x, y)) {
      const entity = this.getEntityAt(x, y);
      if (entity) {
        const statBlock = this.getEntityStatBlock(entity);
        if (statBlock) {
          parts.push(`Entity: ${statBlock.name || entity.name || entity.type || entity.id}`);
          if (statBlock.cr || statBlock.challengeRating) {
            parts.push(`CR ${statBlock.cr || statBlock.challengeRating}`);
          }
        } else {
          parts.push(`Entity: ${entity.name || entity.type || entity.id}`);
          if (entity.challengeRating) parts.push(`CR ${entity.challengeRating}`);
        }
      }
    }

    if (this.isPlayerCharacterAt(x, y)) parts.push('Player Character');

    if (this.hasLoot(x, y)) {
      const loot = this.getLootAt(x, y);
      if (loot) parts.push(`Loot Container (${loot.id})`);
    }

    if (this.hasObstacle(x, y)) {
      const furniture = this.getFurnitureAt(x, y);
      if (furniture) {
        parts.push(`Furniture: ${furniture.type}`);
        if (furniture.category) parts.push(`(${furniture.category})`);
      } else {
        const obstacle = this.getObstacleAt(x, y);
        if (obstacle) parts.push(`Obstacle: ${obstacle.type || 'Unknown'}`);
      }
    }

    const marker = this.getMarkerAt(x, y);
    if (marker) {
      parts.push(`Marker: ${marker.type}`);
      if (marker.label) parts.push(`(${marker.label})`);
    }

    const room = this.findRoomByPosition({ x, y });
    if (room) parts.push(`Room: ${room.description || room.id}`);

    if (this.hasPassage(x, y)) {
      const passage = this.getPassageAt(x, y);
      if (passage) {
        parts.push(`Passage: ${passage.type}`);
        if (passage.status === 'hidden') parts.push('(Hidden)');
      }
    }

    const terrain = this.getTerrainAt(x, y);
    if (terrain && terrain.name && terrain.name !== 'Stone Floor') {
      parts.push(`Terrain: ${terrain.name}`);
    }

    if (this.hasQuestMarker(x, y)) {
      const marker = this.getQuestMarkerAt(x, y);
      if (marker) parts.push(`Quest: ${marker.type}`);
    }

    return parts.join(' - ');
  }

  getCellDetailedInfo(x: number, y: number): string {
    const parts: string[] = [];

    const cellType = this.getCellTypeDescription(x, y);
    if (cellType && cellType !== 'Unknown') parts.push(`Type: ${cellType}`);

    const terrain = this.getTerrainAt(x, y);
    if (terrain && terrain.name) {
      parts.push(`Terrain: ${terrain.name}`);
      if (terrain.movementCost && terrain.movementCost !== 1) {
        parts.push(`Movement Cost: ${terrain.movementCost}`);
      }
    }

    if (this.hasEntity(x, y)) {
      const entity = this.getEntityAt(x, y);
      if (entity) {
        const statBlock = this.getEntityStatBlock(entity);
        if (statBlock) {
          const entityDesc = statBlock.name || entity.name || entity.type || entity.id;
          parts.push(`Entity: ${entityDesc}`);
          if (entity.initiative !== undefined && entity.initiative !== null) {
            parts.push(`Initiative: ${entity.initiative}`);
          }
          if (statBlock.cr || statBlock.challengeRating) {
            parts.push(`CR: ${statBlock.cr || statBlock.challengeRating}`);
          }
          if (statBlock.hp || statBlock.hitPoints) {
            parts.push(`HP: ${statBlock.hp || statBlock.hitPoints}`);
          }
          if (statBlock.ac || statBlock.armorClass) {
            parts.push(`AC: ${statBlock.ac || statBlock.armorClass}`);
          }
        } else {
          const entityDesc = entity.name || entity.type || entity.id;
          parts.push(`Entity: ${entityDesc}`);
          if (entity.initiative !== undefined && entity.initiative !== null) {
            parts.push(`Initiative: ${entity.initiative}`);
          }
          if (entity.challengeRating) parts.push(`CR: ${entity.challengeRating}`);
          if (entity.hitPoints) parts.push(`HP: ${entity.hitPoints}`);
        }
      }
    }

    if (this.hasTrap(x, y)) {
      const trap = this.getTrapAt(x, y);
      if (trap) {
        const trapDesc = trap.type || trap.id;
        const status = this.isTrapRevealed(x, y) ? 'Revealed' : 'Hidden';
        parts.push(`Trap: ${trapDesc} (${status})`);
      }
    }

    if (this.hasSecret(x, y)) {
      const puzzle = this.getPuzzleAt(x, y);
      if (puzzle) {
        const puzzleDesc = puzzle.type || puzzle.id;
        const status = this.isSecretRevealed(x, y) ? 'Revealed' : 'Hidden';
        parts.push(`Secret: ${puzzleDesc} (${status})`);
      }
    }

    if (this.hasLoot(x, y)) {
      const loot = this.getLootAt(x, y);
      if (loot) parts.push(`Loot: ${loot.description || loot.id}`);
    }

    if (this.hasObstacle(x, y)) {
      const furniture = this.getFurnitureAt(x, y);
      if (furniture) {
        parts.push(`Furniture: ${furniture.type} (${furniture.category || 'General'})`);
      } else {
        const obstacle = this.getObstacleAt(x, y);
        if (obstacle) parts.push(`Obstacle: ${obstacle.type || 'Unknown'}`);
      }
    }

    const room = this.findRoomByPosition({ x, y });
    if (room) parts.push(`Room: ${room.description || room.id}`);

    if (this.hasPassage(x, y)) {
      const passage = this.getPassageAt(x, y);
      if (passage) {
        parts.push(`Passage: ${passage.type}`);
        if (passage.status === 'hidden') parts.push('(Hidden)');
      }
    }

    return parts.length > 0 ? parts.join(' | ') : `Cell (${x},${y})`;
  }

  getCellTypeDescription(x: number, y: number): string {
    // Check terrain map first - biome terrain names take priority over symbol-based names
    const terrain = this.getTerrainAt(x, y);
    if (terrain && terrain.name) {
      return terrain.name;
    }

    const cellValue = this.getCellValue(x, y);
    return GridDisplayComponent.CELL_TYPE_NAME_MAP[cellValue] || 'Unknown';
  }

  /**
   * Map a raw entity type value to a human-readable description.
   * Handles cases where entity.type or entity.stats.type contains a raw grid character.
   */
  getEntityTypeDescription(type: string | undefined): string {
    if (!type) return '';
    if (type.length > 1) return type; // Already a readable string
    return GridDisplayComponent.CELL_TYPE_NAME_MAP[type] || type;
  }

  getCellTypeClass(cell: string): string {
    const cellClassMap: Record<string, string> = {
      // Grid core elements
      '.': 'floor', '#': 'wall', '~': 'water', '^': 'rubble', '+': 'door', '/': 'secret-door',
      'T': 'trap', 'P': 'puzzle', 'L': 'loot', 'O': 'portal', '>': 'stair-down', '<': 'stair-up',
      'F': 'obstacle', 'f': 'fallen-tree',
      // Magical features
      '{': 'magic-circle', '}': 'portal', ':': 'magical', '`': 'corrupted-area', "'": 'sacred-shrine',
      // Natural features
      ',': 'vegetation', ';': 'rubble', '|': 'chasm', '_': 'bridge', '[': 'alcove', ']': 'pillar',
      // Resource nodes
      '1': 'resource', '2': 'resource', '3': 'resource', '4': 'resource',
      '5': 'resource', '6': 'resource', '7': 'resource', '8': 'resource', '9': 'resource',
      // Entity types
      'E': 'entity', 'Q': 'entity entity-boss',
      // NPC types
      'N': 'npc', '$': 'npc merchant', '!': 'npc quest-giver', '@': 'npc guide',
      '&': 'npc ally', '?': 'npc mysterious',
      // Biome terrain symbols
      '%': 'dense-grass', '"': 'grass', '*': 'crystal-formation',
      'b': 'bush', 'd': 'dune', 'q': 'quicksand',
      'c': 'cactus', 'r': 'reed', 'v': 'steam-vent', 'A': 'stalagmite',
      'z': 'mosquito-swarm', 'w': 'seaweed', 'a': 'astral-mist',
      'W': 'deep-water', 'I': 'standing-stone', 'o': 'animal-burrow',
      'g': 'sewer-gunk', 'S': 'market-stall', 'V': 'chasm-terrain',
      'X': 'crystallized-chaos', 'm': 'marble',
      '=': 'frozen-water', '-': 'thin-ice'
    };
    return cellClassMap[cell] || '';
  }

  getCellValue(x: number, y: number): string {
    return this.gridCells2D[y]?.[x] ?? '';
  }

  private displayEntity(entity: any): any {
    return entity && this.interactionMode !== 'legacy'
      ? { ...entity, stats: entity.stats ? { ...entity.stats } : undefined } : entity;
  }

  getCellInfo(x: number, y: number): any {
    const entities = this.hasEntity(x, y) ? [this.displayEntity(this.getEntityAt(x, y))].filter(e => e) : [];
    const loot = this.hasLoot(x, y) ? [this.getLootAt(x, y)].filter(l => l) : [];
    const traps = this.hasTrap(x, y) ? [this.getTrapAt(x, y)].filter(t => t) : [];
    const puzzles = this.hasSecret(x, y) ? [this.getPuzzleAt(x, y)].filter(p => p) : [];

    // Attach stat blocks to entities for display
    for (const entity of entities) {
      if (!entity.stats) {
        const stats = this.getEntityStatBlock(entity);
        if (stats) {
          entity.stats = stats;
        } else {
          // Build synthetic stat block from entity's own merged properties
          // (convertGridToDTO merges stats directly into entity data as cr, hp, ac, etc.)
          const e = entity as any;
          if (e.cr || e.hp || e.ac) {
            entity.stats = {
              name: e.name,
              cr: e.cr || e.challengeRating,
              hp: e.hp || e.hitPoints,
              ac: e.ac || e.armorClass,
              size: e.size,
              type: e.creatureType || e.type,
              alignment: e.alignment,
              abilities: e.abilities,
              saves: e.saves,
              speed: e.speed,
              attacks: e.attacks,
              skills: e.skills,
              traits: e.traits,
              actions: e.actions
            } as any;
          }
        }
      }
    }

    return {
      position: { x, y },
      cellType: this.getCellTypeDescription(x, y),
      terrain: this.getTerrainInfo(x, y),
      entities, loot, traps, puzzles,
      contents: [...entities, ...loot, ...traps, ...puzzles]
    };
  }

  getTerrainInfo(x: number, y: number): any {
    const terrain = this.getTerrainAt(x, y);
    return terrain ? { type: terrain.name, symbol: this.getCellValue(x, y) } :
        { type: this.getCellTypeDescription(x, y), symbol: this.getCellValue(x, y) };
  }

  // ===== TERRAIN =====

  getTerrainClass(x: number, y: number): string {
    if (!this.grid || !this.grid.terrainMap) return '';
    const pos = `${x},${y}`;
    const terrainId = this.grid.terrainMap[pos];
    if (!terrainId) return '';

    const terrainClassMap: Record<string, string> = {
      // Basic terrain
      'stone_floor': 'floor', 'stone_wall': 'wall', 'shallow_water': 'water',
      'rubble': 'rubble',
      // Dungeon
      'grass': 'grass', 'dense_grass': 'dense-grass', 'wooden_floor': 'wooden',
      'marble_floor': 'marble', 'carpet': 'carpet', 'water': 'water', 'deep_water': 'deep-water',
      'ice': 'ice', 'sand': 'sand', 'mud': 'mud', 'snow': 'snow', 'lava': 'lava',
      'obsidian': 'obsidian', 'quicksand': 'quicksand', 'magical_floor': 'magical',
      'blessed_ground': 'blessed', 'cursed_ground': 'cursed',
      // Cave
      'cave_floor': 'floor', 'cave_wall': 'wall',
      'stalagmite': 'stalagmite', 'underground_pool': 'underground-pool',
      'crystal_formation': 'crystal-formation',
      // Forest
      'tree': 'tree', 'bush': 'bush', 'fallen_tree': 'fallen-tree',
      // Desert
      'sandstone': 'wall', 'dune': 'dune', 'cactus': 'cactus',
      // Swamp
      'swamp_water': 'swamp-water', 'reed': 'reed', 'swamp_tree': 'tree',
      // Volcanic
      'steam_vent': 'steam-vent',
      // Arctic
      'frozen_water': 'frozen-water', 'thin_ice': 'thin-ice',
      // Jungle
      'jungle_floor': 'floor', 'dense_vegetation': 'dense-vegetation',
      'jungle_tree': 'tree', 'vine_wall': 'vine-wall',
      'mosquito_swarm': 'mosquito-swarm', 'muddy_trail': 'muddy-trail',
      // Urban
      'cobblestone': 'cobblestone', 'brick_wall': 'wall',
      'wooden_wall': 'wooden-wall', 'market_stall': 'market-stall',
      'fountain': 'fountain', 'sewer_grate': 'sewer-grate',
      'balcony': 'balcony', 'rooftop': 'rooftop',
      // Coastal
      'beach_sand': 'sand', 'tidal_rock': 'wall',
      'tide_pool': 'tide-pool', 'seaweed': 'seaweed',
      'driftwood': 'driftwood', 'coral': 'coral', 'sea_cave_floor': 'floor',
      // Grassland
      'tall_grass': 'tall-grass', 'short_grass': 'grass',
      'boulder': 'wall', 'wildflowers': 'wildflowers',
      'standing_stone': 'standing-stone', 'animal_burrow': 'animal-burrow',
      'creek': 'creek',
      // Ruins
      'cracked_stone': 'floor', 'collapsed_wall': 'collapsed-wall',
      'ruined_wall': 'wall', 'overgrown_floor': 'overgrown-floor',
      'crumbling_pillar': 'crumbling-pillar', 'ancient_mosaic': 'marble',
      // Sewer
      'sewer_stone': 'floor', 'sewer_wall': 'wall',
      'sewer_water': 'sewer-water', 'sewer_gunk': 'sewer-gunk',
      'drain_pipe': 'drain-pipe', 'sewer_ledge': 'floor',
      // Ship
      'wooden_deck': 'wooden', 'ship_hull': 'wall',
      'mast': 'mast', 'cargo': 'cargo',
      'rigging': 'rigging', 'hatch': 'hatch', 'railing': 'railing',
      // Planar
      'void_floor': 'void-floor', 'void_wall': 'wall',
      'energy_stream': 'energy-stream', 'floating_rock': 'floating-rock',
      'portal_residue': 'portal-residue', 'astral_mist': 'astral-mist',
      'crystallized_chaos': 'crystallized-chaos',
      // Special
      'chasm': 'chasm-terrain'
    };
    return terrainClassMap[terrainId] || '';
  }

  getTerrainAt(x: number, y: number): any {
    if (!this.grid || !this.grid.terrainMap || !this.grid.terrainTypes) return null;
    const pos = `${x},${y}`;
    const terrainId = this.grid.terrainMap[pos];
    if (!terrainId) return null;
    return this.grid.terrainTypes[terrainId];
  }

  initializeTerrainMapIfMissing(): void {
    if (this.interactionMode !== 'legacy' || !this.grid || !this.gridCells2D || this.grid.terrainMap) return;

    this.grid.terrainMap = {};
    for (let y = 0; y < this.gridCells2D.length; y++) {
      for (let x = 0; x < this.gridCells2D[y].length; x++) {
        const cellType = this.gridCells2D[y][x];
        const pos = `${x},${y}`;
        switch (cellType) {
          case '.': this.grid.terrainMap[pos] = 'stone_floor'; break;
          case '#': this.grid.terrainMap[pos] = 'stone_wall'; break;
          case '~': this.grid.terrainMap[pos] = 'water'; break;
          case '^': this.grid.terrainMap[pos] = 'rubble'; break;
          default: this.grid.terrainMap[pos] = 'stone_floor';
        }
      }
    }
  }

  // ===== ENTITIES =====

  hasEntity(x: number, y: number): boolean {
    if (!this.grid?.entities) return false;
    return Object.values(this.grid.entities).some((entity: any) =>
        entity.position && entity.position.x === x && entity.position.y === y
    );
  }

  getEntityAt(x: number, y: number): any {
    if (!this.grid?.entities) return null;
    return Object.values(this.grid.entities).find((entity: any) =>
        entity.position && entity.position.x === x && entity.position.y === y
    );
  }

  getEntitySymbol(entity: Entity): string {
    // Only use entity.symbol if it's a proper display symbol (unicode/emoji), not a raw grid character
    if (entity.symbol && entity.symbol.length > 1) return entity.symbol;
    if (entity.symbol && /^[\u2000-\uFFFF]/.test(entity.symbol)) return entity.symbol;

    // Map raw grid symbols to proper display symbols
    const gridSymbolMap: Record<string, string> = {
      // NPC types
      'N': '\u263A',  // ☺ - NPC
      '$': '\u2696',  // ⚖ - Merchant
      '!': '\u2757',  // ❗ - Quest Giver
      '@': '\u2316',  // ⌖ - Guide
      '&': '\u2764',  // ❤ - Ally
      '?': '\u2753',  // ❓ - Mysterious NPC
      // Biome terrain chars that should never be entity symbols
      'f': '\u2694',  // ⚔ - fallen tree cell used as entity
      '%': '\u2694',  // ⚔ - dense grass cell
      'b': '\u2694',  // ⚔ - bush cell
      'd': '\u2694',  // ⚔ - dune cell
      'c': '\u2694',  // ⚔ - cactus cell
      'r': '\u2694',  // ⚔ - reed cell
      'v': '\u2694',  // ⚔ - steam vent cell
      'z': '\u2694',  // ⚔ - mosquito swarm cell
      'w': '\u2694',  // ⚔ - seaweed cell
      'a': '\u2694',  // ⚔ - astral mist cell
      'o': '\u2694',  // ⚔ - animal burrow cell
      'g': '\u2694',  // ⚔ - sewer gunk cell
      'm': '\u2694',  // ⚔ - marble cell
      'q': '\u2694',  // ⚔ - quicksand cell
      // Structural chars
      '#': '\u2694',  // ⚔ - wall cell
      '.': '\u2694',  // ⚔ - floor cell
      '~': '\u2694',  // ⚔ - water cell
      '+': '\u2694',  // ⚔ - door cell
      '/': '\u2694',  // ⚔ - secret door cell
      '*': '\u2694',  // ⚔ - crystal cell
      ',': '\u2694',  // ⚔ - vegetation cell
      '"': '\u2694',  // ⚔ - grass cell
      '=': '\u2694',  // ⚔ - frozen water cell
      '-': '\u2694',  // ⚔ - thin ice cell
      '_': '\u2694',  // ⚔ - bridge cell
    };
    if (entity.symbol && gridSymbolMap[entity.symbol]) {
      return gridSymbolMap[entity.symbol];
    }

    // Check attitude for NPC-like entities (friendly/neutral)
    const att = (entity as any).attitude?.toLowerCase();
    if (att === 'friendly') return '\u263A';  // ☺ - Friendly NPC
    if (att === 'neutral') return '\u2609';   // ☉ - Neutral NPC

    // Check if entity has npcId - it's database-linked NPC
    if ((entity as any).npcId) return '\u263A'; // ☺ - NPC

    // CR-based symbols for hostile entities
    if (entity.challengeRating !== undefined) {
      const cr = typeof entity.challengeRating === 'string' ? parseFloat(entity.challengeRating) : entity.challengeRating;
      if (cr >= 10) return '\u2655'; // ♕ Chess queen - boss
      if (cr >= 5) return '\u2658';  // ♘ Chess knight - elite
    }

    // Creature type symbols
    const typeSymbols: Record<string, string> = {
      'humanoid': '\u2659',      // ♙ Chess pawn
      'beast': '\u2042',         // ⁂ Asterism (claw mark)
      'undead': '\u2620',        // ☠ Skull and crossbones
      'dragon': '\u2621',        // ☡ Caution / dragon-like
      'elemental': '\u2724',     // ✤ Four-pointed star
      'construct': '\u2689',     // ⚉ Heavy circle
      'monstrosity': '\u2625',   // ☥ Ankh-like
      'fey': '\u2727',           // ✧ White four-pointed star
      'fiend': '\u2666',         // ♦ Diamond (menace)
      'celestial': '\u2721',     // ✡ Star of David
      'plant': '\u2698',         // ⚘ Flower
      'ooze': '\u223F',          // ∿ Sine wave
      'giant': '\u2660',         // ♠ Spade (big threat)
      'goblinoid': '\u2639',     // ☹ Frowny face
      'boss': '\u2655',          // ♕ Chess queen
      'Ministry Guard': '\u2657' // ♗ Chess bishop (guard)
    };
    return typeSymbols[entity.creatureType || entity.type] || '\u2694'; // Default: ⚔ crossed swords
  }

  getEntityMarkerColor(entity: Entity): string {
    if (entity.challengeRating !== undefined) {
      const cr = typeof entity.challengeRating === 'string' ? parseFloat(entity.challengeRating) : entity.challengeRating;
      if (cr >= 9) return '#4A0E4E';  // Deep purple - boss
      if (cr >= 7) return '#8B0000';  // Dark red - dangerous
      if (cr >= 5) return '#B22222';  // Firebrick - tough
      if (cr >= 3) return '#CC7722';  // Ochre - moderate
      if (cr >= 1) return '#556B2F';  // Dark olive - common
      return '#2E7D32';               // Green - trivial
    }
    // Color by creature type
    const typeColors: Record<string, string> = {
      'humanoid': '#556B2F', 'beast': '#6D4C41', 'undead': '#37474F',
      'dragon': '#8B0000', 'elemental': '#1565C0', 'construct': '#616161',
      'monstrosity': '#4A0E4E', 'fey': '#2E7D32', 'fiend': '#B22222',
      'celestial': '#DAA520', 'plant': '#33691E', 'ooze': '#558B2F',
      'giant': '#4E342E', 'goblinoid': '#827717', 'boss': '#4A0E4E'
    };
    return typeColors[entity.creatureType || entity.type] || this.markerColors['entity'];
  }

  getEntityStatBlock(entity: Entity): EntityStatBlock | null {
    if (!this.grid || !this.grid.entityStats) return null;
    if (entity.statBlockId && this.grid.entityStats[entity.statBlockId]) {
      return this.grid.entityStats[entity.statBlockId];
    }
    if (this.grid.entityStats[entity.id]) {
      return this.grid.entityStats[entity.id];
    }
    if (entity.type) {
      for (const statId in this.grid.entityStats) {
        const statBlock = this.grid.entityStats[statId];
        if (statBlock.name === entity.type) return statBlock;
      }
    }
    return null;
  }

  isPlayerCharacterAt(x: number, y: number): boolean {
    return this.hasPlayerEntity(x, y);
  }

  hasPlayerEntity(x: number, y: number): boolean {
    for (const [id, entity] of this.playerEntities) {
      if (entity.position.x === x && entity.position.y === y) return true;
    }
    return false;
  }

  // ===== LOOT =====

  hasLoot(x: number, y: number): boolean {
    return this.getLootAt(x, y) !== null;
  }

  getLootAt(x: number, y: number): LootContainer | null {
    if (!this.grid?.loot) return null;
    for (const lootId in this.grid.loot) {
      const loot = this.grid.loot[lootId];
      if (loot.position.x === x && loot.position.y === y) return loot;
    }
    return null;
  }

  // ===== TRAPS =====

  hasTrap(x: number, y: number): boolean {
    return this.getTrapAt(x, y) !== null;
  }

  getTrapAt(x: number, y: number): Trap | null {
    if (!this.grid?.traps) return null;
    for (const trapId in this.grid.traps) {
      const trap = this.grid.traps[trapId];
      if (trap.position.x === x && trap.position.y === y) return trap;
    }
    return null;
  }

  isTrapRevealed(x: number, y: number): boolean {
    const trap = this.getTrapAt(x, y);
    return trap ? !!this.revealedTraps[trap.id] : false;
  }

  // ===== SECRETS/PUZZLES =====

  hasSecret(x: number, y: number): boolean {
    return this.getPuzzleAt(x, y) !== null;
  }

  getPuzzleAt(x: number, y: number): Puzzle | null {
    if (!this.grid?.puzzles) return null;
    for (const puzzleId in this.grid.puzzles) {
      const puzzle = this.grid.puzzles[puzzleId];
      if (puzzle.position.x === x && puzzle.position.y === y) return puzzle;
    }
    return null;
  }

  isSecretRevealed(x: number, y: number): boolean {
    const puzzle = this.getPuzzleAt(x, y);
    return puzzle ? !!this.revealedSecrets[puzzle.id] : false;
  }

  // ===== OBSTACLES =====

  hasObstacle(x: number, y: number): boolean {
    return this.getObstacleAt(x, y) !== null;
  }

  getObstacleAt(x: number, y: number): any | null {
    if (!this.grid?.obstacles) return null;
    for (const obstacleId in this.grid.obstacles) {
      const obstacle = this.grid.obstacles[obstacleId];
      if (obstacle.positions.some((pos: Position) => pos.x === x && pos.y === y)) {
        return obstacle;
      }
    }
    return null;
  }

  isObstacleMainPosition(x: number, y: number): boolean {
    const obstacle = this.getObstacleAt(x, y);
    if (!obstacle?.positions || obstacle.positions.length === 0) return false;
    const mainPos = obstacle.positions[0];
    return mainPos.x === x && mainPos.y === y;
  }

  getFurnitureAt(x: number, y: number): any | null {
    if (!this.grid?.obstacles) return null;
    for (const obstacleId in this.grid.obstacles) {
      const obstacle = this.grid.obstacles[obstacleId];
      if (obstacle.positions.some((pos: Position) => pos.x === x && pos.y === y)) {
        if ('category' in obstacle) return obstacle;
      }
    }
    return null;
  }

  hasFurniture(x: number, y: number): boolean {
    return this.getFurnitureAt(x, y) !== null;
  }

  // ===== MARKERS =====

  hasMarker(x: number, y: number): boolean {
    return this.getMarkersAt(x, y).length > 0;
  }

  getMarkerAt(x: number, y: number): Marker | null {
    const markers = this.getMarkersAt(x, y);
    return markers.length > 0 ? markers[0] : null;
  }

  getMarkersAt(x: number, y: number): Marker[] {
    if (!this.grid?.markers) return [];
    const markers: Marker[] = [];
    for (const markerId in this.grid.markers) {
      const marker = this.grid.markers[markerId];
      if (marker.position.x === x && marker.position.y === y) {
        markers.push(marker);
      }
    }
    // Sort by zIndex (higher zIndex on top), then by createdAt
    return markers.sort((a, b) => {
      const zIndexA = a.zIndex ?? 0;
      const zIndexB = b.zIndex ?? 0;
      if (zIndexA !== zIndexB) return zIndexB - zIndexA;
      const timeA = a.createdAt ? new Date(a.createdAt).getTime() : 0;
      const timeB = b.createdAt ? new Date(b.createdAt).getTime() : 0;
      return timeA - timeB;
    });
  }

  /** Maps a grid cell character to its corresponding emoji icon */
  static readonly CELL_ICON_MAP: { [key: string]: string } = {
    // Grid core elements
    '#': '🧱', '~': '💧', '^': '🪨', '+': '🚪', '/': '🔐',
    'T': '⚠️', 'P': '❓', 'L': '💰', 'O': '🌀',
    '>': '⬇️', '<': '⬆️', 'F': '🪑', 'f': '🪵',
    // Magical features
    '{': '🔯', '}': '🌀', ':': '⚡', '`': '☣️', "'": '⛩️',
    // Natural features
    ',': '🌿', ';': '🪨', '|': '🕳️', '_': '🌉',
    '[': '🏛️', ']': '🏛️',
    // Resource nodes
    '1': '⛏️', '2': '🌿', '3': '💎', '4': '🪵',
    '5': '💧', '6': '🔮', '7': '🪨', '8': '🌱', '9': '✨',
    // NPC types
    'N': '☺', '$': '💰', '!': '❗', '@': '🗺️',
    '&': '🤝', '?': '🎭',
    // Entity types
    'E': '⚔️', 'Q': '👑',
    // Biome terrain
    '=': '❄️', '"': '🌾', '%': '🌿', 'b': '🌿',
    'd': '🏜️', 'c': '🌵', 'q': '🐊', 'r': '🌾',
    'v': '♨️', 'A': '🪨', '*': '💎', '-': '⚠️',
    'z': '🦟', 'I': '🗿', 'w': '🌊', 'S': '🏪',
    'a': '🌫️', 'V': '⬛', 'W': '🌊', 'm': '🏛️',
    'X': '💥', 'o': '🕳️', 'g': '🟤',
  };

  /** Maps a grid cell character to a human-readable type name */
  static readonly CELL_TYPE_NAME_MAP: { [key: string]: string } = {
    // Grid core elements
    '.': 'Floor', '#': 'Wall', '~': 'Water', '^': 'Rubble', '+': 'Door',
    '/': 'Secret Door', 'T': 'Trap', 'P': 'Puzzle', 'L': 'Loot',
    'O': 'Portal', '>': 'Stairs Down', '<': 'Stairs Up',
    'F': 'Furniture', 'f': 'Fallen Tree',
    // Magical features
    '{': 'Magic Circle', '}': 'Planar Gate', ':': 'Ley Line',
    '`': 'Corrupted Area', "'": 'Sacred Shrine',
    // Natural features
    ',': 'Vegetation', ';': 'Rock', '|': 'Chasm', '_': 'Bridge',
    '[': 'Alcove', ']': 'Pillar',
    // Resource nodes
    '1': 'Metal Ore', '2': 'Herbs', '3': 'Gems', '4': 'Wood',
    '5': 'Water Source', '6': 'Magic Crystal', '7': 'Fossil',
    '8': 'Food Source', '9': 'Enchanted Material',
    // NPC types
    'N': 'NPC', '$': 'Merchant', '!': 'Quest Giver', '@': 'Guide',
    '&': 'Ally', '?': 'Mysterious NPC',
    // Entity types
    'E': 'Entity', 'Q': 'Boss',
    // Biome terrain
    '=': 'Frozen Water', '"': 'Grass', '%': 'Dense Grass', 'b': 'Bush',
    'd': 'Sand Dune', 'c': 'Cactus', 'q': 'Quicksand', 'r': 'Reed',
    'v': 'Steam Vent', 'A': 'Stalagmite', '*': 'Crystal Formation',
    '-': 'Thin Ice', 'z': 'Mosquito Swarm', 'I': 'Standing Stone',
    'w': 'Seaweed', 'S': 'Market Stall', 'a': 'Astral Mist',
    'V': 'Chasm', 'W': 'Deep Water', 'm': 'Marble',
    'X': 'Crystallized Chaos', 'o': 'Animal Burrow', 'g': 'Sewer Gunk',
  };

  /** Returns the emoji icon for a cell character, or empty string for floor/unknown */
  getCellIcon(char: string): string {
    return GridDisplayComponent.CELL_ICON_MAP[char] || '';
  }

  /** Returns the human-readable type name for a cell character */
  getCellTypeName(char: string): string {
    return GridDisplayComponent.CELL_TYPE_NAME_MAP[char] || char;
  }

  getContentAsMarker(x: number, y: number): {symbol: string, color: string, type: string} | null {
    if (this.hasEntity(x, y)) {
      const entity = this.getEntityAt(x, y);
      return { symbol: this.getEntitySymbol(entity), color: this.getEntityMarkerColor(entity), type: 'entity' };
    }
    if (this.hasLoot(x, y)) return { symbol: '\u2666', color: this.markerColors['loot'], type: 'loot' };   // Diamond - treasure
    if (this.hasTrap(x, y) && this.isTrapRevealed(x, y)) {
      return { symbol: '\u2622', color: this.markerColors['trap'], type: 'trap' };   // Radioactive/danger
    }
    if (this.hasSecret(x, y) && this.isSecretRevealed(x, y)) {
      return { symbol: '\u2726', color: this.markerColors['puzzle'], type: 'puzzle' };  // Star - mystery
    }
    if (this.hasObstacle(x, y)) {
      const isMain = this.isObstacleMainPosition(x, y);
      return { symbol: isMain ? '\u2302' : '\u25AA', color: this.markerColors['furniture'], type: 'obstacle' }; // House / small square
    }
    return null;
  }

  // ===== MARKER HIGHLIGHTING =====

  updateAvailableMarkerTypes(): void {
    if (!this.grid) {
      this.availableMarkerTypes = [];
      return;
    }

    const types = new Set<string>();

    // Collect types from explicit markers
    if (this.grid.markers) {
      Object.values(this.grid.markers).forEach(marker => {
        if (marker.type) {
          types.add(marker.type);
        }
      });
    }

    // Collect types from content markers (entities, loot, traps, etc.)
    for (let y = 0; y < this.grid.height; y++) {
      for (let x = 0; x < this.grid.width; x++) {
        const contentMarker = this.getContentAsMarker(x, y);
        if (contentMarker && contentMarker.type) {
          types.add(contentMarker.type);
        }
      }
    }

    this.availableMarkerTypes = Array.from(types).sort();
  }

  toggleMarkerTypeHighlight(type: string): void {
    if (this.highlightedMarkerTypes.has(type)) {
      this.highlightedMarkerTypes.delete(type);
    } else {
      this.highlightedMarkerTypes.add(type);
    }
  }

  isMarkerTypeHighlighted(type: string): boolean {
    return this.highlightedMarkerTypes.has(type);
  }

  // Individual marker highlighting
  toggleMarkerHighlight(markerId: string): void {
    if (this.highlightedMarkers.has(markerId)) {
      this.highlightedMarkers.delete(markerId);
    } else {
      this.highlightedMarkers.add(markerId);
    }
    this.cdr.markForCheck();
  }

  isMarkerHighlightedById(markerId: string): boolean {
    return this.highlightedMarkers.has(markerId);
  }

  clearAllHighlights(): void {
    this.highlightedMarkerTypes.clear();
    this.highlightedMarkers.clear();
    this.cdr.markForCheck();
  }

  highlightAllMarkerTypes(): void {
    this.availableMarkerTypes.forEach(type => this.highlightedMarkerTypes.add(type));
    this.cdr.markForCheck();
  }

  highlightAllMarkers(): void {
    this.mobileMarkerList.forEach(item => this.highlightedMarkers.add(item.marker.id));
    this.cdr.markForCheck();
  }

  // Alias methods for template compatibility
  selectAllMarkerTypes(): void {
    this.highlightAllMarkerTypes();
  }

  clearAllMarkerTypes(): void {
    this.clearAllHighlights();
  }

  // Toggle quick marker menu
  toggleQuickMarkerMenu(): void {
    this.showQuickMarkerMenu = !this.showQuickMarkerMenu;
    if (this.showQuickMarkerMenu) {
      this.updateAvailableMarkerTypes();
    }
  }

  // Toggle visible markers drawer
  toggleVisibleMarkersDrawer(): void {
    this.isVisibleMarkersExpanded = !this.isVisibleMarkersExpanded;
  }

  // Combined mousedown handler for markers (handles both drag and right-click focus)
  onMarkerMouseDownWithFocus(event: MouseEvent, x: number, y: number, marker: any): void {
    console.log('Marker mousedown - button:', event.button, 'marker:', marker);

    // Right-click (button 2) = toggle marker focus
    if (event.button === 2) {
      event.preventDefault();
      event.stopPropagation();
      console.log('Right-click detected, toggling focus for marker type:', marker?.type);

      if (marker && marker.type) {
        this.toggleMarkerFocus(marker);
      }
      return;
    }

    // Left-click (button 0) = normal drag behavior
    if (event.button === 0 && !this.isMobile) {
      this.onMarkerMouseDown(event, x, y, marker);
    }
  }

  // Right-click handler for markers (desktop) - fallback
  onMarkerRightClick(event: MouseEvent, marker: any): void {
    console.log('Contextmenu event triggered on marker:', marker);
    event.preventDefault();
    event.stopPropagation();

    if (!marker || !marker.type) {
      console.log('Marker missing or no type:', marker);
      return;
    }

    console.log('Toggling marker type:', marker.type);
    this.toggleMarkerFocus(marker);
  }

  // Touch start handler for long-press (mobile/tablet)
  onMarkerTouchStart(event: TouchEvent, marker: any): void {
    event.stopPropagation();

    // Clear any existing timer
    if (this.longPressTimer) {
      clearTimeout(this.longPressTimer);
    }

    // Start long-press timer
    this.longPressTimer = setTimeout(() => {
      // Trigger haptic feedback if available
      this.browserWindow.vibrate(50);

      // Toggle marker focus
      this.toggleMarkerFocus(marker);
      this.longPressTimer = null;
    }, this.longPressThreshold);
  }

  // Touch end handler - cancel long-press if finger lifted early
  onMarkerTouchEnd(event: TouchEvent): void {
    if (this.longPressTimer) {
      clearTimeout(this.longPressTimer);
      this.longPressTimer = null;
    }
  }

  // Touch move handler - cancel long-press if finger moves (user is scrolling)
  onMarkerTouchMove(event: TouchEvent): void {
    if (this.longPressTimer) {
      clearTimeout(this.longPressTimer);
      this.longPressTimer = null;
    }
  }

  // Common toggle logic for both desktop and touch
  private toggleMarkerFocus(marker: any): void {
    if (!marker.type) {
      return;
    }

    // Toggle the marker type in the focus list
    if (this.highlightedMarkerTypes.has(marker.type)) {
      this.highlightedMarkerTypes.delete(marker.type);
    } else {
      this.highlightedMarkerTypes.add(marker.type);
      // Update available types if needed
      if (!this.availableMarkerTypes.includes(marker.type)) {
        this.updateAvailableMarkerTypes();
      }
    }
  }

  toggleShowOnlyHighlighted(): void {
    this.showOnlyHighlighted = !this.showOnlyHighlighted;
    this.cdr.markForCheck();
  }

  shouldShowMarker(marker: Marker): boolean {
    if (!this.showOnlyHighlighted) return true;
    if (this.highlightedMarkers.size === 0) return true;
    return this.highlightedMarkers.has(marker.id);
  }

  isMarkerHighlighted(marker: Marker): boolean {
    return this.highlightedMarkers.has(marker.id);
  }

  // ===== ROOMS & PASSAGES =====

  findRoomByPosition(position: Position): Room | null {
    if (!this.grid?.rooms) return null;
    for (const roomId in this.grid.rooms) {
      const room = this.grid.rooms[roomId];
      if (room.positions.some(pos => pos.x === position.x && pos.y === position.y)) {
        return room;
      }
    }
    return null;
  }

  isInRoom(x: number, y: number): boolean {
    return this.findRoomByPosition({ x, y }) !== null;
  }

  hasPassage(x: number, y: number): boolean {
    return this.getPassageAt(x, y) !== null;
  }

  getPassageAt(x: number, y: number): Passage | null {
    if (!this.grid?.passages) return null;
    for (const passageId in this.grid.passages) {
      const passage = this.grid.passages[passageId];
      if ((passage.fromPosition && passage.fromPosition.x === x && passage.fromPosition.y === y) ||
          (passage.toPosition && passage.toPosition.x === x && passage.toPosition.y === y)) {
        return passage;
      }
    }
    return null;
  }

  isEntrance(x: number, y: number): boolean {
    if (!this.grid?.entrance) return false;
    return this.grid.entrance.x === x && this.grid.entrance.y === y;
  }

  isExit(x: number, y: number): boolean {
    if (!this.grid?.exit) return false;
    return this.grid.exit.x === x && this.grid.exit.y === y;
  }

  // ===== QUEST MARKERS =====

  hasQuestMarker(x: number, y: number): boolean {
    if (!this.showQuestMarkers) return false;
    for (const [id, marker] of this.questMarkers) {
      if (marker.position.x === x && marker.position.y === y) return true;
    }
    return false;
  }

  getQuestMarkerAt(x: number, y: number): { position: Position; type: string; status: string } | null {
    for (const [id, marker] of this.questMarkers) {
      if (marker.position.x === x && marker.position.y === y) return marker;
    }
    return null;
  }

  isInMovementRange(x: number, y: number): boolean {
    return this.movementRange.some(pos => pos.x === x && pos.y === y);
  }

  // ===== SPECIAL FEATURES =====

  getMagicalFeatureAt(x: number, y: number): any | null {
    return null;
  }

  getNaturalFeatureAt(x: number, y: number): any | null {
    return null;
  }

  getResourceNodeAt(x: number, y: number): any | null {
    return null;
  }

  // ===== STAT DISPLAY HELPERS =====

  getAbilityModifier(score: number | unknown): string {
    const numScore = typeof score === 'number' ? score : (parseInt(String(score)) || 10);
    const modifier = Math.floor((numScore - 10) / 2);
    return modifier >= 0 ? `+${modifier}` : `${modifier}`;
  }

  getSaveDisplay(saveName: string | unknown, saveValue: number | unknown): string {
    const name = String(saveName);
    const value = typeof saveValue === 'number' ? saveValue : (parseInt(String(saveValue)) || 0);
    const sign = value >= 0 ? '+' : '';
    return `${name}: ${sign}${value}`;
  }

  // ===== MARKER DRAG AND DROP =====

  onMarkerMouseDown(event: MouseEvent, x: number, y: number, selectedMarker?: Marker): void {
    if (this.viewDestroyed) return;
    if (this.interactionMode !== 'legacy') {
      if (this.isMobile || this.interactionMode !== 'controlled') return;
      const marker = selectedMarker ? this.getMarkersAt(x, y).find(item => item.id === selectedMarker.id) : this.getMarkerAt(x, y);
      if (!marker) return;
      event.preventDefault(); event.stopPropagation();
      this.beginControlledDrag({ kind: 'marker', id: marker.id }, { x, y });
      return;
    }
    if (this.isMobile) return; // Disable drag on mobile

    event.preventDefault();
    event.stopPropagation();
    const marker = selectedMarker ? this.getMarkersAt(x, y).find(item => item.id === selectedMarker.id) : this.getMarkerAt(x, y);
    if (!marker || !this.grid) return;

    this.saveStateToHistory();

    const position = { x, y };
    this.draggingMarkerPosition = position;
    this.markerDragService.setGrid(this.grid);
    this.markerDragService.startDrag(marker, position);
    this.legacyDragState = this.markerDragService.getCurrentDragState();
    this.legacyDragActive = true;
    this.addGlobalDragListeners();
  }

  onContentMarkerMouseDown(event: MouseEvent, x: number, y: number): void {
    if (this.viewDestroyed) return;
    if (this.interactionMode !== 'legacy') {
      if (this.isMobile || this.interactionMode !== 'controlled') return;
      const content = this.getContentAsMarker(x, y);
      if (!content || !['entity', 'loot', 'trap', 'puzzle', 'obstacle'].includes(content.type)) return;
      event.preventDefault(); event.stopPropagation();
      this.beginControlledDrag(this.controlledSubject(content.type as TacticalSubject['kind'], x, y), { x, y });
      return;
    }
    if (this.isMobile) return; // Disable drag on mobile

    event.preventDefault();
    event.stopPropagation();
    const contentMarker = this.getContentAsMarker(x, y);
    if (!contentMarker || !this.grid) return;

    this.saveStateToHistory();

    const position = { x, y };
    this.draggingMarkerPosition = position;
    const tempMarker: Marker = {
      id: `${contentMarker.type}_${x}_${y}`,
      type: contentMarker.type,
      position: position,
      symbol: contentMarker.symbol,
      color: contentMarker.color
    };
    this.markerDragService.setGrid(this.grid);
    this.markerDragService.startDrag(tempMarker, position);
    this.legacyDragState = this.markerDragService.getCurrentDragState();
    this.legacyDragActive = true;
    this.addGlobalDragListeners();
  }

  private globalMouseMoveListener: ((event: MouseEvent) => void) | null = null;
  private globalMouseUpListener: ((event: MouseEvent) => void) | null = null;
  private removeGlobalMouseMoveListener?: () => void;
  private removeGlobalMouseUpListener?: () => void;

  private addGlobalDragListeners(): void {
    this.globalMouseMoveListener = (event: MouseEvent) => this.onGlobalMouseMove(event);
    this.globalMouseUpListener = (event: MouseEvent) => this.onGlobalMouseUp(event);
    this.removeGlobalMouseMoveListener = this.browserDocument.listen('mousemove', this.globalMouseMoveListener as EventListener);
    this.removeGlobalMouseUpListener = this.browserDocument.listen('mouseup', this.globalMouseUpListener as EventListener);
  }

  private removeGlobalDragListeners(): void {
    this.removeGlobalMouseMoveListener?.();
    this.removeGlobalMouseUpListener?.();
    this.removeGlobalMouseMoveListener = undefined;
    this.removeGlobalMouseUpListener = undefined;
    this.globalMouseMoveListener = null;
    this.globalMouseUpListener = null;
  }

  private onGlobalMouseMove(event: MouseEvent): void {
    if (!this.draggingMarkerPosition) return;
    const cellElement = this.browserDocument.elementFromPoint(event.clientX, event.clientY);
    const closestCell = cellElement?.closest('.grid-cell');
    if (closestCell && (this.interactionMode === 'legacy' || this.elementRef.nativeElement.contains(closestCell))) {
      const x = parseInt(closestCell.getAttribute('data-x') || '-1');
      const y = parseInt(closestCell.getAttribute('data-y') || '-1');
      if (x >= 0 && y >= 0) this.dragOverPosition = { x, y };
    }
  }

  private onGlobalMouseUp(event: MouseEvent): void {
    if (!this.draggingMarkerPosition || !this.grid) {
      this.removeGlobalDragListeners();
      return;
    }
    const cellElement = this.browserDocument.elementFromPoint(event.clientX, event.clientY);
    const closestCell = cellElement?.closest('.grid-cell');
    if (closestCell && (this.interactionMode === 'legacy' || this.elementRef.nativeElement.contains(closestCell))) {
      const x = parseInt(closestCell.getAttribute('data-x') || '-1');
      const y = parseInt(closestCell.getAttribute('data-y') || '-1');
      if (x >= 0 && y >= 0) {
        this.executeDrop(x, y);
      } else {
        this.cancelDrag();
      }
    } else {
      this.cancelDrag();
    }
  }

  private executeDrop(x: number, y: number): void {
    if (this.interactionMode !== 'legacy') {
      try {
        if (this.previewControlledDrop(x, y)) {
          const intent = this.tacticalController.drop({ x, y });
          if (intent) this.tacticalIntent.emit(intent);
        }
      } finally {
        this.tacticalController.cancelDrag();
        this.cleanupDrag();
      }
      return;
    }
    if (!this.legacyDragActive || this.markerDragService.getCurrentDragState() !== this.legacyDragState) {
      this.cleanupDrag();
      return;
    }
    const targetPosition = { x, y };
    const fromPosition = this.draggingMarkerPosition!;
    const result = this.markerDragService.executeDrop(targetPosition, this.grid!);

    if (result.success && result.marker) {
      const contentMarker = this.getContentAsMarker(fromPosition.x, fromPosition.y);
      if (contentMarker) {
        if (contentMarker.type === 'entity' && this.grid!.entities) {
          const entity = this.getEntityAt(fromPosition.x, fromPosition.y);
          if (entity) entity.position = targetPosition;
        } else if (contentMarker.type === 'loot' && this.grid!.loot) {
          const loot = this.getLootAt(fromPosition.x, fromPosition.y);
          if (loot) loot.position = targetPosition;
        } else if (contentMarker.type === 'trap' && this.grid!.traps) {
          const trap = this.getTrapAt(fromPosition.x, fromPosition.y);
          if (trap) trap.position = targetPosition;
        } else if (contentMarker.type === 'puzzle' && this.grid!.puzzles) {
          const puzzle = this.getPuzzleAt(fromPosition.x, fromPosition.y);
          if (puzzle) puzzle.position = targetPosition;
        } else if (contentMarker.type === 'obstacle' && this.grid!.obstacles) {
          const obstacle = this.getObstacleAt(fromPosition.x, fromPosition.y);
          if (obstacle?.positions) {
            const dx = targetPosition.x - fromPosition.x;
            const dy = targetPosition.y - fromPosition.y;
            obstacle.positions.forEach((pos: Position) => {
              pos.x += dx;
              pos.y += dy;
            });
          }
        }
      }
      this.markerDropped.emit({ marker: result.marker, fromPosition, toPosition: targetPosition });
    }
    this.cleanupDrag();
  }

  private cancelDrag(): void {
    this.tacticalController.cancelDrag();
    if (this.legacyDragActive && this.markerDragService.getCurrentDragState() === this.legacyDragState) {
      this.markerDragService.endDrag();
      this.markerDragCancelled.emit();
    }
    this.cleanupDrag();
  }

  private cleanupDrag(): void {
    this.legacyDragActive = false;
    this.legacyDragState = null;
    this.draggingMarkerPosition = null;
    this.dragOverPosition = null;
    this.removeGlobalDragListeners();
  }

  isDraggingMarker(x: number, y: number): boolean {
    return this.draggingMarkerPosition !== null &&
        this.draggingMarkerPosition.x === x && this.draggingMarkerPosition.y === y;
  }

  isValidMarkerDropZone(x: number, y: number): boolean {
    if (!this.dragOverPosition || !this.draggingMarkerPosition || !this.grid) return false;
    if (this.dragOverPosition.x !== x || this.dragOverPosition.y !== y) return false;
    if (this.interactionMode !== 'legacy') return this.previewControlledDrop(x, y) !== null;
    const validation = this.markerDragService.validateDrop({ x, y }, this.grid);
    return validation.valid;
  }

  isInvalidMarkerDropZone(x: number, y: number): boolean {
    if (!this.dragOverPosition || !this.draggingMarkerPosition || !this.grid) return false;
    if (this.dragOverPosition.x !== x || this.dragOverPosition.y !== y) return false;
    if (this.interactionMode !== 'legacy') return this.previewControlledDrop(x, y) === null;
    const validation = this.markerDragService.validateDrop({ x, y }, this.grid);
    return !validation.valid;
  }

  onMarkerDragOver(event: DragEvent, x: number, y: number): void {
    if (!this.draggingMarkerPosition) return;
    event.preventDefault();
    event.dataTransfer!.dropEffect = 'move';
    this.dragOverPosition = { x, y };
  }

  onMarkerDragLeave(event: DragEvent, x: number, y: number): void {
    if (this.dragOverPosition && this.dragOverPosition.x === x && this.dragOverPosition.y === y) {
      this.dragOverPosition = null;
    }
  }

  onMarkerDrop(event: DragEvent, x: number, y: number): void {
    event.preventDefault();
    event.stopPropagation();
    if (!this.draggingMarkerPosition || !this.grid) return;
    this.executeDrop(x, y);
  }

  // Visible marker list management (for all viewports)
  updateMobileMarkerList(): void {
    if (!this.grid) return;

    this.mobileMarkerList = [];

    console.log('updateMobileMarkerList - fogOfWarEnabled:', this.fogOfWarEnabled);
    console.log('updateMobileMarkerList - internalVisibleCells.size:', this.internalVisibleCells.size);
    console.log('updateMobileMarkerList - visibleCells.size:', this.visibleCells.size);

    // If fog of war is enabled but no cells are visible yet, don't show any markers
    if (this.fogOfWarEnabled) {
      const visibleCellsToCheck = this.internalVisibleCells.size > 0 ? this.internalVisibleCells : this.visibleCells;
      if (visibleCellsToCheck.size === 0) {
        console.log('Fog of war enabled but no visible cells yet - showing no markers');
        return;
      }
      console.log('Fog of war enabled with visible cells:', visibleCellsToCheck.size);
    }

    // Collect content markers (entities, loot, etc.) - INDIVIDUAL MARKERS PER CELL
    for (let y = 0; y < this.grid.height; y++) {
      for (let x = 0; x < this.grid.width; x++) {
        // Skip if fog of war is enabled and cell is not visible
        if (this.fogOfWarEnabled && !this.isCellVisible(x, y)) {
          continue;
        }

        // Check for explicit markers at this position first
        const explicitMarkers = this.getMarkersAt(x, y);
        if (explicitMarkers.length > 0) {
          // Add each explicit marker individually
          explicitMarkers.forEach(marker => {
            this.mobileMarkerList.push({
              marker: marker,
              position: marker.position,
              contentType: marker.type,
              details: this.precomputeMarkerDetails(marker.type, x, y)
            });
          });
        } else {
          // If no explicit markers, check for content markers
          const contentMarker = this.getContentAsMarker(x, y);
          if (contentMarker) {
            const tempMarker: Marker = {
              id: `${contentMarker.type}_${x}_${y}`,
              type: contentMarker.type,
              position: {x, y},
              symbol: contentMarker.symbol,
              color: contentMarker.color
            };
            this.mobileMarkerList.push({
              marker: tempMarker,
              position: {x, y},
              contentType: contentMarker.type,
              details: this.precomputeMarkerDetails(contentMarker.type, x, y)
            });
          }
        }
      }
    }

    // Sort by position for consistency
    this.mobileMarkerList.sort((a, b) => {
      if (a.position.y !== b.position.y) return a.position.y - b.position.y;
      return a.position.x - b.position.x;
    });

    console.log('Final mobileMarkerList length:', this.mobileMarkerList.length);
    if (this.mobileMarkerList.length > 0) {
      console.log('Sample markers:', this.mobileMarkerList.slice(0, 3));
    }
  }

  // Precompute marker details once to avoid repeated method calls in template
  private precomputeMarkerDetails(type: string, x: number, y: number): any {
    switch (type) {
      case 'entity':
        const entity = this.displayEntity(this.getEntityAt(x, y));
        if (entity) {
          // Attach stats to entity just like getCellInfo does for the modal
          if (!entity.stats) {
            const stats = this.getEntityStatBlock(entity);
            if (stats) {
              entity.stats = stats;
            } else {
              // Build synthetic stat block from entity's own merged properties
              const e = entity as any;
              if (e.cr || e.hp || e.ac) {
                entity.stats = {
                  name: e.name,
                  cr: e.cr || e.challengeRating,
                  hp: e.hp || e.hitPoints,
                  ac: e.ac || e.armorClass,
                  size: e.size,
                  type: e.creatureType || e.type,
                  alignment: e.alignment,
                  abilities: e.abilities,
                  saves: e.saves,
                  speed: e.speed,
                  attacks: e.attacks,
                  skills: e.skills,
                  traits: e.traits,
                  actions: e.actions
                } as any;
              }
            }
          }
          return entity;
        }
        return null;

      case 'loot':
        return this.getLootAt(x, y);

      case 'trap':
        return this.getTrapAt(x, y);

      case 'puzzle':
        return this.getPuzzleAt(x, y);

      case 'obstacle':
        return this.getFurnitureAt(x, y) || this.getObstacleAt(x, y);

      default:
        return null;
    }
  }

  getVisibleMarkersList(): Array<{marker: Marker, position: Position, contentType: string, details?: any}> {
    if (!this.showOnlyHighlighted || this.highlightedMarkers.size === 0) {
      return this.mobileMarkerList;
    }
    return this.mobileMarkerList.filter(item => this.highlightedMarkers.has(item.marker.id));
  }

  onMobileMarkerClick(item: {marker: Marker, position: Position, contentType: string}): void {
    this.onCellClick(item.position.x, item.position.y);
  }

  getMobileMarkerLabel(item: {marker: Marker, position: Position, contentType: string}): string {
    const pos = `(${item.position.x},${item.position.y})`;

    if (item.marker.label) {
      return `${item.marker.label} ${pos}`;
    }

    if (item.contentType === 'entity') {
      const entity = this.getEntityAt(item.position.x, item.position.y);
      if (entity) {
        const name = entity.name || entity.type || 'Entity';
        return `${name} ${pos}`;
      }
    }

    if (item.contentType === 'loot') {
      return `Loot ${pos}`;
    }

    if (item.contentType === 'trap') {
      return `Trap ${pos}`;
    }

    if (item.contentType === 'puzzle') {
      return `Secret ${pos}`;
    }

    if (item.contentType === 'obstacle') {
      const furniture = this.getFurnitureAt(item.position.x, item.position.y);
      if (furniture) {
        return `${furniture.type} ${pos}`;
      }
      return `Obstacle ${pos}`;
    }

    return `${item.marker.type} ${pos}`;
  }

  toggleMarkerExpansion(markerId: string, event?: Event): void {
    if (event) {
      event.stopPropagation();
    }

    if (this.expandedMarkers.has(markerId)) {
      // Collapse
      this.expandedMarkers.delete(markerId);
    } else {
      // Expand - but limit to MAX_EXPANDED_MARKERS for performance
      if (this.expandedMarkers.size >= this.MAX_EXPANDED_MARKERS) {
        // Remove the oldest expanded marker (first in set)
        const firstMarker = this.expandedMarkers.values().next().value;
        this.expandedMarkers.delete(firstMarker);
      }
      this.expandedMarkers.add(markerId);
    }

    // Manually trigger change detection since we're using OnPush
    this.cdr.markForCheck();
  }

  isMarkerExpanded(markerId: string): boolean {
    return this.expandedMarkers.has(markerId);
  }

  trackByMarkerId(index: number, item: {marker: Marker, position: Position, contentType: string, details?: any}): string {
    return item.marker.id;
  }

  toggleFullDetails(markerId: string, event?: Event): void {
    if (event) {
      event.stopPropagation();
    }
    if (this.fullDetailsExpanded.has(markerId)) {
      this.fullDetailsExpanded.delete(markerId);
    } else {
      // Only allow one full details expanded at a time for performance
      this.fullDetailsExpanded.clear();
      this.fullDetailsExpanded.add(markerId);
    }
    this.cdr.markForCheck();
  }

  isFullDetailsExpanded(markerId: string): boolean {
    return this.fullDetailsExpanded.has(markerId);
  }

  /**
   * Load ANTLR text representation of current grid (called when menu opens)
   */
  loadAntlrText(): void {
    if (this.interactionMode !== 'legacy' || this.viewDestroyed) return;
    console.log('[ANTLR] loadAntlrText() called');
    console.log('[ANTLR] Grid available:', !!this.grid);

    if (!this.grid) {
      console.log('[ANTLR] No grid available');
      this.antlrText = '';
      this.loadingAntlrText = false;
      return;
    }

    this.loadingAntlrText = true;
    this.cdr.detectChanges(); // Show loading state immediately

    // Use original ANTLR text from backend if available, otherwise generate locally
    if (this.antlrRepresentation) {
      console.log('[ANTLR] Using original antlrRepresentation from backend');
      this.antlrText = this.antlrRepresentation;
      this.loadingAntlrText = false;
      this.cdr.detectChanges();
      return;
    }

    // Delay generation slightly to ensure menu is fully rendered
    this.scheduleViewTask(() => this.generateAntlrTextLocally(), 50);
  }

  /**
   * Generate ANTLR text locally from grid structure
   * This creates a text representation of the entire grid including rooms, traps, etc.
   */
  private generateAntlrTextLocally(): void {
    if (this.interactionMode !== 'legacy' || this.viewDestroyed) return;
    console.log('[ANTLR] generateAntlrTextLocally() called');
    console.log('[ANTLR] Grid data:', {
      hasGrid: !!this.grid,
      width: this.grid?.width,
      height: this.grid?.height,
      hasCells: !!(this.grid?.cells),
      hasGridCells: !!(this.gridCells),
      gridCellsLength: this.gridCells?.length,
      hasRooms: !!(this.grid?.rooms),
      roomCount: this.grid?.rooms ? Object.keys(this.grid.rooms).length : 0,
      hasPassages: !!(this.grid?.passages),
      passageCount: this.grid?.passages ? Object.keys(this.grid.passages).length : 0,
      hasTraps: !!(this.grid?.traps),
      trapCount: this.grid?.traps ? Object.keys(this.grid.traps).length : 0,
      hasPuzzles: !!(this.grid?.puzzles),
      puzzleCount: this.grid?.puzzles ? Object.keys(this.grid.puzzles).length : 0,
      hasLoot: !!(this.grid?.loot),
      lootCount: this.grid?.loot ? Object.keys(this.grid.loot).length : 0,
      hasEntities: !!(this.grid?.entities),
      entityCount: this.grid?.entities ? Object.keys(this.grid.entities).length : 0
    });

    try {
      const lines: string[] = [];

      // Header
      lines.push('# Generated Grid Map');
      lines.push(`# Dimensions: ${this.grid?.width}x${this.grid?.height}`);
      lines.push('');

      // Grid Layout - show a text representation of the map
      if (this.grid?.cells && this.gridCells && this.gridCells.length > 0) {
        lines.push('MAP LAYOUT:');
        lines.push('```');
        for (let y = 0; y < this.gridCells.length; y++) {
          const row = this.gridCells[y];
          lines.push(row.join(''));
        }
        lines.push('```');
        lines.push('');
      }

      // Rooms
      if (this.grid?.rooms && Object.keys(this.grid.rooms).length > 0) {
        lines.push('ROOMS:');
        for (const [roomId, room] of Object.entries(this.grid.rooms)) {
          const roomAny = room as any;
          lines.push(`  ${roomId}: ${roomAny.description || 'No description'}`);
        }
        lines.push('');
      }

      // Passages/Corridors
      if (this.grid?.passages && Object.keys(this.grid.passages).length > 0) {
        lines.push('PASSAGES:');
        for (const [passageId, passage] of Object.entries(this.grid.passages)) {
          const passageAny = passage as any;
          lines.push(`  ${passageId}: ${passageAny.type || 'corridor'} - ${passageAny.description || 'No description'}`);
        }
        lines.push('');
      }

      // Traps
      if (this.grid?.traps && Object.keys(this.grid.traps).length > 0) {
        lines.push('TRAPS:');
        for (const [trapId, trap] of Object.entries(this.grid.traps)) {
          const trapAny = trap as any;
          const pos = trapAny.position;
          lines.push(`  ${trapId} at (${pos?.x || 0},${pos?.y || 0}): ${trapAny.description || 'No description'}`);
        }
        lines.push('');
      }

      // Puzzles
      if (this.grid?.puzzles && Object.keys(this.grid.puzzles).length > 0) {
        lines.push('PUZZLES:');
        for (const [puzzleId, puzzle] of Object.entries(this.grid.puzzles)) {
          const puzzleAny = puzzle as any;
          const pos = puzzleAny.position;
          lines.push(`  ${puzzleId} at (${pos?.x || 0},${pos?.y || 0}): ${puzzleAny.description || 'No description'}`);
        }
        lines.push('');
      }

      // Loot
      if (this.grid?.loot && Object.keys(this.grid.loot).length > 0) {
        lines.push('LOOT:');
        for (const [lootId, loot] of Object.entries(this.grid.loot)) {
          const lootAny = loot as any;
          const pos = lootAny.position;
          lines.push(`  ${lootId} at (${pos?.x || 0},${pos?.y || 0}): ${lootAny.contents || 'No contents listed'}`);
        }
        lines.push('');
      }

      // Entities
      if (this.grid?.entities && Object.keys(this.grid.entities).length > 0) {
        lines.push('ENTITIES:');
        for (const [entityId, entity] of Object.entries(this.grid.entities)) {
          const entityAny = entity as any;
          const name = entityAny.name || entityId;
          const type = entityAny.type || 'Unknown';
          const position = entityAny.position;

          lines.push(`  ${entityId}: "${name}" type=${type} position=(${position?.x || 0},${position?.y || 0})`);

          // Add stats if available
          const stats = this.grid?.entityStats?.[entityId];
          if (stats) {
            const statsAny = stats as any;
            lines.push(`    CR: ${statsAny.cr || '?'}, HP: ${statsAny.hp || statsAny.hitPoints || '?'}, AC: ${statsAny.ac || statsAny.armorClass || '?'}`);
          }
        }
        lines.push('');
      }

      // Markers (custom points of interest)
      if (this.grid?.markers && Object.keys(this.grid.markers).length > 0) {
        lines.push('MARKERS:');
        for (const [markerId, marker] of Object.entries(this.grid.markers)) {
          const markerAny = marker as any;
          const pos = markerAny.position;
          lines.push(`  ${markerAny.name || markerId} at (${pos?.x || 0},${pos?.y || 0}): ${markerAny.type || 'marker'}`);
        }
        lines.push('');
      }

      // Entrance/Exit
      if (this.grid?.entrance || this.grid?.entrancePosition) {
        const entrance = this.grid.entrance || this.grid.entrancePosition;
        lines.push(`ENTRANCE: (${entrance!.x},${entrance!.y})`);
      }
      if (this.grid?.exit || this.grid?.exitPosition) {
        const exit = this.grid.exit || this.grid.exitPosition;
        lines.push(`EXIT: (${exit!.x},${exit!.y})`);
      }

      this.antlrText = lines.join('\n');
      console.log('[ANTLR] Generated text length:', this.antlrText.length);
      console.log('[ANTLR] Generated text preview (first 500 chars):', this.antlrText.substring(0, 500));
      this.loadingAntlrText = false;

      // Force change detection after a tick to ensure mat-menu content updates
      this.scheduleViewTask(() => this.cdr.detectChanges(), 0);
    } catch (error) {
      console.error('[ANTLR] Error generating ANTLR text locally:', error);
      this.antlrText = '# Error generating grid text\n# Grid data available but could not be formatted';
      this.loadingAntlrText = false;
      this.cdr.markForCheck();
    }
  }

  /**
   * Copy ANTLR text to clipboard
   */
  copyAntlrText(): void {
    if (!this.antlrText) {
      this.snackBar.open('No ANTLR text to copy', 'Close', { duration: 3000 });
      return;
    }

    this.clipboardService.copyText(this.antlrText).then(() => {
      this.snackBar.open('ANTLR text copied to clipboard', 'Close', { duration: 2000 });
    }).catch((error) => {
      console.error('Failed to copy to clipboard:', error);
      this.snackBar.open('Failed to copy to clipboard', 'Close', { duration: 3000 });
    });
  }

  // ===== HEX NOTES =====

  onHexNotesChanged(): void {
    this.hexNotesDirty = true;
    this.cdr.markForCheck();
  }

  saveHexNotes(): void {
    if (this.interactionMode !== 'legacy') return;
    this.hexNotesChanged.emit({
      dmNotes: this.hexNotesDmNotes,
      playerNotes: this.hexNotesPlayerNotes
    });
    this.hexNotesDirty = false;
    this.snackBar.open('Notes saved', 'Close', { duration: 2000 });
    this.cdr.markForCheck();
  }
}