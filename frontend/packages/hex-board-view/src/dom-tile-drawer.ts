import { BoardDirection, DomTileDrawerOptions, HexDocumentPort, HexTileView } from './types.js';
import { getTileBounds, hexDimensions, tilePosition } from './geometry.js';

const TERRAIN: Readonly<Record<string, readonly [string, string]>> = {
  plains: ['#90ee90', 'P'], grassland: ['#90ee90', 'P'],
  forest: ['#228b22', 'F'], woods: ['#228b22', 'F'],
  mountain: ['#696969', 'M'], mountains: ['#696969', 'M'],
  hills: ['#8b7355', 'H'], hill: ['#8b7355', 'H'], desert: ['#f4a460', 'D'],
  swamp: ['#556b2f', 'S'], marsh: ['#556b2f', 'S'],
  water: ['#4682b4', 'W'], ocean: ['#4682b4', 'W'], sea: ['#4682b4', 'W'],
  river: ['#87ceeb', 'R'], tundra: ['#e0ffff', 'T'], ice: ['#e0ffff', 'T'],
  jungle: ['#006400', 'J'], city: ['#808080', 'C'], town: ['#808080', 'C'],
  village: ['#d2b48c', 'V'], settlement: ['#d2b48c', 'V'],
  ruins: ['#696969', 'r'], ruin: ['#696969', 'r'], dungeon: ['#2f4f4f', 'd'],
  special: ['#ff69b4', 'X'], poi: ['#ff69b4', 'X'], road: ['#a9a9a9', '.'], path: ['#a9a9a9', '.']
};

/** The campaign app's actual DOM renderer, independent of Angular and application models. */
export class DomTileDrawer {
  private readonly hexWidth: number;
  private readonly hexHeight: number;
  private readonly system;
  private readonly cleanups = new WeakMap<HTMLElement, () => void>();

  constructor(
    private readonly container: HTMLElement,
    private readonly tileSize: number,
    private readonly browserDocument: HexDocumentPort,
    private readonly options: DomTileDrawerOptions = {}
  ) {
    this.system = options.coordinateSystem ?? 'odd-q';
    const dimensions = hexDimensions(tileSize, this.system);
    this.hexWidth = dimensions.width;
    this.hexHeight = dimensions.height;
  }

  getTileBounds(tiles: readonly HexTileView[]) { return getTileBounds(tiles); }

  calculateGridDimensions(tiles: readonly HexTileView[]) {
    const bounds = this.getTileBounds(tiles);
    const columns = bounds.maxX - bounds.minX + 1;
    const rows = bounds.maxY - bounds.minY + 1;
    // Keep the original app's extra edge space; transpose the spacing for pointy-top.
    const width = this.system === 'odd-q'
      ? columns * this.hexWidth * 0.75 + this.hexWidth * 1.25
      : columns * this.hexWidth + this.hexWidth;
    const height = this.system === 'odd-q'
      ? rows * this.hexHeight + this.hexHeight
      : rows * this.hexHeight * 0.75 + this.hexHeight * 1.25;
    return { width, height, bounds };
  }

  createTileElement(tile: HexTileView, availableDirections: readonly BoardDirection[],
    bounds: { minX: number; minY: number }): HTMLElement {
    const wrapper = this.browserDocument.createElement('div');
    wrapper.className = 'hex-wrapper';
    const { left, top } = tilePosition(tile, bounds, this.tileSize, this.system);
    Object.assign(wrapper.style, {
      position: 'absolute', left: `${left}px`, top: `${top}px`,
      width: `${this.hexWidth}px`, height: `${this.hexHeight}px`, pointerEvents: 'auto'
    });

    const tileDiv = this.browserDocument.createElement('div');
    tileDiv.className = 'hex-tile';
    const location = tile.location;
    const terrain = location?.type?.toLowerCase() ?? '';
    const appearance = TERRAIN[terrain];
    Object.assign(tileDiv.style, {
      width: '100%', height: '100%', backgroundColor: appearance?.[0] ?? '#f0f0f0',
      clipPath: this.system === 'odd-q'
        ? 'polygon(25% 0%, 75% 0%, 100% 50%, 75% 100%, 25% 100%, 0% 50%)'
        : 'polygon(50% 0%, 100% 25%, 100% 75%, 50% 100%, 0% 75%, 0% 25%)',
      position: 'relative', display: 'flex', alignItems: 'center', justifyContent: 'center',
      cursor: 'pointer', transition: 'transform 0.2s ease, filter 0.2s ease'
    });
    // Terrain is user data, not an arbitrary DOM token or a CSS declaration.
    if (/^[a-z0-9_-]+$/.test(terrain)) tileDiv.classList.add(`terrain-${terrain}`);

    const buttons: HTMLElement[] = [];
    if (this.options.controls) {
      buttons.push(
        this.addButton(tileDiv, 'edit', '✏️', 'Edit Hex', { top: '6px', left: '50%', transform: 'translateX(-50%)' }),
        this.addButton(tileDiv, 'plot', '📖', 'Plot for This Hex', {
          top: '50%', right: '4%', transform: 'translateY(-50%)', background: 'rgba(200, 220, 255, 0.9)', border: '1px solid #7986cb'
        }),
        this.addButton(tileDiv, 'load', '📂', 'Load Location', { top: '50%', left: '4%', transform: 'translateY(-50%)' }),
        this.addButton(tileDiv, 'delete', '🗑️', 'Delete Hex', {
          bottom: '6px', left: '50%', transform: 'translateX(-50%)', background: 'rgba(255, 200, 200, 0.9)', border: '1px solid #e57373'
        })
      );
    }

    if (location) {
      const hasNamedLocation = Boolean(location.name && location.name.trim().length > 0);
      const displayLabel = hasNamedLocation
        ? location.name!.trim()
        : terrain ? terrain.charAt(0).toUpperCase() + terrain.slice(1) : '';
      if (displayLabel) {
        const nameLabel = this.browserDocument.createElement('div');
        nameLabel.className = hasNamedLocation ? 'hex-name hex-name-landmark' : 'hex-name';
        nameLabel.textContent = displayLabel;
        Object.assign(nameLabel.style, {
          position: 'absolute', top: '54%', left: '50%', transform: 'translate(-50%, -50%)',
          width: '82%', textAlign: 'center', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap',
          fontSize: hasNamedLocation ? '11px' : '10px',
          fontWeight: hasNamedLocation ? '700' : '600',
          color: hasNamedLocation ? '#ffffff' : '#111827',
          background: hasNamedLocation ? 'rgba(15, 23, 42, 0.78)' : 'rgba(255, 255, 255, 0.65)',
          borderRadius: '4px',
          zIndex: '5', padding: '1px 3px', pointerEvents: 'none'
        });
        tileDiv.appendChild(nameLabel);
      }
      if (terrain) {
        const terrainLabel = this.browserDocument.createElement('div');
        terrainLabel.className = 'hex-terrain';
        terrainLabel.textContent = appearance?.[1] ?? 'P';
        Object.assign(terrainLabel.style, {
          position: 'absolute', top: '10px', left: '50%', transform: 'translateX(-50%)',
          background: 'rgba(15, 23, 42, 0.72)', color: '#fff',
          padding: '1px 5px', borderRadius: '3px', fontSize: '9px', fontWeight: 'bold',
          fontFamily: '"Courier New", monospace', zIndex: '5', pointerEvents: 'none'
        });
        tileDiv.appendChild(terrainLabel);
      }
      tileDiv.title = location.description || `${displayLabel || 'Hex'} (${tile.x},${tile.y})`;
    }
    wrapper.appendChild(tileDiv);

    if (this.options.controls) {
      for (const direction of availableDirections) {
        const position = this.arrowPosition(direction);
        if (!position) continue;
        const arrow = this.browserDocument.createElement('button');
        arrow.type = 'button';
        arrow.className = `hex-arrow ${direction.toLowerCase()}`;
        arrow.textContent = '▲';
        arrow.title = `Add hex ${direction.toLowerCase()}`;
        arrow.setAttribute('aria-label', arrow.title);
        arrow.dataset['action'] = 'add';
        arrow.dataset['direction'] = direction;
        Object.assign(arrow.style, {
          position: 'absolute', ...position, width: '24px', height: '24px',
          background: 'rgba(33, 150, 243, 0.9)', color: '#fff', border: '1px solid #1976d2', borderRadius: '50%',
          cursor: 'pointer', fontSize: '12px', display: 'flex', alignItems: 'center', justifyContent: 'center',
          zIndex: '8', opacity: '0', transition: 'opacity 0.2s', padding: '0', lineHeight: '1'
        });
        wrapper.appendChild(arrow);
        buttons.push(arrow);
      }
      const show = () => buttons.forEach(button => { button.style.opacity = '1'; });
      const hide = () => buttons.forEach(button => { button.style.opacity = '0'; });
      wrapper.addEventListener('mouseenter', show);
      wrapper.addEventListener('mouseleave', hide);
      wrapper.addEventListener('focusin', show);
      wrapper.addEventListener('focusout', hide);
      this.cleanups.set(wrapper, () => {
        wrapper.removeEventListener('mouseenter', show);
        wrapper.removeEventListener('mouseleave', hide);
        wrapper.removeEventListener('focusin', show);
        wrapper.removeEventListener('focusout', hide);
      });
    }
    return wrapper;
  }

  /** Hosts removing individual low-level tiles can explicitly release their hover listeners. */
  disposeTileElement(element: HTMLElement): void {
    this.cleanups.get(element)?.();
    this.cleanups.delete(element);
  }

  private addButton(parent: HTMLElement, action: string, label: string, title: string,
    position: Partial<CSSStyleDeclaration>): HTMLButtonElement {
    const button = this.browserDocument.createElement('button');
    button.type = 'button';
    button.className = `${action}-button`;
    button.textContent = label;
    button.title = title;
    button.setAttribute('aria-label', title);
    button.dataset['action'] = action;
    Object.assign(button.style, {
      position: 'absolute', zIndex: '10', cursor: 'pointer', background: 'rgba(255, 255, 255, 0.9)',
      border: '1px solid #ccc', padding: '2px 6px', borderRadius: '4px', fontSize: '12px',
      lineHeight: '1', opacity: '0', transition: 'opacity 0.2s', ...position
    });
    parent.appendChild(button);
    return button;
  }

  private arrowPosition(direction: BoardDirection): Partial<CSSStyleDeclaration> | undefined {
    if (this.system === 'odd-r') {
      const pointy: Partial<Record<BoardDirection, [string, string, number]>> = {
        NORTHEAST: ['12.5%', '75%', 60], EAST: ['50%', '100%', 90],
        SOUTHEAST: ['87.5%', '75%', 120], SOUTHWEST: ['87.5%', '25%', 240],
        WEST: ['50%', '0%', 270], NORTHWEST: ['12.5%', '25%', 300]
      };
      const point = pointy[direction];
      return point && { top: `calc(${point[0]} - 12px)`, left: `calc(${point[1]} - 12px)`, transform: `rotate(${point[2]}deg)` };
    }
    const flat: Partial<Record<BoardDirection, Partial<CSSStyleDeclaration>>> = {
      NORTH: { top: '-12px', left: '50%', transform: 'translateX(-50%)' },
      NORTHEAST: { top: `${this.hexHeight * 0.25 - 12}px`, left: 'calc(87.5% - 12px)', transform: 'rotate(60deg)' },
      SOUTHEAST: { top: `${this.hexHeight * 0.75 - 12}px`, left: 'calc(87.5% - 12px)', transform: 'rotate(120deg)' },
      SOUTH: { top: 'calc(100% - 12px)', left: '50%', transform: 'translateX(-50%) rotate(180deg)' },
      SOUTHWEST: { top: `${this.hexHeight * 0.75 - 12}px`, left: 'calc(12.5% - 12px)', transform: 'rotate(240deg)' },
      NORTHWEST: { top: `${this.hexHeight * 0.25 - 12}px`, left: 'calc(12.5% - 12px)', transform: 'rotate(300deg)' }
    };
    return flat[direction];
  }
}
