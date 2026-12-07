import { BehaviorSubject, Observable, Subject, Subscription, take } from 'rxjs';

import {
  createInitialPlayLauncherState,
  PlayLauncherEffect,
  PlayLauncherState,
  PlayLaunchTarget
} from './play-launcher.model';
import { PlayWorldResolverPort } from './play-world-resolver.port';

export class PlayLauncherWorkflowController {
  private readonly stateSubject = new BehaviorSubject<PlayLauncherState>(
    createInitialPlayLauncherState()
  );
  private readonly effectSubject = new Subject<PlayLauncherEffect>();
  private requestSubscription?: Subscription;
  private requestedGameId: number | null = null;
  private contextRevision = 0;
  private destroyed = false;

  readonly state$: Observable<PlayLauncherState> = this.stateSubject.asObservable();
  readonly effects$: Observable<PlayLauncherEffect> = this.effectSubject.asObservable();

  constructor(private readonly resolver: PlayWorldResolverPort) {}

  bindGame(gameId: number | null | undefined): boolean {
    if (this.destroyed) {
      return false;
    }

    const normalized = this.normalizeId(gameId);
    if (normalized !== null && normalized === this.requestedGameId) {
      return false;
    }

    this.contextRevision += 1;
    this.cancelRequest();
    this.requestedGameId = normalized;

    if (normalized === null) {
      this.publish({
        gameId: null,
        status: 'error',
        target: null,
        error: 'That campaign could not be identified.'
      });
      return true;
    }

    return this.load();
  }

  retry(): boolean {
    if (
      this.destroyed
      || this.requestedGameId === null
      || this.requestSubscription !== undefined
    ) {
      return false;
    }
    this.contextRevision += 1;
    return this.load();
  }

  reportNavigationFailure(effect: PlayLauncherEffect): boolean {
    const current = this.stateSubject.value;
    if (
      this.destroyed
      || current.gameId !== effect.target.gameId
      || current.target?.simulationId !== effect.target.simulationId
    ) {
      return false;
    }

    this.publish({
      ...current,
      status: 'error',
      error: 'The playable world could not be opened.'
    });
    return true;
  }

  destroy(): void {
    if (this.destroyed) {
      return;
    }
    this.destroyed = true;
    this.contextRevision += 1;
    this.cancelRequest();
    this.stateSubject.complete();
    this.effectSubject.complete();
  }

  private load(): boolean {
    if (this.requestedGameId === null) {
      return false;
    }

    const gameId = this.requestedGameId;
    const revision = this.contextRevision;
    this.publish({
      gameId,
      status: 'loading',
      target: null
    });

    const subscription = this.resolver.findPrimary(gameId).pipe(take(1)).subscribe({
      next: target => this.complete(revision, gameId, target),
      error: error => this.fail(revision, gameId, error)
    });
    if (!subscription.closed) {
      this.requestSubscription = subscription;
    }
    return true;
  }

  private complete(
    revision: number,
    gameId: number,
    target: PlayLaunchTarget | null
  ): void {
    if (!this.isCurrent(revision, gameId)) {
      return;
    }
    this.requestSubscription = undefined;

    if (target === null) {
      this.publish({
        gameId,
        status: 'not-found',
        target: null
      });
      return;
    }

    if (
      target.gameId !== gameId
      || !Number.isSafeInteger(target.simulationId)
      || target.simulationId <= 0
    ) {
      this.publish({
        gameId,
        status: 'error',
        target: null,
        error: 'The primary world response did not match this campaign.'
      });
      return;
    }

    this.publish({
      gameId,
      status: 'ready',
      target
    });
    this.effectSubject.next({ kind: 'open-world', target });
  }

  private fail(revision: number, gameId: number, error: unknown): void {
    if (!this.isCurrent(revision, gameId)) {
      return;
    }
    this.requestSubscription = undefined;
    this.publish({
      gameId,
      status: 'error',
      target: null,
      error: this.errorMessage(error)
    });
  }

  private isCurrent(revision: number, gameId: number): boolean {
    return !this.destroyed
      && revision === this.contextRevision
      && gameId === this.requestedGameId;
  }

  private cancelRequest(): void {
    this.requestSubscription?.unsubscribe();
    this.requestSubscription = undefined;
  }

  private normalizeId(value: number | null | undefined): number | null {
    return value !== null
      && value !== undefined
      && Number.isSafeInteger(value)
      && value > 0
        ? value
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
      && error.message
    ) {
      return error.message;
    }
    return 'The playable world could not be loaded.';
  }

  private publish(state: PlayLauncherState): void {
    if (!this.destroyed) {
      this.stateSubject.next(state);
    }
  }
}
