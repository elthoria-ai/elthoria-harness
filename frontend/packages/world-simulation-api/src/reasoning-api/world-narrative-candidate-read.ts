import type { Observable } from 'rxjs';
import { assertReasoningSnapshotBudget } from './reasoning-size-budget';
import {
  WORLD_NARRATIVE_CANDIDATE_SCHEMA_VERSION, WORLD_NARRATIVE_CANDIDATE_SET_SCHEMA_VERSION
} from '../contracts/world-narrative-candidate.model';
import type {
  WorldNarrativeCandidate, WorldNarrativeCandidateKind, WorldNarrativeCandidateSet, WorldNarrativeChoice
} from '../contracts/world-narrative-candidate.model';

export interface WorldSimulationInspectionScope { readonly campaignId: number; readonly simulationId: number; }
export interface WorldNarrativeCandidateReadPort {
  candidates(scope: WorldSimulationInspectionScope, limit?: number): Observable<WorldNarrativeCandidateSet>;
}
export type WorldNarrativeCandidateReadErrorCode =
  | 'INVALID_SCOPE' | 'INVALID_LIMIT' | 'INVALID_CANDIDATE_SET'
  | 'INVALID_MCP_RESULT' | 'MCP_TOOL_ERROR' | 'TRANSPORT_ERROR';

export class WorldNarrativeCandidateReadError extends Error {
  constructor(readonly code: WorldNarrativeCandidateReadErrorCode) {
    super('World narrative candidate read failed (' + code + ').');
    this.name = 'WorldNarrativeCandidateReadError';
  }
}

export function readWorldSimulationInspectionScope(value: unknown): WorldSimulationInspectionScope {
  const scope = record(value, 'INVALID_SCOPE');
  return Object.freeze({
    campaignId: positiveId(scope['campaignId'], 'INVALID_SCOPE'),
    simulationId: positiveId(scope['simulationId'], 'INVALID_SCOPE')
  });
}

export function readWorldNarrativeCandidateLimit(value: unknown = 12): number {
  if (typeof value !== 'number' || !Number.isSafeInteger(value) || value < 1 || value > 24) {
    throw new WorldNarrativeCandidateReadError('INVALID_LIMIT');
  }
  return value;
}

export function readWorldNarrativeCandidateSet(
  value: unknown, scope: WorldSimulationInspectionScope
): WorldNarrativeCandidateSet {
  const capturedScope = readWorldSimulationInspectionScope(scope);
  const set = record(value);
  schema(set['schemaVersion'], WORLD_NARRATIVE_CANDIDATE_SET_SCHEMA_VERSION);
  const simulationId = positiveId(set['simulationId'], 'INVALID_CANDIDATE_SET');
  if (simulationId !== capturedScope.simulationId) invalid();
  const snapshot = Object.freeze({
    schemaVersion: WORLD_NARRATIVE_CANDIDATE_SET_SCHEMA_VERSION,
    candidateSetId: text(set['candidateSetId'], 2048),
    simulationId,
    simulationRunId: nullableText(set['simulationRunId'], 2048),
    week: week(set['week']),
    basisToken: text(set['basisToken'], 4096),
    candidates: list(set['candidates'], 24, candidate)
  });
  try { assertReasoningSnapshotBudget(snapshot); } catch { invalid(); }
  return snapshot;
}

function candidate(value: unknown): WorldNarrativeCandidate {
  const item = record(value);
  schema(item['schemaVersion'], WORLD_NARRATIVE_CANDIDATE_SCHEMA_VERSION);
  const kind = item['kind'];
  if (kind !== 'PLAYER_ACTION' && kind !== 'POSSIBLE_EVENT' && kind !== 'QUEST' && kind !== 'STORY_THREAD') invalid();
  return Object.freeze({
    schemaVersion: WORLD_NARRATIVE_CANDIDATE_SCHEMA_VERSION,
    id: text(item['id'], 2048), kind: kind as WorldNarrativeCandidateKind, week: week(item['week']),
    title: text(item['title'], 4096), summary: text(item['summary'], 32768),
    sourceKind: text(item['sourceKind'], 256), sourceId: nullableText(item['sourceId'], 2048),
    targetId: nullableText(item['targetId'], 2048), targetName: nullableText(item['targetName'], 4096),
    locationId: nullableText(item['locationId'], 2048), locationLabel: nullableText(item['locationLabel'], 4096),
    plausibility: score(item['plausibility']), urgency: score(item['urgency']),
    risk: score(item['risk']), informationValue: score(item['informationValue']),
    expiresInWeeks: nullableExpiry(item['expiresInWeeks']),
    evidenceLabels: list(item['evidenceLabels'], 256, v => text(v, 8192)),
    tags: list(item['tags'], 256, v => text(v, 1024)),
    choices: list(item['choices'], 128, choice)
  });
}

function choice(value: unknown): WorldNarrativeChoice {
  const item = record(value);
  return Object.freeze({
    id: text(item['id'], 2048), label: text(item['label'], 4096),
    actionId: nullableText(item['actionId'], 2048), branchKey: nullableText(item['branchKey'], 2048),
    traits: list(item['traits'], 256, v => text(v, 1024)),
    sourceEventIds: list(item['sourceEventIds'], 4096, v => text(v, 2048)),
    sourcePressurePacketIds: list(item['sourcePressurePacketIds'], 4096, v => text(v, 2048)),
    sourceSituationIds: list(item['sourceSituationIds'], 4096, v => text(v, 2048))
  });
}

function invalid(): never { throw new WorldNarrativeCandidateReadError('INVALID_CANDIDATE_SET'); }
function record(value: unknown, code: WorldNarrativeCandidateReadErrorCode = 'INVALID_CANDIDATE_SET'): Record<string, unknown> {
  if (!value || typeof value !== 'object' || Array.isArray(value)) throw new WorldNarrativeCandidateReadError(code);
  return value as Record<string, unknown>;
}
function positiveId(value: unknown, code: WorldNarrativeCandidateReadErrorCode): number {
  if (typeof value !== 'number' || !Number.isSafeInteger(value) || value < 1) throw new WorldNarrativeCandidateReadError(code);
  return value;
}
function text(value: unknown, max: number): string {
  if (typeof value !== 'string' || value.length > max || !value.trim()) invalid();
  return value;
}
function nullableText(value: unknown, max: number): string | null {
  if (value === undefined || value === null) return null;
  if (typeof value !== 'string' || value.length > max) invalid();
  return value;
}
function schema(value: unknown, expected: string): void { if (value !== expected) invalid(); }
function week(value: unknown): number {
  if (typeof value !== 'number' || !Number.isSafeInteger(value) || value < 0 || value > 2147483647) invalid();
  return value;
}
function nullableExpiry(value: unknown): number | null {
  if (value === undefined || value === null) return null;
  const result = week(value);
  if (result < 1) invalid();
  return result;
}
function score(value: unknown): number {
  if (typeof value !== 'number' || !Number.isFinite(value) || value < 0 || value > 1) invalid();
  return value;
}
function list<T>(value: unknown, max: number, read: (item: unknown) => T): readonly T[] {
  if (!Array.isArray(value) || value.length > max) invalid();
  return Object.freeze(Array.from(value, read));
}
