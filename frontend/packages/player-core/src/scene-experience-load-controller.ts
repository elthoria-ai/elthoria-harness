import { BehaviorSubject, Observable, Subject, Subscription } from 'rxjs';

import { SceneExperience } from './scene/scene-experience.model';
import {
  SceneExperienceLoadControllerState
} from './scene-player-state-contracts.model';
import { ScenePlayerRoute } from './scene-player-runtime.model';

export { SceneExperienceLoadControllerState } from './scene-player-state-contracts.model';

export interface SceneExperienceLoadRouteResult {
  simulationId: number;
  scenes: SceneExperience[];
}

export interface SceneExperienceLoadFlowPort {
  loadRoute(route: ScenePlayerRoute): Observable<SceneExperienceLoadRouteResult>;
  load(simulationId: number): Observable<SceneExperience[]>;
}

/**
 * Framework-neutral route/load/refresh lifecycle for a playable experience.
 *
 * The scene flow is a port so browser, desktop and server hosts can supply
 * different route and persistence implementations without moving loading state
 * back into the player shell.
 */
export class SceneExperienceLoadController {
  private state: SceneExperienceLoadControllerState = {
    loading: true,
    refreshing: false
  };
  private readonly stateSubject = new BehaviorSubject(this.state);
  private readonly scenesSubject = new Subject<SceneExperience[]>();
  private routeSubscription?: Subscription;
  private refreshSubscription?: Subscription;

  readonly state$: Observable<SceneExperienceLoadControllerState> =
    this.stateSubject.asObservable();
  readonly scenes$: Observable<SceneExperience[]> =
    this.scenesSubject.asObservable();

  constructor(
    private readonly sceneFlow: SceneExperienceLoadFlowPort
  ) {}

  get currentState(): SceneExperienceLoadControllerState {
    return this.state;
  }

  loadRoute(route: ScenePlayerRoute): void {
    this.routeSubscription?.unsubscribe();
    this.update({
      ...this.state,
      loading: true,
      error: undefined
    });
    this.routeSubscription = this.sceneFlow.loadRoute(route).subscribe({
      next: ({ simulationId, scenes }) => {
        this.update({
          ...this.state,
          loading: false,
          refreshing: false,
          simulationId,
          error: undefined
        });
        this.scenesSubject.next(scenes);
      },
      error: error => {
        this.update({
          ...this.state,
          loading: false,
          refreshing: false,
          error: error?.message || 'Unable to load the scene.'
        });
        this.routeSubscription = undefined;
      },
      complete: () => {
        this.routeSubscription = undefined;
      }
    });
  }

  refresh(simulationId: number): void {
    if (this.state.refreshing) {
      return;
    }

    this.refreshSubscription?.unsubscribe();
    this.update({
      ...this.state,
      refreshing: true,
      error: undefined
    });
    this.refreshSubscription = this.sceneFlow.load(simulationId).subscribe({
      next: scenes => {
        this.update({
          ...this.state,
          loading: false,
          refreshing: false,
          simulationId,
          error: undefined
        });
        this.scenesSubject.next(scenes);
      },
      error: error => {
        this.update({
          ...this.state,
          refreshing: false,
          error: error?.message || 'Unable to refresh the story after that action.'
        });
        this.refreshSubscription = undefined;
      },
      complete: () => {
        this.refreshSubscription = undefined;
      }
    });
  }

  destroy(): void {
    this.routeSubscription?.unsubscribe();
    this.refreshSubscription?.unsubscribe();
    this.routeSubscription = undefined;
    this.refreshSubscription = undefined;
  }

  private update(state: SceneExperienceLoadControllerState): void {
    this.state = state;
    this.stateSubject.next(state);
  }
}