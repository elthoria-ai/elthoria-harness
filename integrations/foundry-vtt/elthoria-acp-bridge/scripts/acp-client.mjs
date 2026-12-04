/**
 * Framework-free ACP v1 WebSocket client and VTT scene snapshot projector
 * for connecting Foundry VTT (or any browser VTT) to `elthoria acp --ws`.
 */

export const VTT_SCENE_SYNC_SCHEMA = 'elthoria.vtt-scene-sync.v1';

/**
 * Project a Foundry VTT Canvas/Scene object into Elthoria's provider-neutral
 * `elthoria.vtt-scene-sync.v1` contract.
 *
 * Fail-closed visibility rule: PLAYER snapshots always strip hidden tokens
 * and GM notes.
 */
export function extractFoundrySceneSyncSnapshot(scene, options = {}) {
  if (!scene || !scene.id) {
    throw new TypeError('A Foundry scene object with an id is required');
  }
  const campaignId = Number(options.campaignId ?? 1);
  if (!Number.isSafeInteger(campaignId) || campaignId < 1) {
    throw new TypeError('Positive campaignId is required');
  }
  const audience = options.audience === 'PLAYER' ? 'PLAYER' : 'GM';
  const playerSafe = audience === 'PLAYER';
  const rawTokens = Array.isArray(scene.tokens)
    ? scene.tokens
    : typeof scene.tokens?.contents === 'object' && Array.isArray(scene.tokens.contents)
      ? scene.tokens.contents
      : [];

  const tokens = rawTokens
    .map(tok => {
      const hidden = Boolean(tok.hidden ?? tok.document?.hidden);
      const gridSize = Number(scene.grid?.size ?? scene.dimensions?.size ?? 100) || 100;
      const x = Math.round(Number(tok.x ?? 0) / gridSize);
      const y = Math.round(Number(tok.y ?? 0) / gridSize);
      const dispositionCode = Number(tok.disposition ?? tok.document?.disposition ?? 0);
      const disposition = dispositionCode > 0 ? 'FRIENDLY' : dispositionCode < 0 ? 'HOSTILE' : 'NEUTRAL';
      const conditions = Array.isArray(tok.actor?.statuses)
        ? [...tok.actor.statuses]
        : tok.actor?.statuses instanceof Set
          ? Array.from(tok.actor.statuses)
          : [];
      return {
        tokenId: String(tok.id ?? tok._id),
        actorId: tok.actorId ? String(tok.actorId) : null,
        name: String(tok.name ?? ''),
        x,
        y,
        elevation: Math.round(Number(tok.elevation ?? 0)),
        disposition,
        hidden,
        conditions
      };
    })
    .filter(token => !playerSafe || !token.hidden);

  const gridTypeCode = scene.grid?.type;
  const gridType = gridTypeCode === 2 || gridTypeCode === 3 ? 'HEX_ODD_R'
    : gridTypeCode === 4 || gridTypeCode === 5 ? 'HEX_ODD_Q'
      : 'SQUARE';

  const gridSize = Number(scene.grid?.size ?? scene.dimensions?.size ?? 100) || 100;
  const width = Math.max(1, Math.round(Number(scene.width ?? gridSize) / gridSize));
  const height = Math.max(1, Math.round(Number(scene.height ?? gridSize) / gridSize));

  return {
    schemaVersion: VTT_SCENE_SYNC_SCHEMA,
    campaignId,
    sceneId: String(scene.id),
    sceneName: String(scene.name ?? ''),
    gridType,
    width,
    height,
    revision: String(options.revision ?? `foundry-${Date.now()}`),
    audience,
    playerSafe,
    tokens,
    gmNotes: playerSafe ? null : (options.gmNotes ?? null)
  };
}

/**
 * Minimal browser WebSocket client speaking ACP v1 JSON-RPC 2.0 over
 * `ws://127.0.0.1:<port>/acp?token=<secret>`.
 */
export class ElthoriaAcpClient {
  constructor(options = {}) {
    this.url = options.url ?? 'ws://127.0.0.1:9188/acp';
    this.token = options.token ?? '';
    this.webSocketFactory = options.webSocketFactory ?? (target => new WebSocket(target));
    this.onUpdate = options.onUpdate ?? (() => {});
    this.onPermissionRequest = options.onPermissionRequest ?? null;
    this.onStatusChange = options.onStatusChange ?? (() => {});
    this.ws = null;
    this.nextId = 1;
    this.pending = new Map();
    this.sessionId = null;
  }

  get connected() {
    return this.ws !== null && this.ws.readyState === 1;
  }

  connect() {
    if (!this.token || !this.token.trim()) {
      return Promise.reject(new Error('Elthoria ACP auth token is required'));
    }
    const separator = this.url.includes('?') ? '&' : '?';
    const fullUrl = `${this.url}${separator}token=${encodeURIComponent(this.token.trim())}`;
    return new Promise((resolve, reject) => {
      const ws = this.webSocketFactory(fullUrl);
      this.ws = ws;
      ws.onopen = () => {
        this.onStatusChange('connected');
        resolve();
      };
      ws.onerror = err => {
        this.onStatusChange('error');
        reject(err instanceof Error ? err : new Error('Failed to connect to Elthoria ACP bridge'));
      };
      ws.onclose = () => {
        this.onStatusChange('disconnected');
        for (const { reject: fail } of this.pending.values()) {
          fail(new Error('Elthoria ACP WebSocket closed'));
        }
        this.pending.clear();
        this.ws = null;
        this.sessionId = null;
      };
      ws.onmessage = event => {
        this.handleMessage(String(event.data ?? ''));
      };
    });
  }

  disconnect() {
    if (this.ws) {
      this.ws.close();
      this.ws = null;
      this.sessionId = null;
    }
  }

  async initialize(clientInfo = { name: 'elthoria-foundry-vtt', version: '0.1.0' }) {
    return this.request('initialize', {
      protocolVersion: 1,
      clientCapabilities: {},
      clientInfo
    });
  }

  async newSession(params = {}) {
    const result = await this.request('session/new', params);
    this.sessionId = result?.sessionId ?? null;
    return result;
  }

  async prompt(text, embeddedContext = null) {
    if (!this.sessionId) {
      throw new Error('ACP session is not open; call newSession() first');
    }
    const blocks = [{ type: 'text', text: String(text) }];
    if (embeddedContext) {
      blocks.push({
        type: 'resource',
        resource: {
          uri: 'elthoria://vtt/foundry/scene',
          mimeType: 'application/json',
          text: typeof embeddedContext === 'string' ? embeddedContext : JSON.stringify(embeddedContext)
        }
      });
    }
    return this.request('session/prompt', {
      sessionId: this.sessionId,
      prompt: blocks
    });
  }

  cancel() {
    if (!this.connected || !this.sessionId) return;
    this.sendRaw({
      jsonrpc: '2.0',
      method: 'session/cancel',
      params: { sessionId: this.sessionId }
    });
  }

  request(method, params) {
    if (!this.connected) {
      return Promise.reject(new Error('Not connected to Elthoria ACP bridge'));
    }
    const id = this.nextId++;
    return new Promise((resolve, reject) => {
      this.pending.set(id, { resolve, reject });
      this.sendRaw({ jsonrpc: '2.0', id, method, params });
    });
  }

  sendRaw(frame) {
    this.ws.send(JSON.stringify(frame));
  }

  handleMessage(raw) {
    let msg;
    try {
      msg = JSON.parse(raw);
    } catch {
      return;
    }
    if (msg.id !== undefined && this.pending.has(msg.id)) {
      const { resolve, reject } = this.pending.get(msg.id);
      this.pending.delete(msg.id);
      if (msg.error) {
        reject(new Error(msg.error.message || `ACP error ${msg.error.code}`));
      } else {
        resolve(msg.result);
      }
      return;
    }
    if (msg.method === 'session/update') {
      this.onUpdate(msg.params);
      return;
    }
    if (msg.method === 'session/request_permission' && msg.id !== undefined) {
      Promise.resolve(
        this.onPermissionRequest
          ? this.onPermissionRequest(msg.params)
          : { outcome: { outcome: 'selected', optionId: 'reject_once' } }
      ).then(result => {
        this.sendRaw({ jsonrpc: '2.0', id: msg.id, result });
      });
    }
  }
}
