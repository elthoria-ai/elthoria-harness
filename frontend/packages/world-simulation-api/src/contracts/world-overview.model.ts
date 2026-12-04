import type { WorldTravelPlan } from '@elthoria/world-travel';

export const WORLD_SIMULATION_OVERVIEW_SCHEMA_VERSION =
  'elthoria.world-simulation-overview.v1' as const;

export interface WorldOverviewRealm { stability: number; legitimacy: number; collapseRisk: number; successionPressure: number; }
export interface WorldOverviewMacro { warPrevalence: number; faminePressure: number; plaguePressure: number; tradeConnectivity: number; }
export interface WorldOverviewTravel {
  currentRegionId: string | null; currentHexCoordinate: string | null;
  currentSettlementId: string | null; activeTravel: WorldTravelPlan | null;
}
export interface WorldOverviewRegion { name: string | null; hexCount: number; unrest: number; fear: number; }
export interface WorldOverviewSettlement { name: string | null; hex: string | null; security: number; unrestRisk: number; }
export interface WorldOverviewMap {
  mapEntityId: number | null; managedMapEntityIds: readonly number[];
  regions: readonly WorldOverviewRegion[]; settlements: readonly WorldOverviewSettlement[];
}
export interface WorldOverviewActivityCounts {
  activeAgents: number; activeSituations: number; activeRumors: number; activeSecrets: number; loreObjects: number;
}
export interface WorldOverviewOracleConcept { concept: string | null; magnitude: number; }
export interface WorldOverviewOracle {
  chaosFactor: number; autoAdjustChaos: boolean;
  activeConcepts: readonly WorldOverviewOracleConcept[]; thisWeeksDecrees: readonly string[];
}
export interface WorldOverviewTerminalForecast {
  terminalId: string | null; label: string | null; pressure: number;
  probability: number; horizonWeeks: number; drivers: readonly string[];
}
export interface WorldOverviewLatestWeek {
  title: string | null; highlights: readonly string[];
  terminalForecasts: readonly WorldOverviewTerminalForecast[]; worldHingesOn: string | null;
}
export interface WorldSimulationOverview {
  schemaVersion: typeof WORLD_SIMULATION_OVERVIEW_SCHEMA_VERSION;
  simulationId: number; name: string | null; week: number; season: string | null;
  realm: WorldOverviewRealm | null; macro: WorldOverviewMacro; partyReputation: number;
  travel: WorldOverviewTravel; map: WorldOverviewMap; counts: WorldOverviewActivityCounts;
  oracle: WorldOverviewOracle; latestWeek: WorldOverviewLatestWeek | null;
}
