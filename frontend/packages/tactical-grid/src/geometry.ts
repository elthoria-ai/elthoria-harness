/** Integer offset coordinates: x is the column, y is the row. */
export interface Position { x: number; y: number; }
export type GridType = 'square' | 'hex-pointy' | 'hex-flat';
export type OffsetType = 'odd-q' | 'even-q' | 'odd-r' | 'even-r';
export interface TacticalLayout { gridType: GridType; offsetType?: OffsetType; }
export interface CellGeometry { left: number; top: number; width: number; height: number; clipPath: string; }
export interface GridDimensions { width: number; height: number; }

interface Axial { q: bigint; r: bigint; }
const HEX_DIRECTIONS: readonly Axial[] = [
  { q: 1n, r: 0n }, { q: 1n, r: -1n }, { q: 0n, r: -1n },
  { q: -1n, r: 0n }, { q: -1n, r: 1n }, { q: 0n, r: 1n }
];
const POINTY_CLIP = 'polygon(50% 0%, 100% 25%, 100% 75%, 50% 100%, 0% 75%, 0% 25%)';
const FLAT_CLIP = 'polygon(25% 0%, 75% 0%, 100% 50%, 75% 100%, 25% 100%, 0% 50%)';
const SQUARE_CLIP = 'polygon(0% 0%, 100% 0%, 100% 100%, 0% 100%)';

/** Pointy hexes use row offsets; flat hexes use column offsets. */
export function normalizeLayout(layout: TacticalLayout): TacticalLayout {
  if (!layout || typeof layout !== 'object') throw new TypeError('layout must be an object');
  const { gridType, offsetType } = layout;
  if (gridType === 'square') {
    if (offsetType !== undefined) throw new RangeError('square grids do not use offsets');
    return { gridType };
  }
  if (gridType === 'hex-pointy') {
    if (offsetType !== undefined && offsetType !== 'odd-r' && offsetType !== 'even-r') {
      throw new RangeError('pointy hexes require odd-r or even-r offsets');
    }
    return { gridType, offsetType: offsetType ?? 'odd-r' };
  }
  if (gridType === 'hex-flat') {
    if (offsetType !== undefined && offsetType !== 'odd-q' && offsetType !== 'even-q') {
      throw new RangeError('flat hexes require odd-q or even-q offsets');
    }
    return { gridType, offsetType: offsetType ?? 'odd-q' };
  }
  throw new RangeError('unsupported grid type');
}

function integer(value: number, name: string): void {
  if (!Number.isSafeInteger(value)) throw new RangeError(`${name} must be a safe integer`);
}
function position(value: Position): void {
  if (!value || typeof value !== 'object') throw new TypeError('position must be an object');
  integer(value.x, 'position.x');
  integer(value.y, 'position.y');
}
function safeNumber(value: bigint): number {
  const result = Number(value);
  integer(result, 'result');
  return result;
}
function abs(value: bigint): bigint { return value < 0n ? -value : value; }
function parity(value: bigint): bigint { return (value % 2n + 2n) % 2n; }
function evenOffset(offset: OffsetType): boolean { return offset === 'even-q' || offset === 'even-r'; }
function rowOffset(offset: OffsetType): boolean { return offset === 'odd-r' || offset === 'even-r'; }
function offsetShift(index: bigint, offset: OffsetType): bigint {
  return (index + (evenOffset(offset) ? parity(index) : -parity(index))) / 2n;
}
function toAxial(pos: Position, offset: OffsetType): Axial {
  const x = BigInt(pos.x), y = BigInt(pos.y);
  return rowOffset(offset) ? { q: x - offsetShift(y, offset), r: y }
    : { q: x, r: y - offsetShift(x, offset) };
}
function fromAxial(pos: Axial, offset: OffsetType): Position {
  return rowOffset(offset)
    ? { x: safeNumber(pos.q + offsetShift(pos.r, offset)), y: safeNumber(pos.r) }
    : { x: safeNumber(pos.q), y: safeNumber(pos.r + offsetShift(pos.q, offset)) };
}
function hexOffset(layout: TacticalLayout): OffsetType {
  return layout.offsetType!;
}
function distance(from: Position, to: Position, layout: TacticalLayout): bigint {
  if (layout.gridType === 'square') {
    return abs(BigInt(from.x) - BigInt(to.x)) + abs(BigInt(from.y) - BigInt(to.y));
  }
  const a = toAxial(from, hexOffset(layout)), b = toAxial(to, hexOffset(layout));
  const dq = a.q - b.q, dr = a.r - b.r;
  const differences = [abs(dq), abs(dr), abs(dq + dr)];
  return differences.reduce((largest, value) => value > largest ? value : largest, 0n);
}

/** Four cardinal square neighbors or six edge-sharing hex neighbors. */
export function getNeighbors(pos: Position, gridType: GridType = 'square', offsetType?: OffsetType): Position[] {
  position(pos);
  const layout = normalizeLayout({ gridType, offsetType });
  if (layout.gridType === 'square') {
    const x = BigInt(pos.x), y = BigInt(pos.y);
    return [
      { x: safeNumber(x - 1n), y: pos.y }, { x: safeNumber(x + 1n), y: pos.y },
      { x: pos.x, y: safeNumber(y - 1n) }, { x: pos.x, y: safeNumber(y + 1n) }
    ];
  }
  const offset = hexOffset(layout), center = toAxial(pos, offset);
  return HEX_DIRECTIONS.map(delta => fromAxial({ q: center.q + delta.q, r: center.r + delta.r }, offset));
}

/** Unobstructed graph distance, not a movement-cost or visibility rule. */
export function getDistance(from: Position, to: Position, gridType: GridType = 'square', offsetType?: OffsetType): number {
  position(from);
  position(to);
  return safeNumber(distance(from, to, normalizeLayout({ gridType, offsetType })));
}

/** Inclusive geometric radius (0..128), with no obstacles or game rules. */
export function getPositionsInRadius(center: Position, radius: number, gridType: GridType = 'square', offsetType?: OffsetType): Position[] {
  position(center);
  integer(radius, 'radius');
  if (radius < 0 || radius > 128) throw new RangeError('radius must be between 0 and 128');
  const layout = normalizeLayout({ gridType, offsetType });
  const positions: Position[] = [];
  if (layout.gridType === 'square') {
    const x = BigInt(center.x), y = BigInt(center.y);
    for (let dx = -radius; dx <= radius; dx++) {
      const remaining = radius - Math.abs(dx);
      for (let dy = -remaining; dy <= remaining; dy++) {
        positions.push({ x: safeNumber(x + BigInt(dx)), y: safeNumber(y + BigInt(dy)) });
      }
    }
  } else {
    const offset = hexOffset(layout), axial = toAxial(center, offset);
    for (let dq = -radius; dq <= radius; dq++) {
      for (let dr = Math.max(-radius, -dq - radius); dr <= Math.min(radius, -dq + radius); dr++) {
        positions.push(fromAxial({ q: axial.q + BigInt(dq), r: axial.r + BigInt(dr) }, offset));
      }
    }
  }
  return positions;
}

export function areAdjacent(from: Position, to: Position, gridType: GridType = 'square', offsetType?: OffsetType): boolean {
  position(from);
  position(to);
  return distance(from, to, normalizeLayout({ gridType, offsetType })) === 1n;
}

function validateSize(size: number): void {
  if (!Number.isFinite(size) || size <= 0) throw new RangeError('size must be finite and positive');
}
function finitePixels<T extends GridDimensions>(value: T): T {
  if (!Object.values(value).every(part => typeof part !== 'number' || Number.isFinite(part))) {
    throw new RangeError('pixel geometry exceeds finite numeric range');
  }
  return value;
}

/** size is a square side or a hex circumradius. Coordinates may be negative. */
export function getCellGeometry(pos: Position, layout: TacticalLayout, size: number): CellGeometry {
  position(pos);
  const normalized = normalizeLayout(layout);
  validateSize(size);
  if (normalized.gridType === 'square') {
    return finitePixels({ left: pos.x * size, top: pos.y * size, width: size, height: size, clipPath: SQUARE_CLIP });
  }
  const offset = hexOffset(normalized), axial = toAxial(pos, offset);
  const origin = evenOffset(offset) ? 1n : 0n;
  if (normalized.gridType === 'hex-pointy') {
    const width = Math.sqrt(3) * size, height = 2 * size;
    return finitePixels({ left: Number(2n * axial.q + axial.r + origin) / 2 * width,
      top: pos.y * (1.5 * size), width, height, clipPath: POINTY_CLIP });
  }
  const width = 2 * size, height = Math.sqrt(3) * size;
  return finitePixels({ left: pos.x * (1.5 * size),
    top: Number(axial.q + 2n * axial.r + origin) / 2 * height, width, height, clipPath: FLAT_CLIP });
}

/** Bounds for columns [0,width), rows [0,height); zero on either axis is empty. */
export function getGridDimensions(width: number, height: number, layout: TacticalLayout, size: number): GridDimensions {
  integer(width, 'width');
  integer(height, 'height');
  if (width < 0 || height < 0 || width > 512 || height > 512 || width * height > 65536) {
    throw new RangeError('dimensions must be 0..512 with at most 65536 cells');
  }
  const normalized = normalizeLayout(layout);
  validateSize(size);
  if (width === 0 || height === 0) return { width: 0, height: 0 };
  const bounds = { width: 0, height: 0 };
  for (let x = Math.max(0, width - 2); x < width; x++) {
    for (let y = Math.max(0, height - 2); y < height; y++) {
      const cell = getCellGeometry({ x, y }, normalized, size);
      bounds.width = Math.max(bounds.width, cell.left + cell.width);
      bounds.height = Math.max(bounds.height, cell.top + cell.height);
    }
  }
  return finitePixels(bounds);
}
