export const WORLD_SIMULATION_CHRONOLOGY_SCHEMA_VERSION =
  'elthoria.world-simulation-chronology.v1' as const;

export type WorldChronologyStatus = 'idle' | 'loading' | 'ready' | 'error';

export interface WorldChronologyVisibleEvent {
  incidentId: string | null;
  type: string | null;
  mode: string | null;
  summary: string | null;
  hexCoordinate: string | null;
}

export interface WorldChronologyConversation {
  id: string | null;
  speakerId: string | null;
  speakerName: string | null;
  listenerId: string | null;
  listenerName: string | null;
  tone: string | null;
  topic: string | null;
  line: string | null;
  subtext: string | null;
  sourceIncidentId: string | null;
  sourcePressureId: string | null;
  emotionalHeat: number;
  urgency: number;
  visibility: number;
  tags: readonly string[];
  week: number;
}

export interface WorldChronologyChoiceContinuity {
  source: string | null;
  score: number;
  reasonTags: readonly string[];
  sourceTags: readonly string[];
}

export interface WorldChronologyChoiceVisibility {
  playerKnowledge: string | null;
  revealLevel: string | null;
  presentationMode: string | null;
  score: number;
  reasonTags: readonly string[];
  evidenceLabels: readonly string[];
}

export interface WorldChronologyGameplayChoice {
  id: string | null;
  actionId: string | null;
  label: string | null;
  description: string | null;
  importanceScore: number;
  magnitude: number;
  relativeBand: string | null;
  targetId: string | null;
  sourceEventIds: readonly string[];
  sourcePressurePacketIds: readonly string[];
  sourceSituationIds: readonly string[];
  domains: readonly string[];
  risks: readonly string[];
  opportunities: readonly string[];
  rewards: Readonly<Record<string, number>>;
  continuity: WorldChronologyChoiceContinuity | null;
  visibility: WorldChronologyChoiceVisibility | null;
}

export interface WorldChronologyOracleEvent {
  id: string | null;
  tableName: string | null;
  concept: string | null;
  focus: string | null;
  meaning: string | null;
  entry: string | null;
  magnitude: number;
  scope: string | null;
  targetName: string | null;
  conceptAgentNames: readonly string[];
}

export interface WorldChronologyOracleSummary {
  enabled: boolean;
  chaosFactor: number;
  chaosDelta: number;
  injectedTableCount: number;
  events: readonly WorldChronologyOracleEvent[];
}

export interface WorldChronologyWeek {
  week: number;
  title: string | null;
  majorEvents: readonly WorldChronologyVisibleEvent[];
  newIncidents: readonly WorldChronologyVisibleEvent[];
  worldChanges: readonly string[];
  relationshipChanges: readonly string[];
  npcConversations: readonly WorldChronologyConversation[];
  gameplayChoices: readonly WorldChronologyGameplayChoice[];
  oracle: WorldChronologyOracleSummary | null;
}

export interface WorldChronologyEvent {
  id: string | null;
  type: string | null;
  actorId: string | null;
  targetId: string | null;
  sourceId: string | null;
  severity: number;
  visibility: number;
  tags: readonly string[];
  payload: Readonly<Record<string, unknown>>;
  week: number;
}

export interface WorldSimulationChronology {
  schemaVersion: typeof WORLD_SIMULATION_CHRONOLOGY_SCHEMA_VERSION;
  simulationId: number;
  currentWeek: number;
  weeks: readonly WorldChronologyWeek[];
  totalEventCount: number;
  recentEvents: readonly WorldChronologyEvent[];
}

export interface WorldChronologyWorkflowState {
  simulationId: number | null;
  status: WorldChronologyStatus;
  chronology: WorldSimulationChronology | null;
  error?: string;
}

export function createInitialWorldChronologyWorkflowState(
  simulationId: number | null = null
): WorldChronologyWorkflowState {
  return { simulationId, status: 'idle', chronology: null };
}
