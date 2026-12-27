import { Component, OnInit, OnChanges, OnDestroy, SimpleChanges, ElementRef, Input, Output, EventEmitter, AfterViewInit, ChangeDetectorRef, NgZone, Inject, Optional } from '@angular/core';
import { HexGrid } from './hex-grid';
import { DomTileDrawer } from './DomTileDrawer';
import { Tile } from './Tile';
import { HexLocation } from '../models/HexLocation';
import { NeighborHexInfo } from '../models/hex-environment-context';
import { HexGridService, HexCampaignMap } from './hex-grid.service';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { GridSizeDialogComponent } from './grid-size-dialog.component';
import { HexMapTextImportComponent } from './hex-map-text-import/hex-map-text-import.component';
import { WorldGeneratorDialogComponent } from './world-generator-dialog/world-generator-dialog.component';
import { HexLocationEditorDialogComponent, HexLocationData, HexLocationEditorDialogData } from './hex-location-editor-dialog/hex-location-editor-dialog.component';
import { HexDirection } from './types';
import { Subscription } from 'rxjs';
import { HexOverlay } from '../models/world-simulation-map-overlay.model';
import { ClipboardService } from '../services/clipboard.service';
import { BrowserDocumentService } from '../services/browser-document.service';
import { BrowserFileDownloadService } from '../services/browser-file-download.service';
import { ELTHORIA_HEX_GRID_HOST, type ElthoriaHexGridHost, type HexMapMutationEventLike, type HexProposalsEventLike } from '../tokens';

// Re-export for consumers that imported from here
export { NeighborHexInfo } from '../models/hex-environment-context';

interface ExtendedHexLocation extends HexLocation {
    type?: string;
}

export interface HexClickEvent {
    coordinates: { x: number; y: number };
    location?: any;
    terrain?: string;
    linkedGridId?: number;
    pointOfInterest?: any;
    neighbors?: NeighborHexInfo[];
    campaignMapData?: any;
}

@Component({
    selector: 'app-hex-grid',
    templateUrl: './hex-grid.component.html',
    styleUrls: ['./hex-grid.component.scss']
})
export class HexGridComponent implements OnInit, AfterViewInit, OnChanges, OnDestroy {
    @Input() locations: HexLocation[] = [];
    @Input() campaignMap?: HexCampaignMap;
    @Input() gameId: number | null = null;
    @Input() party: any[] = [];
    @Input() overlays: HexOverlay[] = [];
    @Output() campaignMapChanged = new EventEmitter<HexCampaignMap>();
    @Output() hexClicked = new EventEmitter<HexClickEvent>();
    @Output() exploreHex = new EventEmitter<HexClickEvent>();
    @Output() loadLocation = new EventEmitter<HexClickEvent>();
    @Output() linkGridRequested = new EventEmitter<HexClickEvent>();
    @Output() antlrGenerated = new EventEmitter<string>();
    @Output() gridSuggestionsAccepted = new EventEmitter<any>();
    @Output() npcSelectionAccepted = new EventEmitter<any[]>();
    @Output() plotForHex = new EventEmitter<HexClickEvent>();

    // Saved maps list for loading
    savedMaps: Array<{id: number; title: string; campaign: string; lastModified: number}> = [];
    showMapList = false;

    private hexGrid: HexGrid = new HexGrid();
    private drawer: DomTileDrawer | null = null;
    private readonly HEX_SIZE = 45;
    private containerElement: HTMLElement | null = null;
    editMode = false;
    showTextView = false;
    campaignMapText: string = '';
    textViewDirty = false;
    textViewStatus: string = '';

    private worldEventsSub = new Subscription();

    get hasLlmAssistant(): boolean {
        return !!this.hexHost?.openLlmPromptDialog;
    }

    constructor(
        private elementRef: ElementRef,
        private hexGridService: HexGridService,
        private dialog: MatDialog,
        private snackBar: MatSnackBar,
        private cdr: ChangeDetectorRef,
        private ngZone: NgZone,
        private clipboardService: ClipboardService,
        private browserFileDownloadService: BrowserFileDownloadService,
        private browserDocument: BrowserDocumentService,
        @Optional() @Inject(ELTHORIA_HEX_GRID_HOST) private hexHost?: ElthoriaHexGridHost
    ) {}

    ngOnInit(): void {
        // Grid/DOM setup waits for AfterViewInit; server-pushed world events start now.
        if (this.hexHost?.getHexMapMutations) {
            this.worldEventsSub.add(this.hexHost.getHexMapMutations()
                .subscribe(event => this.onHexMapMutation(event)));
        }
        if (this.hexHost?.getHexProposals) {
            this.worldEventsSub.add(this.hexHost.getHexProposals()
                .subscribe(event => this.onHexProposals(event)));
        }
    }

    ngOnDestroy(): void {
        this.worldEventsSub.unsubscribe();
    }

    /** AI GM edited the map server-side (McpMutationNotifier) — reload if it's the map on screen. */
    private onHexMapMutation(event: HexMapMutationEventLike): void {
        if (!event.campaignMapId || !this.campaignMap?.id) { return; }
        if (this.campaignMap.id !== event.campaignMapId) { return; }
        console.log('[HexGrid] Server hex map mutation, reloading map', event.eventType);
        this.loadCampaignMapById(event.campaignMapId);
        this.snackBar.open(`Map updated: ${event.eventType.replace(/_/g, ' ')}`, 'OK', { duration: 3000 });
    }

    /** Ambient rumor drip: one whisper per hex per session, deterministic per week. */
    private drippedWhispers = new Set<string>();

    private async dripHexWhisper(x: number, y: number): Promise<void> {
        if (!this.hexHost?.hexWhisper) { return; }
        const key = `${x},${y}`;
        if (this.drippedWhispers.has(key)) { return; }
        this.drippedWhispers.add(key);
        const whisper: any = await this.hexHost.hexWhisper(x, y, this.gameId ?? this.campaignMap?.gameId);
        if (!whisper || !whisper.lines || whisper.lines.length === 0) { return; }
        const place = whisper.chips?.length > 0 ? ` (${whisper.chips[0]})` : '';
        this.ngZone.run(() => {
            this.snackBar.open(`🗣️ You overhear${place}: ${whisper.lines[0]}`, 'OK', { duration: 6000 });
        });
    }

    /** AI GM generated encounter proposals for a hex — open the picker dialog. */
    private onHexProposals(event: HexProposalsEventLike): void {
        if (!this.hexHost?.openProposalDialog) { return; }
        if (event.campaignMapId && this.campaignMap?.id && this.campaignMap.id !== event.campaignMapId) {
            return; // proposals for a map not shown here
        }
        const data = {
            proposalSetId: event.proposalSetId,
            proposals: event.proposals ?? [],
            hexCoordinates: { x: event.hexX, y: event.hexY },
            campaignMapId: event.campaignMapId,
            terrainType: event.terrainType
        };
        this.hexHost.openProposalDialog(data).subscribe(result => {
            if (result && event.campaignMapId && this.campaignMap?.id === event.campaignMapId) {
                // Applying a proposal links grids/encounters into the map — reload it.
                this.loadCampaignMapById(event.campaignMapId);
            }
        });
    }

    ngOnChanges(changes: SimpleChanges): void {
        if (changes['campaignMap']) {
            const newMap = changes['campaignMap'].currentValue;
            if (newMap) {
                // Defer to next tick to ensure DOM is ready
                setTimeout(() => this.loadFromCampaignMap(newMap), 0);
            }
        }
        if (changes['overlays']) {
            // Re-apply overlays whenever the input array reference changes.
            // drawGrid() also calls applyOverlays() at its end, so this handles
            // the case where overlays arrive/clear between redraws.
            this.applyOverlays();
        }
    }

    ngAfterViewInit(): void {
        // Small delay to ensure Angular has finished rendering
        setTimeout(() => {
            this.initializeGrid();
        }, 0);
    }

    /**
     * Open the LLM Prompt Dialog
     */
    public async openLLMPromptDialog(): Promise<void> {
        if (!this.campaignMap) {
            alert('Please create or load a campaign map first.');
            return;
        }
        if (!this.hexHost?.openLlmPromptDialog) {
            return;
        }
        const currentAct: any = this.hexHost.getCurrentActName ? await this.hexHost.getCurrentActName() : null;
        this.hexHost.openLlmPromptDialog({
            campaignMap: this.campaignMap,
            currentActId: typeof currentAct === 'object' ? (currentAct?.id || null) : null
        }).subscribe(result => {
            if (result) {
                console.log('LLM dialog returned updated map:', result);
                this.ngZone.run(() => {
                    this.campaignMap = result;
                    setTimeout(() => {
                        if (this.campaignMap) {
                            this.loadFromCampaignMap(this.campaignMap);
                            this.campaignMapChanged.emit(this.campaignMap);
                            this.cdr.detectChanges();
                        }
                    }, 0);
                });
            }
        });
    }

    public toggleTextView(): void {
        this.showTextView = !this.showTextView;
        if (this.showTextView) {
            this.refreshTextView();
        }
    }

    public refreshTextView(): void {
        if (!this.campaignMap) return;

        this.updateCampaignMapFromGrid();

        this.hexGridService.generateCampaignMapText(this.campaignMap).subscribe(
            response => {
                if (response.success && response.mapText) {
                    this.campaignMapText = response.mapText;
                    this.textViewDirty = false;
                    this.textViewStatus = '';
                } else {
                    console.error('Failed to generate text:', response.error);
                    this.campaignMapText = JSON.stringify(this.campaignMap, null, 2);
                }
            },
            error => {
                console.error('Error generating text:', error);
                this.campaignMapText = JSON.stringify(this.campaignMap, null, 2);
            }
        );
    }

    public applyTextChanges(): void {
        if (!this.campaignMapText || !this.campaignMapText.trim()) {
            this.textViewStatus = 'No text to parse.';
            return;
        }

        this.textViewStatus = 'Parsing...';
        this.hexGridService.parseCampaignMap(this.campaignMapText).subscribe(
            response => {
                if (response.success && response.data) {
                    this.ngZone.run(() => {
                        this.campaignMap = response.data;
                        this.loadFromCampaignMap(this.campaignMap!);
                        this.editMode = true;
                        this.textViewDirty = false;
                        this.textViewStatus = 'Applied successfully.';
                        this.campaignMapChanged.emit(this.campaignMap);
                        this.cdr.detectChanges();
                    });
                } else {
                    this.textViewStatus = 'Parse error: ' + (response.error || 'Unknown error');
                }
            },
            error => {
                console.error('Error parsing text:', error);
                this.textViewStatus = 'Parse failed: ' + (error.message || 'Server error');
            }
        );
    }

    public copyTextToClipboard(): void {
        if (!this.campaignMapText) return;
        
        this.clipboardService.copyText(this.campaignMapText).then(
            () => {
                console.log('Copied to clipboard');
                alert('Campaign map text copied to clipboard!');
            },
            err => {
                console.error('Failed to copy:', err);
                alert('Failed to copy to clipboard');
            }
        );
    }

    /**
     * Open the world generator dialog
     */
    public openWorldGeneratorDialog(): void {
        const dialogRef = this.dialog.open(WorldGeneratorDialogComponent, {
            width: '90vw',
            maxWidth: '900px',
            height: '90vh',
            disableClose: false
        });

        dialogRef.afterClosed().subscribe(result => {
            if (result) {
                console.log('World generator returned result:', result);
                // Result is the generated campaign map
                this.ngZone.run(() => {
                    this.campaignMap = result;
                                        
                    // Force reload from the campaign map
                    setTimeout(() => {
                        if (this.campaignMap) {
                            this.loadFromCampaignMap(this.campaignMap);
                            this.editMode = true;
                            this.campaignMapChanged.emit(this.campaignMap);
                            this.cdr.detectChanges();
                        }
                    }, 0);
                });
            }
        });
    }

    /**
     * Generate empty grid as 2D array
     */
    private generateEmptyGrid(width: number, height: number): string[][] {
        const rows: string[][] = [];
        for (let y = 0; y < height; y++) {
            const row: string[] = [];
            for (let x = 0; x < width; x++) {
                row.push('P');  // Default to plains
            }
            rows.push(row);
        }
        return rows;
    }

    /**
     * Open the import dialog to load hex map from ANTLR text
     */
    public openImportDialog(): void {
        const dialogRef = this.dialog.open(HexMapTextImportComponent, {
            width: '90vw',
            maxWidth: '1200px',
            height: '90vh',
            data: {
                existingText: null
            }
        });

        dialogRef.afterClosed().subscribe(result => {
            if (result) {
                // Result is the parsed campaign map data
                this.ngZone.run(() => {
                    this.campaignMap = result;
                                        if (this.campaignMap) {
                        this.loadFromCampaignMap(this.campaignMap);
                    }
                    this.editMode = true;
                    this.campaignMapChanged.emit(this.campaignMap);
                    this.cdr.detectChanges();
                });
            }
        });
    }

    /**
     * Export current campaign map to ANTLR text format
     */
    public exportToText(): void {
        if (!this.campaignMap) return;

        this.updateCampaignMapFromGrid();

        this.hexGridService.generateCampaignMapText(this.campaignMap).subscribe(
            response => {
                if (response.success && response.mapText) {
                    const filename = this.campaignMap?.header?.title?.replace(/[^a-z0-9]/gi, '_').toLowerCase() || 'hexmap';
                    const downloaded = this.browserFileDownloadService.downloadBlob(
                        new Blob([response.mapText], { type: 'text/plain' }),
                        `${filename}.hexmap`
                    );
                    if (!downloaded) {
                        alert('Unable to download the campaign map in this browser.');
                    }
                } else {
                    console.error('Failed to generate text:', response.error);
                    alert('Export to text is not yet fully implemented on the server.');
                }
            },
            error => {
                console.error('Error exporting to text:', error);
                // For now, show the raw JSON as a fallback
                const jsonText = JSON.stringify(this.campaignMap, null, 2);
                const filename = this.campaignMap?.header?.title?.replace(/[^a-z0-9]/gi, '_').toLowerCase() || 'hexmap';
                const downloaded = this.browserFileDownloadService.downloadBlob(
                    new Blob([jsonText], { type: 'application/json' }),
                    `${filename}.json`
                );
                if (!downloaded) {
                    alert('Unable to download the campaign map in this browser.');
                }
            }
        );
    }

    async openGridSizeDialog(): Promise<void> {
        const dialogRef = this.dialog.open(GridSizeDialogComponent, {
            width: '300px'
        });

        const result = await dialogRef.afterClosed().toPromise();
        if (result) {
            const { rows, columns } = result;
            await this.resizeGrid(rows, columns);
        }
    }

    private async resizeGrid(rows: number, columns: number): Promise<void> {
        const currentAct: any = (this.hexHost?.getCurrentActName ? await this.hexHost.getCurrentActName() : null) ?? { id: 0, name: 'Act 1' };

        this.hexGrid = new HexGrid();
        for (let y = 0; y < rows; y++) {
            for (let x = 0; x < columns; x++) {
                const tile = new Tile(x, y, {
                    x, y,
                    name: '',
                    description: '',
                    act: currentAct
                });
                this.hexGrid.addTile(tile);
            }
        }

        if (this.campaignMap) {
            this.campaignMap.mapDefinition = {
                ...this.campaignMap.mapDefinition,
                width: columns,
                height: rows
            };
            this.updateCampaignMapGrid();
        }

        this.drawGrid();
    }

    public async createNewMap(): Promise<void> {
        this.hexGridService.createCampaignMapTemplate(10, 10, 'offset-odd-r').subscribe(
            response => {
                if (response.success && response.template) {
                    this.campaignMap = response.template;
                    this.loadFromCampaignMap(this.campaignMap);

                    // Seed a center tile so the user has a starting hex to expand from
                    if (this.hexGrid.getTiles().length === 0) {
                        const centerTile = new Tile(0, 0, {
                            x: 0,
                            y: 0,
                            name: 'Starting Hex',
                            description: '',
                            type: 'plains'
                        } as any);
                        this.hexGrid.addTile(centerTile);
                        this.drawGrid();
                    }

                    this.editMode = true;
                    this.campaignMapChanged.emit(this.campaignMap);
                }
            },
            error => console.error('Failed to create campaign map template', error)
        );
    }

    private initializeGrid(retryCount: number = 0): void {
        try {
            this.containerElement = this.elementRef.nativeElement.querySelector('.hex-grid');

            if (!this.containerElement) {
                if (retryCount < 10) {
                    // Retry — mat-tab may not have stamped content yet
                    console.warn(`[HexGrid] .hex-grid container not found, retry ${retryCount + 1}/10`);
                    setTimeout(() => this.initializeGrid(retryCount + 1), 100);
                } else {
                    console.error('[HexGrid] Could not find .hex-grid container after 10 retries');
                }
                return;
            }

            // Initialize the drawer unconditionally — it only needs the DOM container
            this.drawer = new DomTileDrawer(this.containerElement, this.HEX_SIZE, this.browserDocument);
            console.log('[HexGrid] Drawer initialized successfully');

            // Load map data
            if (this.campaignMap) {
                console.log('[HexGrid] initializeGrid: campaignMap available, loading');
                this.loadFromCampaignMap(this.campaignMap);
            } else if (this.locations && this.locations.length > 0) {
                this.locations.forEach(location => {
                    const tile = new Tile(location.x, location.y, location);
                    this.hexGrid.addTile(tile);
                });
                this.drawGrid();
            } else {
                // Create a default center tile
                const centerTile = new Tile(0, 0, {
                    x: 0,
                    y: 0,
                    name: 'Center',
                    description: 'Starting point'
                } as any);
                this.hexGrid.addTile(centerTile);
                // Create a campaign map so saves work from the start
                if (!this.campaignMap) {
                    this.campaignMap = this.createDefaultCampaignMap();
                }
                this.drawGrid();
            }
        } catch (error) {
            console.error('[HexGrid] Error initializing grid:', error);
        }
    }

    /**
     * Ensure the drawer and container are ready. Creates them on-demand if needed.
     * Returns true if ready, false if not.
     */
    private ensureDrawerReady(): boolean {
        // Re-query container to handle stale references (Angular may have recreated the DOM element)
        const freshContainer = this.elementRef.nativeElement.querySelector('.hex-grid');
        if (freshContainer && freshContainer !== this.containerElement) {
            console.log('[HexGrid] Container element changed, updating reference');
            this.containerElement = freshContainer;
            this.drawer = new DomTileDrawer(this.containerElement!, this.HEX_SIZE, this.browserDocument);
        }

        if (!this.containerElement) {
            this.containerElement = this.elementRef.nativeElement.querySelector('.hex-grid');
        }

        if (!this.containerElement) {
            console.warn('[HexGrid] ensureDrawerReady: no .hex-grid container found');
            return false;
        }

        if (!this.drawer) {
            this.drawer = new DomTileDrawer(this.containerElement, this.HEX_SIZE, this.browserDocument);
            console.log('[HexGrid] ensureDrawerReady: drawer created on-demand');
        }

        return true;
    }

    private drawGrid(): void {
        if (!this.ensureDrawerReady()) {
            console.error('[HexGrid] drawGrid: drawer/container not available');
            return;
        }

        const container = this.containerElement!;
        const drawer = this.drawer!;

        try {
            // Clear existing content
            container.innerHTML = '';

            const tiles = this.hexGrid.getTiles();

            console.log(`Drawing ${tiles.length} tiles`);

            if (tiles.length === 0) {
                console.warn('No tiles to draw');
                return;
            }

            const { width, height, bounds } = drawer.calculateGridDimensions(tiles);

            // Set container size to accommodate all tiles
            Object.assign(container.style, {
                position: 'relative',
                minWidth: `${width}px`,
                minHeight: `${height}px`
            });

            tiles.forEach(tile => {
                try {
                    const availableDirections = this.hexGrid.getAvailableDirections(tile);
                    const terrainType = this.getTerrainType(tile);
                    const element = drawer.createTileElement(
                        tile,
                        availableDirections,
                        { minX: bounds.minX, minY: bounds.minY }
                    );

                    if (element) {
                        // Tag the wrapper with its coordinate so applyOverlays() can find it.
                        element.dataset['hexCoord'] = `${tile.x},${tile.y}`;
                        // Add terrain class for styling
                        element.classList.add(`terrain-${terrainType}`);
                        this.setupTileListeners(element, tile);
                        container.appendChild(element);
                    }
                } catch (tileError) {
                    console.error(`Error drawing tile at (${tile.x}, ${tile.y}):`, tileError);
                }
            });

            // Re-apply world-sim overlays after every full redraw so they survive
            // map reloads, tile additions, and any other drawGrid() call.
            this.applyOverlays();

            console.log('Grid drawing complete');
            // Notify Angular change detection — needed because drawGrid() manipulates
            // the DOM directly and parent components may use OnPush strategy
            this.cdr.markForCheck();
            this.cdr.detectChanges();
        } catch (error) {
            console.error('Error drawing grid:', error);
        }
    }

    private getTerrainType(tile: Tile): string {
        const extLoc = tile.location as ExtendedHexLocation;
        return extLoc?.type || 'plains';
    }

    /**
     * Render world-sim overlays on the matching hex tiles.
     *
     * Mechanism: each .hex-wrapper receives a data-hex-coord="x,y" tag during
     * drawGrid(). Here we find those wrappers and inject/remove a
     * .hex-overlay-tint child inside the .hex-tile, clipped to the hex shape
     * with pointer-events:none so clicks and drag still reach the tile beneath.
     *
     * Multiple overlays on one tile are blended by stacking their colors;
     * only the first (strongest, as emitted by the server) drives the tint
     * to avoid obscuring the terrain.  The title attribute carries kind+label
     * for a native tooltip.
     *
     * Called both from ngOnChanges (overlays arrive/clear between redraws)
     * and from the end of drawGrid() (ensures overlays survive map reloads).
     */
    private applyOverlays(): void {
        if (!this.containerElement) {
            return;
        }

        // Remove all previously injected tints first (clear pass).
        const existingTints = this.containerElement.querySelectorAll('.hex-overlay-tint');
        existingTints.forEach(el => el.remove());

        if (!this.overlays || this.overlays.length === 0) {
            return;
        }

        // Group overlays by coordinate so we can handle multiples per tile.
        const byCoord = new Map<string, HexOverlay[]>();
        for (const ov of this.overlays) {
            if (!ov.coordinate) { continue; }
            const list = byCoord.get(ov.coordinate);
            if (list) {
                list.push(ov);
            } else {
                byCoord.set(ov.coordinate, [ov]);
            }
        }

        // Apply tints to matching wrappers.
        byCoord.forEach((ovList, coord) => {
            const wrapper = this.containerElement!.querySelector(
                `.hex-wrapper[data-hex-coord="${coord}"]`
            ) as HTMLElement | null;
            if (!wrapper) { return; }

            const tileDiv = wrapper.querySelector('.hex-tile') as HTMLElement | null;
            if (!tileDiv) { return; }

            // Use the first overlay for the primary tint; blend in subsequent ones.
            const primary = ovList[0];
            const intensity = Math.min(1, Math.max(0, primary.intensity ?? 0.5));
            // Alpha caps at 0.45 so terrain colour is still visible.
            const alpha = (intensity * 0.45).toFixed(3);

            const tint = this.browserDocument.createElement('div');
            tint.className = 'hex-overlay-tint';

            // Tooltip: kind + label (if present) for all overlays on this tile.
            const tooltipParts = ovList.map(ov =>
                ov.label ? `${ov.kind}: ${ov.label}` : ov.kind
            );
            tint.title = tooltipParts.join('\n');

            Object.assign(tint.style, {
                position: 'absolute',
                inset: '0',
                backgroundColor: primary.color || 'rgba(255,255,0,0.3)',
                opacity: alpha,
                // Clip to the same flat-topped hex shape as the tile beneath.
                clipPath: 'polygon(25% 0%, 75% 0%, 100% 50%, 75% 100%, 25% 100%, 0% 50%)',
                // Must not capture pointer events — clicks must reach the tile.
                pointerEvents: 'none',
                zIndex: '6'
            });

            tileDiv.appendChild(tint);
        });
    }

    private setupTileListeners(element: HTMLElement, tile: Tile): void {
        element.addEventListener('click', (event) => {
            event.stopPropagation();
            const target = event.target as HTMLElement;
            const action = target.dataset['action'];
            const direction = target.dataset['direction'] as HexDirection;

            // Edit button always opens location editor, regardless of edit mode
            if (action === 'edit') {
                this.openLocationDialog(tile);
                return;
            }

            // Load button reloads this hex's saved data from the server
            if (action === 'load') {
                this.loadLocationFromServer(tile);
                return;
            }

            // Delete button removes this hex from the grid
            if (action === 'delete') {
                this.deleteHex(tile);
                return;
            }

            // Arrow click to add new hex - always works, auto-enables edit mode
            if (action === 'add' && direction) {
                this.editMode = true;  // Auto-enable edit mode when adding hexes
                this.addNewHex(tile, direction);
                return;
            }

            // Plot button opens plot designer for this hex
            if (action === 'plot') {
                const clickEvent = this.buildHexClickEvent(tile);
                this.plotForHex.emit(clickEvent);
                return;
            }

            if (this.editMode) {
                // Edit mode - clicking hex itself does nothing special (use edit button)
            } else {
                // View mode - emit hex click event
                const clickEvent = this.buildHexClickEvent(tile);
                this.hexClicked.emit(clickEvent);
                this.dripHexWhisper(tile.x, tile.y);

                // If action is explore, also emit explore event
                if (action === 'explore') {
                    this.exploreHex.emit(clickEvent);
                }
            }
        });

        // Add double-click for quick explore
        element.addEventListener('dblclick', (event) => {
            event.stopPropagation();
            if (!this.editMode) {
                const clickEvent = this.buildHexClickEvent(tile);
                this.exploreHex.emit(clickEvent);
            }
        });
    }

    private buildHexClickEvent(tile: Tile): HexClickEvent {
        const location = tile.location as ExtendedHexLocation;
        const linkedGridId = this.getLinkedGridId(tile.x, tile.y);
        const poi = this.getPointOfInterestAt(tile.x, tile.y);
        const neighbors = this.collectNeighborInfo(tile);

        return {
            coordinates: { x: tile.x, y: tile.y },
            location: location,
            terrain: this.getTerrainType(tile),
            linkedGridId: linkedGridId,
            pointOfInterest: poi,
            neighbors: neighbors,
            campaignMapData: this.campaignMap
        };
    }

    /**
     * Collect info from all neighboring hexes for context inference.
     */
    private collectNeighborInfo(tile: Tile): NeighborHexInfo[] {
        const neighbors: NeighborHexInfo[] = [];
        const directions = Object.values(HexDirection);

        for (const direction of directions) {
            const neighborCoord = this.hexGrid.getNeighborCoordinate(
                { x: tile.x, y: tile.y }, direction
            );
            const neighborTile = this.hexGrid.getTileAt(neighborCoord.x, neighborCoord.y);
            if (neighborTile) {
                const extLoc = neighborTile.location as ExtendedHexLocation;
                const neighborPoi = this.getPointOfInterestAt(neighborCoord.x, neighborCoord.y);
                neighbors.push({
                    coordinates: { x: neighborCoord.x, y: neighborCoord.y },
                    terrain: extLoc?.type || undefined,
                    location: extLoc,
                    dangerLevel: neighborPoi?.dangerLevel || extLoc?.dangerLevel,
                    climate: extLoc?.climate,
                    description: extLoc?.description,
                    name: extLoc?.name
                });
            }
        }

        return neighbors;
    }

    private getLinkedGridId(x: number, y: number): number | undefined {
        // Check campaign map locations for linked grid
        if (this.campaignMap?.locations) {
            const coordKey = `${x},${y}`;
            const allLocs = this.campaignMap.locations.filter(
                (l: any) => l.coordinate === coordKey
            );
            console.log(`[HexGrid] getLinkedGridId(${x},${y}): found ${allLocs.length} locations at ${coordKey}`,
                allLocs.map((l: any) => ({ coordinate: l.coordinate, linkedGridId: l.linkedGridId, name: l.name })));
            const loc = allLocs.find((l: any) => l.linkedGridId);
            return loc?.linkedGridId;
        }
        console.log(`[HexGrid] getLinkedGridId(${x},${y}): no campaignMap.locations`);
        return undefined;
    }

    private getPointOfInterestAt(x: number, y: number): any {
        if (this.campaignMap?.pointsOfInterest) {
            return this.campaignMap.pointsOfInterest.find(
                (poi: any) => poi.coordinate === `${x},${y}`
            );
        }
        return undefined;
    }

    private async addNewHex(sourceTile: Tile, direction: HexDirection): Promise<void> {
        const currentAct: any = (this.hexHost?.getCurrentActName ? await this.hexHost.getCurrentActName() : null) ?? { id: 0, name: 'Act 1' };

        const newCoord = this.hexGrid.getNeighborCoordinate({ x: sourceTile.x, y: sourceTile.y }, direction);

        // Check if tile already exists at this location
        const existingTile = this.hexGrid.getTileAt(newCoord.x, newCoord.y);
        if (existingTile) {
            console.log('Tile already exists at this location, opening editor');
            this.openLocationDialog(existingTile);
            return;
        }

        const newTile = new Tile(newCoord.x, newCoord.y, {
            x: newCoord.x,
            y: newCoord.y,
            name: '',
            description: '',
            act: currentAct,
            type: 'plains'  // Default terrain type
        } as any);

        this.hexGrid.addTile(newTile);

        // Open the location dialog with connection info
        await this.openLocationDialogWithConnection(newTile, sourceTile, direction);
        this.drawGrid();
    }

    /**
     * Open location dialog with pre-filled connection to source hex
     */
    private openLocationDialogWithConnection(
        newTile: Tile,
        sourceTile: Tile,
        fromDirection: HexDirection
    ): void {
        this.openHexLocationEditorWithConnection(newTile, sourceTile, fromDirection);
    }

    /**
     * Get the opposite direction for creating back-connections
     */
    private getOppositeDirection(direction: HexDirection): HexDirection {
        const opposites: Record<HexDirection, HexDirection> = {
            [HexDirection.North]: HexDirection.South,
            [HexDirection.South]: HexDirection.North,
            [HexDirection.NorthEast]: HexDirection.SouthWest,
            [HexDirection.SouthWest]: HexDirection.NorthEast,
            [HexDirection.NorthWest]: HexDirection.SouthEast,
            [HexDirection.SouthEast]: HexDirection.NorthWest
        };
        return opposites[direction];
    }

    private openLocationDialog(tile: Tile): void {
        // Always use the comprehensive hex location editor
        this.openHexLocationEditor(tile);
    }

    /**
     * Open the hex location editor by coordinates.
     * Can be called externally when the tile object is not available.
     */
    /**
     * Scroll the campaign map to a hex and flash it (slash command /goto).
     * Uses the data-hex-coord tags applied during drawGrid. No dialogs opened.
     */
    public centerOnHex(x: number, y: number): boolean {
        const element = this.containerElement?.querySelector(
            `[data-hex-coord="${x},${y}"]`) as HTMLElement | null;
        if (!element) {
            return false;
        }
        element.scrollIntoView({ behavior: 'smooth', block: 'center', inline: 'center' });
        const previousOutline = element.style.outline;
        const previousZ = element.style.zIndex;
        element.style.outline = '3px solid #ffc107';
        element.style.zIndex = '50';
        setTimeout(() => {
            element.style.outline = previousOutline;
            element.style.zIndex = previousZ;
        }, 2000);
        return true;
    }

    /**
     * Programmatic hex activation (slash commands): runs the same flow as clicking
     * the hex — emits hexClicked so the host wires up linked grids/exploration —
     * and opens the location editor (rooms, POIs, links). Returns false when no
     * tile exists at the coordinate.
     */
    public openHexAt(x: number, y: number): boolean {
        const tile = this.hexGrid.getTileAt(x, y);
        if (!tile) {
            return false;
        }
        this.hexClicked.emit(this.buildHexClickEvent(tile));
        this.openHexLocationEditor(tile);
        return true;
    }

    public openHexLocationEditorByCoordinates(x: number, y: number): void {
        const tile = this.hexGrid.getTileAt(x, y);
        if (tile) {
            this.openHexLocationEditor(tile);
        } else {
            console.warn(`No tile found at coordinates (${x}, ${y})`);
        }
    }

    /**
     * Open the comprehensive Hex Location Editor dialog
     */
    public openHexLocationEditor(tile: Tile): void {
        const extLoc = tile.location as ExtendedHexLocation;

        // Build initial data from existing tile data and campaign map
        const coordinate = `${tile.x},${tile.y}`;
        const savedLoc = this.campaignMap?.locations?.find((l: any) => l.coordinate === coordinate) as any;

        const initialData: Partial<HexLocationData> = {
            environment: {
                poiName: extLoc?.name || '',
                poiDescription: extLoc?.description || '',
                terrainType: (extLoc?.type as any) || 'plains',
                climate: savedLoc?.climate || 'temperate',
                currentWeather: savedLoc?.currentWeather || 'clear',
                season: savedLoc?.season || 'summer',
                dangerLevel: savedLoc?.dangerLevel || 1,
                poiType: savedLoc?.poiType,
                controllingFaction: savedLoc?.controllingFaction,
                factionInfluence: savedLoc?.factionInfluence
            },
            npcs: savedLoc?.npcs || [],
            pointsOfInterest: [],
            connections: [],
            events: [],
            resources: savedLoc?.resources || [],
            linkedGridId: savedLoc?.linkedGridId,
            antlrText: savedLoc?.antlrText || '',
            dmNotes: savedLoc?.dmNotes || '',
            playerNotes: savedLoc?.playerNotes || ''
        };

        // Get POIs from campaign map for this location
        if (this.campaignMap?.pointsOfInterest) {
            const pois = this.campaignMap.pointsOfInterest.filter(
                (poi: any) => poi.coordinate === coordinate
            );
            initialData.pointsOfInterest = pois.map((poi: any) => ({
                id: poi.id,
                name: poi.name,
                type: poi.poiType || 'landmark',
                description: poi.description || poi.history,
                dangerRating: poi.dangerRating,
                discoveryDC: poi.discoveryDC,
                secrets: poi.secrets || [],
                questHooks: poi.questHooks || []
            }));
        }

        // Get connections/roads from campaign map
        if (this.campaignMap?.connections) {
            const connections = this.campaignMap.connections.filter(
                (conn: any) => conn.fromCoordinate === coordinate
            );
            initialData.connections = connections.map((conn: any) => ({
                id: conn.id,
                targetHexId: conn.toCoordinate,
                targetName: conn.toName,
                type: conn.type || 'road',
                travelTime: conn.travelTime,
                difficulty: conn.difficulty,
                condition: conn.condition
            }));
        }

        // Get events from campaign map
        if (this.campaignMap?.events) {
            const events = this.campaignMap.events.filter(
                (e: any) => e.coordinate === coordinate
            );
            initialData.events = events.map((e: any) => ({
                id: e.id,
                name: e.name,
                type: e.eventType || e.type || 'generic',
                trigger: e.trigger,
                description: e.description,
                effects: e.effects || []
            }));
        }

        const dialogData: HexLocationEditorDialogData = {
            hexId: `${tile.x}_${tile.y}`,
            coordinates: { x: tile.x, y: tile.y },
            initialData: initialData,
            campaignId: this.gameId || this.campaignMap?.gameId,
            party: this.party
        };

        const closed$ = this.hexHost?.openLocationEditorDialog
            ? this.hexHost.openLocationEditorDialog(dialogData)
            : this.dialog.open(HexLocationEditorDialogComponent, {
                width: '1200px',
                maxWidth: '95vw',
                height: '90vh',
                maxHeight: '950px',
                disableClose: false,
                panelClass: 'hex-location-editor-dialog-container',
                data: dialogData
            }).afterClosed();

        closed$.subscribe((result: any | null) => {
            if (result) {
                this.applyHexLocationData(tile, result);
                this.emitGenerationResults(result);
            }
        });
    }

    /**
     * Open the comprehensive Hex Location Editor with pre-filled connection information
     */
    private openHexLocationEditorWithConnection(
        newTile: Tile,
        sourceTile: Tile,
        fromDirection: HexDirection
    ): void {
        const extLoc = newTile.location as ExtendedHexLocation;
        const sourceExtLoc = sourceTile.location as ExtendedHexLocation;
        const oppositeDirection = this.getOppositeDirection(fromDirection);

        // Build initial data with pre-filled connection back to source
        const initialData: Partial<HexLocationData> = {
            environment: {
                poiName: extLoc?.name || '',
                poiDescription: extLoc?.description || '',
                terrainType: (extLoc?.type as any) || 'plains',
                climate: 'temperate',
                currentWeather: 'clear',
                season: 'summer',
                dangerLevel: 1
            },
            npcs: [],
            pointsOfInterest: [],
            // Pre-fill connection back to source hex
            connections: [{
                id: `conn_${Date.now()}`,
                targetHexId: `${sourceTile.x},${sourceTile.y}`,
                targetName: sourceExtLoc?.name || `Hex (${sourceTile.x}, ${sourceTile.y})`,
                type: 'path',
                travelTime: '1 hour',
                difficulty: 'easy',
                condition: 'good'
            }],
            events: [],
            resources: [],
            dmNotes: `Connected from ${sourceExtLoc?.name || `(${sourceTile.x}, ${sourceTile.y})`} via ${oppositeDirection}`,
            playerNotes: ''
        };

        const dialogData: HexLocationEditorDialogData = {
            hexId: `${newTile.x}_${newTile.y}`,
            coordinates: { x: newTile.x, y: newTile.y },
            initialData: initialData,
            campaignId: this.gameId || this.campaignMap?.gameId,
            party: this.party
        };

        const closed$ = this.hexHost?.openLocationEditorDialog
            ? this.hexHost.openLocationEditorDialog(dialogData)
            : this.dialog.open(HexLocationEditorDialogComponent, {
                width: '1200px',
                maxWidth: '95vw',
                height: '90vh',
                maxHeight: '950px',
                disableClose: false,
                panelClass: 'hex-location-editor-dialog-container',
                data: dialogData
            }).afterClosed();

        closed$.subscribe((result: any | null) => {
            if (result) {
                this.applyHexLocationData(newTile, result);
                this.emitGenerationResults(result);

                // Also create the reverse connection from source to new tile
                this.addConnectionToHex(sourceTile, newTile, result.environment?.poiName || '', fromDirection);
            } else {
                // User cancelled - remove the new tile
                this.hexGrid.removeTile(newTile.x, newTile.y);
                this.drawGrid();
            }
        });
    }

    /**
     * Add a connection from one hex to another
     */
    private addConnectionToHex(
        sourceTile: Tile,
        targetTile: Tile,
        targetName: string,
        direction: HexDirection
    ): void {
        if (!this.campaignMap) return;

        const sourceCoordinate = `${sourceTile.x},${sourceTile.y}`;
        const targetCoordinate = `${targetTile.x},${targetTile.y}`;

        if (!this.campaignMap.connections) {
            this.campaignMap.connections = [];
        }

        // Check if connection already exists
        const existingConnection = this.campaignMap.connections.find(
            (conn: any) => conn.fromCoordinate === sourceCoordinate && conn.toCoordinate === targetCoordinate
        );

        if (!existingConnection) {
            this.campaignMap.connections.push({
                id: `conn_${Date.now()}_${Math.random().toString(36).substr(2, 9)}`,
                fromCoordinate: sourceCoordinate,
                toCoordinate: targetCoordinate,
                toName: targetName || `Hex (${targetTile.x}, ${targetTile.y})`,
                type: 'path',
                travelTime: '1 hour',
                difficulty: 'easy',
                condition: 'good'
            });

            this.campaignMapChanged.emit(this.campaignMap);
        }
    }

    /**
     * Emit generation results from the dialog back to the parent
     */
    private emitGenerationResults(result: any): void {
        if (result.antlrText) {
            this.antlrGenerated.emit(result.antlrText);
        }
        if (result.generatedGridSuggestions) {
            this.gridSuggestionsAccepted.emit(result.generatedGridSuggestions);
        }
        if (result.generatedNpcs) {
            this.npcSelectionAccepted.emit(result.generatedNpcs);
        }
    }

    /**
     * Apply the hex location data from the editor to the tile and campaign map
     */
    private applyHexLocationData(tile: Tile, data: HexLocationData): void {
        // Update tile location
        tile.location = {
            x: tile.x,
            y: tile.y,
            name: data.environment.poiName || '',
            description: data.environment.poiDescription || '',
            type: data.environment.terrainType || 'plains'
        } as any;

        // Create campaign map if it doesn't exist yet
        if (!this.campaignMap) {
            this.campaignMap = this.createDefaultCampaignMap();
        }

        // Update campaign map
        if (this.campaignMap) {
            const coordinate = `${tile.x},${tile.y}`;

            // Update or create location entry
            if (!this.campaignMap.locations) {
                this.campaignMap.locations = [];
            }

            let location = this.campaignMap.locations.find(
                (l: any) => l.coordinate === coordinate
            );

            // Build the full location data object with all editor fields
            const locationEntry: any = {
                id: `loc_${tile.x}_${tile.y}`,
                coordinate: coordinate,
                name: data.environment.poiName || '',
                description: data.environment.poiDescription || '',
                type: data.environment.terrainType || 'plains',
                dangerLevel: data.environment.dangerLevel,
                controllingFaction: data.environment.controllingFaction,
                factionInfluence: data.environment.factionInfluence,
                linkedGridId: data.linkedGridId ?? location?.linkedGridId,
                // Persist rich location data
                climate: data.environment.climate,
                currentWeather: data.environment.currentWeather,
                season: data.environment.season,
                poiType: data.environment.poiType,
                antlrText: data.antlrText,
                dmNotes: data.dmNotes,
                playerNotes: data.playerNotes,
                npcs: data.npcs,
                resources: data.resources
            };

            if (location) {
                Object.assign(location, locationEntry);
            } else {
                this.campaignMap.locations.push(locationEntry);
            }

            // Update POIs
            if (!this.campaignMap.pointsOfInterest) {
                this.campaignMap.pointsOfInterest = [];
            }
            // Remove existing POIs at this coordinate
            this.campaignMap.pointsOfInterest = this.campaignMap.pointsOfInterest.filter(
                (poi: any) => poi.coordinate !== coordinate
            );
            // Add new POIs
            data.pointsOfInterest.forEach(poi => {
                this.campaignMap!.pointsOfInterest!.push({
                    id: poi.id || `poi_${Date.now()}_${Math.random().toString(36).substr(2, 9)}`,
                    coordinate: coordinate,
                    name: poi.name,
                    poiType: poi.type,
                    description: poi.description,
                    history: poi.description,
                    dangerRating: poi.dangerRating,
                    discoveryDC: poi.discoveryDC,
                    secrets: poi.secrets,
                    questHooks: poi.questHooks
                });
            });

            // Update connections
            if (!this.campaignMap.connections) {
                this.campaignMap.connections = [];
            }
            // Remove existing connections from this coordinate
            this.campaignMap.connections = this.campaignMap.connections.filter(
                (conn: any) => conn.fromCoordinate !== coordinate
            );
            // Add new connections
            data.connections.forEach(conn => {
                this.campaignMap!.connections!.push({
                    id: conn.id || `conn_${Date.now()}_${Math.random().toString(36).substr(2, 9)}`,
                    fromCoordinate: coordinate,
                    toCoordinate: conn.targetHexId,
                    toName: conn.targetName,
                    type: conn.type,
                    travelTime: conn.travelTime,
                    difficulty: conn.difficulty,
                    condition: conn.condition
                });
            });

            // Store events at the hex level
            if (!this.campaignMap.events) {
                this.campaignMap.events = [];
            }
            // Remove existing events at this coordinate
            this.campaignMap.events = this.campaignMap.events.filter(
                (e: any) => e.coordinate !== coordinate
            );
            // Add new events
            data.events.forEach(event => {
                this.campaignMap!.events!.push({
                    id: event.id || `event_${Date.now()}_${Math.random().toString(36).substr(2, 9)}`,
                    coordinate: coordinate,
                    name: event.name,
                    eventType: event.type,
                    trigger: event.trigger,
                    description: event.description,
                    effects: event.effects
                });
            });

            this.campaignMapChanged.emit(this.campaignMap);
        }

        // Save and redraw
        this.saveToServer();
        this.drawGrid();

        // Show feedback
        const locName = data.environment.poiName || `Hex (${tile.x}, ${tile.y})`;
        this.snackBar.open(`Location "${locName}" saved!`, 'Close', { duration: 3000 });
    }

    /**
     * Apply hex location data from an external source (e.g., agent-chat plot designer).
     * Finds or creates the tile at the given coordinates, applies the data, persists, and redraws.
     */
    public applyHexLocationDataExternal(x: number, y: number, data: any): void {
        let tile = this.hexGrid.getTileAt(x, y);
        if (!tile) {
            // Create a new tile if one doesn't exist at these coordinates
            tile = new Tile(x, y, {
                x, y,
                name: data.environment?.poiName || '',
                description: data.environment?.poiDescription || '',
                type: data.environment?.terrainType || 'plains'
            } as any);
            this.hexGrid.addTile(tile);
        }

        this.applyHexLocationData(tile, data);
        this.emitGenerationResults(data);
    }

    public toggleEditMode(): void {
        this.editMode = !this.editMode;
        this.drawGrid();
    }

    public async saveToServer(): Promise<void> {
        await this.saveCampaignMap();
    }

    private async saveCampaignMap(): Promise<void> {
        if (!this.campaignMap) {
            this.campaignMap = this.createDefaultCampaignMap();
        }

        this.updateCampaignMapFromGrid();

        // Attach current gameId for game scoping
        const gameId = this.gameId ?? this.hexHost?.getCurrentGameId?.() ?? null;
        if (gameId) {
            this.campaignMap.gameId = gameId;
        }

        const submittedMap = this.campaignMap;
        this.hexGridService.saveCampaignMap(submittedMap).subscribe(
            response => {
                // A late save must not assign the previous map's id/revision to a newly selected map.
                if (this.campaignMap !== submittedMap) return;
                if (response.success && response.data) {
                    // Only update server identities/revision; never rebase edits before success
                    // Don't replace the whole object to avoid triggering ngOnChanges
                    if (response.data.id) {
                        this.campaignMap!.id = response.data.id;
                    }
                    if (response.data.gameId) {
                        this.campaignMap!.gameId = response.data.gameId;
                    }
                    this.campaignMap!.boardRevision = response.data.boardRevision;
                }
            },
            error => {
                if (this.campaignMap !== submittedMap) return;
                console.error('Failed to save campaign map', error);
                this.snackBar.open(error?.status === 409
                    ? 'Map changed on the server. Reload and review before saving again.'
                    : 'Map was not saved. Check the connection and try again.', 'Close', { duration: 6000 });
            }
        );
    }

    public loadMap(id: number): void {
        // Load as campaign map
        this.loadCampaignMapById(id);
    }

    /**
     * Toggle the saved maps list panel
     */
    public toggleMapList(): void {
        this.showMapList = !this.showMapList;
        if (this.showMapList) {
            this.loadSavedMapsList();
        }
    }

    /**
     * Load the list of saved campaign maps
     */
    public loadSavedMapsList(): void {
        const gameId = this.gameId ?? this.hexHost?.getCurrentGameId?.() ?? null;
        this.hexGridService.listCampaignMaps(gameId || undefined).subscribe(
            response => {
                if (response.success && response.maps) {
                    this.savedMaps = response.maps;
                }
            },
            error => console.error('Failed to load saved maps', error)
        );
    }

    /**
     * Load a specific campaign map by ID
     */
    public loadCampaignMapById(id: number): void {
        this.hexGridService.loadCampaignMap(id).subscribe(
            response => {
                if (response.success && response.data) {
                    this.ngZone.run(() => {
                        this.campaignMap = response.data;
                                                this.loadFromCampaignMap(this.campaignMap!);
                        this.campaignMapChanged.emit(this.campaignMap);
                        this.showMapList = false;
                        this.cdr.detectChanges();
                    });
                }
            },
            error => console.error('Failed to load campaign map', error)
        );
    }

    /**
     * Load a hex location's linked tactical grid with all its metadata/NPCs.
     * Emits the loadLocation event so the parent (game-session) can load the
     * linked grid into the tactical view.
     */
    public loadLocationFromServer(tile: Tile): void {
        const clickEvent = this.buildHexClickEvent(tile);
        console.log('[HexGrid] Load location requested for', tile.x, tile.y,
            'linkedGridId:', clickEvent.linkedGridId);
        this.loadLocation.emit(clickEvent);
    }

    /**
     * Delete a hex tile from the grid and clean up all associated campaign map data
     */
    public deleteHex(tile: Tile): void {
        const extLoc = tile.location as ExtendedHexLocation;
        const locationName = extLoc?.name || `Hex (${tile.x}, ${tile.y})`;

        if (!confirm(`Are you sure you want to delete "${locationName}"?`)) {
            return;
        }

        const coordinate = `${tile.x},${tile.y}`;

        // Remove tile from hex grid model
        this.hexGrid.removeTile(tile.x, tile.y);

        // Clean up campaign map data for this coordinate
        if (this.campaignMap) {
            if (this.campaignMap.locations) {
                this.campaignMap.locations = this.campaignMap.locations.filter(
                    (l: any) => l.coordinate !== coordinate
                );
            }

            if (this.campaignMap.pointsOfInterest) {
                this.campaignMap.pointsOfInterest = this.campaignMap.pointsOfInterest.filter(
                    (poi: any) => poi.coordinate !== coordinate
                );
            }

            if (this.campaignMap.connections) {
                this.campaignMap.connections = this.campaignMap.connections.filter(
                    (conn: any) => conn.fromCoordinate !== coordinate && conn.toCoordinate !== coordinate
                );
            }

            if (this.campaignMap.events) {
                this.campaignMap.events = this.campaignMap.events.filter(
                    (e: any) => e.coordinate !== coordinate
                );
            }

            // Update the hex grid terrain array
            if (this.campaignMap.hexGrid && this.campaignMap.hexGrid[tile.y]) {
                if (tile.x < this.campaignMap.hexGrid[tile.y].length) {
                    this.campaignMap.hexGrid[tile.y][tile.x] = '?';
                }
            }

            this.campaignMapChanged.emit(this.campaignMap);
        }

        // Redraw and save
        this.drawGrid();
        this.saveCampaignMap();

        this.snackBar.open(`Deleted "${locationName}"`, 'Close', { duration: 3000 });
    }

    /**
     * Delete a saved campaign map
     */
    public deleteCampaignMap(id: number, event: Event): void {
        event.stopPropagation();
        if (confirm('Are you sure you want to delete this map?')) {
            this.hexGridService.deleteCampaignMap(id).subscribe(
                () => {
                    this.loadSavedMapsList();
                },
                error => console.error('Failed to delete campaign map', error)
            );
        }
    }

    /**
     * Link a tactical grid to a hex location
     */
    public linkGridToHex(x: number, y: number, gridId: number): void {
        if (!this.campaignMap) return;

        // Find or create the location entry
        if (!this.campaignMap.locations) {
            this.campaignMap.locations = [];
        }

        const coordinate = `${x},${y}`;
        let location = this.campaignMap.locations.find(
            (l: any) => l.coordinate === coordinate
        );

        if (location) {
            location.linkedGridId = gridId;
        } else {
            this.campaignMap.locations.push({
                id: `loc_${Date.now()}`,
                coordinate: coordinate,
                linkedGridId: gridId
            });
        }

        // Save the updated map
        this.saveCampaignMap();
        this.campaignMapChanged.emit(this.campaignMap);

        // Emit event for parent component
        const tile = this.hexGrid.getTileAt(x, y);
        if (tile) {
            const clickEvent = this.buildHexClickEvent(tile);
            this.linkGridRequested.emit(clickEvent);
        }
    }

    /**
     * Request to link current grid to a hex (emits event for parent)
     */
    public requestLinkCurrentGrid(): void {
        // Show selection mode for picking a hex
        alert('Click on a hex to link the current tactical grid to it.');
        // Parent component should handle this by listening to hexClicked events
        // and then calling linkGridToHex when appropriate
    }

    /**
     * Create a default campaign map object from the current grid state.
     * Called when saving/editing but no campaignMap exists yet.
     */
    private createDefaultCampaignMap(): HexCampaignMap {
        const tiles = this.hexGrid.getTiles();
        const maxX = Math.max(...tiles.map(t => t.x), 0) + 1;
        const maxY = Math.max(...tiles.map(t => t.y), 0) + 1;

        const grid: string[][] = [];
        for (let y = 0; y < maxY; y++) {
            const row: string[] = [];
            for (let x = 0; x < maxX; x++) {
                const tile = this.hexGrid.getTileAt(x, y);
                row.push(tile ? this.getTerrainCode(tile) : '?');
            }
            grid.push(row);
        }

        const map: HexCampaignMap = {
            header: {
                title: 'Campaign Map',
                created: new Date().toISOString(),
                campaign: 'Campaign'
            },
            mapDefinition: {
                coordinateSystem: 'offset-odd-r',
                width: maxX,
                height: maxY
            },
            hexGrid: grid,
            locations: [],
            pointsOfInterest: [],
            connections: [],
            blockers: [],
            events: [],
            encounters: [],
            regions: [],
            factions: []
        };

        // Attach gameId if available
        const gameId = this.gameId ?? this.hexHost?.getCurrentGameId?.() ?? null;
        if (gameId) {
            map.gameId = gameId;
        }

        console.log('[HexGrid] Created default campaign map');
        return map;
    }

    public loadFromCampaignMap(campaignMap: HexCampaignMap, retryCount: number = 0): void {
        console.log('[HexGrid] loadFromCampaignMap called, retry:', retryCount,
            'hexGrid:', campaignMap.hexGrid ? `${campaignMap.hexGrid.length} rows` : 'none',
            'locations:', campaignMap.locations ? campaignMap.locations.length : 0);
        this.campaignMap = campaignMap;

        // Ensure drawer is ready — create on-demand if needed
        if (!this.ensureDrawerReady()) {
            if (retryCount < 10) {
                console.warn(`[HexGrid] loadFromCampaignMap: drawer not ready, retry ${retryCount + 1}/10`);
                setTimeout(() => this.loadFromCampaignMap(campaignMap, retryCount + 1), 200);
            } else {
                console.error('[HexGrid] loadFromCampaignMap: gave up after 10 retries');
            }
            return;
        }

        this.hexGrid = new HexGrid();

        if (campaignMap.hexGrid && campaignMap.hexGrid.length > 0) {
            console.log(`[HexGrid] Processing hex grid: ${campaignMap.hexGrid[0]?.length || 0}x${campaignMap.hexGrid.length}`);
            campaignMap.hexGrid.forEach((row, y) => {
                if (!row) return;
                row.forEach((cell, x) => {
                    if (cell && cell !== '?') {
                        const tile = new Tile(x, y, {
                            x, y,
                            name: '',
                            description: '',
                            type: this.getTerrainName(cell)
                        } as any);
                        this.hexGrid.addTile(tile);
                    }
                });
            });
        }

        if (campaignMap.locations) {
            console.log(`[HexGrid] Processing ${campaignMap.locations.length} locations`,
                campaignMap.locations.map((l: any) => ({ coord: l.coordinate, linkedGridId: l.linkedGridId, name: l.name })));
            campaignMap.locations.forEach((loc: any) => {
                try {
                    if (!loc.coordinate) return;
                    const [x, y] = loc.coordinate.split(',').map(Number);
                    if (isNaN(x) || isNaN(y)) return;
                    const tile = this.hexGrid.getTileAt(x, y) || new Tile(x, y, {} as any);
                    // Carry all saved metadata onto tile.location, not just name/description/type
                    tile.location = {
                        x, y,
                        name: loc.name || '',
                        description: loc.description || '',
                        type: loc.type,
                        climate: loc.climate,
                        currentWeather: loc.currentWeather,
                        season: loc.season,
                        dangerLevel: loc.dangerLevel,
                        poiType: loc.poiType,
                        controllingFaction: loc.controllingFaction,
                        factionInfluence: loc.factionInfluence
                    } as any;
                    this.hexGrid.addTile(tile);
                } catch (e) {
                    console.warn('[HexGrid] Error processing location:', loc, e);
                }
            });
        }

        console.log(`[HexGrid] Total tiles loaded: ${this.hexGrid.getTiles().length}`);
        this.drawGrid();
        this.cdr.detectChanges();
    }

    private updateCampaignMapFromGrid(): void {
        if (!this.campaignMap) return;

        const tiles = this.hexGrid.getTiles();
        const maxX = Math.max(...tiles.map(t => t.x), 0) + 1;
        const maxY = Math.max(...tiles.map(t => t.y), 0) + 1;

        // Update hex grid terrain codes
        const grid: string[][] = [];
        for (let y = 0; y < maxY; y++) {
            const row: string[] = [];
            for (let x = 0; x < maxX; x++) {
                const tile = this.hexGrid.getTileAt(x, y);
                row.push(tile ? this.getTerrainCode(tile) : '?');
            }
            grid.push(row);
        }
        this.campaignMap.hexGrid = grid;

        // Build updated locations from tiles, preserving extra data from existing locations
        const existingLocations = new Map<string, any>();
        if (this.campaignMap.locations) {
            for (const loc of this.campaignMap.locations) {
                if (loc.coordinate) {
                    existingLocations.set(loc.coordinate, loc);
                }
            }
        }

        // Track which coordinates we've processed from tiles
        const processedCoords = new Set<string>();

        const tileLocations = tiles
            .filter(tile => tile.location)
            .map(tile => {
                const extLoc = tile.location as ExtendedHexLocation;
                const coord = `${tile.x},${tile.y}`;
                processedCoords.add(coord);
                const existing = existingLocations.get(coord) || {};
                return {
                    ...existing,
                    id: `loc_${tile.x}_${tile.y}`,
                    coordinate: coord,
                    name: tile.location!.name,
                    description: tile.location!.description || '',
                    type: extLoc.type || existing.type || 'location'
                };
            });

        // Preserve existing locations that have linkedGridId but no tile.location
        // (e.g., grids linked to hexes that only have terrain, no named location)
        const preservedLocations = Array.from(existingLocations.values())
            .filter(loc => loc.linkedGridId && !processedCoords.has(loc.coordinate));

        this.campaignMap.locations = [...tileLocations, ...preservedLocations];

        if (!this.campaignMap.mapDefinition) {
            this.campaignMap.mapDefinition = {};
        }
        this.campaignMap.mapDefinition.width = maxX;
        this.campaignMap.mapDefinition.height = maxY;

        // Note: connections, pointsOfInterest, events, encounters, weather,
        // resources, factions, regions, etc. are preserved as-is on campaignMap
        // since we only update hexGrid, locations, and mapDefinition above.
    }

    private updateCampaignMapGrid(): void {
        if (!this.campaignMap || !this.campaignMap.mapDefinition) return;

        const width = this.campaignMap.mapDefinition.width || 10;
        const height = this.campaignMap.mapDefinition.height || 10;

        const grid: string[][] = [];
        for (let y = 0; y < height; y++) {
            const row: string[] = [];
            for (let x = 0; x < width; x++) {
                const tile = this.hexGrid.getTileAt(x, y);
                row.push(tile ? this.getTerrainCode(tile) : '?');
            }
            grid.push(row);
        }
        this.campaignMap.hexGrid = grid;
    }

    private getTerrainCode(tile: Tile): string {
        const extLoc = tile.location as ExtendedHexLocation;
        if (!extLoc || !extLoc.type) return 'P';

        const typeMap: { [key: string]: string } = {
            'plains': 'P', 'grassland': 'P',
            'forest': 'F', 'woods': 'F',
            'mountain': 'M', 'mountains': 'M',
            'hills': 'H', 'hill': 'H',
            'desert': 'D',
            'swamp': 'S', 'marsh': 'S',
            'water': 'W', 'ocean': 'W', 'sea': 'W',
            'river': 'R',
            'tundra': 'T', 'ice': 'T',
            'jungle': 'J',
            'city': 'C', 'town': 'C',
            'village': 'V', 'settlement': 'V',
            'ruins': 'r', 'ruin': 'r',
            'dungeon': 'd',
            'special': 'X', 'poi': 'X',
            'road': '.', 'path': '.'
        };

        const type = extLoc.type.toLowerCase();
        return typeMap[type] || 'P';
    }

    private getTerrainName(code: string): string {
        const codeMap: { [key: string]: string } = {
            'P': 'plains',
            'F': 'forest',
            'M': 'mountain',
            'H': 'hills',
            'D': 'desert',
            'S': 'swamp',
            'W': 'water',
            'R': 'river',
            'T': 'tundra',
            'J': 'jungle',
            'C': 'city',
            'V': 'village',
            'r': 'ruins',
            'd': 'dungeon',
            'X': 'special',
            '.': 'road'
        };

        return codeMap[code] || 'unknown';
    }
}
