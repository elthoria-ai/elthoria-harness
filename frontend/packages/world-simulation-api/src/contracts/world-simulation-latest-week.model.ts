export const WORLD_SIMULATION_LATEST_WEEK_SCHEMA_VERSION =
  'elthoria.world-simulation-latest-week.v1' as const;

export interface WorldSimulationLatestWeekEvent {
  readonly incidentId: string | null;
  readonly type: string | null;
  readonly summary: string | null;
  readonly hexCoordinate: string | null;
}

export interface WorldSimulationLatestWeek {
  readonly schemaVersion: typeof WORLD_SIMULATION_LATEST_WEEK_SCHEMA_VERSION;
  readonly simulationId: number;
  readonly week: number | null;
  readonly title: string | null;
  readonly majorEvents: readonly WorldSimulationLatestWeekEvent[];
  readonly worldChanges: readonly string[];
  readonly deadlineChanges: readonly string[];
}
