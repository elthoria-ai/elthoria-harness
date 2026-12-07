import { BehaviorSubject, Subscription } from 'rxjs';

import { ScenePlayerStateProjection } from './scene-player-state-projection';
import { ScenePlayerLifecycleState } from './scene-player-lifecycle';
import { ScenePlayerRuntimeDependencies } from './scene-player-runtime-dependencies.model';
import {
  ScenePlayerRoute,
  ScenePlayerRuntimeCallbacks,
  ScenePlayerRuntimeHost,
  ScenePlayerRuntimePort
} from './scene-player-runtime.model';

export class ScenePlayerRuntimeService implements ScenePlayerRuntimePort {
  private readonly lifecycleSubject = new BehaviorSubject<ScenePlayerLifecycleState>('idle');
  private subscriptions: Subscription[] = [];
  private started = false;
  private travelSimulationId?: number;

  readonly lifecycle$ = this.lifecycleSubject.asObservable();

  constructor(
    private readonly dependencies: ScenePlayerRuntimeDependencies,
    private readonly stateProjection: ScenePlayerStateProjection
  ) {}

  start(
    route: ScenePlayerRoute,
    callbacks: ScenePlayerRuntimeCallbacks,
    host: ScenePlayerRuntimeHost
  ): void {
    if (this.started) {
      return;
    }
    this.started = true;
    this.lifecycleSubject.next('running');

    const dependencies = this.dependencies;
    this.subscriptions = [
      dependencies.mediaLoadController.state$.subscribe(state => {
        this.stateProjection.mediaLoad(state);
        if (!state.loading) {
          host.openPendingMediaAsset();
          callbacks.onMediaLoaded?.();
        }
      }),
      dependencies.mediaGenerationController.state$.subscribe(state => this.stateProjection.mediaGeneration(state)),
      dependencies.mediaProviderController.state$.subscribe(state => this.stateProjection.mediaProviders(state)),
      dependencies.mediaPlaybackWorkflowController.state$.subscribe(state => this.stateProjection.mediaPlayback(state)),
      dependencies.activityWorkflowController.state$.subscribe(state => this.stateProjection.activity(state)),
      dependencies.journalWorkflowController.state$.subscribe(state => this.stateProjection.journal(state)),
      dependencies.mediaPreferencesWorkflowController.state$.subscribe(state => this.stateProjection.preferences(state)),
      dependencies.mediaDetailController.state$.subscribe(state => this.stateProjection.mediaDetail(state)),
      dependencies.selectionController.state$.subscribe(state => this.stateProjection.selection(state)),
      dependencies.storyAdvanceWorkflowController.state$.subscribe(state => this.stateProjection.storyAdvance(state)),
      dependencies.storyAdvanceWorkflowController.scenes$.subscribe(scenes => {
        host.publishScenes(scenes, callbacks);
        if (this.travelSimulationId !== undefined) {
          dependencies.travelWorkflowController?.load(this.travelSimulationId);
        }
      }),
      dependencies.experienceLoadWorkflowController.state$.subscribe(state => {
        this.stateProjection.experienceLoad(state);
        if (
          state.simulationId !== undefined
          && state.simulationId !== this.travelSimulationId
        ) {
          this.travelSimulationId = state.simulationId;
          dependencies.travelWorkflowController?.load(state.simulationId);
        }
      }),
      dependencies.experienceLoadWorkflowController.scenes$.subscribe(scenes => host.publishScenes(scenes, callbacks)),
      dependencies.integrationWorkflowController.manifestState$.subscribe(state => this.stateProjection.integrationManifest(state)),
      dependencies.integrationWorkflowController.integrationState$.subscribe(state => this.stateProjection.integration(state)),
      dependencies.sessionImportWorkflowController.state$.subscribe(state => host.handleSessionImport(state)),
      dependencies.playbackFragmentWorkflowController.subscribe(
        route,
        () => host.playbackFragmentWorkflowContext()
      )
    ];

    if (dependencies.travelWorkflowController) {
      this.subscriptions.push(
        dependencies.travelWorkflowController.state$.subscribe(
          state => this.stateProjection.travel(state)
        )
      );
    }

    dependencies.mediaProviderController.load();
    dependencies.experienceLoadWorkflowController.loadRoute(route);
  }

  stop(): void {
    if (!this.started) {
      return;
    }
    this.started = false;
    this.lifecycleSubject.next('stopped');
    this.subscriptions.forEach(subscription => subscription.unsubscribe());
    this.subscriptions = [];

    const dependencies = this.dependencies;
    dependencies.mediaLoadController.destroy();
    dependencies.mediaGenerationController.destroy();
    dependencies.mediaProviderController.destroy();
    dependencies.mediaPlaybackWorkflowController.destroy();
    dependencies.activityWorkflowController.destroy();
    dependencies.journalWorkflowController.destroy();
    dependencies.mediaPreferencesWorkflowController.destroy();
    dependencies.mediaDetailController.destroy();
    dependencies.selectionController.destroy();
    dependencies.storyAdvanceWorkflowController.destroy();
    dependencies.experienceLoadWorkflowController.destroy();
    dependencies.integrationWorkflowController.destroy();
    dependencies.sessionImportWorkflowController.destroy();
    dependencies.travelWorkflowController?.destroy();
    this.travelSimulationId = undefined;
  }
}
