import { BehaviorSubject, defer, filter, map, Observable, Subscription, take } from 'rxjs';
import type { WorldSimulationDecisionWorkbench } from '../contracts/world-decision-workbench.model';
import type { WorldSimulationInspectionScope } from './world-narrative-candidate-read';
import {
  captureWorldDecisionWorkbenchScope, readWorldSimulationDecisionWorkbench, WorldDecisionWorkbenchReadError
} from './world-decision-workbench-read';
import type { WorldDecisionWorkbenchReadPort } from './world-decision-workbench-read';
import {
  createInitialWorldDecisionWorkbenchWorkflowState, WorldDecisionWorkbenchWorkflowState
} from './world-decision-workbench-presentation.model';

export class WorldDecisionWorkbenchWorkflowController {
  private readonly stateSubject = new BehaviorSubject<WorldDecisionWorkbenchWorkflowState>(
    createInitialWorldDecisionWorkbenchWorkflowState()
  );
  private requestSubscription?: Subscription;
  private scope: WorldSimulationInspectionScope | null = null;
  private refreshRevision: number | null = null;
  private requestId = 0;
  private destroyed = false;

  readonly state$: Observable<WorldDecisionWorkbenchWorkflowState> =
    this.stateSubject.asObservable().pipe(filter(state => state === this.stateSubject.value));

  constructor(private readonly client: WorldDecisionWorkbenchReadPort) {}

  synchronize(scope: WorldSimulationInspectionScope | null | undefined, refreshRevision?: number): boolean {
    if (this.destroyed) return false;
    let captured: WorldSimulationInspectionScope | null = null;
    if (scope != null) {
      try { captured = captureWorldDecisionWorkbenchScope(scope); } catch { /* Invalid IDs clear context. */ }
    }
    const normalizedRevision = this.normalizeRevision(refreshRevision);
    if (!this.sameScope(captured, this.scope)) {
      const requestId = ++this.requestId;
      const previous = this.requestSubscription;
      this.requestSubscription = undefined;
      this.scope = captured;
      this.refreshRevision = normalizedRevision;
      previous?.unsubscribe();
      if (requestId !== this.requestId || this.destroyed) return true;
      this.publish(createInitialWorldDecisionWorkbenchWorkflowState(captured));
      if (captured !== null && this.isCurrent(requestId, captured) && this.stateSubject.value.status === 'idle') {
        this.load();
      }
      return true;
    }
    if (captured === null || normalizedRevision === this.refreshRevision) return false;
    this.refreshRevision = normalizedRevision;
    return this.load(true);
  }

  load(force = false): boolean {
    if (this.destroyed || this.scope === null || (this.stateSubject.value.status === 'loading' && !force)) return false;
    const scope = this.scope;
    const requestId = ++this.requestId;
    const previous = this.requestSubscription;
    this.requestSubscription = undefined;
    previous?.unsubscribe();
    if (!this.isCurrent(requestId, scope)) return true;
    const holder = new Subscription();
    this.requestSubscription = holder;
    this.publish({
      scope, simulationId: scope.simulationId, status: 'loading',
      workbench: this.sameScope(this.stateSubject.value.scope, scope) ? this.stateSubject.value.workbench : undefined
    });
    if (!this.isCurrent(requestId, scope) || holder.closed) return true;
    let received = false;
    holder.add(defer(() => this.client.read(scope)).pipe(
      take(1), map(value => readWorldSimulationDecisionWorkbench(value, scope))
    ).subscribe({
      next: workbench => { received = true; this.complete(requestId, scope, workbench); },
      error: error => this.fail(requestId, scope, error),
      complete: () => { if (!received) this.fail(requestId, scope, new WorldDecisionWorkbenchReadError('INVALID_WORKBENCH')); }
    }));
    return true;
  }

  retry(): boolean { return this.load(true); }

  destroy(): void {
    if (this.destroyed) return;
    this.destroyed = true;
    this.requestId += 1;
    this.requestSubscription?.unsubscribe();
    this.requestSubscription = undefined;
    this.stateSubject.complete();
  }

  private complete(requestId: number, scope: WorldSimulationInspectionScope, workbench: WorldSimulationDecisionWorkbench): void {
    if (!this.isCurrent(requestId, scope)) return;
    this.requestSubscription = undefined;
    this.publish({ scope, simulationId: scope.simulationId, status: 'ready', workbench });
  }

  private fail(requestId: number, scope: WorldSimulationInspectionScope, error: unknown): void {
    if (!this.isCurrent(requestId, scope)) return;
    this.requestSubscription = undefined;
    this.publish({
      scope, simulationId: scope.simulationId, status: 'error',
      workbench: this.sameScope(this.stateSubject.value.scope, scope) ? this.stateSubject.value.workbench : undefined,
      error: this.errorMessage(error)
    });
  }

  private isCurrent(requestId: number, scope: WorldSimulationInspectionScope): boolean {
    return !this.destroyed && requestId === this.requestId && this.sameScope(scope, this.scope);
  }
  private sameScope(a: WorldSimulationInspectionScope | null, b: WorldSimulationInspectionScope | null): boolean {
    return a === b || (a !== null && b !== null && a.campaignId === b.campaignId && a.simulationId === b.simulationId);
  }
  private normalizeRevision(revision: number | null | undefined): number {
    return revision !== null && revision !== undefined && Number.isSafeInteger(revision) && revision >= 0 ? revision : 0;
  }
  private errorMessage(error: unknown): string {
    return error instanceof WorldDecisionWorkbenchReadError ? error.message : 'The world decision workbench could not be loaded.';
  }
  private publish(state: WorldDecisionWorkbenchWorkflowState): void {
    if (!this.destroyed) this.stateSubject.next(Object.freeze(state));
  }
}
