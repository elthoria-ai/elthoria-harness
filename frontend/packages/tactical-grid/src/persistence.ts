import { normalizeLayout, type Position, type TacticalLayout } from './geometry.js';
import { copyTacticalContext, createTacticalIntent, type TacticalGridIntent } from './interaction.js';

export const TACTICAL_BOARD_SCHEMA = 'elthoria.tactical-board.v1' as const;
export const TACTICAL_COMMAND_SCHEMA = 'elthoria.tactical-board-command.v1' as const;
export const TACTICAL_RESULT_SCHEMA = 'elthoria.tactical-board-result.v1' as const;

/** Privileged GM projection. Never route this data into a player-facing UI. */
export interface TacticalBoardSnapshot {
  readonly schemaVersion: typeof TACTICAL_BOARD_SCHEMA;
  readonly savedGridId: number;
  readonly campaignId: number;
  readonly gridId: string;
  readonly revision: string;
  readonly audience: 'GM';
  readonly playerSafe: false;
  readonly width: number;
  readonly height: number;
  readonly layout: TacticalLayout;
  readonly cells: string;
  readonly subjects: readonly TacticalBoardSubject[];
}
export interface TacticalBoardSubject {
  readonly kind: 'entity'; readonly id: string; readonly name: string | null;
  readonly position: Readonly<Position>;
}
interface CommandBasis {
  readonly schemaVersion: typeof TACTICAL_COMMAND_SCHEMA;
  readonly campaignId: number; readonly expectedRevision: string; readonly commandId: string;
}
export type TacticalBoardCommand = CommandBasis & (
  | { readonly type: 'activate'; readonly layout: TacticalLayout; readonly baseCells?: string }
  | { readonly type: 'move'; readonly subjectId: string; readonly from: Readonly<Position>; readonly to: Readonly<Position> }
);
export interface TacticalBoardResult {
  readonly schemaVersion: typeof TACTICAL_RESULT_SCHEMA;
  readonly commandId: string; readonly snapshot: TacticalBoardSnapshot;
}
export interface TacticalBoardTransport {
  request(method: 'GET' | 'POST', url: string, body?: unknown): Promise<unknown>;
}
export class TacticalBoardProtocolError extends Error {
  constructor(message: string) { super(message); this.name = 'TacticalBoardProtocolError'; }
}
function id(value: number): void {
  if (!Number.isSafeInteger(value) || value <= 0) throw new TacticalBoardProtocolError('Positive safe board/campaign identity required');
}
function object(value: unknown): Record<string, unknown> {
  if (!value || typeof value !== 'object' || Array.isArray(value)) throw new TacticalBoardProtocolError('Expected tactical board object');
  return value as Record<string, unknown>;
}
function text(value: unknown, label: string, maximum = 256): string {
  if (typeof value !== 'string' || !value.trim() || value.length > maximum) throw new TacticalBoardProtocolError('Invalid ' + label);
  return value;
}
function point(value: unknown): Readonly<Position> {
  const source = object(value);
  if (!Number.isSafeInteger(source['x']) || !Number.isSafeInteger(source['y'])) throw new TacticalBoardProtocolError('Invalid tactical coordinate');
  return Object.freeze({ x: source['x'] as number, y: source['y'] as number });
}

/** Copies the versioned GM allowlist; never returns raw persisted mechanics or transport objects. */
export function readTacticalBoardSnapshot(value: unknown, savedGridId: number, campaignId: number): TacticalBoardSnapshot {
  id(savedGridId); id(campaignId);
  const source = object(value);
  if (source['schemaVersion'] !== TACTICAL_BOARD_SCHEMA || source['savedGridId'] !== savedGridId
    || source['campaignId'] !== campaignId || source['audience'] !== 'GM' || source['playerSafe'] !== false) {
    throw new TacticalBoardProtocolError('Tactical schema, identity or privileged projection label mismatch');
  }
  const basis = copyTacticalContext({ gridId: text(source['gridId'], 'grid identity'),
    revision: text(source['revision'], 'board revision'), width: source['width'] as number,
    height: source['height'] as number, layout: source['layout'] as TacticalLayout });
  const rawCells = source['cells'];
  if (typeof rawCells !== 'string' || rawCells.length > basis.width * basis.height + basis.height) {
    throw new TacticalBoardProtocolError('Invalid tactical base cells');
  }
  const rows = rawCells.split('\n');
  if (rows.length === basis.height + 1 && rows[rows.length - 1] === '') rows.pop();
  if (rows.length !== basis.height || rows.some(row => row.length !== basis.width || row.includes('\r'))) {
    throw new TacticalBoardProtocolError('Tactical cells do not match dimensions');
  }
  if (!Array.isArray(source['subjects']) || source['subjects'].length > 65536) throw new TacticalBoardProtocolError('Invalid tactical subjects');
  const known = new Set<string>();
  const occupied = new Set<string>();
  const subjects = source['subjects'].map(value => {
    const subject = object(value);
    const subjectId = text(subject['id'], 'entity identity');
    const position = point(subject['position']);
    const key = `${position.x},${position.y}`;
    if (subject['kind'] !== 'entity' || known.has(subjectId) || occupied.has(key)
      || position.x < 0 || position.y < 0 || position.x >= basis.width || position.y >= basis.height) {
      throw new TacticalBoardProtocolError('Ambiguous or unsupported tactical entity');
    }
    const name = subject['name'];
    if (name !== null && (typeof name !== 'string' || name.length > 512)) throw new TacticalBoardProtocolError('Invalid entity name');
    known.add(subjectId); occupied.add(key);
    return Object.freeze({ kind: 'entity' as const, id: subjectId, name, position });
  });
  return Object.freeze({ schemaVersion: TACTICAL_BOARD_SCHEMA, savedGridId, campaignId,
    ...basis, audience: 'GM', playerSafe: false, cells: rows.join('\n'), subjects: Object.freeze(subjects) });
}

/** GM opt-in prevents accidental projection mixing; it is NOT authentication or permission proof. */
export class TacticalBoardHttpClient {
  private readonly origin: string;
  constructor(origin: string, private readonly transport: TacticalBoardTransport, options: { allowGmProjection: true }) {
    if (options?.allowGmProjection !== true) throw new TacticalBoardProtocolError('Explicit trusted GM projection opt-in required');
    this.origin = origin.replace(/\/+$/, '');
  }
  async read(savedGridId: number, campaignId: number): Promise<TacticalBoardSnapshot> {
    id(savedGridId); id(campaignId);
    return readTacticalBoardSnapshot(await this.transport.request('GET',
      this.origin + '/api/tactical-boards/' + savedGridId + '?campaignId=' + campaignId), savedGridId, campaignId);
  }
  async apply(savedGridId: number, command: TacticalBoardCommand): Promise<TacticalBoardResult> {
    id(savedGridId); id(command.campaignId);
    if (command.schemaVersion !== TACTICAL_COMMAND_SCHEMA) throw new TacticalBoardProtocolError('Unsupported tactical command schema');
    const expectedRevision = text(command.expectedRevision, 'expected revision');
    const commandId = text(command.commandId, 'command identity', 128);
    if (!/^[A-Za-z0-9][A-Za-z0-9._:-]*$/.test(commandId)) throw new TacticalBoardProtocolError('Invalid command identity');
    const basis = { schemaVersion: TACTICAL_COMMAND_SCHEMA, campaignId: command.campaignId, expectedRevision, commandId };
    let body: TacticalBoardCommand;
    if (command.type === 'activate') {
      if (command.baseCells !== undefined && (typeof command.baseCells !== 'string' || command.baseCells.length > 2_000_000)) {
        throw new TacticalBoardProtocolError('Invalid activation base cells');
      }
      body = { ...basis, type: 'activate', layout: normalizeLayout(command.layout),
        ...(command.baseCells === undefined ? {} : { baseCells: command.baseCells }) };
    } else if (command.type === 'move') {
      body = { ...basis, type: 'move', subjectId: text(command.subjectId, 'subject identity'),
        from: point(command.from), to: point(command.to) };
    } else throw new TacticalBoardProtocolError('Unsupported tactical command');
    const response = object(await this.transport.request('POST', this.origin + '/api/tactical-boards/' + savedGridId + '/commands', body));
    if (response['schemaVersion'] !== TACTICAL_RESULT_SCHEMA || response['commandId'] !== commandId) {
      throw new TacticalBoardProtocolError('Tactical receipt does not match submitted command');
    }
    return Object.freeze({ schemaVersion: TACTICAL_RESULT_SCHEMA, commandId,
      snapshot: readTacticalBoardSnapshot(response['snapshot'], savedGridId, command.campaignId) });
  }
}

/** Minimal renderer input; other canonical layers/mechanics remain in the saved source document. */
export interface TacticalRendererGrid {
  readonly id: string; readonly width: number; readonly height: number; readonly cells: string;
  readonly gridType: TacticalLayout['gridType']; readonly gridConfig: TacticalLayout;
  readonly entities: Readonly<Record<string, { readonly id: string; readonly type: string;
    readonly name?: string; readonly position: Readonly<Position> }>>;
  readonly rooms: Readonly<Record<string, never>>; readonly traps: Readonly<Record<string, never>>;
  readonly puzzles: Readonly<Record<string, never>>; readonly loot: Readonly<Record<string, never>>;
  readonly obstacles: Readonly<Record<string, never>>; readonly passages: Readonly<Record<string, never>>;
}
export function toTacticalRendererGrid(snapshot: TacticalBoardSnapshot): TacticalRendererGrid {
  const verified = readTacticalBoardSnapshot(snapshot, snapshot.savedGridId, snapshot.campaignId);
  const entities: Record<string, { id: string; type: string; name?: string; position: Readonly<Position> }> = Object.create(null);
  for (const subject of verified.subjects) entities[subject.id] = Object.freeze({ id: subject.id, type: 'entity',
    ...(subject.name === null ? {} : { name: subject.name }), position: subject.position });
  const empty: Readonly<Record<string, never>> = Object.freeze(Object.create(null));
  return Object.freeze({ id: verified.gridId, width: verified.width, height: verified.height, cells: verified.cells,
    gridType: verified.layout.gridType, gridConfig: verified.layout, entities: Object.freeze(entities),
    rooms: empty, traps: empty, puzzles: empty, loot: empty, obstacles: empty, passages: empty });
}

/** Serial host adapter: no automatic activation, retries, revision rebasing or optimistic movement. */
export class TacticalBoardSession {
  private current: TacticalBoardSnapshot | null = null;
  private selected: { savedGridId: number; campaignId: number } | null = null;
  private epoch = 0;
  private queue: Promise<unknown> = Promise.resolve();
  constructor(private readonly client: TacticalBoardHttpClient,
              private readonly changed: (snapshot: TacticalBoardSnapshot | null) => void) {}
  get snapshot(): TacticalBoardSnapshot | null { return this.current; }
  open(savedGridId: number, campaignId: number): Promise<void> {
    id(savedGridId); id(campaignId);
    this.epoch++; this.selected = { savedGridId, campaignId }; this.current = null;
    this.queue = Promise.resolve(); this.changed(null);
    return this.refresh();
  }
  refresh(): Promise<void> {
    return this.run(async (selected, epoch) => {
      const snapshot = await this.client.read(selected.savedGridId, selected.campaignId);
      this.accept(snapshot, epoch);
    });
  }
  async move(intent: TacticalGridIntent, commandId: string): Promise<TacticalBoardResult> {
    if (!intent || intent.schemaVersion !== 'elthoria.tactical-intent.v1') {
      throw new TacticalBoardProtocolError('Unsupported tactical intent schema');
    }
    const observed = this.current;
    if (!observed || intent.gridId !== observed.gridId || intent.revision !== observed.revision) {
      return Promise.reject(new TacticalBoardProtocolError('Tactical intent is not based on the displayed snapshot'));
    }
    if (intent.type !== 'move' || !intent.subject || intent.subject.kind !== 'entity' || intent.subject.id === null) {
      return Promise.reject(new TacticalBoardProtocolError('Only explicit entity-id GM moves are supported'));
    }
    const validated = createTacticalIntent(observed, { type: 'move', subject: intent.subject, from: intent.from, to: intent.to });
    if (validated.type !== 'move') throw new TacticalBoardProtocolError('Invalid move request');
    const subject = observed.subjects.find(subject => subject.id === validated.subject.id);
    if (!subject || subject.position.x !== validated.from.x || subject.position.y !== validated.from.y) {
      return Promise.reject(new TacticalBoardProtocolError('Tactical source does not match displayed entity'));
    }
    const command: TacticalBoardCommand = Object.freeze({ schemaVersion: TACTICAL_COMMAND_SCHEMA,
      campaignId: observed.campaignId, expectedRevision: intent.revision, commandId,
      type: 'move', subjectId: subject.id, from: validated.from, to: validated.to });
    return this.run(async (selected, epoch) => {
      const result = await this.client.apply(selected.savedGridId, command);
      this.accept(result.snapshot, epoch);
      return result;
    });
  }
  dispose(): void { this.epoch++; this.selected = null; this.current = null; this.changed(null); }
  private accept(snapshot: TacticalBoardSnapshot, epoch: number): void {
    if (epoch !== this.epoch) return;
    this.current = snapshot; this.changed(snapshot);
  }
  private run<T>(operation: (selection: { savedGridId: number; campaignId: number }, epoch: number) => Promise<T>): Promise<T> {
    const selected = this.selected; const epoch = this.epoch;
    if (!selected) return Promise.reject(new TacticalBoardProtocolError('No tactical board selected'));
    const result = this.queue.then(async () => {
      if (epoch !== this.epoch) throw new TacticalBoardProtocolError('Selection changed before the request; nothing was submitted');
      return operation(selected, epoch);
    });
    this.queue = result.catch(() => undefined);
    return result;
  }
}
