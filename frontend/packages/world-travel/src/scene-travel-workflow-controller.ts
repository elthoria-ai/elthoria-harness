import { BehaviorSubject, Observable, Subscription } from 'rxjs';
import type { WorldTravelClientPort } from './world-travel-client.port';
import type { WorldTravelPlanRequest, WorldTravelStatusResponse } from './world-travel.model';
import type { SceneTravelState } from './scene-travel-state';

export interface SceneTravelScheduler {
  schedule(callback: () => void, delayMs: number): unknown;
  cancel(handle: unknown): void;
}

export const DEFAULT_SCENE_TRAVEL_REFRESH_MS = 60_000;

const browserScheduler: SceneTravelScheduler = {
  schedule: (callback, delayMs) => setTimeout(callback, delayMs),
  cancel: handle => clearTimeout(handle as ReturnType<typeof setTimeout>)
};

export const createInitialSceneTravelState = (): SceneTravelState => ({
  loading: false,
  mutating: false
});

export class SceneTravelWorkflowController {
  private readonly stateSubject = new BehaviorSubject<SceneTravelState>(
    createInitialSceneTravelState()
  );
  private operationSubscription?: Subscription;
  private refreshHandle?: unknown;
  private simulationId?: number;
  private destroyed = false;

  readonly state$: Observable<SceneTravelState> = this.stateSubject.asObservable();

  constructor(
    private readonly client: WorldTravelClientPort,
    private readonly scheduler: SceneTravelScheduler = browserScheduler,
    private readonly refreshIntervalMs = DEFAULT_SCENE_TRAVEL_REFRESH_MS
  ) {}

  load(simulationId: number): boolean {
    if (!this.canStart(simulationId)) return false;
    const simulationChanged = this.simulationId !== simulationId;
    this.simulationId = simulationId;
    this.cancelScheduledRefresh();
    this.operationSubscription?.unsubscribe();
    this.publish({
      ...this.stateSubject.value,
      status: simulationChanged ? undefined : this.stateSubject.value.status,
      loading: true,
      mutating: false,
      operation: undefined,
      error: undefined
    });
    this.operationSubscription = this.client.status(simulationId).subscribe({
      next: status => this.complete(status),
      error: error => this.fail(error)
    });
    return true;
  }

  plan(simulationId: number, request: WorldTravelPlanRequest): boolean {
    if (!this.canMutate(simulationId)) return false;
    this.simulationId = simulationId;
    this.cancelScheduledRefresh();
    this.publish({
      ...this.stateSubject.value,
      mutating: true,
      operation: 'plan',
      error: undefined,
      notice: undefined
    });
    this.operationSubscription = this.client.plan(simulationId, request).subscribe({
      next: response => this.complete(response, 'Journey planned.'),
      error: error => this.fail(error)
    });
    return true;
  }

  cancel(simulationId: number): boolean {
    if (!this.canMutate(simulationId)) return false;
    this.simulationId = simulationId;
    this.cancelScheduledRefresh();
    this.publish({
      ...this.stateSubject.value,
      mutating: true,
      operation: 'cancel',
      error: undefined,
      notice: undefined
    });
    this.operationSubscription = this.client.cancel(simulationId).subscribe({
      next: response => this.complete(response, 'Journey cancelled.'),
      error: error => this.fail(error)
    });
    return true;
  }

  destroy(): void {
    if (this.destroyed) return;
    this.destroyed = true;
    this.cancelScheduledRefresh();
    this.operationSubscription?.unsubscribe();
    this.operationSubscription = undefined;
    this.stateSubject.complete();
  }

  private canStart(simulationId: number): boolean {
    const state = this.stateSubject.value;
    return !this.destroyed && Number.isFinite(simulationId) && simulationId > 0 && !state.loading && !state.mutating;
  }

  private canMutate(simulationId: number): boolean { return this.canStart(simulationId); }

  private complete(status: WorldTravelStatusResponse, notice?: string): void {
    this.operationSubscription = undefined;
    this.publish({ status, loading: false, mutating: false, operation: undefined, notice, error: undefined });
    this.scheduleRefresh(status);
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
    if (this.stateSubject.value.status) this.scheduleRefresh(this.stateSubject.value.status);
  }

  private scheduleRefresh(status: WorldTravelStatusResponse): void {
    this.cancelScheduledRefresh();
    if (this.destroyed || status.activeTravel?.status !== 'IN_PROGRESS' || this.simulationId === undefined) return;
    const simulationId = this.simulationId;
    this.refreshHandle = this.scheduler.schedule(() => {
      this.refreshHandle = undefined;
      this.load(simulationId);
    }, this.refreshIntervalMs);
  }

  private cancelScheduledRefresh(): void {
    if (this.refreshHandle === undefined) return;
    this.scheduler.cancel(this.refreshHandle);
    this.refreshHandle = undefined;
  }

  private errorMessage(error: unknown): string {
    if (error instanceof Error && error.message) return error.message;
    if (error && typeof error === 'object' && 'message' in error && typeof error.message === 'string') return error.message;
    return 'Travel could not be updated.';
  }

  private publish(state: SceneTravelState): void {
    if (!this.destroyed) this.stateSubject.next(state);
  }
}
