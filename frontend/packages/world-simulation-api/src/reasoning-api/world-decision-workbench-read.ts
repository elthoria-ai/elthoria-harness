import type { Observable } from 'rxjs';
import { assertReasoningSnapshotBudget } from './reasoning-size-budget';
import { WORLD_SIMULATION_DECISION_WORKBENCH_SCHEMA_VERSION } from '../contracts/world-decision-workbench.model';
import type {
  WorldDecisionOption, WorldDecisionConsequenceForecast, WorldDecisionNode,
  WorldDecisionTerminalRisk, WorldDecisionWorkbenchSummary, WorldSimulationDecisionWorkbench
} from '../contracts/world-decision-workbench.model';
import { readWorldSimulationInspectionScope } from './world-narrative-candidate-read';
import type { WorldSimulationInspectionScope } from './world-narrative-candidate-read';

export interface WorldDecisionWorkbenchReadPort {
  read(scope: WorldSimulationInspectionScope): Observable<WorldSimulationDecisionWorkbench>;
}
export type WorldDecisionWorkbenchReadErrorCode =
  | 'INVALID_SCOPE' | 'INVALID_WORKBENCH' | 'INVALID_MCP_RESULT' | 'MCP_TOOL_ERROR' | 'TRANSPORT_ERROR';

export class WorldDecisionWorkbenchReadError extends Error {
  constructor(readonly code: WorldDecisionWorkbenchReadErrorCode) {
    super('World decision workbench read failed (' + code + ').');
    this.name = 'WorldDecisionWorkbenchReadError';
  }
}

export function captureWorldDecisionWorkbenchScope(value: unknown): WorldSimulationInspectionScope {
  try { return readWorldSimulationInspectionScope(value); }
  catch { throw new WorldDecisionWorkbenchReadError('INVALID_SCOPE'); }
}

export function readWorldSimulationDecisionWorkbench(
  value: unknown, scope: WorldSimulationInspectionScope
): WorldSimulationDecisionWorkbench {
  const captured = captureWorldDecisionWorkbenchScope(scope);
  try {
    const item = record(value);
    if (item['schemaVersion'] !== WORLD_SIMULATION_DECISION_WORKBENCH_SCHEMA_VERSION
        || item['simulationId'] !== captured.simulationId) invalid();
    const choices = list(item['choices'], 12, choice);
    const consequences = list(item['consequences'], 24, consequence);
    const terminalRisks = list(item['terminalRisks'], 12, terminalRisk);
    const summary = readSummary(item['summary'], choices.length, consequences.length, terminalRisks.length);
    const budget = { remaining: 1024, seen: new WeakSet<object>() };
    const snapshot = Object.freeze({
      schemaVersion: WORLD_SIMULATION_DECISION_WORKBENCH_SCHEMA_VERSION,
      simulationId: captured.simulationId,
      week: integer(item['week']), title: nullableText(item['title'], 4096), summary,
      choices, consequences,
      decisionTree: item['decisionTree'] == null ? null : node(item['decisionTree'], 0, budget),
      terminalRisks
    });
    assertReasoningSnapshotBudget(snapshot);
    return snapshot;
  } catch {
    throw new WorldDecisionWorkbenchReadError('INVALID_WORKBENCH');
  }
}

function readSummary(value: unknown, choices: number, consequences: number, risks: number): WorldDecisionWorkbenchSummary {
  const item = record(value);
  const result = Object.freeze({
    choiceCount: count(item['choiceCount']), includedChoiceCount: count(item['includedChoiceCount']),
    directChoiceCount: count(item['directChoiceCount']), investigativeChoiceCount: count(item['investigativeChoiceCount']),
    highPriorityChoiceCount: count(item['highPriorityChoiceCount']),
    consequenceCount: count(item['consequenceCount']), includedConsequenceCount: count(item['includedConsequenceCount']),
    dueConsequenceCount: count(item['dueConsequenceCount']), terminalRiskCount: count(item['terminalRiskCount']),
    includedTerminalRiskCount: count(item['includedTerminalRiskCount'])
  });
  if (result.includedChoiceCount !== choices || result.includedConsequenceCount !== consequences
      || result.includedTerminalRiskCount !== risks || result.choiceCount < choices
      || result.consequenceCount < consequences || result.terminalRiskCount < risks
      || result.directChoiceCount > result.choiceCount || result.investigativeChoiceCount > result.choiceCount
      || result.highPriorityChoiceCount > result.choiceCount || result.dueConsequenceCount > result.consequenceCount) invalid();
  return result;
}

function choice(value: unknown): WorldDecisionOption {
  const item = record(value);
  const action = record(item['action']);
  const sources = record(item['sources']);
  if (typeof action['preparable'] !== 'boolean') invalid();
  const continuity = item['continuity'] == null ? null : record(item['continuity']);
  const visibility = item['visibility'] == null ? null : record(item['visibility']);
  return Object.freeze({
    id: text(item['id'], 2048), label: nullableText(item['label'], 4096),
    description: nullableText(item['description'], 32768),
    importanceScore: finite(item['importanceScore']), magnitude: finite(item['magnitude']),
    relativeBand: nullableText(item['relativeBand'], 1024),
    action: Object.freeze({ actionId: nullableText(action['actionId'], 2048),
      targetId: nullableText(action['targetId'], 2048), preparable: action['preparable'] }),
    sources: Object.freeze({ eventIds: strings(sources['eventIds'], 2048),
      pressurePacketIds: strings(sources['pressurePacketIds'], 2048), situationIds: strings(sources['situationIds'], 2048) }),
    domains: strings(item['domains']), risks: strings(item['risks']), opportunities: strings(item['opportunities']),
    rewards: rewards(item['rewards']),
    continuity: continuity === null ? null : Object.freeze({ source: nullableText(continuity['source'], 1024),
      score: finite(continuity['score']), reasonTags: strings(continuity['reasonTags']), sourceTags: strings(continuity['sourceTags']) }),
    visibility: visibility === null ? null : Object.freeze({ playerKnowledge: nullableText(visibility['playerKnowledge'], 1024),
      revealLevel: nullableText(visibility['revealLevel'], 1024), presentationMode: nullableText(visibility['presentationMode'], 1024),
      score: finite(visibility['score']), reasonTags: strings(visibility['reasonTags']), evidenceLabels: strings(visibility['evidenceLabels']) })
  });
}

function consequence(value: unknown): WorldDecisionConsequenceForecast {
  const item = record(value);
  return Object.freeze({
    id: text(item['id'], 2048), title: nullableText(item['title'], 4096),
    description: nullableText(item['description'], 32768), status: nullableText(item['status'], 1024),
    weekDue: integer(item['weekDue']), importanceScore: finite(item['importanceScore']),
    magnitude: finite(item['magnitude']), horizon: nullableText(item['horizon'], 1024),
    domains: strings(item['domains']), sourceTags: strings(item['sourceTags'])
  });
}

function node(value: unknown, depth: number, budget: { remaining: number; seen: WeakSet<object> }): WorldDecisionNode {
  if (depth > 4 || budget.remaining-- <= 0) invalid();
  const item = record(value);
  if (budget.seen.has(item)) invalid();
  budget.seen.add(item);
  return Object.freeze({
    id: nullableText(item['id'], 2048), kind: nullableText(item['kind'], 1024),
    label: nullableText(item['label'], 4096), summary: nullableText(item['summary'], 32768),
    actionId: nullableText(item['actionId'], 2048), depth: integer(item['depth']),
    score: finite(item['score']), magnitude: finite(item['magnitude']),
    children: list(item['children'], 12, child => node(child, depth + 1, budget))
  });
}

function terminalRisk(value: unknown): WorldDecisionTerminalRisk {
  const item = record(value);
  return Object.freeze({ terminalId: text(item['terminalId'], 2048), label: nullableText(item['label'], 4096),
    pressure: finite(item['pressure']), probability: finite(item['probability']),
    horizonWeeks: integer(item['horizonWeeks']), drivers: strings(item['drivers']) });
}
function rewards(value: unknown): Readonly<Record<string, number>> {
  const item = record(value);
  const entries = Object.entries(item);
  if (entries.length > 16) invalid();
  return Object.freeze(Object.fromEntries(entries.map(([key, amount]) => [text(key, 2048), finite(amount)])));
}
function record(value: unknown): Record<string, unknown> {
  if (!value || typeof value !== 'object' || Array.isArray(value)) invalid();
  return value as Record<string, unknown>;
}
function text(value: unknown, max: number): string {
  if (typeof value !== 'string' || value.length > max || !value.trim()) invalid();
  return value;
}
function nullableText(value: unknown, max: number): string | null {
  if (value == null) return null;
  if (typeof value !== 'string' || value.length > max) invalid();
  return value;
}
function finite(value: unknown): number {
  if (typeof value !== 'number' || !Number.isFinite(value)) invalid();
  return value;
}
function integer(value: unknown): number {
  const result = finite(value);
  if (!Number.isInteger(result) || result < -2147483648 || result > 2147483647) invalid();
  return result;
}
function count(value: unknown): number {
  const result = integer(value);
  if (result < 0) invalid();
  return result;
}
function strings(value: unknown, maxText = 8192): readonly string[] { return list(value, 24, item => text(item, maxText)); }
function list<T>(value: unknown, max: number, read: (item: unknown) => T): readonly T[] {
  if (!Array.isArray(value) || value.length > max) invalid();
  return Object.freeze(Array.from(value, read));
}
function invalid(): never { throw new WorldDecisionWorkbenchReadError('INVALID_WORKBENCH'); }
