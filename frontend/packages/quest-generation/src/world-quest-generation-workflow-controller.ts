import {
  BehaviorSubject,
  Observable,
  Subscription,
  take,
  throwIfEmpty
} from 'rxjs';

import { WorldQuestGenerationClientPort } from './world-quest-generation-client.port';
import {
  createInitialWorldQuestGenerationState,
  normalizeWorldQuestHookCount,
  WorldQuestGenerationState,
  WorldQuestHook,
  WorldQuestMaterializationInput,
  WorldQuestMaterializationResult,
  worldQuestHookIdentity
} from './world-quest-generation.model';

export class WorldQuestGenerationWorkflowController {
  private readonly stateSubject = new BehaviorSubject<WorldQuestGenerationState>(
    createInitialWorldQuestGenerationState()
  );
  private operationSubscription?: Subscription;
  private simulationId: number | null = null;
  private worldWeek: number | null = null;
  private contextRevision = 0;
  private destroyed = false;

  readonly state$: Observable<WorldQuestGenerationState> = this.stateSubject.asObservable();

  constructor(private readonly client: WorldQuestGenerationClientPort) {}

  bindSimulation(
    simulationId: number | null | undefined,
    worldWeek?: number | null
  ): boolean {
    if (this.destroyed) {
      return false;
    }

    const normalizedId = this.normalizeSimulationId(simulationId);
    const normalizedWeek = this.normalizeWorldWeek(worldWeek);
    const effectiveWeek = normalizedId === this.simulationId && normalizedWeek === null
      ? this.worldWeek
      : normalizedWeek;
    if (normalizedId === this.simulationId && effectiveWeek === this.worldWeek) {
      return false;
    }

    this.contextRevision += 1;
    this.operationSubscription?.unsubscribe();
    this.operationSubscription = undefined;
    this.simulationId = normalizedId;
    this.worldWeek = effectiveWeek;
    this.publish(createInitialWorldQuestGenerationState());
    return true;
  }

  forge(count = 5): boolean {
    if (!this.canStart() || this.simulationId === null) {
      return false;
    }

    const simulationId = this.simulationId;
    const revision = this.contextRevision;
    const requestedCount = normalizeWorldQuestHookCount(count);
    this.publish({
      ...this.stateSubject.value,
      forging: true,
      materializingHookKey: null,
      hasForged: true,
      notice: undefined,
      error: undefined
    });

    try {
      const subscription = this.client.generateHooks(simulationId, requestedCount)
        .pipe(
          take(1),
          throwIfEmpty(() => new Error('Quest generation returned no hook collection.'))
        )
        .subscribe({
          next: hooks => this.completeForge(simulationId, revision, hooks),
          error: error => this.fail('Forge failed', error, simulationId, revision)
        });
      this.operationSubscription = subscription.closed ? undefined : subscription;
    } catch (error) {
      this.fail('Forge failed', error, simulationId, revision);
    }
    return true;
  }

  materialize(hook: WorldQuestMaterializationInput): boolean {
    if (!this.canStart() || this.simulationId === null || !hook) {
      return false;
    }

    const simulationId = this.simulationId;
    const revision = this.contextRevision;
    const hookKey = worldQuestHookIdentity(hook);
    this.publish({
      ...this.stateSubject.value,
      materializingHookKey: hookKey,
      notice: undefined,
      error: undefined
    });

    try {
      const subscription = this.client.materializeHook(simulationId, hook)
        .pipe(
          take(1),
          throwIfEmpty(() => new Error('Quest materialization returned no result.'))
        )
        .subscribe({
          next: result =>
            this.completeMaterialization(simulationId, revision, hookKey, hook, result),
          error: error => this.fail('Materialize failed', error, simulationId, revision)
        });
      this.operationSubscription = subscription.closed ? undefined : subscription;
    } catch (error) {
      this.fail('Materialize failed', error, simulationId, revision);
    }
    return true;
  }

  destroy(): void {
    if (this.destroyed) {
      return;
    }

    this.destroyed = true;
    this.contextRevision += 1;
    this.operationSubscription?.unsubscribe();
    this.operationSubscription = undefined;
    this.stateSubject.complete();
  }

  private canStart(): boolean {
    const state = this.stateSubject.value;
    return !this.destroyed
      && this.simulationId !== null
      && !state.forging
      && state.materializingHookKey === null;
  }

  private completeForge(
    simulationId: number,
    revision: number,
    hooks: WorldQuestHook[] | null | undefined
  ): void {
    if (!this.isCurrentContext(simulationId, revision)) {
      return;
    }

    this.operationSubscription = undefined;
    const normalizedHooks = (hooks ?? []).map(hook => ({ ...hook }));
    this.publish({
      hooks: normalizedHooks,
      forging: false,
      materializingHookKey: null,
      hasForged: true,
      notice: normalizedHooks.length === 0
        ? 'The world offers no hooks yet. Advance the simulation, then try again.'
        : undefined,
      error: undefined
    });
  }

  private completeMaterialization(
    simulationId: number,
    revision: number,
    hookKey: string,
    hook: WorldQuestMaterializationInput,
    result: WorldQuestMaterializationResult
  ): void {
    if (!this.isCurrentContext(simulationId, revision)) {
      return;
    }

    this.operationSubscription = undefined;
    const materialized = { ...result };
    const title = materialized.title || hook.title || 'Untitled thread';
    this.publish({
      hooks: this.stateSubject.value.hooks
        .filter(candidate => worldQuestHookIdentity(candidate) !== hookKey)
        .map(candidate => ({ ...candidate })),
      forging: false,
      materializingHookKey: null,
      hasForged: true,
      materialized,
      notice: `Thread created: “${title}”. The world will react on the next advance.`,
      error: undefined
    });
  }

  private fail(
    prefix: string,
    error: unknown,
    simulationId: number,
    revision: number
  ): void {
    if (!this.isCurrentContext(simulationId, revision)) {
      return;
    }

    this.operationSubscription = undefined;
    this.publish({
      ...this.stateSubject.value,
      hooks: this.stateSubject.value.hooks.map(hook => ({ ...hook })),
      forging: false,
      materializingHookKey: null,
      notice: undefined,
      error: `${prefix}: ${this.errorMessage(error)}`
    });
  }

  private isCurrentContext(simulationId: number, revision: number): boolean {
    return !this.destroyed
      && this.simulationId === simulationId
      && this.contextRevision === revision;
  }

  private normalizeSimulationId(simulationId: number | null | undefined): number | null {
    return simulationId !== null
      && simulationId !== undefined
      && Number.isFinite(simulationId)
      && simulationId > 0
        ? simulationId
        : null;
  }

  private normalizeWorldWeek(worldWeek: number | null | undefined): number | null {
    return worldWeek !== null
      && worldWeek !== undefined
      && Number.isFinite(worldWeek)
      && worldWeek >= 0
        ? Math.floor(worldWeek)
        : null;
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
    return 'Quest generation could not be updated.';
  }

  private publish(state: WorldQuestGenerationState): void {
    if (!this.destroyed) {
      this.stateSubject.next(state);
    }
  }
}
