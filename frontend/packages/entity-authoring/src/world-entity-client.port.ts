import { Observable } from 'rxjs';

import {
  WorldEntityMutationRequest,
  WorldEntityMutationResult
} from './world-entity.model';

export interface WorldEntityClientPort {
  create(
    simulationId: number,
    request: WorldEntityMutationRequest
  ): Observable<WorldEntityMutationResult>;

  update(
    simulationId: number,
    entityId: string,
    request: WorldEntityMutationRequest
  ): Observable<WorldEntityMutationResult>;

  remove(simulationId: number, entityId: string): Observable<void>;
}
