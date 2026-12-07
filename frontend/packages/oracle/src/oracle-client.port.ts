import { Observable } from 'rxjs';

import {
  WorldOracleCatalogs,
  WorldOracleChaosRequest,
  WorldOracleChaosState,
  WorldOracleFateCheckRequest,
  WorldOracleFateResult,
  WorldOracleSnapshot,
  WorldOracleTableInjectionRequest,
  WorldOracleTableResult,
  WorldOracleTableUpdateRequest
} from './oracle.model';

export interface WorldOracleClientPort {
  snapshot(simulationId: number): Observable<WorldOracleSnapshot>;
  catalogs(): Observable<WorldOracleCatalogs>;
  injectTable(
    simulationId: number,
    request: WorldOracleTableInjectionRequest
  ): Observable<WorldOracleTableResult>;
  updateTable(
    simulationId: number,
    tableId: string,
    request: WorldOracleTableUpdateRequest
  ): Observable<WorldOracleTableResult>;
  removeTable(simulationId: number, tableId: string): Observable<void>;
  setChaos(
    simulationId: number,
    request: WorldOracleChaosRequest
  ): Observable<WorldOracleChaosState>;
  fateCheck(
    simulationId: number,
    request: WorldOracleFateCheckRequest
  ): Observable<WorldOracleFateResult>;
}
