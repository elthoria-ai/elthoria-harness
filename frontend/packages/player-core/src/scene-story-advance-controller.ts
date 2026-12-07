import { BehaviorSubject, Observable, Subject, Subscription } from 'rxjs';

import { SceneExperience } from './scene/scene-experience.model';
import { SceneStoryAdvanceState } from './scene-player-state-contracts.model';

export { SceneStoryAdvanceState } from './scene-player-state-contracts.model';

export interface SceneStoryAdvanceFlowPort {
  advance(simulationId: number): Observable<SceneExperience[]>;
}

export interface SceneStoryAdvanceStatePort {
  initial(): SceneStoryAdvanceState;
  begin(state: SceneStoryAdvanceState): SceneStoryAdvanceState;
  complete(state: SceneStoryAdvanceState): SceneStoryAdvanceState;
  fail(state: SceneStoryAdvanceState, error: unknown): SceneStoryAdvanceState;
}

const defaultStatePort: SceneStoryAdvanceStatePort = {
  initial: () => ({
    advancing: false,
    error: undefined
  }),
  begin: state => ({
    ...state,
    advancing: true,
    error: undefined
  }),
  complete: state => ({
    ...state,
    advancing: false
  }),
  fail: (state, error) => ({
    ...state,
    advancing: false,
    error: error && typeof error === 'object' && 'message' in error
      ? String((error as { message?: unknown }).message || 'Unable to advance the story.')
      : 'Unable to advance the story.'
  })
};

/**
 * Framework-neutral orchestration for advancing a single-player story.
 *
 * Hosts provide the story flow and may provide their own state transition port,
 * allowing the controller to run against browser, desktop or server transports
 * without importing Angular services.
 */
export class SceneStoryAdvanceController {
  private state: SceneStoryAdvanceState;
  private readonly stateSubject: BehaviorSubject<SceneStoryAdvanceState>;
  private readonly scenesSubject = new Subject<SceneExperience[]>();
  private advanceSubscription?: Subscription;

  readonly state$: Observable<SceneStoryAdvanceState>;
  readonly scenes$: Observable<SceneExperience[]> = this.scenesSubject.asObservable();

  constructor(
    private readonly sceneFlow: SceneStoryAdvanceFlowPort,
    private readonly statePort: SceneStoryAdvanceStatePort = defaultStatePort
  ) {
    this.state = this.statePort.initial();
    this.stateSubject = new BehaviorSubject(this.state);
    this.state$ = this.stateSubject.asObservable();
  }

  get currentState(): SceneStoryAdvanceState {
    return this.state;
  }

  advance(simulationId: number): void {
    if (this.state.advancing) {
      return;
    }

    this.update(this.statePort.begin(this.state));
    this.advanceSubscription?.unsubscribe();
    this.advanceSubscription = this.sceneFlow.advance(simulationId).subscribe({
      next: scenes => this.scenesSubject.next(scenes),
      error: error => {
        this.update(this.statePort.fail(this.state, error));
        this.advanceSubscription = undefined;
      },
      complete: () => {
        this.update(this.statePort.complete(this.state));
        this.advanceSubscription = undefined;
      }
    });
  }

  destroy(): void {
    this.advanceSubscription?.unsubscribe();
    this.advanceSubscription = undefined;
  }

  private update(state: SceneStoryAdvanceState): void {
    this.state = state;
    this.stateSubject.next(state);
  }
}