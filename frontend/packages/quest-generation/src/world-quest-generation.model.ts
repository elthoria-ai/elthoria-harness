/**
 * Provider-neutral contracts for deterministic world quest generation.
 */
export const WORLD_QUEST_HOOK_SCHEMA_VERSION = 'elthoria.quest-hook.v1' as const;
export const WORLD_QUEST_MATERIALIZATION_RESULT_SCHEMA_VERSION =
  'elthoria.quest-materialization-result.v1' as const;
export const DEFAULT_WORLD_QUEST_HOOK_COUNT = 5;
export const MAX_WORLD_QUEST_HOOK_COUNT = 8;

export interface WorldQuestHook {
  schemaVersion: string;
  id: string | null;
  title: string | null;
  summary: string | null;
  questType: string | null;
  urgency: number;
  risk: number;
  magnitude: number;
  giverAgentId: string | null;
  giverName: string | null;
  targetAgentId: string | null;
  targetName: string | null;
  regionId: string | null;
  regionName: string | null;
  hexCoordinate: string | null;
  objectiveKind: string | null;
  objectiveLabel: string | null;
  twist: string | null;
  twistSource: string | null;
  lead: string | null;
  leadSource: string | null;
  rewardHint: string | null;
  sourceKind: string | null;
  sourceId: string | null;
  expiresInWeeks: number;
}

/**
 * Minimal integration-friendly input accepted by materialization hosts.
 * Generated hooks are valid drafts, while MCP or extension hosts can provide
 * only the player-facing pitch and the objective/source fields they know.
 */
export type WorldQuestMaterializationDraft = {
  title: string;
  summary: string;
} & Partial<Omit<WorldQuestHook, 'title' | 'summary'>>;

export type WorldQuestMaterializationInput =
  | WorldQuestHook
  | WorldQuestMaterializationDraft;

export interface WorldQuestMaterializationResult {
  schemaVersion: string;
  threadId?: number | null;
  questKey?: string | null;
  title?: string | null;
  status?: string | null;
  objectiveKind?: string | null;
  objectiveLabel?: string | null;
  objectiveHexCoordinate?: string | null;
  objectiveLoreObjectId?: string | null;
}

export interface WorldQuestGenerationState {
  hooks: readonly WorldQuestHook[];
  forging: boolean;
  materializingHookKey: string | null;
  hasForged: boolean;
  materialized?: WorldQuestMaterializationResult;
  notice?: string;
  error?: string;
}

export interface WorldQuestForgePanelCopy {
  eyebrow: string;
  heading: string;
  description: string;
  forgeAction: string;
  forgingAction: string;
  acceptAction: string;
  materializingAction: string;
  emptyMessage: string;
}

export const DEFAULT_WORLD_QUEST_FORGE_PANEL_COPY: Readonly<WorldQuestForgePanelCopy> = {
  eyebrow: 'Living world',
  heading: 'Quest Forge',
  description:
    'Turn live situations, secrets, NPC goals, collapse risk, and oracle omens into playable threads.',
  forgeAction: 'Forge hooks from world state',
  forgingAction: 'Reading the world…',
  acceptAction: 'Take up this thread',
  materializingAction: 'Creating thread…',
  emptyMessage: 'The world offers no hooks yet. Advance the simulation, then try again.'
};

export function createInitialWorldQuestGenerationState(): WorldQuestGenerationState {
  return {
    hooks: [],
    forging: false,
    materializingHookKey: null,
    hasForged: false
  };
}

export function normalizeWorldQuestHookCount(count: number): number {
  if (!Number.isFinite(count) || count <= 0) {
    return DEFAULT_WORLD_QUEST_HOOK_COUNT;
  }
  return Math.min(MAX_WORLD_QUEST_HOOK_COUNT, Math.floor(count));
}

/**
 * Generated hooks have stable IDs. Integration drafts may not, so derive a
 * deterministic local key from source and player-facing fields.
 */
export function worldQuestHookIdentity(hook: WorldQuestMaterializationInput): string {
  const id = hook.id?.trim();
  if (id) {
    return id;
  }

  return [
    'draft',
    hook.sourceKind,
    hook.sourceId,
    hook.questType,
    hook.title,
    hook.objectiveKind,
    hook.objectiveLabel,
    hook.hexCoordinate
  ].map(value => value ?? '').join(':');
}
