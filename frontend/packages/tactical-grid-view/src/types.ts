import { copyTacticalContext, getGridDimensions, type Position, type TacticalLayout, type TacticalViewContext } from '@elthoria/tactical-grid';

/** Display-only structural contracts, deliberately independent of saved campaign documents. */
export interface TacticalDisplayItem {
  readonly id?: string; readonly position?: Readonly<Position>; readonly positions?: readonly Readonly<Position>[];
  readonly fromPosition?: Readonly<Position>; readonly toPosition?: Readonly<Position>;
  readonly name?: string; readonly type?: string; readonly description?: string; readonly status?: string;
  readonly category?: string; readonly subType?: string; readonly symbol?: string; readonly color?: string;
  readonly label?: string; readonly creatureType?: string; readonly attitude?: string; readonly npcId?: string;
  readonly statBlockId?: string; readonly challengeRating?: number | string; readonly cr?: number | string;
  readonly hitPoints?: number | string; readonly hp?: number | string; readonly ac?: number | string;
  readonly armorClass?: number | string; readonly initiative?: number | string; readonly movementCost?: number;
  readonly zIndex?: number; readonly createdAt?: string;
}
export type TacticalDisplayLayer = Readonly<Record<string, TacticalDisplayItem>>;
export interface TacticalRenderGrid {
  readonly id: string; readonly width: number; readonly height: number; readonly cells: string;
  readonly entities: TacticalDisplayLayer; readonly markers: TacticalDisplayLayer; readonly traps: TacticalDisplayLayer;
  readonly puzzles: TacticalDisplayLayer; readonly loot: TacticalDisplayLayer; readonly obstacles: TacticalDisplayLayer;
  readonly rooms: TacticalDisplayLayer; readonly passages: TacticalDisplayLayer; readonly entityStats: TacticalDisplayLayer;
  readonly magicalFeatures: TacticalDisplayLayer; readonly naturalFeatures: TacticalDisplayLayer; readonly resourceNodes: TacticalDisplayLayer;
  readonly terrainMap: Readonly<Record<string, string>>; readonly terrainTypes: TacticalDisplayLayer;
  readonly entrance: Readonly<Position> | null; readonly exit: Readonly<Position> | null;
}
export interface TacticalGridPresentation {
  readonly fogOfWarEnabled?: boolean; readonly visibleCells?: readonly string[]; readonly showCoordinates?: boolean;
  readonly selectedPosition?: Readonly<Position> | null; readonly revealedTraps?: Readonly<Record<string, boolean>>;
  readonly revealedSecrets?: Readonly<Record<string, boolean>>; readonly accessPoints?: readonly Readonly<Position>[];
  readonly playerPosition?: Readonly<Position> | null; readonly playerEntities?: TacticalDisplayLayer;
  readonly movementRange?: readonly Readonly<Position>[]; readonly showMovementRange?: boolean;
  readonly questMarkers?: TacticalDisplayLayer; readonly showQuestMarkers?: boolean;
  readonly highlightedMarkers?: readonly string[]; readonly showOnlyHighlighted?: boolean;
  readonly customMarkerImages?: Readonly<Record<string, string>>; readonly backgroundImageUrl?: string | null;
  readonly backgroundImageOpacity?: number; readonly gridCellOpacity?: number; readonly fogOfWarOpacity?: number;
  readonly showGridLines?: boolean; readonly isMobile?: boolean; readonly clickMode?: 'default' | 'trap-secret' | 'visualization';
}
export interface TacticalGridRenderState {
  readonly schemaVersion: 'elthoria.tactical-render.v1'; readonly context: TacticalViewContext;
  readonly mode: 'controlled' | 'read-only'; readonly cellSize: number; readonly grid: TacticalRenderGrid;
  readonly presentation: TacticalGridPresentation;
}
export interface CreateTacticalRenderStateOptions {
  readonly grid: unknown; readonly revision: string; readonly layout: TacticalLayout;
  readonly mode: 'controlled' | 'read-only'; readonly cellSize?: number; readonly presentation?: TacticalGridPresentation;
}
const textKeys = ['name','type','description','status','category','subType','symbol','color','label','creatureType','attitude','npcId','statBlockId','createdAt'] as const;
const numericKeys = ['challengeRating','cr','hitPoints','hp','ac','armorClass','initiative','movementCost','zIndex'] as const;
function record(value: unknown): Record<string, unknown> {
  if (!value || typeof value !== 'object' || Array.isArray(value)) throw new TypeError('Expected a display record');
  return value as Record<string, unknown>;
}
function pos(value: unknown, context: TacticalViewContext): Readonly<Position> {
  const p = record(value);
  if (!Number.isSafeInteger(p['x']) || !Number.isSafeInteger(p['y']) || (p['x'] as number) < 0 || (p['y'] as number) < 0
    || (p['x'] as number) >= context.width || (p['y'] as number) >= context.height) throw new RangeError('Invalid display position');
  return Object.freeze({ x: p['x'] as number, y: p['y'] as number });
}
function positions(value: unknown, context: TacticalViewContext): readonly Readonly<Position>[] {
  if (!Array.isArray(value)) throw new TypeError('Expected display positions');
  return Object.freeze(value.map(p => pos(p, context)));
}
function displayLayer(value: unknown, context: TacticalViewContext): TacticalDisplayLayer {
  const result: Record<string, TacticalDisplayItem> = Object.create(null);
  if (value == null) return Object.freeze(result);
  for (const [key, raw] of Object.entries(record(value))) {
    const item = record(raw); const copy: Record<string, unknown> = Object.create(null);
    if (typeof item['id'] === 'string' && item['id'].trim()) copy['id'] = item['id'];
    else if (typeof item['id'] === 'number' && Number.isSafeInteger(item['id'])) copy['id'] = String(item['id']);
    for (const k of textKeys) if (typeof item[k] === 'string') copy[k] = item[k];
    if (typeof item['npcId'] === 'number' && Number.isSafeInteger(item['npcId'])) copy['npcId'] = String(item['npcId']);
    for (const k of numericKeys) if ((typeof item[k] === 'number' && Number.isFinite(item[k])) || typeof item[k] === 'string') copy[k] = item[k];
    for (const k of ['position','fromPosition','toPosition']) if (item[k] != null) copy[k] = pos(item[k], context);
    if (item['positions'] != null) copy['positions'] = positions(item['positions'], context);
    result[key] = Object.freeze(copy);
  }
  return Object.freeze(result);
}
function strings(value: unknown): readonly string[] {
  if (!Array.isArray(value) || value.some(s => typeof s !== 'string')) throw new TypeError('Expected string array');
  return Object.freeze([...value]);
}
function stringRecord(value: unknown): Readonly<Record<string, string>> {
  const copy: Record<string, string> = Object.create(null);
  for (const [key, item] of Object.entries(record(value ?? {}))) {
    if (typeof item !== 'string') throw new TypeError('Expected string display value');
    copy[key] = item;
  }
  return Object.freeze(copy);
}
function flags(value: unknown): Readonly<Record<string, boolean>> {
  const copy: Record<string, boolean> = Object.create(null);
  for (const [key, flag] of Object.entries(record(value ?? {}))) {
    if (typeof flag !== 'boolean') throw new TypeError('Expected boolean reveal flag');
    copy[key] = flag;
  }
  return Object.freeze(copy);
}
export function createTacticalRenderState(options: CreateTacticalRenderStateOptions): TacticalGridRenderState {
  if (!options || !['controlled','read-only'].includes(options.mode)) throw new TypeError('Invalid tactical view mode');
  const source = record(options.grid);
  const context = copyTacticalContext({ gridId: source['id'] as string, revision: options.revision,
    width: source['width'] as number, height: source['height'] as number, layout: options.layout });
  const cellSize = options.cellSize ?? 18;
  getGridDimensions(context.width, context.height, context.layout, cellSize);
  if (typeof source['cells'] !== 'string') throw new TypeError('Expected tactical cell text');
  const rows = source['cells'].replace(/\r/g, '').split('\n');
  if (rows.length === context.height + 1 && rows[rows.length - 1] === '') rows.pop();
  if (rows.length !== context.height || rows.some(row => row.length !== context.width)) throw new RangeError('Tactical cells do not match dimensions');
  const grid = { id: context.gridId, width: context.width, height: context.height, cells: rows.join('\n'),
    terrainMap: stringRecord(source['terrainMap']), entrance: source['entrance'] == null ? null : pos(source['entrance'], context),
    exit: source['exit'] == null ? null : pos(source['exit'], context) } as Record<string, unknown>;
  for (const key of ['entities','markers','traps','puzzles','loot','obstacles','rooms','passages','entityStats','magicalFeatures','naturalFeatures','resourceNodes','terrainTypes']) {
    grid[key] = displayLayer(source[key], context);
  }
  const input = options.presentation ?? {}; const presentation: Record<string, unknown> = {};
  for (const key of ['fogOfWarEnabled','showCoordinates','showMovementRange','showQuestMarkers','showOnlyHighlighted','showGridLines','isMobile'] as const) {
    if (input[key] !== undefined && typeof input[key] !== 'boolean') throw new TypeError('Invalid ' + key);
    if (input[key] !== undefined) presentation[key] = input[key];
  }
  for (const key of ['backgroundImageOpacity','gridCellOpacity','fogOfWarOpacity'] as const) {
    if (input[key] !== undefined && (!Number.isFinite(input[key]) || input[key]! < 0 || input[key]! > 1)) throw new RangeError('Invalid ' + key);
    if (input[key] !== undefined) presentation[key] = input[key];
  }
  for (const key of ['selectedPosition','playerPosition'] as const) presentation[key] = input[key] == null ? null : pos(input[key], context);
  for (const key of ['accessPoints','movementRange'] as const) presentation[key] = positions(input[key] ?? [], context);
  for (const key of ['visibleCells','highlightedMarkers'] as const) presentation[key] = strings(input[key] ?? []);
  if ((presentation['visibleCells'] as string[]).some(key => !/^\d+,\d+$/.test(key) || (() => { const [x,y] = key.split(',').map(Number); return x >= context.width || y >= context.height; })())) {
    throw new RangeError('Invalid visible cell');
  }
  for (const key of ['revealedTraps','revealedSecrets'] as const) presentation[key] = flags(input[key]);
  for (const key of ['playerEntities','questMarkers'] as const) presentation[key] = displayLayer(input[key], context);
  presentation['customMarkerImages'] = stringRecord(input.customMarkerImages);
  if (input.backgroundImageUrl != null && typeof input.backgroundImageUrl !== 'string') throw new TypeError('Invalid background URL');
  presentation['backgroundImageUrl'] = input.backgroundImageUrl ?? null;
  if (input.clickMode != null && !['default','trap-secret','visualization'].includes(input.clickMode)) throw new TypeError('Invalid click mode');
  presentation['clickMode'] = input.clickMode ?? 'default';
  return Object.freeze({ schemaVersion: 'elthoria.tactical-render.v1', context, mode: options.mode, cellSize,
    grid: Object.freeze(grid) as unknown as TacticalRenderGrid, presentation: Object.freeze(presentation) as TacticalGridPresentation });
}
