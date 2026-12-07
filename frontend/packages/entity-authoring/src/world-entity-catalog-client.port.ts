import { Observable } from 'rxjs';

import { WorldEntityCatalog } from './world-entity.model';

export interface WorldEntityCatalogClientPort {
  catalog(simulationId: number): Observable<WorldEntityCatalog>;
}
