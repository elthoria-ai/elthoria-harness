import { ScenePlayerEventLifecycleBridge } from './scene-player-event-lifecycle-bridge';
import { ScenePlayerHostAdapter } from './scene-player-host-adapter';
import { ScenePlayerRuntimeCallbacks, ScenePlayerRuntimePort, ScenePlayerRoute } from './scene-player-runtime.model';
import { ScenePlayerStateStorePort } from './scene-player-state-store';

export interface ScenePlayerHostRuntimeControllerDependencies {
  readonly runtime: Pick<ScenePlayerRuntimePort, 'start' | 'stop'>;
  readonly hostAdapter: Pick<ScenePlayerHostAdapter, 'createRuntimeHost'>;
  readonly eventLifecycleBridge: Pick<
    ScenePlayerEventLifecycleBridge,
    'onScenesLoaded' | 'onSessionImported' | 'onStarted' | 'onStopped'
  >;
  readonly stateStore: Pick<ScenePlayerStateStorePort, 'patch'>;
}

export class ScenePlayerHostRuntimeController {
  constructor(private readonly dependencies: ScenePlayerHostRuntimeControllerDependencies) {}

  start(route: ScenePlayerRoute, callbacks: ScenePlayerRuntimeCallbacks = {}): void {
    this.dependencies.runtime.start(
      route,
      {
        ...callbacks,
        onScenes: scenes => this.dependencies.eventLifecycleBridge.onScenesLoaded(scenes, callbacks)
      },
      this.dependencies.hostAdapter.createRuntimeHost(state =>
        this.dependencies.eventLifecycleBridge.onSessionImported(state)
      )
    );
    this.dependencies.eventLifecycleBridge.onStarted(route);
  }

  stop(): void {
    this.dependencies.runtime.stop();
    this.dependencies.stateStore.patch({ sceneEventPolling: false });
    this.dependencies.eventLifecycleBridge.onStopped();
  }
}
