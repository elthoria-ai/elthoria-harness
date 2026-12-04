import { DomTileDrawer } from './dom-tile-drawer.js';
import { boardDirections, hexDimensions, neighborCoordinate } from './geometry.js';
import { BoardDirection, HexBoardIntent, HexBoardSnapshot, HexBoardTile, HexBoardViewOptions, HexDocumentPort, HexEditAction } from './types.js';

/** Validate the wire contract and copy primitives, never normalizing or mutating source coordinates. */
export function copyBoardSnapshot(snapshot: HexBoardSnapshot): HexBoardSnapshot {
  if (!snapshot || snapshot.schemaVersion !== 'elthoria.hex-board.v1'
    || !Number.isSafeInteger(snapshot.mapId)
    || (snapshot.campaignId !== null && !Number.isSafeInteger(snapshot.campaignId))
    || typeof snapshot.revision !== 'string' || typeof snapshot.title !== 'string'
    || !['odd-q', 'odd-r'].includes(snapshot.coordinateSystem) || !Array.isArray(snapshot.tiles)) {
    throw new TypeError('Invalid hex-board snapshot');
  }
  const coordinates = new Set<string>();
  const tiles = snapshot.tiles.map(tile => {
    if (!tile || !Number.isSafeInteger(tile.x) || !Number.isSafeInteger(tile.y)
      || tile.coordinate !== `${tile.x},${tile.y}` || coordinates.has(tile.coordinate)
      || typeof tile.terrain !== 'string' || (tile.name !== null && typeof tile.name !== 'string')) {
      throw new TypeError('Invalid or duplicate hex-board tile coordinate');
    }
    coordinates.add(tile.coordinate);
    return Object.freeze({ coordinate: tile.coordinate, x: tile.x, y: tile.y, terrain: tile.terrain, name: tile.name });
  });
  return Object.freeze({ schemaVersion: snapshot.schemaVersion, mapId: snapshot.mapId,
    campaignId: snapshot.campaignId, revision: snapshot.revision, title: snapshot.title,
    coordinateSystem: snapshot.coordinateSystem, tiles: Object.freeze(tiles) });
}

/** State-in/intent-out DOM controller. No transport, command execution or optimistic edits. */
export class HexBoardView {
  private readonly root: HTMLElement;
  private readonly heading: HTMLElement;
  private readonly board: HTMLElement;
  private snapshot: HexBoardSnapshot | null = null;
  private controls: boolean;
  private drawer: DomTileDrawer | null = null;
  private elements: HTMLElement[] = [];
  private readonly tiles = new Map<string, HexBoardTile>();
  private destroyed = false;
  private readonly document: HexDocumentPort;
  private readonly tileSize: number;

  constructor(container: HTMLElement, private readonly options: HexBoardViewOptions = {}) {
    this.document = options.document ?? container.ownerDocument;
    this.tileSize = options.tileSize ?? 45;
    hexDimensions(this.tileSize);
    this.controls = options.controls === true;
    this.root = this.document.createElement('section');
    this.root.className = 'hex-board-view';
    this.heading = this.document.createElement('h2');
    this.heading.className = 'hex-board-title';
    this.board = this.document.createElement('div');
    this.board.className = 'hex-board';
    this.board.style.position = 'relative';
    this.board.setAttribute('role', 'group');
    this.root.appendChild(this.heading);
    this.root.appendChild(this.board);
    this.board.addEventListener('click', this.click);
    this.board.addEventListener('dblclick', this.doubleClick);
    this.board.addEventListener('keydown', this.keyDown);
    container.appendChild(this.root);
  }

  setSnapshot(snapshot: HexBoardSnapshot | null): void {
    this.assertActive();
    this.snapshot = snapshot === null ? null : copyBoardSnapshot(snapshot);
    this.render();
  }

  setControls(enabled: boolean): void {
    this.assertActive();
    this.controls = enabled === true;
    this.render();
  }

  /** Idempotent. Removes all owned listeners and nodes, leaving host siblings intact. */
  destroy(): void {
    if (this.destroyed) return;
    this.destroyed = true;
    this.board.removeEventListener('click', this.click);
    this.board.removeEventListener('dblclick', this.doubleClick);
    this.board.removeEventListener('keydown', this.keyDown);
    this.clearTiles();
    this.root.remove();
    this.snapshot = null;
    this.drawer = null;
  }

  private assertActive(): void {
    if (this.destroyed) throw new Error('HexBoardView has been destroyed');
  }

  private clearTiles(): void {
    for (const element of this.elements) {
      this.drawer?.disposeTileElement(element);
      element.remove();
    }
    this.elements = [];
    this.tiles.clear();
  }

  private render(): void {
    this.clearTiles();
    const snapshot = this.snapshot;
    this.heading.textContent = snapshot?.title ?? '';
    this.board.setAttribute('aria-label', snapshot?.title || 'Hex board');
    this.board.style.width = '0px';
    this.board.style.height = '0px';
    if (!snapshot) return;
    this.drawer = new DomTileDrawer(this.board, this.tileSize, this.document, {
      controls: this.controls, coordinateSystem: snapshot.coordinateSystem
    });
    const viewTiles = snapshot.tiles.map(tile => ({ x: tile.x, y: tile.y,
      location: { type: tile.terrain, name: tile.name } }));
    const { width, height, bounds } = this.drawer.calculateGridDimensions(viewTiles);
    this.board.style.width = `${width}px`;
    this.board.style.height = `${height}px`;
    const occupied = new Set(snapshot.tiles.map(tile => tile.coordinate));
    snapshot.tiles.forEach((tile, index) => {
      const available = this.controls ? boardDirections(snapshot.coordinateSystem).filter(direction => {
        const neighbor = neighborCoordinate(tile, direction, snapshot.coordinateSystem);
        return !occupied.has(`${neighbor.x},${neighbor.y}`);
      }) : [];
      const element = this.drawer!.createTileElement(viewTiles[index], available, bounds);
      element.dataset['coordinate'] = tile.coordinate;
      element.tabIndex = 0;
      element.setAttribute('role', 'group');
      element.setAttribute('aria-label', `${tile.coordinate}: ${tile.name ?? tile.terrain}`);
      this.tiles.set(tile.coordinate, tile);
      this.elements.push(element);
      this.board.appendChild(element);
    });
  }

  private readonly click = (event: Event): void => { this.handle(event, 'select'); };
  private readonly doubleClick = (event: Event): void => { this.handle(event, 'explore'); };
  private readonly keyDown = (event: KeyboardEvent): void => {
    // Native buttons already generate click; do not turn Space/Enter into duplicate requests.
    if ((event.target as HTMLElement)?.tagName === 'BUTTON') return;
    if (event.key === 'Enter' || event.key === ' ') {
      event.preventDefault();
      this.handle(event, event.shiftKey ? 'explore' : 'select');
    }
  };

  private handle(event: Event, type: 'select' | 'explore'): void {
    const snapshot = this.snapshot;
    if (this.destroyed || !snapshot) return;
    let target = event.target as HTMLElement | null;
    let action: string | undefined;
    let direction: string | undefined;
    while (target && target !== this.board) {
      action ??= target.dataset?.['action'];
      direction ??= target.dataset?.['direction'];
      const tile = this.tiles.get(target.dataset?.['coordinate'] ?? '');
      if (tile) {
        const context = { mapId: snapshot.mapId, campaignId: snapshot.campaignId,
          revision: snapshot.revision, coordinate: tile.coordinate, x: tile.x, y: tile.y };
        let intent: HexBoardIntent;
        if (action) {
          if (!this.controls || type === 'explore') return;
          if (action === 'add') {
            if (!boardDirections(snapshot.coordinateSystem).includes(direction as BoardDirection)) return;
            const neighbor = neighborCoordinate(tile, direction as BoardDirection, snapshot.coordinateSystem);
            if (this.tiles.has(`${neighbor.x},${neighbor.y}`)) return;
            intent = { ...context, type: 'edit', action, direction: direction as BoardDirection };
          } else {
            if (!['edit', 'delete', 'load', 'plot'].includes(action)) return;
            intent = { ...context, type: 'edit', action: action as Exclude<HexEditAction, 'add'> };
          }
        } else {
          intent = { ...context, type };
        }
        this.options.onIntent?.(Object.freeze(intent));
        return;
      }
      target = target.parentElement;
    }
  }
}
