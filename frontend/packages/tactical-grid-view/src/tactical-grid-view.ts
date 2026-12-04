import { TacticalGridController, type Position, type TacticalGridIntent, type TacticalSubject } from '@elthoria/tactical-grid';
import { TacticalPresentationModel } from './presentation.js';
import { createTacticalRenderState, type TacticalDisplayItem, type TacticalGridRenderState } from './types.js';

export interface TacticalGridViewOptions {
  readonly onIntent?: (intent: TacticalGridIntent) => void;
  readonly onError?: (message: string) => void;
}

const STYLE_ID = 'elthoria-tactical-grid-view-styles';
const BOARD_CSS = `
.elthoria-tg-root .grid-container { display: inline-block; position: relative; }
.elthoria-tg-root .grid-wrapper { position: relative; user-select: none; background: #1e242c; }
.elthoria-tg-root .grid-cell { position: absolute; border: 1px solid rgba(255,255,255,0.14); display: flex; align-items: center; justify-content: center; cursor: pointer; font-family: ui-monospace, monospace; background: #d6cfc2; color: #1c1917; }
.elthoria-tg-root .grid-wrapper.no-grid-lines .grid-cell { border-color: transparent; }
.elthoria-tg-root .grid-cell.wall { background: #3b4252; cursor: default; }
.elthoria-tg-root .grid-cell.water, .elthoria-tg-root .grid-cell.swamp-water { background: #4682b4; }
.elthoria-tg-root .grid-cell.deep-water { background: #1e3a8a; }
.elthoria-tg-root .grid-cell.grass, .elthoria-tg-root .grid-cell.dense-grass { background: #6b8e23; }
.elthoria-tg-root .grid-cell.wooden { background: #9c7a54; }
.elthoria-tg-root .grid-cell.rubble, .elthoria-tg-root .grid-cell.chasm, .elthoria-tg-root .grid-cell.chasm-terrain { background: #52525b; }
.elthoria-tg-root .grid-cell.door, .elthoria-tg-root .grid-cell.bridge { background: #b45309; }
.elthoria-tg-root .grid-cell.lava { background: #dc2626; }
.elthoria-tg-root .grid-cell.ice, .elthoria-tg-root .grid-cell.snow { background: #bae6fd; }
.elthoria-tg-root .grid-cell.sand, .elthoria-tg-root .grid-cell.dune { background: #e7c98f; }
.elthoria-tg-root .grid-cell.selected { outline: 2px solid #2563eb; z-index: 40; }
.elthoria-tg-root .grid-cell.movement-range { box-shadow: inset 0 0 0 2px rgba(37, 99, 235, 0.75); }
.elthoria-tg-root .grid-cell.fog-of-war-hidden { background: #0f172a; opacity: var(--fog-opacity, 1); cursor: default; }
.elthoria-tg-root .grid-cell.marker-drop-zone { outline: 2px solid #16a34a; background: rgba(22, 163, 74, 0.35); z-index: 50; }
.elthoria-tg-root .grid-cell.marker-invalid-drop { outline: 2px solid #dc2626; background: rgba(220, 38, 38, 0.35); z-index: 50; }
.elthoria-tg-root .coordinates { position: absolute; top: 1px; left: 2px; font-size: 8px; line-height: 1; opacity: 0.65; pointer-events: none; }
.elthoria-tg-root .markers-container { position: relative; width: 100%; height: 100%; display: flex; align-items: center; justify-content: center; }
.elthoria-tg-root .marker { width: 78%; height: 78%; border-radius: 50%; display: flex; align-items: center; justify-content: center; color: #fff; font-size: 13px; font-weight: 700; cursor: grab; box-shadow: 0 1px 3px rgba(0,0,0,0.45); position: relative; }
.elthoria-tg-root .marker.dragging { opacity: 0.45; cursor: grabbing; }
.elthoria-tg-root .marker.highlighted { outline: 2px solid #f9a826; }
.elthoria-tg-root .marker.dimmed { opacity: 0.3; }
.elthoria-tg-root .marker-image { width: 100%; height: 100%; object-fit: cover; border-radius: 50%; pointer-events: none; }
`;

function ensureStyles(doc: Document): void {
  if (!doc.head || doc.getElementById(STYLE_ID)) return;
  const style = doc.createElement('style');
  style.id = STYLE_ID;
  style.textContent = BOARD_CSS;
  doc.head.appendChild(style);
}

/** Framework-neutral DOM tactical grid renderer. Zero Angular runtime; strict createElement/textContent DOM. */
export class TacticalGridView {
  private readonly root: HTMLElement;
  private readonly controller = new TacticalGridController();
  private model: TacticalPresentationModel | null = null;
  private error = '';
  private destroyed = false;
  private cleanup: Array<() => void> = [];
  private timer: ReturnType<typeof setTimeout> | null = null;
  private timerCleanup: Array<() => void> = [];
  private from: Position | null = null;
  private dropPosition: Position | null = null;
  private suppressClickUntil = 0;
  private readonly focus = new Set<string>();
  private readonly cells = new Map<string, HTMLElement>();

  constructor(private readonly host: HTMLElement, private readonly options: TacticalGridViewOptions = {}) {
    const doc = host.ownerDocument;
    ensureStyles(doc);
    this.root = doc.createElement('div');
    this.root.className = 'elthoria-tg-root';
    host.appendChild(this.root);
  }

  get state(): TacticalGridRenderState | null { return this.model?.state ?? null; }

  setState(value: TacticalGridRenderState | null): void {
    this.cancelDrag();
    this.cancelTimer();
    this.focus.clear();
    this.suppressClickUntil = 0;
    this.model = null;
    this.controller.setContext(null);
    this.error = '';
    if (!value || this.destroyed) { this.render(); return; }
    try {
      if (value.schemaVersion !== 'elthoria.tactical-render.v1') throw new TypeError('Invalid tactical render schema');
      const state = createTacticalRenderState({
        grid: value.grid, revision: value.context.revision, layout: value.context.layout,
        mode: value.mode, cellSize: value.cellSize, presentation: value.presentation
      });
      if (value.context.gridId !== state.grid.id || value.context.width !== state.grid.width || value.context.height !== state.grid.height) {
        throw new TypeError('Mismatched tactical render context');
      }
      this.model = new TacticalPresentationModel(state);
      this.controller.setContext(state.context);
    } catch (error) {
      this.error = error instanceof Error ? error.message : 'Invalid tactical render state';
      this.options.onError?.(this.error);
    }
    this.render();
  }

  destroy(): void {
    if (this.destroyed) return;
    this.destroyed = true;
    this.cancelDrag();
    this.cancelTimer();
    this.controller.setContext(null);
    this.model = null;
    this.cells.clear();
    this.root.remove();
  }

  private valid(x: number, y: number): boolean {
    const v = this.model;
    return !!v && Number.isSafeInteger(x) && Number.isSafeInteger(y) && x >= 0 && y >= 0
      && x < v.grid.width && y < v.grid.height && v.isCellVisible(x, y);
  }

  private isMarkerHighlighted(marker: TacticalDisplayItem): boolean {
    return !!marker.id && (this.focus.size ? this.focus.has(marker.id) : this.model!.isMarkerHighlighted(marker));
  }

  private get hasHighlights(): boolean {
    return this.focus.size > 0 || !!this.model?.highlighted.size;
  }

  private shouldShowMarker(marker: TacticalDisplayItem): boolean {
    return !this.model?.p.showOnlyHighlighted || !this.hasHighlights || this.isMarkerHighlighted(marker);
  }

  private preview(x: number, y: number): TacticalGridIntent | null {
    if (this.state?.mode !== 'controlled' || !this.valid(x, y) || this.model?.cell(x, y) === '#') return null;
    try { return this.controller.previewDrop({ x, y }); } catch { return null; }
  }

  private updateDropHighlights(): void {
    for (const [key, node] of this.cells) {
      const [x, y] = key.split(',').map(Number);
      const valid = this.dropPosition?.x === x && this.dropPosition?.y === y && !!this.preview(x, y);
      const invalid = !!this.from && this.dropPosition?.x === x && this.dropPosition?.y === y && !this.preview(x, y);
      node.classList.toggle('marker-drop-zone', valid);
      node.classList.toggle('marker-invalid-drop', invalid);
    }
  }

  private hit(x: number, y: number): Position | null {
    const doc = this.host.ownerDocument;
    const node = doc.elementFromPoint?.(x, y)?.closest?.<HTMLElement>('.grid-cell[data-x][data-y]');
    if (!node || !this.root.contains(node)) return null;
    const position = { x: Number(node.dataset['x']), y: Number(node.dataset['y']) };
    return this.valid(position.x, position.y) ? position : null;
  }

  private begin(event: MouseEvent, subject: TacticalSubject, x: number, y: number): void {
    this.cancelDrag();
    if (this.destroyed || this.model?.isMobile || this.state?.mode !== 'controlled' || !this.valid(x, y) || this.model?.cell(x, y) === '#') return;
    event.preventDefault();
    try {
      if (!this.controller.beginDrag(subject, { x, y })) return;
      this.from = { x, y };
      const doc = this.host.ownerDocument;
      const listen = (target: EventTarget, type: string, fn: EventListener) => {
        target.addEventListener(type, fn);
        this.cleanup.push(() => target.removeEventListener(type, fn));
      };
      listen(doc, 'mousemove', ((e: MouseEvent) => {
        this.dropPosition = this.hit(e.clientX, e.clientY);
        this.updateDropHighlights();
      }) as EventListener);
      listen(doc, 'mouseup', ((e: MouseEvent) => {
        const p = this.hit(e.clientX, e.clientY);
        try {
          if (p && this.preview(p.x, p.y)) {
            const intent = this.controller.drop(p);
            if (intent) {
              this.suppressClickUntil = Date.now() + 50;
              this.options.onIntent?.(intent);
            }
          }
        } finally {
          this.cancelDrag();
          this.updateDropHighlights();
        }
      }) as EventListener);
      listen(doc, 'keydown', ((e: KeyboardEvent) => {
        if (e.key === 'Escape') { this.cancelDrag(); this.updateDropHighlights(); }
      }) as EventListener);
      listen(doc, 'visibilitychange', () => { this.cancelDrag(); this.cancelTimer(); this.updateDropHighlights(); });
      if (doc.defaultView) {
        listen(doc.defaultView, 'blur', () => { this.cancelDrag(); this.cancelTimer(); this.updateDropHighlights(); });
      }
      this.updateDropHighlights();
    } catch (error) {
      this.cancelDrag();
      this.options.onError?.(error instanceof Error ? error.message : 'Invalid drag source');
    }
  }

  private cancelDrag(): void {
    this.controller.cancelDrag();
    this.from = null;
    this.dropPosition = null;
    this.cleanup.splice(0).forEach(remove => remove());
  }

  private cancelTimer(): void {
    if (this.timer !== null) clearTimeout(this.timer);
    this.timer = null;
    this.timerCleanup.splice(0).forEach(remove => remove());
  }

  private render(): void {
    const doc = this.host.ownerDocument;
    this.root.replaceChildren();
    this.cells.clear();
    if (this.error) {
      const alert = doc.createElement('p');
      alert.setAttribute('role', 'alert');
      alert.textContent = this.error;
      this.root.appendChild(alert);
    }
    const v = this.model;
    if (!v) return;

    const container = doc.createElement('div');
    container.className = 'grid-container' + (v.backgroundImageUrl ? ' has-background-image' : '');
    const wrapper = doc.createElement('div');
    wrapper.className = 'grid-wrapper controlled-grid'
      + (v.isHexGrid ? ' hex-grid' : '')
      + (v.gridType === 'hex-pointy' ? ' hex-pointy' : '')
      + (v.gridType === 'hex-flat' ? ' hex-flat' : '')
      + (!v.showGridLines ? ' no-grid-lines' : '');
    for (const [prop, val] of Object.entries(v.getGridWrapperStyle())) wrapper.style.setProperty(prop, val);

    for (let y = 0; y < v.rows.length; y++) {
      const row = v.rows[y];
      const rowEl = doc.createElement('div');
      rowEl.className = 'grid-row' + (v.isHexGrid ? ' hex-row' : '');
      for (let x = 0; x < row.length; x++) {
        const cellEl = doc.createElement('div');
        cellEl.className = v.getGridCellClasses(x, y);
        cellEl.dataset['x'] = String(x);
        cellEl.dataset['y'] = String(y);
        cellEl.title = v.getCellTitle(x, y);
        for (const [prop, val] of Object.entries(v.getFogOfWarStyle(x, y))) cellEl.style.setProperty(prop, val);

        cellEl.addEventListener('click', () => {
          if (this.destroyed || !this.valid(x, y)) return;
          if (Date.now() < this.suppressClickUntil) { this.suppressClickUntil = 0; return; }
          const intent = this.controller.request({
            type: this.state?.mode === 'controlled' && v.isAccessPoint(x, y) ? 'explore' : 'select',
            position: { x, y }
          });
          if (intent) this.options.onIntent?.(intent);
        });

        if (v.showCoordinates && (!v.fogOfWarEnabled || v.isCellVisible(x, y) || v.clickMode === 'trap-secret')) {
          const coord = doc.createElement('div');
          coord.className = 'coordinates';
          coord.textContent = `${x},${y}`;
          cellEl.appendChild(coord);
        }

        const contentEl = doc.createElement('div');
        contentEl.className = 'cell-content';
        contentEl.title = v.getCellDetailedInfo(x, y);
        contentEl.textContent = v.getCellContent(x, y);
        cellEl.appendChild(contentEl);

        if (v.hasMarker(x, y) && (!v.fogOfWarEnabled || v.isCellVisible(x, y))) {
          const markersWrap = doc.createElement('div');
          markersWrap.className = 'markers-container';
          const markers = v.getMarkersAt(x, y);
          markers.forEach((marker, i) => {
            if (!this.shouldShowMarker(marker)) return;
            const mEl = doc.createElement('div');
            mEl.className = 'marker'
              + (i > 0 ? ' stacked' : '')
              + (v.isMobile ? ' mobile-marker' : '')
              + (this.isMarkerHighlighted(marker) ? ' highlighted' : '')
              + (this.hasHighlights && !this.isMarkerHighlighted(marker) ? ' dimmed' : '')
              + (v.hasMarkerImage(marker) ? ' has-image' : '');
            mEl.style.backgroundColor = v.hasMarkerImage(marker) ? 'transparent' : (marker.color ?? '#8B0000');
            mEl.style.zIndex = String(marker.zIndex ?? (100 + i));
            if (marker.id) mEl.dataset['markerId'] = marker.id;
            if (v.hasMarkerImage(marker)) {
              const img = doc.createElement('img');
              img.src = v.getMarkerImageUrl(marker) ?? '';
              img.className = 'marker-image';
              img.alt = marker.label || marker.type || '';
              mEl.appendChild(img);
            } else {
              const span = doc.createElement('span');
              span.textContent = marker.symbol ?? '';
              mEl.appendChild(span);
            }
            mEl.addEventListener('mousedown', (event: MouseEvent) => {
              if (event.button !== 0) return;
              event.stopPropagation();
              if (!v.getMarkersAt(x, y).includes(marker) || !this.shouldShowMarker(marker)) return;
              this.begin(event, { kind: 'marker', id: marker.id ?? null }, x, y);
            });
            mEl.addEventListener('contextmenu', (event: Event) => {
              event.preventDefault();
              event.stopPropagation();
              if (!marker.id) return;
              this.focus.has(marker.id) ? this.focus.delete(marker.id) : this.focus.add(marker.id);
              this.render();
            });
            markersWrap.appendChild(mEl);
          });
          cellEl.appendChild(markersWrap);
        } else {
          const contentMarker = v.getContentAsMarker(x, y);
          if (contentMarker && (!v.fogOfWarEnabled || v.isCellVisible(x, y))) {
            const cmEl = doc.createElement('div');
            cmEl.className = 'marker content-marker' + (v.isMobile ? ' mobile-marker' : '');
            cmEl.style.backgroundColor = contentMarker.color;
            cmEl.textContent = contentMarker.symbol;
            if (!v.isMobile) {
              cmEl.addEventListener('mousedown', (event: MouseEvent) => {
                if (event.button !== 0) return;
                event.stopPropagation();
                this.begin(event, v.subject(contentMarker.type, x, y), x, y);
              });
            }
            cellEl.appendChild(cmEl);
          }
        }

        this.cells.set(`${x},${y}`, cellEl);
        rowEl.appendChild(cellEl);
      }
      wrapper.appendChild(rowEl);
    }

    container.appendChild(wrapper);
    this.root.appendChild(container);
  }
}
