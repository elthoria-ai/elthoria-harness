import { Tile } from './Tile';
import { HexDirection, HexCoordinate } from './types';

export class HexGrid {
  private tileIdMap: Record<string, number> = {};
  private tiles: Tile[] = [];

  constructor() {
    this.initializeGrid();
  }

  private initializeGrid(): void {
    this.tileIdMap = {};
    this.tiles = [];
  }

  public getTiles(): Tile[] {
    return this.tiles;
  }

  public addTile(tile: Tile): void {
    if (!tile) {
      console.warn('Attempted to add null/undefined tile');
      return;
    }

    const key = `${tile.x},${tile.y}`;
    
    // Check if tile already exists at this position
    if (this.tileIdMap[key] !== undefined) {
      // Update existing tile
      const idx = this.tileIdMap[key];
      this.tiles[idx] = tile;
    } else {
      // Add new tile
      this.tiles.push(tile);
      this.tileIdMap[key] = this.tiles.length - 1;
    }
  }

  public getTileAt(x: number, y: number): Tile | undefined {
    if (x === undefined || y === undefined || isNaN(x) || isNaN(y)) {
      return undefined;
    }
    
    const idx = this.tileIdMap[`${x},${y}`];
    return idx !== undefined ? this.tiles[idx] : undefined;
  }

  public getNeighborCoordinate(center: HexCoordinate, direction: HexDirection): HexCoordinate {
    if (!center || center.x === undefined || center.y === undefined) {
      console.error('Invalid center coordinate', center);
      return { x: 0, y: 0 };
    }

    const { x, y } = center;
    
    // Offset-odd-r coordinate system (odd rows are offset to the right)
    const isOddRow = x % 2 !== 0;
    
    switch(direction) {
      case HexDirection.North:
        return { x, y: y - 1 };
      case HexDirection.NorthEast:
        return { x: x + 1, y: y - (isOddRow ? 0 : 1) };
      case HexDirection.SouthEast:
        return { x: x + 1, y: y + (isOddRow ? 1 : 0) };
      case HexDirection.South:
        return { x, y: y + 1 };
      case HexDirection.SouthWest:
        return { x: x - 1, y: y + (isOddRow ? 1 : 0) };
      case HexDirection.NorthWest:
        return { x: x - 1, y: y - (isOddRow ? 0 : 1) };
      default:
        console.error('Unknown direction:', direction);
        return { x, y };
    }
  }

  public getAvailableDirections(tile: Tile): HexDirection[] {
    if (!tile) {
      return [];
    }

    return Object.values(HexDirection).filter(direction => {
      const neighborCoord = this.getNeighborCoordinate({x: tile.x, y: tile.y}, direction);
      return !this.getTileAt(neighborCoord.x, neighborCoord.y);
    });
  }

  public clear(): void {
    this.initializeGrid();
  }

  public removeTile(x: number, y: number): boolean {
    const key = `${x},${y}`;
    const idx = this.tileIdMap[key];
    
    if (idx !== undefined) {
      this.tiles.splice(idx, 1);
      delete this.tileIdMap[key];
      
      // Rebuild the index map
      this.tileIdMap = {};
      this.tiles.forEach((tile, index) => {
        this.tileIdMap[`${tile.x},${tile.y}`] = index;
      });
      
      return true;
    }
    
    return false;
  }
}
