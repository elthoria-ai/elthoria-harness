export type LoreIntakeKind =
  'agent' | 'faction' | 'region' | 'settlement' | 'house' | 'artifact' | 'deity'
  | 'rumor' | 'secret' | 'unknown';

export type LoreConstraintAction = 'RETCON_SIM' | 'FLAG_LORE' | 'DISMISS';

export const WORLD_LORE_WORKSPACE_SCHEMA_VERSION =
  'elthoria.world-simulation-lore-workspace.v1';

export interface WorldLoreWorkspaceSummary {
  lorebookCount: number;
  campaignLorebookCount: number;
  inheritedGlobalLorebookCount: number;
  enabledLorebookCount: number;
  entryCount: number;
  enabledEntryCount: number;
  enabledTokenBudget: number;
}

export interface WorldLoreActionAffordance {
  actionId: string;
  label: string;
  kind: string;
  httpMethod: string;
  routeTemplate: string;
  mcpTool?: string | null;
  enabled: boolean;
  destructive: boolean;
}

export interface WorldLoreBookSummary {
  id: string;
  lorebookId: number;
  name: string;
  description?: string | null;
  scope: string;
  campaignId?: number | null;
  enabled: boolean;
  editable: boolean;
  scanDepth: number;
  tokenBudget: number;
  recursiveScanningEnabled: boolean;
  insertionPosition: string;
  priority: number;
  entryCount: number;
  enabledEntryCount: number;
  resourcePath: string;
}

export interface WorldLoreWorkspace {
  schemaVersion: typeof WORLD_LORE_WORKSPACE_SCHEMA_VERSION;
  simulationId: number;
  gameId?: number | null;
  week: number;
  title: string;
  summary: WorldLoreWorkspaceSummary;
  lorebooks: readonly WorldLoreBookSummary[];
  actions: readonly WorldLoreActionAffordance[];
}

export interface WorldLoreBookMutation {
  name?: string;
  description?: string;
  scope?: string;
  campaignId?: number;
  enabled?: boolean;
  scanDepth?: number;
  tokenBudget?: number;
  recursiveScanningEnabled?: boolean;
  insertionPosition?: string;
  priority?: number;
}

export interface WorldLoreEntry {
  id?: number;
  lorebookId?: number;
  keys?: string;
  secondaryKeys?: string;
  content?: string;
  comment?: string;
  constant?: boolean;
  enabled?: boolean;
  selective?: boolean;
  caseSensitive?: boolean;
  useRegex?: boolean;
  insertionOrder?: number;
  priority?: number;
  position?: string;
  depth?: number;
  sticky?: number;
  cooldown?: number;
  delay?: number;
  probability?: number;
  inclusionGroup?: string;
  groupWeight?: number;
  createdAt?: string;
  updatedAt?: string;
}

export type WorldLoreEntryMutation = Omit<WorldLoreEntry, 'id' | 'lorebookId' | 'createdAt' | 'updatedAt'>;

export interface LoreIntakeEntity {
  key: string;
  kind: LoreIntakeKind;
  name: string;
  description?: string | null;
  matchedEntityId?: string | null;
  confidence: number;
  /** tagged | pattern | candidate */
  source: string;
}

export interface LoreIntakeRelation {
  relationType: string;
  subjectKey: string;
  objectKey: string;
  confidence: number;
}

export interface LoreIntakePreview {
  schemaVersion?: string;
  entities: LoreIntakeEntity[];
  relations: LoreIntakeRelation[];
  skippedNames: string[];
  warnings: string[];
}

export interface LoreIntakePreviewRequest {
  schemaVersion?: string;
  text: string;
}

export interface LoreIntakeApplyRequest {
  schemaVersion?: string;
  sourceText?: string;
  persistLore?: boolean;
  entities: LoreIntakeEntity[];
  relations: LoreIntakeRelation[];
}

export interface LoreConstraintIssue {
  type: string;
  key: string;
  atomKey?: string | null;
  sourceKey?: string | null;
  message: string;
  confidence: number;
}

export interface LoreConstraintRecovery {
  macroF1: number;
  inferredPrecision: number;
  inferredRecall: number;
  inferredF1: number;
  expectedRelationCount: number;
  recoveredRelationCount: number;
  truePositiveRelationCount: number;
  hallucinatedRelationCount: number;
  forbiddenViolationCount: number;
}

export interface LoreConstraintValidationResult {
  schemaVersion?: string;
  consistent: boolean;
  entityCount: number;
  relationCount: number;
  issueCount: number;
  issues: LoreConstraintIssue[];
  recovery?: LoreConstraintRecovery | null;
}

export interface LoreIntakeResult {
  schemaVersion?: string;
  createdEntityIds: string[];
  updatedEntityIds: string[];
  appliedRelationCount: number;
  failedRelationKeys: string[];
  skippedEntityNames: string[];
  loreEntryIds: number[];
  message?: string | null;
  validation?: LoreConstraintValidationResult | null;
}

export interface LoreConstraintResolutionRequest {
  schemaVersion?: string;
  constraintKey?: string;
  atomKey?: string | null;
  action: LoreConstraintAction;
  note?: string;
  loreEntryId?: number;
  disableLoreEntry?: boolean;
}

export interface LoreConstraintResolutionResult {
  schemaVersion?: string;
  resolved: boolean;
  action: LoreConstraintAction | string;
  issueType?: string | null;
  constraintKey?: string | null;
  sourceKey?: string | null;
  message?: string | null;
  createdEntityIds: string[];
  updatedEntityIds: string[];
  flaggedLoreEntryIds: number[];
  removedFactAtomKeys: string[];
  remainingIssueKeys: string[];
}

export interface WorldLoreWorkflowState {
  workspaceLoading: boolean;
  workspace: WorldLoreWorkspace | null;
  workspaceError?: string;
  catalogMutating: boolean;
  catalogOperation: string | null;
  loadingEntriesFor: number | null;
  entriesByBook: Readonly<Record<number, readonly WorldLoreEntry[]>>;
  previewing: boolean;
  applying: boolean;
  validating: boolean;
  resolvingKey: string | null;
  preview: LoreIntakePreview | null;
  lastResult: LoreIntakeResult | null;
  lastResolution: LoreConstraintResolutionResult | null;
  validation: LoreConstraintValidationResult | null;
  notice?: string;
  error?: string;
}

export type WorldLoreWorkflowEvent =
  | {
      type: 'catalog-updated';
      message: string;
      worldChanged: false;
      persistedLore: false;
    }
  | {
      type: 'lore-applied';
      result: LoreIntakeResult;
      worldChanged: true;
      persistedLore: boolean;
    }
  | {
      type: 'constraint-resolved';
      result: LoreConstraintResolutionResult;
      worldChanged: boolean;
      persistedLore: boolean;
    };

export function createInitialWorldLoreWorkflowState(): WorldLoreWorkflowState {
  return {
    workspaceLoading: false,
    workspace: null,
    catalogMutating: false,
    catalogOperation: null,
    loadingEntriesFor: null,
    entriesByBook: {},
    previewing: false,
    applying: false,
    validating: false,
    resolvingKey: null,
    preview: null,
    lastResult: null,
    lastResolution: null,
    validation: null
  };
}
