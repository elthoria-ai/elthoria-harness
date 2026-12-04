import { BoardDirection, CoordinateSystem, HexCoordinate, HexDirection } from './types.js';

export interface HexBounds { minX: number; maxX: number; minY: number; maxY: number; }
export function getTileBounds(tiles: readonly HexCoordinate[]): HexBounds {
  if (!tiles.length) return { minX: 0, maxX: 0, minY: 0, maxY: 0 };
  return tiles.reduce((bounds, tile) => ({
    minX: Math.min(bounds.minX, tile.x), maxX: Math.max(bounds.maxX, tile.x),
    minY: Math.min(bounds.minY, tile.y), maxY: Math.max(bounds.maxY, tile.y)
  }), { minX: tiles[0].x, maxX: tiles[0].x, minY: tiles[0].y, maxY: tiles[0].y });
}

/** Legacy ratio intentionally retained to preserve the campaign map's default appearance. */
export function hexDimensions(tileSize: number, system: CoordinateSystem = 'odd-q') {
  if (!Number.isFinite(tileSize) || tileSize <= 0) throw new RangeError('tileSize must be positive and finite');
  return system === 'odd-q'
    ? { width: tileSize * 2, height: tileSize * 2 * 0.866 }
    : { width: tileSize * 2 * 0.866, height: tileSize * 2 };
}

export function tilePosition(tile: HexCoordinate, bounds: Pick<HexBounds, 'minX' | 'minY'>,
  tileSize: number, system: CoordinateSystem = 'odd-q') {
  const { width, height } = hexDimensions(tileSize, system);
  return system === 'odd-q' ? {
    left: (tile.x - bounds.minX) * width * 0.75,
    top: (tile.y - bounds.minY) * height + (tile.x % 2 !== 0 ? height * 0.5 : 0)
  } : {
    left: (tile.x - bounds.minX) * width + (tile.y % 2 !== 0 ? width * 0.5 : 0),
    top: (tile.y - bounds.minY) * height * 0.75
  };
}

export function boardDirections(system: CoordinateSystem): readonly BoardDirection[] {
  return system === 'odd-q' ? Object.values(HexDirection) : [
    HexDirection.NorthEast, 'EAST', HexDirection.SouthEast,
    HexDirection.SouthWest, 'WEST', HexDirection.NorthWest
  ];
}

/** Offset neighbors use source-coordinate parity, including negative odd coordinates. */
export function neighborCoordinate(center: HexCoordinate, direction: BoardDirection,
  system: CoordinateSystem = 'odd-q'): HexCoordinate {
  const { x, y } = center;
  if (system === 'odd-q') {
    const odd = x % 2 !== 0;
    switch (direction) {
      case HexDirection.North: return { x, y: y - 1 };
      case HexDirection.NorthEast: return { x: x + 1, y: y - (odd ? 0 : 1) };
      case HexDirection.SouthEast: return { x: x + 1, y: y + (odd ? 1 : 0) };
      case HexDirection.South: return { x, y: y + 1 };
      case HexDirection.SouthWest: return { x: x - 1, y: y + (odd ? 1 : 0) };
      case HexDirection.NorthWest: return { x: x - 1, y: y - (odd ? 0 : 1) };
    }
  } else {
    const odd = y % 2 !== 0;
    switch (direction) {
      case 'EAST': return { x: x + 1, y };
      case 'WEST': return { x: x - 1, y };
      case HexDirection.NorthEast: return { x: x + (odd ? 1 : 0), y: y - 1 };
      case HexDirection.NorthWest: return { x: x - (odd ? 0 : 1), y: y - 1 };
      case HexDirection.SouthEast: return { x: x + (odd ? 1 : 0), y: y + 1 };
      case HexDirection.SouthWest: return { x: x - (odd ? 0 : 1), y: y + 1 };
    }
  }
  throw new RangeError(`Direction ${direction} is not valid for ${system}`);
}
