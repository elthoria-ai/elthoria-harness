export const WORLD_SIMULATION_DECISION_WORKBENCH_SCHEMA_VERSION =
  'elthoria.world-simulation-decision-workbench.v1' as const;

export interface WorldDecisionWorkbenchSummary {
  readonly choiceCount: number; readonly includedChoiceCount: number; readonly directChoiceCount: number;
  readonly investigativeChoiceCount: number; readonly highPriorityChoiceCount: number;
  readonly consequenceCount: number; readonly includedConsequenceCount: number;
  readonly dueConsequenceCount: number; readonly terminalRiskCount: number; readonly includedTerminalRiskCount: number;
}
export interface WorldDecisionActionAffordance {
  readonly actionId: string | null; readonly targetId: string | null; readonly preparable: boolean;
}
export interface WorldDecisionSourceLinks {
  readonly eventIds: readonly string[]; readonly pressurePacketIds: readonly string[]; readonly situationIds: readonly string[];
}
export interface WorldDecisionChoiceContinuity {
  readonly source: string | null; readonly score: number;
  readonly reasonTags: readonly string[]; readonly sourceTags: readonly string[];
}
export interface WorldDecisionChoiceVisibility {
  readonly playerKnowledge: string | null; readonly revealLevel: string | null;
  readonly presentationMode: string | null; readonly score: number;
  readonly reasonTags: readonly string[]; readonly evidenceLabels: readonly string[];
}
export interface WorldDecisionOption {
  readonly id: string; readonly label: string | null; readonly description: string | null;
  readonly importanceScore: number; readonly magnitude: number; readonly relativeBand: string | null;
  readonly action: WorldDecisionActionAffordance; readonly sources: WorldDecisionSourceLinks;
  readonly domains: readonly string[]; readonly risks: readonly string[]; readonly opportunities: readonly string[];
  readonly rewards: Readonly<Record<string, number>>;
  readonly continuity: WorldDecisionChoiceContinuity | null; readonly visibility: WorldDecisionChoiceVisibility | null;
}
export interface WorldDecisionConsequenceForecast {
  readonly id: string; readonly title: string | null; readonly description: string | null;
  readonly status: string | null; readonly weekDue: number; readonly importanceScore: number;
  readonly magnitude: number; readonly horizon: string | null;
  readonly domains: readonly string[]; readonly sourceTags: readonly string[];
}
export interface WorldDecisionNode {
  readonly id: string | null; readonly kind: string | null; readonly label: string | null;
  readonly summary: string | null; readonly actionId: string | null; readonly depth: number;
  readonly score: number; readonly magnitude: number; readonly children: readonly WorldDecisionNode[];
}
export interface WorldDecisionTerminalRisk {
  readonly terminalId: string; readonly label: string | null; readonly pressure: number;
  readonly probability: number; readonly horizonWeeks: number; readonly drivers: readonly string[];
}
export interface WorldSimulationDecisionWorkbench {
  readonly schemaVersion: typeof WORLD_SIMULATION_DECISION_WORKBENCH_SCHEMA_VERSION;
  readonly simulationId: number | null; readonly week: number; readonly title: string | null;
  readonly summary: WorldDecisionWorkbenchSummary; readonly choices: readonly WorldDecisionOption[];
  readonly consequences: readonly WorldDecisionConsequenceForecast[];
  readonly decisionTree: WorldDecisionNode | null; readonly terminalRisks: readonly WorldDecisionTerminalRisk[];
}
