/** Transport-neutral contracts for the persisted campaign-map board, not tactical movement rules. */
export const HEX_BOARD_SCHEMA = 'elthoria.hex-board.v1' as const;
export const HEX_BOARD_COMMAND_SCHEMA = 'elthoria.hex-board-command.v1' as const;
export const HEX_BOARD_RESULT_SCHEMA = 'elthoria.hex-board-result.v1' as const;

export interface HexBoardTile {
  readonly coordinate: string;
  readonly x: number;
  readonly y: number;
  readonly terrain: string;
  readonly name: string | null;
}

export interface HexBoardSnapshot {
  readonly schemaVersion: typeof HEX_BOARD_SCHEMA;
  readonly mapId: number;
  readonly campaignId: number | null;
  readonly revision: string;
  readonly title: string;
  readonly coordinateSystem: 'odd-q' | 'odd-r';
  readonly tiles: readonly HexBoardTile[];
}

export interface HexBoardTerrainCommand {
  readonly schemaVersion: typeof HEX_BOARD_COMMAND_SCHEMA;
  readonly campaignId: number;
  readonly expectedRevision: string;
  readonly commandId: string;
  readonly type: 'set_terrain';
  readonly coordinate: string;
  readonly terrain: string;
}

export interface HexBoardCommandResult {
  readonly schemaVersion: typeof HEX_BOARD_RESULT_SCHEMA;
  readonly commandId: string;
  readonly snapshot: HexBoardSnapshot;
}

/** Supply fetch, a desktop bridge, or an authenticated host transport. No browser globals are read on import. */
export interface HexBoardTransport {
  request(method: 'GET' | 'POST', url: string, body?: unknown): Promise<unknown>;
}

export class HexBoardProtocolError extends Error {
  constructor(message: string) {
    super(message);
    this.name = 'HexBoardProtocolError';
  }
}

function positiveId(value: number): void {
  if (!Number.isSafeInteger(value) || value <= 0) {
    throw new HexBoardProtocolError('Board and campaign identities must be positive safe integers.');
  }
}

function record(value: unknown): Record<string, unknown> {
  if (!value || typeof value !== 'object' || Array.isArray(value)) {
    throw new HexBoardProtocolError('Expected a board response object.');
  }
  return value as Record<string, unknown>;
}

function text(value: unknown, label: string, maximum = 1024): string {
  if (typeof value !== 'string' || !value.trim() || value.length > maximum) {
    throw new HexBoardProtocolError('Invalid ' + label + '.');
  }
  return value;
}

/** Copies the public allowlist; unexpected transport fields can never become renderer state. */
export function readHexBoardSnapshot(value: unknown, mapId: number, campaignId: number): HexBoardSnapshot {
  positiveId(mapId);
  positiveId(campaignId);
  const source = record(value);
  if (source['schemaVersion'] !== HEX_BOARD_SCHEMA || source['mapId'] !== mapId
      || source['campaignId'] !== campaignId) {
    throw new HexBoardProtocolError('Board response schema or identity does not match the request.');
  }
  const coordinateSystem = source['coordinateSystem'];
  if (coordinateSystem !== 'odd-q' && coordinateSystem !== 'odd-r') {
    throw new HexBoardProtocolError('Unsupported hex-board coordinate system.');
  }
  const values = source['tiles'];
  if (!Array.isArray(values) || values.length > 100000) {
    throw new HexBoardProtocolError('Invalid board tile list.');
  }
  const coordinates = new Set<string>();
  const tiles = values.map(value => {
    const tile = record(value);
    const x = tile['x'];
    const y = tile['y'];
    if (!Number.isSafeInteger(x) || !Number.isSafeInteger(y)) {
      throw new HexBoardProtocolError('Invalid tile position.');
    }
    const coordinate = text(tile['coordinate'], 'tile coordinate', 64);
    if (coordinate !== String(x) + ',' + String(y) || coordinates.has(coordinate)) {
      throw new HexBoardProtocolError('Duplicate or noncanonical tile coordinate.');
    }
    coordinates.add(coordinate);
    const name = tile['name'];
    if (name !== null && (typeof name !== 'string' || name.length > 512)) {
      throw new HexBoardProtocolError('Invalid public tile name.');
    }
    return Object.freeze({ coordinate, x: x as number, y: y as number,
      terrain: text(tile['terrain'], 'terrain', 128), name });
  });
  if (typeof source['title'] !== 'string' || source['title'].length > 512) {
    throw new HexBoardProtocolError('Invalid board title.');
  }
  return Object.freeze({ schemaVersion: HEX_BOARD_SCHEMA, mapId, campaignId,
    revision: text(source['revision'], 'board revision', 256), title: source['title'],
    coordinateSystem, tiles: Object.freeze(tiles) });
}

/** Stateless HTTP adapter. Permission, credentials, retries and provider policy remain host-owned. */
export class HexBoardHttpClient {
  private readonly baseUrl: string;
  constructor(baseUrl: string, private readonly transport: HexBoardTransport) {
    this.baseUrl = baseUrl.replace(/\/+$/, '');
  }

  async read(mapId: number, campaignId: number): Promise<HexBoardSnapshot> {
    positiveId(mapId);
    positiveId(campaignId);
    return readHexBoardSnapshot(await this.transport.request('GET',
      this.baseUrl + '/api/hex-boards/' + mapId + '?campaignId=' + campaignId), mapId, campaignId);
  }

  async apply(mapId: number, command: HexBoardTerrainCommand): Promise<HexBoardCommandResult> {
    positiveId(mapId);
    positiveId(command.campaignId);
    if (command.schemaVersion !== HEX_BOARD_COMMAND_SCHEMA || command.type !== 'set_terrain') {
      throw new HexBoardProtocolError('Unsupported board command.');
    }
    text(command.expectedRevision, 'expected revision', 256);
    text(command.commandId, 'command id', 128);
    text(command.coordinate, 'coordinate', 64);
    text(command.terrain, 'terrain', 128);
    const response = record(await this.transport.request('POST',
      this.baseUrl + '/api/hex-boards/' + mapId + '/commands', { ...command }));
    if (response['schemaVersion'] !== HEX_BOARD_RESULT_SCHEMA || response['commandId'] !== command.commandId) {
      throw new HexBoardProtocolError('Command response does not match the submitted command.');
    }
    return Object.freeze({ schemaVersion: HEX_BOARD_RESULT_SCHEMA, commandId: command.commandId,
      snapshot: readHexBoardSnapshot(response['snapshot'], mapId, command.campaignId) });
  }
}

/** Serializes this UI's requests and discards results after switching boards or disposing the host. */
export class HexBoardSession {
  private selection: { mapId: number; campaignId: number } | null = null;
  private epoch = 0;
  private queue: Promise<unknown> = Promise.resolve();
  private current: HexBoardSnapshot | null = null;

  constructor(private readonly client: HexBoardHttpClient,
              private readonly changed: (snapshot: HexBoardSnapshot | null) => void) {}

  get snapshot(): HexBoardSnapshot | null { return this.current; }

  open(mapId: number, campaignId: number): Promise<void> {
    positiveId(mapId);
    positiveId(campaignId);
    this.epoch++;
    this.selection = { mapId, campaignId };
    this.current = null;
    this.changed(null);
    // A new selection must not wait for a slow request belonging to the old world.
    this.queue = Promise.resolve();
    return this.refresh();
  }

  refresh(): Promise<void> {
    return this.run(async (selection, epoch) => {
      const snapshot = await this.client.read(selection.mapId, selection.campaignId);
      this.accept(snapshot, epoch);
    });
  }

  setTerrain(coordinate: string, terrain: string, commandId: string): Promise<void> {
    // Bind the intent to what the user saw when submitting, not a later queued refresh.
    const snapshot = this.current;
    if (!snapshot) return Promise.reject(new HexBoardProtocolError('Load a board before editing it.'));
    return this.run(async (selection, epoch) => {
      const result = await this.client.apply(selection.mapId, {
        schemaVersion: HEX_BOARD_COMMAND_SCHEMA, campaignId: selection.campaignId,
        expectedRevision: snapshot.revision, commandId, type: 'set_terrain', coordinate, terrain
      });
      this.accept(result.snapshot, epoch);
    });
  }

  dispose(): void {
    this.epoch++;
    this.selection = null;
    this.current = null;
    this.changed(null);
  }

  private accept(snapshot: HexBoardSnapshot, epoch: number): void {
    if (epoch !== this.epoch) return;
    this.current = snapshot;
    this.changed(snapshot);
  }

  private run(operation: (selection: { mapId: number; campaignId: number }, epoch: number) => Promise<void>): Promise<void> {
    const selection = this.selection;
    const epoch = this.epoch;
    if (!selection) return Promise.reject(new HexBoardProtocolError('No board selected.'));
    const result = this.queue.then(async () => {
      if (epoch !== this.epoch) throw new HexBoardProtocolError('Selection changed before the request; nothing was submitted.');
      await operation(selection, epoch);
    });
    this.queue = result.catch(() => undefined);
    return result;
  }
}
