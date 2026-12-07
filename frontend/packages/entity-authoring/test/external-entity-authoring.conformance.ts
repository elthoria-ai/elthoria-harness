import {
  ELTHORIA_ENTITY_AUTHORING_VERSION,
  WorldEntityCatalog,
  WorldEntityCatalogClientPort,
  WorldEntityClientPort,
  WorldEntityMutationRequest,
  WorldEntityMutationResult,
  WorldEntityWorkflowController,
  createInitialWorldEntityWorkflowState
} from '@elthoria/entity-authoring';
import { Observable, of } from 'rxjs';

const catalog: WorldEntityCatalog = {
  schemaVersion: 'elthoria.world-entity-catalog.v1',
  simulationId: 7,
  entitiesByKind: {
    agent: [], faction: [], region: [], settlement: [], house: [],
    rumor: [], secret: [], artifact: [], deity: []
  },
  countsByKind: {
    agent: 0, faction: 0, region: 0, settlement: 0, house: 0,
    rumor: 0, secret: 0, artifact: 0, deity: 0
  }
};

const mutation: WorldEntityMutationRequest = { kind: 'house', name: 'House Veyra' };
const client: WorldEntityClientPort = {
  create: (_simulationId, _request) => of({ entityId: 'house.veyra', operation: 'CREATED' }),
  update: (_simulationId, _entityId, _request) => of({ entityId: 'house.veyra', operation: 'UPDATED' }),
  remove: (_simulationId, _entityId) => of(void 0)
};
const catalogClient: WorldEntityCatalogClientPort = {
  catalog: _simulationId => of(catalog)
};
const controller = new WorldEntityWorkflowController(client, catalogClient);
const initial = createInitialWorldEntityWorkflowState();
const state: ReturnType<typeof createInitialWorldEntityWorkflowState> = initial;

void controller;
void state;
void mutation;
void ({} as WorldEntityMutationResult);
void ({} as Observable<WorldEntityMutationResult>);
void ELTHORIA_ENTITY_AUTHORING_VERSION;
