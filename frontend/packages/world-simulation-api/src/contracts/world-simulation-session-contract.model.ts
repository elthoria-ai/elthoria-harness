export const WORLD_SIMULATION_SUMMARY_SCHEMA_VERSION =
  'elthoria.world-simulation-summary.v1' as const;

export type SimStatus = 'RUNNING' | 'PAUSED' | 'ENDED' | string;
export type Season = 'SPRING' | 'SUMMER' | 'AUTUMN' | 'WINTER' | string;
export type PartyActionId =
  'WaitAndObserve' | 'GatherInformation' | 'StudyOrTrain' | 'RestAndRecover' |
  'SocialVisit' | 'SpendTimeWithNpc' | 'HostGathering' | 'CourtAudience' |
  'AidCommoners' | 'FundRelief' | 'InvestigateRumor' | 'SpreadRumor' |
  'SuppressRumor' | 'ProtectTarget' | 'ConfrontRival' | 'NegotiateAlliance' |
  'TradeVenture' | 'ManageAssets' | 'PayDownDebt' | 'RecruitAlly' |
  'TravelToRegion' | 'FortifyBase' | 'PetitionTemple' | 'BribeOfficial' |
  'HuntQuestClue' | string;

export type WorldTheme =
  'PEACEFUL' | 'BALANCED' | 'WAR_TORN' | 'EXPLORATION' |
  'POST_APOCALYPTIC' | 'MYTHIC' | 'GRIM_DARK' | 'FRONTIER';

export interface WorldSimCreateRequest {
  name: string; seed?: string; difficultyPreset?: string; maxAgents?: number;
  writeJournal?: boolean; generateWorldMap?: boolean; worldTheme?: WorldTheme;
  mapWidth?: number; mapHeight?: number; blankCanvas?: boolean; writeLore?: boolean;
  includeStoryNpcs?: boolean;
}

export interface PartyAction {
  actionId: PartyActionId; targetId?: string; intensity: number; note?: string;
  choiceId?: string; choiceLabel?: string; branchKey?: string;
  sourceEventIds?: string[]; sourcePressurePacketIds?: string[]; sourceSituationIds?: string[];
  tags?: string[];
}

export interface AdvanceWeekRequest { partyAction?: PartyAction; weeks?: number; }

export interface SimSummaryMetrics {
  activeAgents: number; activeRumors: number; activeSecrets: number; activeSituations: number;
  activeIncidents: number; collapseRisk: number; courtStability: number; partyReputation: number;
  partyScandal: number; partyHouseDebt: number; difficultyCounterweight: number;
  kingdomProductivity: number; kingdomSecurity: number; kingdomWages: number;
  goodsPriceStress: number; settlementUnrest: number; settlementDevelopment: number;
  graphInfluencePeak: number; informationDiscoveryPeak: number; terminalPressurePeak: number;
  warPrevalence: number; faminePressure: number;
}

export interface WorldSimSummary {
  schemaVersion?: typeof WORLD_SIMULATION_SUMMARY_SCHEMA_VERSION;
  id: number; gameId: number; name: string; seed?: string; currentWeek: number;
  season: Season; status: SimStatus; mapEntityId?: number; metrics?: SimSummaryMetrics;
  createdAt?: string; updatedAt?: string; primary?: boolean;
}

export interface WorldSimulationAdvanceEvent {
  incidentId?: string; type?: string; summary?: string; hexCoordinate?: string;
}

export interface WorldSimulationAdvanceWeekResponse {
  week: number; title?: string; majorEvents?: readonly WorldSimulationAdvanceEvent[];
  worldChanges?: readonly string[]; deadlineChanges?: readonly string[];
}
