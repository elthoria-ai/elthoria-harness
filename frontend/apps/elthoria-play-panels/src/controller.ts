import {
  HexBoardHttpClient,
  HexBoardSession,
  type HexBoardSnapshot,
  type HexBoardTransport
} from '@elthoria/hex-board';
import {
  TacticalBoardHttpClient,
  TacticalBoardSession,
  createTacticalIntent,
  type TacticalBoardSnapshot,
  type TacticalGridIntent,
  type TacticalBoardTransport
} from '@elthoria/tactical-grid';
import {
  PLAY_PANELS_PROTOCOL,
  bridgeContext,
  messageFromParent,
  sameScope,
  type BridgeContext,
  type ChildMessage,
  type ParentMessage,
  type PanelStatus,
  type PanelView
} from './protocol';

export interface InspectionReaders {
  inspect(scope: { campaignId: number; simulationId: number }, apiBaseUrl: string): Promise<void>;
  destroy(): void;
}

export interface MoveProposal {
  readonly context: BridgeContext;
  readonly intent: Extract<TacticalGridIntent, { type: 'move' }>;
}

export interface PanelState {
  readonly context: BridgeContext | null;
  readonly snapshot: TacticalBoardSnapshot | null;
  readonly hexSnapshot: HexBoardSnapshot | null;
  readonly mode: 'read-only' | 'controlled';
  readonly hexEditEnabled: boolean;
  readonly proposal: MoveProposal | null;
  readonly busy: boolean;
  readonly blocked: boolean;
  readonly message: string;
}

export interface PanelDependencies {
  readonly view?: PanelView;
  readonly origin: string;
  readonly parent: Window;
  readonly fetch: typeof fetch;
  readonly send: (message: ChildMessage) => void;
  readonly changed: (state: PanelState) => void;
  readonly createInspectors: () => InspectionReaders;
}

const initialState = (): PanelState =>
  Object.freeze({
    context: null,
    snapshot: null,
    hexSnapshot: null,
    mode: 'read-only',
    hexEditEnabled: false,
    proposal: null,
    busy: false,
    blocked: false,
    message: 'Waiting for the authorized same-origin chat parent. No board is loaded.'
  });

/** Owns browser reads and approval UI only. SDK sessions own revision-bound canonical board state. */
export class PlayPanelsController {
  private current: Extract<ParentMessage, { type: 'attach' }> | null = null;
  private session: TacticalBoardSession | null = null;
  private hexSession: HexBoardSession | null = null;
  private reads: AbortController | null = null;
  private inspectors: InspectionReaders | null = null;
  private lastGeneration = 0;
  private epoch = 0;
  private closed = false;
  private rendererFailed = false;
  private value = initialState();
  private readonly inlineBoard: boolean;

  get state(): PanelState {
    return this.value;
  }

  constructor(private readonly dependencies: PanelDependencies) {
    // Capture the document's capability once; neither parent messages nor later dependency changes can upgrade it.
    this.inlineBoard = dependencies.view === 'inline-board';
    dependencies.changed(this.value);
  }

  async receive(event: Pick<MessageEvent, 'source' | 'origin' | 'data'>): Promise<void> {
    if (this.closed) return;
    let message: ParentMessage | null;
    try {
      message = messageFromParent(event, this.dependencies.parent, this.dependencies.origin);
      if (message && this.inlineBoard && message.scope.savedGridId === undefined) {
        throw new TypeError('Inline board scope is required');
      }
    } catch {
      this.error('invalid-message', 'Rejected malformed parent message.', this.value.context);
      return;
    }
    if (!message) return;
    if (message.generation <= this.lastGeneration) {
      this.error('stale-generation', 'Ignored stale or duplicate generation.', bridgeContext(message));
      return;
    }
    if (
      message.type !== 'attach' &&
      (!this.current || message.runtimeId !== this.current.runtimeId || !sameScope(message.scope, this.current.scope))
    ) {
      this.error(
        'context-mismatch',
        'Refresh/disconnect must match the attached runtime and scope.',
        bridgeContext(message)
      );
      return;
    }
    this.lastGeneration = message.generation;
    const prior = this.current;
    this.clearOwned();
    const context = bridgeContext(message);
    if (message.type === 'disconnect') {
      this.current = null;
      this.update({
        ...initialState(),
        context,
        message: 'Disconnected. No confirmed board or inspection data retained.'
      });
      this.status('disconnected', this.value.message, context);
      return;
    }
    this.current = message.type === 'attach' ? message : Object.freeze({ ...prior!, ...context, type: 'attach' });
    const attached = this.current;
    const epoch = this.epoch;
    this.update({
      ...initialState(),
      context,
      busy: true,
      message: 'Loading confirmed scoped data — trusted local GM projection.'
    });
    this.status('loading', this.value.message, context);
    const active = () => !this.closed && this.epoch === epoch;
    const tasks: Promise<unknown>[] = [];
    try {
      if (attached.scope.savedGridId !== undefined || (!this.inlineBoard && attached.scope.mapId !== undefined)) {
        this.reads = new AbortController();
      }
      if (attached.scope.savedGridId !== undefined && this.reads) {
        const transport = this.tacticalTransport(attached, this.reads.signal);
        const client = new TacticalBoardHttpClient(attached.apiBaseUrl, transport, { allowGmProjection: true });
        const session = new TacticalBoardSession(client, snapshot => {
          if (active()) this.update({ snapshot });
        });
        this.session = session;
        tasks.push(session.open(attached.scope.savedGridId, attached.scope.campaignId));
      }
      if (!this.inlineBoard && attached.scope.mapId !== undefined && this.reads) {
        const transport = this.hexTransport(attached, this.reads.signal);
        const client = new HexBoardHttpClient(attached.apiBaseUrl, transport);
        const hexSession = new HexBoardSession(client, hexSnapshot => {
          if (active()) this.update({ hexSnapshot });
        });
        this.hexSession = hexSession;
        tasks.push(hexSession.open(attached.scope.mapId, attached.scope.campaignId));
      }
      if (!this.inlineBoard && attached.scope.simulationId !== undefined) {
        const inspectors = this.dependencies.createInspectors();
        this.inspectors = inspectors;
        tasks.push(
          inspectors.inspect(
            { campaignId: attached.scope.campaignId, simulationId: attached.scope.simulationId },
            attached.apiBaseUrl
          )
        );
      }
    } catch {
      if (active()) {
        this.clearOwned();
        this.update({
          busy: false,
          blocked: true,
          message: 'Could not initialize scoped panels. Attach or refresh to retry.'
        });
        this.error('read-failed', this.value.message, context);
      }
      await Promise.allSettled(tasks);
      return;
    }
    const results = await Promise.allSettled(tasks);
    if (!active()) return;
    const failed = results.some(result => result.status === 'rejected');
    this.update({
      busy: false,
      blocked: failed || this.rendererFailed,
      message: failed
        ? 'A scoped read failed. Only independently confirmed data is shown; refresh to retry.'
        : this.rendererFailed
          ? 'Renderer unavailable. Reload this document before enabling any proposals.'
          : this.inlineBoard
            ? 'Current live board loaded. Immutable read-only GM view; the host card records the separately observed revision.'
            : 'Scoped reads loaded. Board is confirmed, if selected; possibilities remain labeled inspection only. Read-only by default.'
    });
    if (failed || this.rendererFailed) {
      this.error(failed ? 'read-failed' : 'renderer-failed', this.value.message, context);
    } else {
      this.status('ready', this.value.message, context);
    }
  }

  private tacticalTransport(
    attached: Extract<ParentMessage, { type: 'attach' }>,
    signal: AbortSignal
  ): TacticalBoardTransport {
    return {
      request: async (method, url, body) => {
        if (this.inlineBoard && (method !== 'GET' || body !== undefined)) {
          throw new Error('Inline board is read-only');
        }
        // Pin even SDK requests to the selected board's known routes; never act as a generic HTTP proxy.
        const board = attached.apiBaseUrl + '/api/tactical-boards/' + attached.scope.savedGridId;
        const expected = method === 'GET' ? board + '?campaignId=' + attached.scope.campaignId : board + '/commands';
        if (url !== expected) throw new Error('Unexpected tactical route');
        const response = await this.dependencies.fetch(url, {
          method,
          credentials: 'same-origin',
          redirect: 'error',
          cache: 'no-store',
          ...(method === 'GET' ? { signal } : {}),
          ...(body === undefined ? {} : { headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) })
        });
        if (!response.ok) throw new Error('Tactical read/command rejected');
        return response.json();
      }
    };
  }

  private hexTransport(
    attached: Extract<ParentMessage, { type: 'attach' }>,
    signal: AbortSignal
  ): HexBoardTransport {
    return {
      request: async (method, url, body) => {
        if (this.inlineBoard) {
          throw new Error('Hex board is disabled in inline-board view');
        }
        const board = attached.apiBaseUrl + '/api/hex-boards/' + attached.scope.mapId;
        const expected = method === 'GET' ? board + '?campaignId=' + attached.scope.campaignId : board + '/commands';
        if (url !== expected) throw new Error('Unexpected hex board route');
        const response = await this.dependencies.fetch(url, {
          method,
          credentials: 'same-origin',
          redirect: 'error',
          cache: 'no-store',
          ...(method === 'GET' ? { signal } : {}),
          ...(body === undefined ? {} : { headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) })
        });
        if (!response.ok) throw new Error('Hex board read/command rejected');
        return response.json();
      }
    };
  }

  /** Local UI opt-in, not a bridge command or player authorization. Refresh always revokes it. */
  setProposalsEnabled(enabled: boolean): void {
    if (this.closed || this.inlineBoard) return;
    this.update({
      mode:
        enabled === true && this.value.snapshot !== null && !this.value.busy && !this.value.blocked
          ? 'controlled'
          : 'read-only',
      proposal: null
    });
  }

  /** Local UI opt-in for GM hex terrain editing. Refresh always revokes it. */
  setHexEditsEnabled(enabled: boolean): void {
    if (this.closed || this.inlineBoard) return;
    this.update({
      hexEditEnabled: enabled === true && this.value.hexSnapshot !== null && !this.value.busy && !this.value.blocked
    });
  }

  propose(value: unknown): void {
    const snapshot = this.value.snapshot;
    if (
      this.closed ||
      this.inlineBoard ||
      this.value.mode !== 'controlled' ||
      this.value.busy ||
      this.value.blocked ||
      !snapshot ||
      !this.current
    ) {
      return;
    }
    try {
      const intent = value as TacticalGridIntent;
      if (
        !intent ||
        intent.schemaVersion !== 'elthoria.tactical-intent.v1' ||
        intent.type !== 'move' ||
        intent.gridId !== snapshot.gridId ||
        intent.revision !== snapshot.revision ||
        intent.subject?.kind !== 'entity' ||
        typeof intent.subject.id !== 'string'
      ) {
        throw new Error('Not an entity move');
      }
      const copy = createTacticalIntent(snapshot, {
        type: 'move',
        subject: intent.subject,
        from: intent.from,
        to: intent.to
      });
      if (copy.type !== 'move') throw new Error('Not a move');
      const subject = snapshot.subjects.find(entry => entry.id === copy.subject.id);
      if (!subject || subject.position.x !== copy.from.x || subject.position.y !== copy.from.y) {
        throw new Error('Source mismatch');
      }
      this.update({
        proposal: Object.freeze({ context: bridgeContext(this.current), intent: copy }),
        message: 'Proposal only. Confirmed board is unchanged until explicit GM approval and a successful receipt.'
      });
      this.status('proposal', this.value.message, bridgeContext(this.current));
    } catch {
      this.update({ proposal: null });
      this.error(
        'invalid-proposal',
        'Only an entity move based on the displayed revision may be proposed.',
        this.value.context
      );
    }
  }

  rejectProposal(): void {
    this.update({ proposal: null });
  }

  /** The caller is the explicit trusted GM approval button, never a parent message or drop handler. */
  async persistMove(proposal: MoveProposal, commandId: string, gmApproved: boolean): Promise<void> {
    const session = this.session;
    const current = this.current;
    if (
      this.closed ||
      this.inlineBoard ||
      gmApproved !== true ||
      !proposal ||
      proposal !== this.value.proposal ||
      !session ||
      !current ||
      this.value.mode !== 'controlled' ||
      this.value.busy ||
      this.value.blocked ||
      proposal.context.generation !== current.generation ||
      !sameScope(proposal.context.scope, current.scope) ||
      proposal.context.runtimeId !== current.runtimeId
    ) {
      return;
    }
    const epoch = this.epoch;
    const context = bridgeContext(current);
    this.update({
      busy: true,
      proposal: null,
      mode: 'read-only',
      hexEditEnabled: false,
      message: 'Submitting the explicitly approved revision-bound move. No optimistic movement.'
    });
    this.status('persisting', this.value.message, context);
    try {
      await session.move(proposal.intent, commandId);
      if (this.closed || epoch !== this.epoch) return;
      this.update({
        busy: false,
        message: 'Move receipt confirmed. Read-only restored; inspectors are not mutation authority.'
      });
      this.status('ready', this.value.message, context);
    } catch {
      if (this.closed || epoch !== this.epoch) return;
      this.update({
        busy: false,
        blocked: true,
        message:
          'Move not confirmed. It may have reached the server. Refresh, inspect the revision, and obtain fresh GM approval; never replay/rebase automatically.'
      });
      this.error('move-unconfirmed', this.value.message, context);
    }
  }

  /** Explicit trusted GM terrain edit against the confirmed hex board revision. No automatic retry. */
  async persistHexTerrain(
    coordinate: string,
    terrain: string,
    commandId: string,
    gmApproved: boolean
  ): Promise<void> {
    const hexSession = this.hexSession;
    const current = this.current;
    const trimmedCoord = typeof coordinate === 'string' ? coordinate.trim() : '';
    const trimmedTerrain = typeof terrain === 'string' ? terrain.trim() : '';
    if (
      this.closed ||
      this.inlineBoard ||
      gmApproved !== true ||
      !hexSession ||
      !current ||
      !this.value.hexEditEnabled ||
      this.value.busy ||
      this.value.blocked ||
      !trimmedCoord ||
      !trimmedTerrain
    ) {
      return;
    }
    const epoch = this.epoch;
    const context = bridgeContext(current);
    this.update({
      busy: true,
      hexEditEnabled: false,
      mode: 'read-only',
      proposal: null,
      message: 'Submitting explicitly approved hex terrain edit. No optimistic mutation.'
    });
    this.status('persisting', this.value.message, context);
    try {
      await hexSession.setTerrain(trimmedCoord, trimmedTerrain, commandId);
      if (this.closed || epoch !== this.epoch) return;
      this.update({
        busy: false,
        message: 'Hex terrain edit confirmed. Read-only restored.'
      });
      this.status('ready', this.value.message, context);
    } catch {
      if (this.closed || epoch !== this.epoch) return;
      this.update({
        busy: false,
        blocked: true,
        message:
          'Hex terrain edit not confirmed. It may have reached the server. Refresh, inspect the revision, and obtain fresh GM approval; never retry automatically.'
      });
      this.error('hex-edit-unconfirmed', this.value.message, context);
    }
  }

  reportRendererError(): void {
    if (this.closed) return;
    this.rendererFailed = true;
    this.update({ mode: 'read-only', hexEditEnabled: false, proposal: null, blocked: true });
    this.error(
      'renderer-failed',
      'Renderer unavailable. No board state was changed; reload this document to retry.',
      this.value.context
    );
  }

  private update(patch: Partial<PanelState>): void {
    this.value = Object.freeze({
      ...this.value,
      ...patch,
      ...(this.inlineBoard
        ? { mode: 'read-only' as const, hexEditEnabled: false, hexSnapshot: null, proposal: null }
        : {})
    });
    this.dependencies.changed(this.value);
  }

  private status(status: PanelStatus, message: string, context: BridgeContext): void {
    this.dependencies.send({ protocol: PLAY_PANELS_PROTOCOL, type: 'status', ...context, status, message });
  }

  private error(code: string, message: string, context: BridgeContext | null): void {
    this.dependencies.send({
      protocol: PLAY_PANELS_PROTOCOL,
      type: 'error',
      requestId: context?.requestId ?? null,
      generation: context?.generation ?? null,
      scope: context?.scope ?? null,
      runtimeId: context?.runtimeId ?? null,
      code,
      message
    });
  }

  private clearOwned(): void {
    ++this.epoch;
    this.reads?.abort();
    this.reads = null;
    this.inspectors?.destroy();
    this.inspectors = null;
    this.session?.dispose();
    this.session = null;
    this.hexSession?.dispose();
    this.hexSession = null;
    this.update({
      snapshot: null,
      hexSnapshot: null,
      proposal: null,
      mode: 'read-only',
      hexEditEnabled: false,
      busy: false
    });
  }

  destroy(): void {
    this.closed = true;
    this.clearOwned();
    this.current = null;
    this.update(initialState());
  }
}
