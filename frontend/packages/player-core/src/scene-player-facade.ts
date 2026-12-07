import { Subscription } from 'rxjs';

import {
  ScenePlayerComposition,
  ScenePlayerCompositionDependencies,
  ScenePlayerCompositionService
} from './scene-player-composition';
import { ScenePlayerEventLifecycleBridge } from './scene-player-event-lifecycle-bridge';
import { ScenePlayerHostApi } from './scene-player-host-api.model';
import { ScenePlayerHostApiAdapter } from './scene-player-host-api-adapter';
import { ScenePlayerHostRuntimeController } from './scene-player-host-runtime-controller';
import {
  ScenePlayerRoute,
  ScenePlayerRuntimeCallbacks
} from './scene-player-runtime.model';

export interface ScenePlayerFacadeCallbacks extends ScenePlayerRuntimeCallbacks {}

export type ScenePlayerFacadeDependencies = Omit<ScenePlayerCompositionDependencies, 'route'>;

export class ScenePlayerFacade extends ScenePlayerHostApiAdapter implements ScenePlayerHostApi {
  private readonly routeState: { route?: ScenePlayerRoute };
  private readonly eventLifecycleBridge: ScenePlayerEventLifecycleBridge;
  private readonly hostRuntimeController: ScenePlayerHostRuntimeController;
  private readonly extensionStateSubscription: Subscription;

  constructor(dependencies: ScenePlayerFacadeDependencies) {
    const routeState: { route?: ScenePlayerRoute } = {};
    const composition: ScenePlayerComposition = new ScenePlayerCompositionService({
      ...dependencies,
      route: () => routeState.route
    }).compose();
    super(composition.api);
    this.routeState = routeState;
    this.eventLifecycleBridge = new ScenePlayerEventLifecycleBridge({
      extensionRegistry: composition.extensionRegistry,
      sessionService: composition.sessionService
    });
    this.hostRuntimeController = new ScenePlayerHostRuntimeController({
      runtime: composition.runtime,
      hostAdapter: composition.hostService,
      eventLifecycleBridge: this.eventLifecycleBridge,
      stateStore: dependencies.stateStore
    });
    this.extensionStateSubscription = this.eventLifecycleBridge.bindState(this.viewModel$);
  }

  start(route: ScenePlayerRoute, callbacks: ScenePlayerFacadeCallbacks = {}): void {
    this.routeState.route = route;
    this.hostRuntimeController.start(route, callbacks);
  }

  stop(): void {
    this.hostRuntimeController.stop();
  }
}
