import { BehaviorSubject, Observable, Subscription } from 'rxjs';

import { SceneExperienceEventPage } from './scene/scene-experience-event-page.model';
import { SceneExperienceEvent } from './scene/scene-experience-event.model';
import { SceneEventFeedState } from './scene-player-state-contracts.model';

export { SceneEventFeedState } from './scene-player-state-contracts.model';

export interface SceneEventFeedPort {
  nextPage(simulationId: number): Observable<SceneExperienceEventPage>;
  poll(simulationId: number): Observable<SceneExperienceEvent[]>;
  cursor(simulationId: number): number;
}

export interface SceneEventFeedStatePort {
  initial(cursor?: number): SceneEventFeedState;
  beginLoad(state: SceneEventFeedState): SceneEventFeedState;
  applyPage(
    state: SceneEventFeedState,
    page: SceneExperienceEventPage,
    cursor: number
  ): SceneEventFeedState;
  completeLoad(state: SceneEventFeedState): SceneEventFeedState;
  loadFailed(state: SceneEventFeedState, error: unknown): SceneEventFeedState;
  startPolling(state: SceneEventFeedState): SceneEventFeedState;
  applyPoll(
    state: SceneEventFeedState,
    events: SceneExperienceEvent[],
    cursor: number
  ): SceneEventFeedState;
  pollingFailed(state: SceneEventFeedState, error: unknown): SceneEventFeedState;
  stopPolling(state: SceneEventFeedState): SceneEventFeedState;
  reset(): SceneEventFeedState;
}

/**
 * Framework-neutral activity feed controller.
 *
 * Feed transport and state transitions are ports so hosts can choose their own
 * event source, polling policy, persistence and lifecycle.
 */
export class SceneEventPollingController {
  private state: SceneEventFeedState;
  private readonly stateSubject: BehaviorSubject<SceneEventFeedState>;
  private pageSubscription?: Subscription;
  private pollSubscription?: Subscription;
  private pollingSimulationId?: number;

  readonly state$: Observable<SceneEventFeedState>;

  constructor(
    private readonly sceneEventFeed: SceneEventFeedPort,
    private readonly sceneEventFeedState: SceneEventFeedStatePort
  ) {
    this.state = this.sceneEventFeedState.initial();
    this.stateSubject = new BehaviorSubject(this.state);
    this.state$ = this.stateSubject.asObservable();
  }

  get currentState(): SceneEventFeedState {
    return this.state;
  }

  loadPage(simulationId: number): void {
    if (this.state.loading) {
      return;
    }

    this.pageSubscription?.unsubscribe();
    this.update(this.sceneEventFeedState.beginLoad(this.state));
    this.pageSubscription = this.sceneEventFeed.nextPage(simulationId).subscribe({
      next: (page: SceneExperienceEventPage) => {
        this.update(this.sceneEventFeedState.applyPage(
          this.state,
          page,
          this.sceneEventFeed.cursor(simulationId)
        ));
      },
      error: error => {
        this.update(this.sceneEventFeedState.loadFailed(this.state, error));
        this.pageSubscription = undefined;
      },
      complete: () => {
        this.update(this.sceneEventFeedState.completeLoad(this.state));
        this.pageSubscription = undefined;
      }
    });
  }

  startPolling(simulationId: number): void {
    this.stopPolling();
    this.pollingSimulationId = simulationId;
    this.update(this.sceneEventFeedState.startPolling(this.state));
    this.pollSubscription = this.sceneEventFeed.poll(simulationId).subscribe({
      next: (events: SceneExperienceEvent[]) => {
        if (this.pollingSimulationId !== simulationId) {
          return;
        }
        this.update(this.sceneEventFeedState.applyPoll(
          this.state,
          events,
          this.sceneEventFeed.cursor(simulationId)
        ));
      },
      error: error => {
        if (this.pollingSimulationId !== simulationId) {
          return;
        }
        this.update(this.sceneEventFeedState.pollingFailed(this.state, error));
        this.pollSubscription = undefined;
        this.pollingSimulationId = undefined;
      }
    });
  }

  stopPolling(): void {
    this.update(this.sceneEventFeedState.stopPolling(this.state));
    this.pollSubscription?.unsubscribe();
    this.pollSubscription = undefined;
    this.pollingSimulationId = undefined;
  }

  reset(): void {
    this.pageSubscription?.unsubscribe();
    this.pageSubscription = undefined;
    this.stopPolling();
    this.update(this.sceneEventFeedState.reset());
  }

  destroy(): void {
    this.pageSubscription?.unsubscribe();
    this.pageSubscription = undefined;
    this.stopPolling();
  }

  private update(state: SceneEventFeedState): void {
    this.state = state;
    this.stateSubject.next(state);
  }
}