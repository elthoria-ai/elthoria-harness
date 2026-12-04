import { map } from 'rxjs/operators';
import {
  WORLD_SIMULATION_ADVANCE_COMMAND_SCHEMA_VERSION, WORLD_SIMULATION_ADVANCE_RESULT_SCHEMA_VERSION,
  WORLD_SIMULATION_CREATE_COMMAND_SCHEMA_VERSION, WORLD_SIMULATION_DELETE_RESULT_SCHEMA_VERSION,
  WORLD_SIMULATION_SET_PRIMARY_COMMAND_SCHEMA_VERSION, WorldSimulationAdvanceInput, WorldSimulationAdvanceResult,
  WorldSimulationCommandSummary, WorldSimulationCreateInput, WorldSimulationDeleteResult, WorldSimulationSetPrimaryInput
} from './world-simulation-command-api.model';
import type { WorldSimulationCommandPort, WorldSimulationCommandSource } from './world-simulation-command.port';
import { WORLD_SIMULATION_SUMMARY_SCHEMA_VERSION } from '../contracts/world-simulation-session-contract.model';

export class WorldSimulationCommandAdapter implements WorldSimulationCommandPort {
  readonly #source: WorldSimulationCommandSource;
  constructor(source: WorldSimulationCommandSource) { this.#source = source; }

  create(gameId: number, input: WorldSimulationCreateInput) {
    const blankCanvas = input.blankCanvas ?? false;
    return this.#source.create(gameId, {
      schemaVersion: WORLD_SIMULATION_CREATE_COMMAND_SCHEMA_VERSION,
      name: input.name, seed: input.seed, difficultyPreset: input.difficultyPreset ?? 'Balanced',
      maxAgents: input.maxAgents ?? 60, writeJournal: input.writeJournal ?? true,
      generateWorldMap: blankCanvas ? false : (input.generateWorldMap ?? true),
      blankCanvas, writeLore: input.writeLore ?? true, includeStoryNpcs: input.includeStoryNpcs ?? true,
      worldTheme: input.worldTheme, mapWidth: input.mapWidth ?? 30, mapHeight: input.mapHeight ?? 20,
      settingsOverrides: input.settingsOverrides
    }).pipe(map(result => requireSummaryResult(result, 'create result', { gameId })));
  }

  advance(simulationId: number, input: WorldSimulationAdvanceInput) {
    return this.#source.advance(simulationId, {
      ...input, schemaVersion: WORLD_SIMULATION_ADVANCE_COMMAND_SCHEMA_VERSION, weeks: normalizeWeeks(input.weeks)
    }).pipe(map(result => requireAdvanceResult(result, simulationId)));
  }

  setPrimary(simulationId: number, input: WorldSimulationSetPrimaryInput) {
    return this.#source.setPrimary(simulationId, {
      ...input, schemaVersion: WORLD_SIMULATION_SET_PRIMARY_COMMAND_SCHEMA_VERSION
    }).pipe(map(result => requireSummaryResult(result, 'set-primary result', { simulationId, primary: input.primary })));
  }

  delete(simulationId: number) {
    return this.#source.delete(simulationId).pipe(map(result => requireDeleteResult(result, simulationId)));
  }
}

interface SummaryExpectation { readonly gameId?: number; readonly simulationId?: number; readonly primary?: boolean; }
function requireSummaryResult(result: WorldSimulationCommandSummary, label: string, expected: SummaryExpectation): WorldSimulationCommandSummary {
  const compatible = requireSchema(result, WORLD_SIMULATION_SUMMARY_SCHEMA_VERSION, label);
  if (!isInteger(compatible.id) || !isInteger(compatible.gameId) || !isInteger(compatible.currentWeek)
    || typeof compatible.name !== 'string' || typeof compatible.season !== 'string'
    || typeof compatible.status !== 'string' || typeof compatible.primary !== 'boolean'
    || (expected.gameId !== undefined && compatible.gameId !== expected.gameId)
    || (expected.simulationId !== undefined && compatible.id !== expected.simulationId)
    || (expected.primary !== undefined && compatible.primary !== expected.primary)) {
    throw malformedResult(label);
  }
  return compatible;
}
function requireAdvanceResult(result: WorldSimulationAdvanceResult, simulationId: number): WorldSimulationAdvanceResult {
  const compatible = requireSchema(result, WORLD_SIMULATION_ADVANCE_RESULT_SCHEMA_VERSION, 'advance result');
  if (compatible.simulationId !== simulationId || !isInteger(compatible.fromWeek) || !isInteger(compatible.toWeek)
    || compatible.toWeek < compatible.fromWeek || !Array.isArray(compatible.weeks)
    || !compatible.weeks.every(isWeekReport)) {
    throw malformedResult('advance result');
  }
  return compatible;
}
function requireDeleteResult(result: WorldSimulationDeleteResult, simulationId: number): WorldSimulationDeleteResult {
  const compatible = requireSchema(result, WORLD_SIMULATION_DELETE_RESULT_SCHEMA_VERSION, 'delete result');
  if (compatible.simulationId !== simulationId || compatible.deleted !== true) throw malformedResult('delete result');
  return compatible;
}
function isWeekReport(value: unknown): boolean {
  if (!isRecord(value)) return false;
  return isInteger(value['week']) && isNullableString(value['title']) && isRecordArray(value['majorEvents'])
    && isRecordArray(value['newIncidents']) && isStringArray(value['worldChanges'])
    && isStringArray(value['relationshipChanges']) && isRecordArray(value['npcConversations'])
    && isRecordArray(value['gameplayChoices']) && (value['oracle'] === null || isRecord(value['oracle']));
}
function isInteger(value: unknown): value is number { return typeof value === 'number' && Number.isInteger(value); }
function isNullableString(value: unknown): boolean { return value === null || typeof value === 'string'; }
function isStringArray(value: unknown): boolean { return Array.isArray(value) && value.every(entry => typeof entry === 'string'); }
function isRecordArray(value: unknown): boolean { return Array.isArray(value) && value.every(isRecord); }
function isRecord(value: unknown): value is Record<string, unknown> { return typeof value === 'object' && value !== null && !Array.isArray(value); }
function malformedResult(label: string): Error { return new Error(`Malformed world-simulation ${label}.`); }
function normalizeWeeks(weeks: number | undefined): number {
  return !Number.isFinite(weeks) ? 1 : Math.max(1, Math.min(8, Math.trunc(weeks as number)));
}
function requireSchema<T extends { readonly schemaVersion?: string }>(result: T, expected: string, label: string): T {
  if (!result || result.schemaVersion !== expected) {
    throw new Error(`Incompatible world-simulation ${label} schema: ${result?.schemaVersion ?? 'missing'}.`);
  }
  return result;
}
