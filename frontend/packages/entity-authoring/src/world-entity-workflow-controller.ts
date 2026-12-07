import { BehaviorSubject, Observable, Subject, Subscription, take } from 'rxjs';

import { WorldEntityCatalogClientPort } from './world-entity-catalog-client.port';
import { WorldEntityClientPort } from './world-entity-client.port';
import {
  createInitialWorldEntityWorkflowState,
  WorldEntityCatalog,
  WorldEntityMutationRequest,
  WorldEntityMutationResult,
  WorldEntityOperation,
  WorldEntityWorkflowEvent,
  WorldEntityWorkflowState
} from './world-entity.model';

export class WorldEntityWorkflowController {
  private readonly stateSubject = new BehaviorSubject<WorldEntityWorkflowState>(
    createInitialWorldEntityWorkflowState()
  );
  private readonly eventSubject = new Subject<WorldEntityWorkflowEvent>();
  private operationSubscription?: Subscription;
  private catalogSubscription?: Subscription;
  private simulationId: number | null = null;
  private contextRevision = 0;
  private destroyed = false;

  readonly state$: Observable<WorldEntityWorkflowState> = this.stateSubject.asObservable();
  readonly events$: Observable<WorldEntityWorkflowEvent> = this.eventSubject.asObservable();

  constructor(
    private readonly client: WorldEntityClientPort,
    private readonly catalogClient: WorldEntityCatalogClientPort
  ) {}

  bindSimulation(simulationId: number | null | undefined): boolean {
    if (this.destroyed) {
      return false;
    }
    const normalized = this.normalizeSimulationId(simulationId);
    if (normalized === this.simulationId) {
      return false;
    }

    this.contextRevision += 1;
    this.operationSubscription?.unsubscribe();
    this.operationSubscription = undefined;
    this.catalogSubscription?.unsubscribe();
    this.catalogSubscription = undefined;
    this.simulationId = normalized;
    this.publish(createInitialWorldEntityWorkflowState(normalized));
    if (normalized !== null) {
      this.loadCatalog();
    }
    return true;
  }

  loadCatalog(force = false): boolean {
    if (
      this.destroyed
      || this.simulationId === null
      || (this.stateSubject.value.catalogStatus === 'loading' && !force)
    ) {
      return false;
    }

    const simulationId = this.simulationId;
    const revision = this.contextRevision;
    this.catalogSubscription?.unsubscribe();
    this.catalogSubscription = undefined;
    this.publish({
      ...this.stateSubject.value,
      catalogStatus: 'loading',
      catalogError: undefined
    });
    const subscription = this.catalogClient.catalog(simulationId).pipe(take(1)).subscribe({
      next: catalog => this.completeCatalog(revision, simulationId, catalog),
      error: error => this.failCatalog(revision, simulationId, error)
    });
    if (!subscription.closed) {
      this.catalogSubscription = subscription;
    }
    return true;
  }

  retryCatalog(): boolean {
    return this.loadCatalog();
  }

  create(request: WorldEntityMutationRequest): boolean {
    if (!request?.kind) {
      return false;
    }
    return this.start('create', null, id => this.client.create(id, request));
  }

  update(entityId: string, request: WorldEntityMutationRequest): boolean {
    const normalized = entityId?.trim();
    if (!normalized || !request || Object.keys(request).length === 0) {
      return false;
    }
    return this.start('update', normalized, id => this.client.update(id, normalized, request));
  }

  remove(entityId: string): boolean {
    const normalized = entityId?.trim();
    if (!normalized) {
      return false;
    }
    return this.start(
      'remove',
      normalized,
      id => new Observable<WorldEntityMutationResult>(subscriber => {
        const subscription = this.client.remove(id, normalized).subscribe({
          next: () => {
            subscriber.next({ entityId: normalized, operation: 'REMOVED' });
            subscriber.complete();
          },
          error: error => subscriber.error(error)
        });
        return () => subscription.unsubscribe();
      })
    );
  }

  destroy(): void {
    if (this.destroyed) {
      return;
    }
    this.destroyed = true;
    this.contextRevision += 1;
    this.operationSubscription?.unsubscribe();
    this.operationSubscription = undefined;
    this.catalogSubscription?.unsubscribe();
    this.catalogSubscription = undefined;
    this.stateSubject.complete();
    this.eventSubject.complete();
  }

  private start(
    operation: WorldEntityOperation,
    entityId: string | null,
    request: (simulationId: number) => Observable<WorldEntityMutationResult>
  ): boolean {
    if (this.destroyed || this.simulationId === null || this.stateSubject.value.operation !== null) {
      return false;
    }

    const revision = this.contextRevision;
    this.publish({
      ...this.stateSubject.value,
      operation,
      entityId,
      notice: undefined,
      error: undefined
    });
    this.track(request(this.simulationId).pipe(take(1)).subscribe({
      next: result => this.complete(revision, operation, result),
      error: error => this.fail(revision, operation, error)
    }));
    return true;
  }

  private complete(
    revision: number,
    operation: WorldEntityOperation,
    result: WorldEntityMutationResult
  ): void {
    if (!this.isCurrent(revision)) {
      return;
    }
    this.operationSubscription = undefined;
    const label = operation === 'create' ? 'created' : operation === 'update' ? 'updated' : 'removed';
    this.publish({
      ...this.stateSubject.value,
      operation: null,
      entityId: null,
      notice: `World entity ${label}.`,
      error: undefined
    });
    this.eventSubject.next({
      type: operation === 'create'
        ? 'entity-created'
        : operation === 'update' ? 'entity-updated' : 'entity-removed',
      result,
      worldChanged: true
    });
    this.loadCatalog(true);
  }

  private fail(revision: number, operation: WorldEntityOperation, error: unknown): void {
    if (!this.isCurrent(revision)) {
      return;
    }
    this.operationSubscription = undefined;
    const label = operation === 'create' ? 'Create' : operation === 'update' ? 'Update' : 'Remove';
    this.publish({
      ...this.stateSubject.value,
      operation: null,
      entityId: null,
      error: `${label} failed: ${this.errorMessage(error)}`
    });
  }

  private completeCatalog(
    revision: number,
    simulationId: number,
    catalog: WorldEntityCatalog
  ): void {
    if (!this.isCurrentSimulation(revision, simulationId)) {
      return;
    }
    this.catalogSubscription = undefined;
    this.publish({
      ...this.stateSubject.value,
      catalogStatus: 'ready',
      catalog,
      catalogError: undefined
    });
  }

  private failCatalog(revision: number, simulationId: number, error: unknown): void {
    if (!this.isCurrentSimulation(revision, simulationId)) {
      return;
    }
    this.catalogSubscription = undefined;
    this.publish({
      ...this.stateSubject.value,
      catalogStatus: 'error',
      catalogError: this.errorMessage(error, 'The world contents could not be loaded.')
    });
  }

  private track(subscription: Subscription): void {
    if (!subscription.closed) {
      this.operationSubscription = subscription;
    }
  }

  private isCurrent(revision: number): boolean {
    return !this.destroyed && revision === this.contextRevision;
  }

  private isCurrentSimulation(revision: number, simulationId: number): boolean {
    return this.isCurrent(revision) && this.simulationId === simulationId;
  }

  private normalizeSimulationId(simulationId: number | null | undefined): number | null {
    return simulationId !== null
      && simulationId !== undefined
      && Number.isFinite(simulationId)
      && simulationId > 0
        ? simulationId
        : null;
  }

  private errorMessage(
    error: unknown,
    fallback = 'The world could not be updated.'
  ): string {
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
    return fallback;
  }

  private publish(state: WorldEntityWorkflowState): void {
    if (!this.destroyed) {
      this.stateSubject.next(state);
    }
  }
}
