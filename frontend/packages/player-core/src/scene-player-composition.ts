import { ScenePlayerCapabilityRegistryCoordinator } from './scene-player-capability-registry-coordinator';

import { ScenePlayerApiFactory } from './scene-player-api-factory';
import { ScenePlayerHostAdapter } from './scene-player-host-adapter';
import { ScenePlayerPortFactory } from './scene-player-port-factory';
import { ScenePlayerRuntimeFactory } from './scene-player-runtime-factory';
import { ScenePlayerStateProjection } from './scene-player-state-projection';
import { ScenePlayerStateSurfaceFactory } from './scene-player-state-surface-factory';
import {
  ScenePlayerComposition,
  ScenePlayerCompositionDependencies
} from './scene-player-composition-contracts.model';

export {
  ScenePlayerComposition,
  ScenePlayerCompositionDependencies
} from './scene-player-composition-contracts.model';

export class ScenePlayerCompositionService {
  constructor(private readonly dependencies: ScenePlayerCompositionDependencies) {}

  compose(): ScenePlayerComposition {
    const dependencies = this.dependencies;
    const stateProjection = new ScenePlayerStateProjection(dependencies.stateStore);
    const runtime = new ScenePlayerRuntimeFactory().create({
      ...dependencies,
      stateProjection
    });
    const portAssembly = new ScenePlayerPortFactory().create(dependencies);
    const {
      commands,
      mediaService,
      mediaPorts,
      navigation,
      integration,
      sessionService,
      session,
      travel
    } = portAssembly;
    const capabilityRegistry = new ScenePlayerCapabilityRegistryCoordinator(dependencies, commands);
    let destroyed = false;
    const destroy = (): void => {
      if (destroyed) {
        return;
      }
      destroyed = true;
      runtime.stop();
      capabilityRegistry.destroy();
    };
    const hostService = new ScenePlayerHostAdapter({
      commands,
      mediaService,
      stateStore: dependencies.stateStore
    });
    const stateSurface = new ScenePlayerStateSurfaceFactory().create(dependencies);
    const playback = mediaPorts.playback;
    const mediaDetail = mediaPorts.mediaDetail;
    const api = new ScenePlayerApiFactory().create({
      stateSurface,
      stateStore: dependencies.stateStore,
      runtime,
      commands,
      navigation,
      playback,
      mediaDetail,
      integration,
      session,
      travel,
      capabilityRegistry,
      destroy
    });
    return {
      api,
      runtime,
      commands,
      navigation,
      playback,
      mediaDetail,
      integration,
      session,
      travel,
      sessionService,
      mediaService,
      hostService,
      extensionRegistry: capabilityRegistry.extensionRegistry,
      commandRegistry: capabilityRegistry.commandRegistry,
      integrationRegistry: capabilityRegistry.integrationRegistry,
      stateSurface
    };
  }
}
