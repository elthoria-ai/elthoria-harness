import { WORLD_SIMULATION_LATEST_WEEK_SCHEMA_VERSION } from '../contracts/world-simulation-latest-week.model';
import { WORLD_SIMULATION_OVERVIEW_SCHEMA_VERSION } from '../contracts/world-overview.model';
import { WORLD_SIMULATION_SUMMARY_SCHEMA_VERSION } from '../contracts/world-simulation-session-contract.model';

export const WORLD_SIMULATION_READ_API_VERSION = 'elthoria.world-simulation-read-api.v1' as const;
export { WORLD_SIMULATION_SUMMARY_SCHEMA_VERSION };
export const WORLD_SIMULATION_READ_CAPABILITIES = [
  'world.simulations.list', 'world.simulation.summary', 'world.simulation.overview', 'world.simulation.latest-week'
] as const;
export type WorldSimulationReadCapability = typeof WORLD_SIMULATION_READ_CAPABILITIES[number];
export const WORLD_SIMULATION_READ_ENDPOINT_TEMPLATES = {
  listForGame: '/api/world-sim/games/{gameId}', summary: '/api/world-sim/{simulationId}',
  overview: '/api/world-sim/{simulationId}/overview', latestWeek: '/api/world-sim/{simulationId}/latest-week'
} as const;
export type WorldSimulationReadEndpoint = keyof typeof WORLD_SIMULATION_READ_ENDPOINT_TEMPLATES;
export const WORLD_SIMULATION_READ_PROJECTION_SCHEMA_VERSIONS = {
  summary: WORLD_SIMULATION_SUMMARY_SCHEMA_VERSION, overview: WORLD_SIMULATION_OVERVIEW_SCHEMA_VERSION,
  latestWeek: WORLD_SIMULATION_LATEST_WEEK_SCHEMA_VERSION
} as const;
export interface WorldSimulationReadApiManifest {
  readonly schemaVersion: typeof WORLD_SIMULATION_READ_API_VERSION;
  readonly capabilities: readonly WorldSimulationReadCapability[];
  readonly endpointTemplates: Readonly<Record<WorldSimulationReadEndpoint, string>>;
  readonly projectionSchemaVersions: Readonly<typeof WORLD_SIMULATION_READ_PROJECTION_SCHEMA_VERSIONS>;
}
export interface WorldSimulationReadDiscoverySource {
  readonly worldSimulationReadApiVersion?: string;
  readonly worldSimulationProjectionSchemaVersions?: Readonly<Record<string, string>>;
  readonly capabilities?: readonly string[];
  readonly endpointTemplates?: Readonly<Record<string, string>>;
}
const WORLD_SIMULATION_READ_ENDPOINT_PATTERNS: Readonly<Record<WorldSimulationReadEndpoint, RegExp>> = Object.freeze({
  listForGame: /\/games\/\{gameId\}(?:[?#]|$)/, summary: /\/\{simulationId\}(?:[?#]|$)/,
  overview: /\/\{simulationId\}\/overview(?:[?#]|$)/, latestWeek: /\/\{simulationId\}\/latest-week(?:[?#]|$)/
});
export const WORLD_SIMULATION_READ_API_MANIFEST: WorldSimulationReadApiManifest = Object.freeze({
  schemaVersion: WORLD_SIMULATION_READ_API_VERSION,
  capabilities: Object.freeze([...WORLD_SIMULATION_READ_CAPABILITIES]),
  endpointTemplates: Object.freeze({ ...WORLD_SIMULATION_READ_ENDPOINT_TEMPLATES }),
  projectionSchemaVersions: Object.freeze({ ...WORLD_SIMULATION_READ_PROJECTION_SCHEMA_VERSIONS })
});
export function discoverWorldSimulationReadApi(source: unknown): WorldSimulationReadApiManifest | null {
  if (!isWorldSimulationReadDiscoverySource(source)) return null;
  if (source.worldSimulationReadApiVersion !== WORLD_SIMULATION_READ_API_VERSION) return null;
  const projectionVersions = source.worldSimulationProjectionSchemaVersions;
  if (projectionVersions?.['summary'] !== WORLD_SIMULATION_SUMMARY_SCHEMA_VERSION
    || projectionVersions['overview'] !== WORLD_SIMULATION_OVERVIEW_SCHEMA_VERSION
    || projectionVersions?.['latestWeek'] !== WORLD_SIMULATION_LATEST_WEEK_SCHEMA_VERSION) return null;
  if (!WORLD_SIMULATION_READ_CAPABILITIES.every(c => source.capabilities.includes(c))) return null;
  const endpointTemplates = Object.fromEntries(
    (Object.keys(WORLD_SIMULATION_READ_ENDPOINT_TEMPLATES) as WorldSimulationReadEndpoint[])
      .map(endpoint => [endpoint, source.endpointTemplates[endpoint]])
  ) as Record<WorldSimulationReadEndpoint, string>;
  if ((Object.keys(endpointTemplates) as WorldSimulationReadEndpoint[]).some(
    endpoint => !WORLD_SIMULATION_READ_ENDPOINT_PATTERNS[endpoint].test(endpointTemplates[endpoint]))) return null;
  return Object.freeze({
    schemaVersion: WORLD_SIMULATION_READ_API_VERSION,
    capabilities: Object.freeze([...WORLD_SIMULATION_READ_CAPABILITIES]),
    endpointTemplates: Object.freeze(endpointTemplates),
    projectionSchemaVersions: Object.freeze({ ...WORLD_SIMULATION_READ_PROJECTION_SCHEMA_VERSIONS })
  });
}
function isWorldSimulationReadDiscoverySource(value: unknown): value is Required<WorldSimulationReadDiscoverySource> {
  return isRecord(value) && typeof value['worldSimulationReadApiVersion'] === 'string'
    && isStringRecord(value['worldSimulationProjectionSchemaVersions'])
    && Array.isArray(value['capabilities']) && value['capabilities'].every(c => typeof c === 'string')
    && isStringRecord(value['endpointTemplates']);
}
function isStringRecord(value: unknown): value is Readonly<Record<string, string>> {
  return isRecord(value) && Object.values(value).every(entry => typeof entry === 'string');
}
function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}
