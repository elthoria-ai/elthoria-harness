import { BehaviorSubject, Observable, Subscription } from 'rxjs';
import { map, switchMap } from 'rxjs/operators';

import { WorldOracleClientPort } from './oracle-client.port';
import {
  WorldOracleChaosRequest,
  WorldOracleFateCheckRequest,
  WorldOracleFateResult,
  WorldOracleSnapshot,
  WorldOracleTableInjectionRequest,
  WorldOracleTableResult,
  WorldOracleTableUpdateRequest
} from './oracle.model';

export type WorldOracleOperation =
  | 'load'
  | 'inject'
  | 'update'
  | 'remove'
  | 'chaos'
  | 'fate';

export interface WorldOracleWorkflowState {
  simulationId?: number;
  snapshot?: WorldOracleSnapshot;
  mythicNames: string[];
  customNames: string[];
  fateResult?: WorldOracleFateResult;
  loading: boolean;
  catalogsLoading: boolean;
  mutating: boolean;
  operation?: WorldOracleOperation;
  notice?: string;
  error?: string;
}

export class WorldOracleWorkflowController {
  readonly state$: Observable<WorldOracleWorkflowState>;

  private readonly stateSubject = new BehaviorSubject<WorldOracleWorkflowState>({
    mythicNames: [],
    customNames: [],
    loading: false,
    catalogsLoading: false,
    mutating: false
  });
  private operationSubscription?: Subscription;
  private catalogSubscription?: Subscription;
  private destroyed = false;

  constructor(private readonly client: WorldOracleClientPort) {
    this.state$ = this.stateSubject.asObservable();
  }

  loadCatalogs(): boolean {
    if (this.destroyed || this.stateSubject.value.catalogsLoading) {
      return false;
    }
    this.publish({
      ...this.stateSubject.value,
      catalogsLoading: true,
      error: undefined
    });
    this.catalogSubscription?.unsubscribe();
    this.catalogSubscription = this.client.catalogs().subscribe({
      next: catalogs => {
        this.catalogSubscription = undefined;
        this.publish({
          ...this.stateSubject.value,
          mythicNames: catalogs.mythicNames ?? [],
          customNames: catalogs.customNames ?? [],
          catalogsLoading: false
        });
      },
      error: error => {
        this.catalogSubscription = undefined;
        this.publish({
          ...this.stateSubject.value,
          catalogsLoading: false,
          error: this.errorMessage(error)
        });
      }
    });
    return true;
  }

  load(simulationId: number): boolean {
    if (!this.validSimulationId(simulationId) || this.destroyed) {
      return false;
    }
    const current = this.stateSubject.value;
    if (current.simulationId === simulationId && (current.loading || current.mutating)) {
      return false;
    }
    this.operationSubscription?.unsubscribe();
    this.publish({
      ...current,
      simulationId,
      loading: true,
      mutating: false,
      operation: 'load',
      notice: undefined,
      error: undefined
    });
    this.operationSubscription = this.client.snapshot(simulationId).subscribe({
      next: snapshot => this.completeSnapshot(snapshot),
      error: error => this.fail(error)
    });
    return true;
  }

  setChaos(simulationId: number, request: WorldOracleChaosRequest): boolean {
    if (!this.canMutate(simulationId)) {
      return false;
    }
    this.begin(simulationId, 'chaos');
    this.operationSubscription = this.client.setChaos(simulationId, request).subscribe({
      next: chaos => {
        const current = this.stateSubject.value;
        const snapshot = current.snapshot
          ? {
              ...current.snapshot,
              chaosFactor: chaos.chaosFactor,
              autoAdjustChaos: chaos.autoAdjustChaos
            }
          : undefined;
        this.complete({
          ...current,
          snapshot,
          notice: `Chaos factor set to ${chaos.chaosFactor}.`
        });
      },
      error: error => this.fail(error)
    });
    return true;
  }

  fateCheck(simulationId: number, request: WorldOracleFateCheckRequest): boolean {
    if (!this.canMutate(simulationId) || !request.question.trim()) {
      return false;
    }
    this.begin(simulationId, 'fate');
    this.operationSubscription = this.client.fateCheck(simulationId, {
      ...request,
      question: request.question.trim()
    }).subscribe({
      next: fateResult => this.complete({
        ...this.stateSubject.value,
        fateResult
      }),
      error: error => this.fail(error)
    });
    return true;
  }

  injectTable(
    simulationId: number,
    request: WorldOracleTableInjectionRequest
  ): boolean {
    if (!this.canMutate(simulationId) || !request.name.trim()) {
      return false;
    }
    this.begin(simulationId, 'inject');
    this.operationSubscription = this.client.injectTable(simulationId, request).pipe(
      switchMap(result => this.refreshAfter(simulationId, result))
    ).subscribe({
      next: ({ result, snapshot }) => this.complete({
        ...this.stateSubject.value,
        snapshot,
        notice: `Injected "${result.name}" (${result.entryCount} entries).`
      }),
      error: error => this.fail(error)
    });
    return true;
  }

  updateTable(
    simulationId: number,
    tableId: string,
    request: WorldOracleTableUpdateRequest
  ): boolean {
    if (!this.canMutate(simulationId) || !tableId) {
      return false;
    }
    this.begin(simulationId, 'update');
    this.operationSubscription = this.client.updateTable(
      simulationId,
      tableId,
      request
    ).pipe(
      switchMap(result => this.refreshAfter(simulationId, result))
    ).subscribe({
      next: ({ result, snapshot }) => this.complete({
        ...this.stateSubject.value,
        snapshot,
        notice: `Updated "${result.name}".`
      }),
      error: error => this.fail(error)
    });
    return true;
  }

  removeTable(simulationId: number, tableId: string, tableName: string): boolean {
    if (!this.canMutate(simulationId) || !tableId) {
      return false;
    }
    this.begin(simulationId, 'remove');
    this.operationSubscription = this.client.removeTable(simulationId, tableId).pipe(
      switchMap(() => this.client.snapshot(simulationId))
    ).subscribe({
      next: snapshot => this.complete({
        ...this.stateSubject.value,
        snapshot,
        notice: `Removed "${tableName}".`
      }),
      error: error => this.fail(error)
    });
    return true;
  }

  clearFeedback(): void {
    const current = this.stateSubject.value;
    if (current.notice || current.error) {
      this.publish({ ...current, notice: undefined, error: undefined });
    }
  }

  destroy(): void {
    this.destroyed = true;
    this.operationSubscription?.unsubscribe();
    this.catalogSubscription?.unsubscribe();
    this.stateSubject.complete();
  }

  private refreshAfter(
    simulationId: number,
    result: WorldOracleTableResult
  ): Observable<{ result: WorldOracleTableResult; snapshot: WorldOracleSnapshot }> {
    return this.client.snapshot(simulationId).pipe(
      map(snapshot => ({ result, snapshot }))
    );
  }

  private begin(simulationId: number, operation: WorldOracleOperation): void {
    this.operationSubscription?.unsubscribe();
    this.publish({
      ...this.stateSubject.value,
      simulationId,
      loading: false,
      mutating: true,
      operation,
      notice: undefined,
      error: undefined
    });
  }

  private completeSnapshot(snapshot: WorldOracleSnapshot): void {
    this.complete({
      ...this.stateSubject.value,
      simulationId: snapshot.simulationId,
      snapshot
    });
  }

  private complete(state: WorldOracleWorkflowState): void {
    this.operationSubscription = undefined;
    this.publish({
      ...state,
      loading: false,
      mutating: false,
      operation: undefined,
      error: undefined
    });
  }

  private fail(error: unknown): void {
    this.operationSubscription = undefined;
    this.publish({
      ...this.stateSubject.value,
      loading: false,
      mutating: false,
      operation: undefined,
      notice: undefined,
      error: this.errorMessage(error)
    });
  }

  private canMutate(simulationId: number): boolean {
    const state = this.stateSubject.value;
    return !this.destroyed
      && this.validSimulationId(simulationId)
      && !state.loading
      && !state.mutating;
  }

  private validSimulationId(simulationId: number): boolean {
    return Number.isFinite(simulationId) && simulationId > 0;
  }

  private errorMessage(error: unknown): string {
    if (error instanceof Error && error.message) {
      return error.message;
    }
    if (
      error
      && typeof error === 'object'
      && 'message' in error
      && typeof error.message === 'string'
    ) {
      return error.message;
    }
    return 'Oracle could not be updated.';
  }

  private publish(state: WorldOracleWorkflowState): void {
    if (!this.destroyed) {
      this.stateSubject.next(state);
    }
  }
}
