export const SCENE_PLAYER_WORLD_OVERVIEW_SCHEMA_VERSION =
  'elthoria.scene-player-world-overview.v1' as const;

export interface ScenePlayerWorldOverview {
  readonly schemaVersion: typeof SCENE_PLAYER_WORLD_OVERVIEW_SCHEMA_VERSION;
  readonly simulationId: number;
  readonly name: string | null;
  readonly week: number;
  readonly season: string | null;
  readonly realm: {
    readonly stability: number;
    readonly legitimacy: number;
    readonly collapseRisk: number;
    readonly successionPressure: number;
  } | null;
  readonly macro: {
    readonly warPrevalence: number;
    readonly faminePressure: number;
    readonly plaguePressure: number;
    readonly tradeConnectivity: number;
  };
  readonly partyReputation: number;
  readonly location: {
    readonly regionId: string | null;
    readonly regionLabel: string | null;
    readonly settlementId: string | null;
    readonly settlementLabel: string | null;
    readonly hexCoordinate: string | null;
  };
  readonly travel: {
    readonly status: string;
    readonly destinationLabel: string | null;
    readonly progressPercent: number;
    readonly remainingCost: number;
    readonly etaWeek: number | null;
    readonly riskPercent: number;
  } | null;
  readonly activityCounts: {
    readonly activeAgents: number;
    readonly activeSituations: number;
    readonly activeRumors: number;
    readonly activeSecrets: number;
    readonly loreObjects: number;
  };
  readonly map: {
    readonly regionCount: number;
    readonly settlementCount: number;
    readonly regions: readonly {
      readonly name: string | null;
      readonly hexCount: number;
      readonly unrest: number;
      readonly fear: number;
    }[];
  };
  readonly oracle: {
    readonly chaosFactor: number;
    readonly activeConcepts: readonly {
      readonly concept: string | null;
      readonly magnitude: number;
    }[];
    readonly thisWeeksDecrees: readonly string[];
  };
  readonly latestWeek: {
    readonly title: string | null;
    readonly highlights: readonly string[];
    readonly worldHingesOn: string | null;
    readonly terminalForecasts: readonly {
      readonly label: string | null;
      readonly pressure: number;
      readonly probability: number;
      readonly horizonWeeks: number;
      readonly drivers: readonly string[];
    }[];
  } | null;
}
