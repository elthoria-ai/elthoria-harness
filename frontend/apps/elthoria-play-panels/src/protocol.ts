export const PLAY_PANELS_PROTOCOL = 'elthoria.play-panels.v1' as const;
export const PRODUCT_PROXY_PREFIX = '/api/agents/chat/product/';
export const CANDIDATE_LIMIT = 12;
export type PanelView = 'full' | 'inline-board';

/** Document-owned capability, never a bridge-controlled mode. Ambiguous view selectors fail closed. */
export function readPanelView(fragment: string): PanelView {
  // Asset requests intentionally accept no query parameters. A fixed fragment
  // selects this document's capability without widening the host HTTP surface.
  if (fragment === '') return 'full';
  if (fragment !== '#inline-board') throw new TypeError('Unsupported play-panels view');
  return 'inline-board';
}

export interface PlayScope {
  readonly campaignId: number;
  readonly simulationId?: number;
  readonly savedGridId?: number;
  readonly mapId?: number;
}

export interface BridgeContext {
  readonly requestId: string;
  readonly generation: number;
  readonly scope: PlayScope;
  readonly runtimeId: string;
}

export type ParentMessage = BridgeContext & { readonly protocol: typeof PLAY_PANELS_PROTOCOL } & (
  | { readonly type: 'attach'; readonly apiBaseUrl: string }
  | { readonly type: 'refresh' | 'disconnect' }
);

export type PanelStatus = 'loading' | 'ready' | 'disconnected' | 'proposal' | 'persisting';
export type CreateWorkspaceKind = 'campaign' | 'simulation' | 'tactical' | 'hex';

export type ChildMessage =
  | { readonly protocol: typeof PLAY_PANELS_PROTOCOL; readonly type: 'ready' }
  | {
      readonly protocol: typeof PLAY_PANELS_PROTOCOL;
      readonly type: 'open-create';
      readonly kind: CreateWorkspaceKind;
    }
  | (BridgeContext & {
      readonly protocol: typeof PLAY_PANELS_PROTOCOL;
      readonly type: 'status';
      readonly status: PanelStatus;
      readonly message: string;
    })
  | {
      readonly protocol: typeof PLAY_PANELS_PROTOCOL;
      readonly type: 'error';
      readonly requestId: string | null;
      readonly generation: number | null;
      readonly scope: PlayScope | null;
      readonly runtimeId: string | null;
      readonly code: string;
      readonly message: string;
    };

function record(value: unknown): Record<string, unknown> {
  if (
    !value ||
    typeof value !== 'object' ||
    Array.isArray(value) ||
    ![Object.prototype, null].includes(Object.getPrototypeOf(value))
  ) {
    throw new TypeError('Expected plain message object');
  }
  for (const descriptor of Object.values(Object.getOwnPropertyDescriptors(value))) {
    if (!('value' in descriptor)) throw new TypeError('Message accessors are not supported');
  }
  return value as Record<string, unknown>;
}

function fields(value: Record<string, unknown>, required: string[], optional: string[] = []): void {
  const keys = Reflect.ownKeys(value);
  if (
    keys.some(key => typeof key !== 'string' || ![...required, ...optional].includes(key)) ||
    required.some(key => !Object.prototype.hasOwnProperty.call(value, key))
  ) {
    throw new TypeError('Unknown or missing message field');
  }
}

function identity(value: unknown): number {
  if (typeof value !== 'number' || !Number.isSafeInteger(value) || value < 1) {
    throw new TypeError('Positive safe integer required');
  }
  return value;
}

function safeTextId(value: unknown): string {
  if (
    typeof value !== 'string' ||
    value.length > 128 ||
    /[^A-Za-z0-9._:-]/.test(value) ||
    !/^[A-Za-z0-9][A-Za-z0-9._:-]*$/.test(value)
  ) {
    throw new TypeError('Invalid bounded identity');
  }
  return value;
}

export function readScope(value: unknown): PlayScope {
  const scope = record(value);
  fields(scope, ['campaignId'], ['simulationId', 'savedGridId', 'mapId']);
  return Object.freeze({
    campaignId: identity(scope['campaignId']),
    ...('simulationId' in scope ? { simulationId: identity(scope['simulationId']) } : {}),
    ...('savedGridId' in scope ? { savedGridId: identity(scope['savedGridId']) } : {}),
    ...('mapId' in scope ? { mapId: identity(scope['mapId']) } : {})
  });
}

/** Only a domain proxy prefix, never a discovered loopback origin or a remote URL. SDKs append /api/... . */
export function readApiBaseUrl(value: unknown, origin: string): string {
  if (
    typeof value !== 'string' ||
    value.length > 1024 ||
    /[\s\\%?#]/.test(value) ||
    value.startsWith('//')
  ) {
    throw new TypeError('Invalid product proxy URL');
  }
  const ownOrigin = new URL(origin);
  if (!['http:', 'https:'].includes(ownOrigin.protocol) || ownOrigin.origin !== origin) {
    throw new TypeError('Expected browser HTTP origin');
  }
  if (!value.startsWith('/') && !/^https?:\/\//.test(value)) {
    throw new TypeError('Expected absolute same-origin URL or root path');
  }
  // Inspect the raw path too: URL normalizes dot segments before returning pathname.
  const rawPath = value.startsWith('/') ? value : value.replace(/^https?:\/\/[^/]+/, '');
  const path = rawPath.replace(/\/$/, '');
  if (!path.startsWith(PRODUCT_PROXY_PREFIX)) {
    throw new TypeError('Expected product domain proxy prefix');
  }
  const segments = path.slice(PRODUCT_PROXY_PREFIX.length).split('/');
  if (
    segments.length > 12 ||
    segments.some(segment => !/^[A-Za-z0-9][A-Za-z0-9_-]{0,95}$/.test(segment))
  ) {
    throw new TypeError('Invalid product proxy path');
  }
  const url = new URL(value, origin);
  if (
    url.origin !== origin ||
    url.username ||
    url.password ||
    url.search ||
    url.hash ||
    url.pathname.replace(/\/$/, '') !== path
  ) {
    throw new TypeError('Expected credential-free same-origin product proxy');
  }
  return origin + path;
}

export function readParentMessage(value: unknown, origin: string): ParentMessage {
  const message = record(value);
  if (
    message['protocol'] !== PLAY_PANELS_PROTOCOL ||
    !['attach', 'refresh', 'disconnect'].includes(message['type'] as string)
  ) {
    throw new TypeError('Unsupported play-panels protocol or command');
  }
  fields(message, [
    'protocol',
    'type',
    'requestId',
    'generation',
    'scope',
    'runtimeId',
    ...(message['type'] === 'attach' ? ['apiBaseUrl'] : [])
  ]);
  const context = {
    protocol: PLAY_PANELS_PROTOCOL,
    requestId: safeTextId(message['requestId']),
    generation: identity(message['generation']),
    scope: readScope(message['scope']),
    runtimeId: safeTextId(message['runtimeId'])
  };
  return message['type'] === 'attach'
    ? Object.freeze({ ...context, type: 'attach', apiBaseUrl: readApiBaseUrl(message['apiBaseUrl'], origin) })
    : Object.freeze({ ...context, type: message['type'] as 'refresh' | 'disconnect' });
}

/** Source and origin are checked before even looking at untrusted data. No opener, siblings, or wildcard origins. */
export function messageFromParent(
  event: Pick<MessageEvent, 'source' | 'origin' | 'data'>,
  parent: Window,
  origin: string
): ParentMessage | null {
  if (event.source !== parent || event.origin !== origin) return null;
  return readParentMessage(event.data, origin);
}

export function sameScope(left: PlayScope, right: PlayScope): boolean {
  return (
    left.campaignId === right.campaignId &&
    left.simulationId === right.simulationId &&
    left.savedGridId === right.savedGridId &&
    left.mapId === right.mapId
  );
}

export function bridgeContext(message: BridgeContext): BridgeContext {
  return Object.freeze({
    requestId: message.requestId,
    generation: message.generation,
    scope: message.scope,
    runtimeId: message.runtimeId
  });
}
