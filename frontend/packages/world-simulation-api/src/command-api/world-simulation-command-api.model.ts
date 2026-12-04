import type { WorldChronologyWeek } from '../contracts/world-chronology.model';
import type { SimSummaryMetrics, SimStatus, Season, WorldTheme } from '../contracts/world-simulation-session-contract.model';
import { WORLD_SIMULATION_SUMMARY_SCHEMA_VERSION } from '../contracts/world-simulation-session-contract.model';

export const WORLD_SIMULATION_COMMAND_API_VERSION = 'elthoria.world-simulation-command-api.v1' as const;
export const WORLD_SIMULATION_CREATE_COMMAND_SCHEMA_VERSION = 'elthoria.world-simulation-create.v1' as const;
export const WORLD_SIMULATION_ADVANCE_COMMAND_SCHEMA_VERSION = 'elthoria.world-simulation-advance-command.v1' as const;
export const WORLD_SIMULATION_SET_PRIMARY_COMMAND_SCHEMA_VERSION = 'elthoria.world-simulation-set-primary.v1' as const;
export const WORLD_SIMULATION_ADVANCE_RESULT_SCHEMA_VERSION = 'elthoria.world-simulation-advance-result.v1' as const;
export const WORLD_SIMULATION_DELETE_RESULT_SCHEMA_VERSION = 'elthoria.world-simulation-delete-result.v1' as const;

export const WORLD_SIMULATION_COMMAND_CAPABILITIES = [
  'world.simulation.create', 'world.simulation.advance', 'world.simulation.set-primary', 'world.simulation.delete'
] as const;
export type WorldSimulationCommandCapability = typeof WORLD_SIMULATION_COMMAND_CAPABILITIES[number];

export const WORLD_SIMULATION_COMMAND_ACTION_IDS = [
  'WaitAndObserve', 'GatherInformation', 'StudyOrTrain', 'RestAndRecover', 'SocialVisit',
  'SpendTimeWithNpc', 'HostGathering', 'CourtAudience', 'AidCommoners', 'FundRelief',
  'InvestigateRumor', 'SpreadRumor', 'SuppressRumor', 'ProtectTarget', 'ConfrontRival',
  'NegotiateAlliance', 'TradeVenture', 'ManageAssets', 'PayDownDebt', 'RecruitAlly',
  'TravelToRegion', 'FortifyBase', 'PetitionTemple', 'BribeOfficial', 'HuntQuestClue'
] as const;
export type WorldSimulationCommandActionId = typeof WORLD_SIMULATION_COMMAND_ACTION_IDS[number];

export function isWorldSimulationCommandActionId(value: string): value is WorldSimulationCommandActionId {
  return (WORLD_SIMULATION_COMMAND_ACTION_IDS as readonly string[]).includes(value);
}

export const WORLD_SIMULATION_COMMAND_ENDPOINT_TEMPLATES = {
  create: '/api/world-sim/commands/v1/games/{gameId}',
  advance: '/api/world-sim/commands/v1/{simulationId}/advance',
  setPrimary: '/api/world-sim/commands/v1/{simulationId}/primary',
  delete: '/api/world-sim/commands/v1/{simulationId}'
} as const;
export type WorldSimulationCommandEndpoint = keyof typeof WORLD_SIMULATION_COMMAND_ENDPOINT_TEMPLATES;

export const WORLD_SIMULATION_COMMAND_SCHEMA_VERSIONS = {
  create: WORLD_SIMULATION_CREATE_COMMAND_SCHEMA_VERSION,
  advance: WORLD_SIMULATION_ADVANCE_COMMAND_SCHEMA_VERSION,
  setPrimary: WORLD_SIMULATION_SET_PRIMARY_COMMAND_SCHEMA_VERSION
} as const;
export const WORLD_SIMULATION_COMMAND_RESULT_SCHEMA_VERSIONS = {
  create: WORLD_SIMULATION_SUMMARY_SCHEMA_VERSION,
  advance: WORLD_SIMULATION_ADVANCE_RESULT_SCHEMA_VERSION,
  setPrimary: WORLD_SIMULATION_SUMMARY_SCHEMA_VERSION,
  delete: WORLD_SIMULATION_DELETE_RESULT_SCHEMA_VERSION
} as const;

export interface WorldSimulationCommandApiManifest {
  readonly schemaVersion: typeof WORLD_SIMULATION_COMMAND_API_VERSION;
  readonly capabilities: readonly WorldSimulationCommandCapability[];
  readonly endpointTemplates: Readonly<Record<WorldSimulationCommandEndpoint, string>>;
  readonly commandSchemaVersions: Readonly<typeof WORLD_SIMULATION_COMMAND_SCHEMA_VERSIONS>;
  readonly resultSchemaVersions: Readonly<typeof WORLD_SIMULATION_COMMAND_RESULT_SCHEMA_VERSIONS>;
}
export interface WorldSimulationCommandDiscoverySource {
  readonly worldSimulationCommandApiVersion?: string;
  readonly worldSimulationCommandSchemaVersions?: Readonly<Record<string, string>>;
  readonly worldSimulationCommandResultSchemaVersions?: Readonly<Record<string, string>>;
  readonly capabilities?: readonly string[];
  readonly endpointTemplates?: Readonly<Record<string, string>>;
}
export interface WorldSimulationCreateInput {
  readonly name: string; readonly seed?: string; readonly difficultyPreset?: string; readonly maxAgents?: number;
  readonly writeJournal?: boolean; readonly generateWorldMap?: boolean; readonly blankCanvas?: boolean;
  readonly writeLore?: boolean; readonly includeStoryNpcs?: boolean; readonly worldTheme?: WorldTheme;
  readonly mapWidth?: number; readonly mapHeight?: number; readonly settingsOverrides?: Readonly<Record<string, unknown>>;
}
export interface WorldSimulationCreateCommand {
  readonly schemaVersion: typeof WORLD_SIMULATION_CREATE_COMMAND_SCHEMA_VERSION;
  readonly name: string; readonly seed?: string; readonly difficultyPreset: string; readonly maxAgents: number;
  readonly writeJournal: boolean; readonly generateWorldMap: boolean; readonly blankCanvas: boolean;
  readonly writeLore: boolean; readonly includeStoryNpcs: boolean; readonly worldTheme?: WorldTheme;
  readonly mapWidth: number; readonly mapHeight: number; readonly settingsOverrides?: Readonly<Record<string, unknown>>;
}
export interface WorldSimulationPartyActionInput {
  readonly actionId: WorldSimulationCommandActionId; readonly targetId?: string; readonly intensity?: number;
  readonly note?: string; readonly choiceId?: string; readonly choiceLabel?: string; readonly branchKey?: string;
  readonly sourceEventIds?: readonly string[]; readonly sourcePressurePacketIds?: readonly string[];
  readonly sourceSituationIds?: readonly string[]; readonly tags?: readonly string[];
}
export interface WorldSimulationAdvanceInput {
  readonly partyAction?: WorldSimulationPartyActionInput; readonly weeks?: number; readonly source?: string;
}
export interface WorldSimulationAdvanceCommand extends WorldSimulationAdvanceInput {
  readonly schemaVersion: typeof WORLD_SIMULATION_ADVANCE_COMMAND_SCHEMA_VERSION; readonly weeks: number;
}
export interface WorldSimulationSetPrimaryInput { readonly primary: boolean; }
export interface WorldSimulationSetPrimaryCommand extends WorldSimulationSetPrimaryInput {
  readonly schemaVersion: typeof WORLD_SIMULATION_SET_PRIMARY_COMMAND_SCHEMA_VERSION;
}
export interface WorldSimulationCommandSummary {
  readonly schemaVersion: typeof WORLD_SIMULATION_SUMMARY_SCHEMA_VERSION;
  readonly id: number; readonly gameId: number; readonly name: string; readonly seed?: string;
  readonly currentWeek: number; readonly season: Season; readonly status: SimStatus;
  readonly mapEntityId?: number; readonly metrics?: SimSummaryMetrics;
  readonly createdAt?: string; readonly updatedAt?: string; readonly primary: boolean;
}
export type WorldSimulationCommandWeekReport = WorldChronologyWeek;
export interface WorldSimulationAdvanceResult {
  readonly schemaVersion: typeof WORLD_SIMULATION_ADVANCE_RESULT_SCHEMA_VERSION;
  readonly simulationId: number; readonly fromWeek: number; readonly toWeek: number;
  readonly weeks: readonly WorldSimulationCommandWeekReport[];
}
export interface WorldSimulationDeleteResult {
  readonly schemaVersion: typeof WORLD_SIMULATION_DELETE_RESULT_SCHEMA_VERSION;
  readonly simulationId: number; readonly deleted: boolean;
}
export const WORLD_SIMULATION_COMMAND_API_MANIFEST: WorldSimulationCommandApiManifest = Object.freeze({
  schemaVersion: WORLD_SIMULATION_COMMAND_API_VERSION,
  capabilities: Object.freeze([...WORLD_SIMULATION_COMMAND_CAPABILITIES]),
  endpointTemplates: Object.freeze({ ...WORLD_SIMULATION_COMMAND_ENDPOINT_TEMPLATES }),
  commandSchemaVersions: Object.freeze({ ...WORLD_SIMULATION_COMMAND_SCHEMA_VERSIONS }),
  resultSchemaVersions: Object.freeze({ ...WORLD_SIMULATION_COMMAND_RESULT_SCHEMA_VERSIONS })
});
export function discoverWorldSimulationCommandApi(source: unknown): WorldSimulationCommandApiManifest | null {
  if (!isDiscoverySource(source)) return null;
  if (source.worldSimulationCommandApiVersion !== WORLD_SIMULATION_COMMAND_API_VERSION) return null;
  if (!versionsMatch(source.worldSimulationCommandSchemaVersions, WORLD_SIMULATION_COMMAND_SCHEMA_VERSIONS)
    || !versionsMatch(source.worldSimulationCommandResultSchemaVersions, WORLD_SIMULATION_COMMAND_RESULT_SCHEMA_VERSIONS)) return null;
  if (!WORLD_SIMULATION_COMMAND_CAPABILITIES.every(c => source.capabilities.includes(c))) return null;
  const endpointTemplates = Object.fromEntries(
    (Object.keys(WORLD_SIMULATION_COMMAND_ENDPOINT_TEMPLATES) as WorldSimulationCommandEndpoint[])
      .map(e => [e, source.endpointTemplates[endpointKey(e)]])
  ) as Record<WorldSimulationCommandEndpoint, string>;
  if ((Object.keys(endpointTemplates) as WorldSimulationCommandEndpoint[]).some(
    e => endpointTemplates[e] !== WORLD_SIMULATION_COMMAND_ENDPOINT_TEMPLATES[e])) return null;
  return Object.freeze({
    schemaVersion: WORLD_SIMULATION_COMMAND_API_VERSION,
    capabilities: Object.freeze([...WORLD_SIMULATION_COMMAND_CAPABILITIES]),
    endpointTemplates: Object.freeze(endpointTemplates),
    commandSchemaVersions: Object.freeze({ ...WORLD_SIMULATION_COMMAND_SCHEMA_VERSIONS }),
    resultSchemaVersions: Object.freeze({ ...WORLD_SIMULATION_COMMAND_RESULT_SCHEMA_VERSIONS })
  });
}
function endpointKey(endpoint: WorldSimulationCommandEndpoint): string {
  switch (endpoint) {
    case 'create': return 'worldSimulationCreate';
    case 'advance': return 'worldSimulationAdvance';
    case 'setPrimary': return 'worldSimulationSetPrimary';
    case 'delete': return 'worldSimulationDelete';
  }
}
function versionsMatch(actual: Readonly<Record<string, string>>, expected: Readonly<Record<string, string>>): boolean {
  return Object.entries(expected).every(([name, version]) => actual[name] === version);
}
function isDiscoverySource(value: unknown): value is Required<WorldSimulationCommandDiscoverySource> {
  return isRecord(value) && typeof value['worldSimulationCommandApiVersion'] === 'string'
    && isStringRecord(value['worldSimulationCommandSchemaVersions'])
    && isStringRecord(value['worldSimulationCommandResultSchemaVersions'])
    && Array.isArray(value['capabilities']) && value['capabilities'].every(c => typeof c === 'string')
    && isStringRecord(value['endpointTemplates']);
}
function isStringRecord(value: unknown): value is Readonly<Record<string, string>> {
  return isRecord(value) && Object.values(value).every(entry => typeof entry === 'string');
}
function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}
