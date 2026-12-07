export type WorldEntityKind =
  'agent' | 'faction' | 'region' | 'settlement' | 'house' |
  'rumor' | 'secret' | 'artifact' | 'deity';

export type WorldEntityOperation = 'create' | 'update' | 'remove';
export type WorldEntityCatalogStatus = 'idle' | 'loading' | 'ready' | 'error';

export const WORLD_ENTITY_CATALOG_SCHEMA_VERSION =
  'elthoria.world-entity-catalog.v1' as const;

export interface WorldEntityMutationRequest {
  schemaVersion?: 'elthoria.world-entity-mutation-command.v1';
  kind?: WorldEntityKind;
  name?: string;
  description?: string;
  regionId?: string;
  factionId?: string;
  hexCoordinate?: string;
  role?: string;
  persistent?: boolean;
  importance?: number;
  importanceTags?: string[];
  skills?: Record<string, number>;
  experience?: Record<string, number>;
  power?: number;
  danger?: number;
  truthValue?: number;
  summary?: string;
}

/** Compatibility alias for the former broad world-sim model contract. */
export type WorldEntityRequest = WorldEntityMutationRequest & { kind: WorldEntityKind };

export interface WorldEntityMutationResult {
  schemaVersion?: 'elthoria.world-entity-mutation-result.v1';
  entityId: string;
  operation?: 'CREATED' | 'UPDATED' | 'REMOVED';
}

export interface WorldEntityOption {
  id: string;
  name: string;
}

export interface WorldEntityCatalog {
  schemaVersion: typeof WORLD_ENTITY_CATALOG_SCHEMA_VERSION;
  simulationId: number;
  entitiesByKind: Record<WorldEntityKind, readonly WorldEntityOption[]>;
  countsByKind: Record<WorldEntityKind, number>;
}

export interface WorldEntityWorkflowState {
  simulationId: number | null;
  catalogStatus: WorldEntityCatalogStatus;
  catalog: WorldEntityCatalog | null;
  catalogError?: string;
  operation: WorldEntityOperation | null;
  entityId: string | null;
  notice?: string;
  error?: string;
}

export interface WorldEntityWorkflowEvent {
  type: 'entity-created' | 'entity-updated' | 'entity-removed';
  result: WorldEntityMutationResult;
  worldChanged: true;
}

export function createInitialWorldEntityWorkflowState(
  simulationId: number | null = null
): WorldEntityWorkflowState {
  return {
    simulationId,
    catalogStatus: 'idle',
    catalog: null,
    operation: null,
    entityId: null
  };
}
