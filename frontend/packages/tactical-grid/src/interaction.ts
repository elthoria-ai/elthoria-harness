import { normalizeLayout, type Position, type TacticalLayout } from './geometry.js';

export type TacticalInteractionMode = 'legacy' | 'controlled' | 'read-only';
export interface TacticalViewContext {
  readonly gridId: string;
  readonly revision: string;
  readonly width: number;
  readonly height: number;
  readonly layout: TacticalLayout;
}
export type TacticalSubjectKind = 'marker' | 'entity' | 'loot' | 'trap' | 'puzzle' | 'obstacle';
export interface TacticalSubject {
  readonly kind: TacticalSubjectKind;
  /** Null means resolve the layer at `from` against the exact revision; never invent an entity ID. */
  readonly id: string | null;
}
interface IntentBasis {
  readonly schemaVersion: 'elthoria.tactical-intent.v1';
  readonly gridId: string;
  readonly revision: string;
}
export type TacticalGridIntent = IntentBasis & (
  | { readonly type: 'select' | 'explore'; readonly position: Readonly<Position> }
  | { readonly type: 'move'; readonly subject: TacticalSubject; readonly from: Readonly<Position>; readonly to: Readonly<Position> }
  | { readonly type: 'set-layout'; readonly layout: TacticalLayout }
  | { readonly type: 'undo' }
);
export type TacticalRequest =
  | { readonly type: 'select' | 'explore'; readonly position: Position }
  | { readonly type: 'move'; readonly subject: TacticalSubject; readonly from: Position; readonly to: Position }
  | { readonly type: 'set-layout'; readonly layout: TacticalLayout }
  | { readonly type: 'undo' };

function nonblank(value: unknown, name: string): asserts value is string {
  if (typeof value !== 'string' || !value.trim() || value.length > 256) throw new TypeError('Invalid ' + name);
}

export function copyTacticalContext(value: TacticalViewContext): TacticalViewContext {
  nonblank(value?.gridId, 'grid identity');
  nonblank(value?.revision, 'authoring revision');
  if (!Number.isSafeInteger(value.width) || !Number.isSafeInteger(value.height)
    || value.width < 1 || value.height < 1 || value.width > 512 || value.height > 512
    || value.width * value.height > 65536) throw new RangeError('Invalid tactical dimensions');
  return Object.freeze({ gridId: value.gridId, revision: value.revision,
    width: value.width, height: value.height, layout: Object.freeze({ ...normalizeLayout(value.layout) }) });
}

function position(value: Position, context: TacticalViewContext): Readonly<Position> {
  if (!value || !Number.isSafeInteger(value.x) || !Number.isSafeInteger(value.y)
    || value.x < 0 || value.y < 0 || value.x >= context.width || value.y >= context.height) {
    throw new RangeError('Position is outside the tactical grid');
  }
  return Object.freeze({ x: value.x, y: value.y });
}

function subject(value: TacticalSubject): TacticalSubject {
  if (!value || !['marker', 'entity', 'loot', 'trap', 'puzzle', 'obstacle'].includes(value.kind)) {
    throw new TypeError('Invalid tactical subject kind');
  }
  if (value.id !== null) nonblank(value.id, 'subject identity');
  return Object.freeze({ kind: value.kind, id: value.id });
}

/** Allowlisted request only: a view cannot claim a move, reveal, undo or layout change succeeded. */
export function createTacticalIntent(value: TacticalViewContext, request: TacticalRequest): TacticalGridIntent {
  const context = copyTacticalContext(value);
  const basis: IntentBasis = { schemaVersion: 'elthoria.tactical-intent.v1', gridId: context.gridId, revision: context.revision };
  switch (request?.type) {
    case 'select': case 'explore':
      return Object.freeze({ ...basis, type: request.type, position: position(request.position, context) });
    case 'set-layout':
      return Object.freeze({ ...basis, type: request.type, layout: Object.freeze({ ...normalizeLayout(request.layout) }) });
    case 'undo': return Object.freeze({ ...basis, type: 'undo' });
    case 'move': {
      const from = position(request.from, context);
      const to = position(request.to, context);
      if (from.x === to.x && from.y === to.y) throw new RangeError('Move destination equals source');
      return Object.freeze({ ...basis, type: 'move', subject: subject(request.subject), from, to });
    }
    default: throw new TypeError('Unsupported tactical request');
  }
}

/** Framework-neutral intent adapter. No transport, optimistic state writes, dice, fog or game rules. */
export class TacticalGridController {
  private context: TacticalViewContext | null = null;
  private drag: { readonly subject: TacticalSubject; readonly from: Readonly<Position> } | null = null;

  setContext(value: TacticalViewContext | null): void {
    let next: TacticalViewContext | null;
    try { next = value === null ? null : copyTacticalContext(value); }
    catch (error) { this.context = null; this.drag = null; throw error; }
    const current = this.context;
    if (!current || !next || current.gridId !== next.gridId || current.revision !== next.revision
      || current.width !== next.width || current.height !== next.height
      || current.layout.gridType !== next.layout.gridType || current.layout.offsetType !== next.layout.offsetType) {
      this.drag = null;
    }
    this.context = next;
  }

  request(request: TacticalRequest): TacticalGridIntent | null {
    return this.context ? createTacticalIntent(this.context, request) : null;
  }

  beginDrag(value: TacticalSubject, from: Position): boolean {
    this.drag = null;
    if (!this.context) return false;
    this.drag = Object.freeze({ subject: subject(value), from: position(from, this.context) });
    return true;
  }

  previewDrop(to: Position): TacticalGridIntent | null {
    return this.context && this.drag ? createTacticalIntent(this.context, {
      type: 'move', subject: this.drag.subject, from: this.drag.from, to
    }) : null;
  }

  drop(to: Position): TacticalGridIntent | null {
    try { return this.previewDrop(to); }
    finally { this.drag = null; }
  }

  cancelDrag(): void { this.drag = null; }
}
