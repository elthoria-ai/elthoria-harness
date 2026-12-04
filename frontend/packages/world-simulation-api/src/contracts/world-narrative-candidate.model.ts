export const WORLD_NARRATIVE_CANDIDATE_SET_SCHEMA_VERSION =
  'elthoria.world-narrative-candidate-set.v1' as const;
export const WORLD_NARRATIVE_CANDIDATE_SCHEMA_VERSION =
  'elthoria.world-narrative-candidate.v1' as const;

export type WorldNarrativeCandidateKind = 'PLAYER_ACTION' | 'POSSIBLE_EVENT' | 'QUEST' | 'STORY_THREAD';

export interface WorldNarrativeChoice {
  readonly id: string; readonly label: string; readonly actionId: string | null; readonly branchKey: string | null;
  readonly traits: readonly string[]; readonly sourceEventIds: readonly string[];
  readonly sourcePressurePacketIds: readonly string[]; readonly sourceSituationIds: readonly string[];
}

export interface WorldNarrativeCandidate {
  readonly schemaVersion: string; readonly id: string; readonly kind: WorldNarrativeCandidateKind;
  readonly week: number; readonly title: string; readonly summary: string; readonly sourceKind: string;
  readonly sourceId: string | null; readonly targetId: string | null; readonly targetName: string | null;
  readonly locationId: string | null; readonly locationLabel: string | null;
  readonly plausibility: number; readonly urgency: number; readonly risk: number; readonly informationValue: number;
  readonly expiresInWeeks: number | null; readonly evidenceLabels: readonly string[];
  readonly tags: readonly string[]; readonly choices: readonly WorldNarrativeChoice[];
}

export interface WorldNarrativeCandidateSet {
  readonly schemaVersion: string; readonly candidateSetId: string; readonly simulationId: number | null;
  readonly simulationRunId: string | null; readonly week: number; readonly basisToken: string;
  readonly candidates: readonly WorldNarrativeCandidate[];
}
