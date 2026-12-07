import { ScenePlayerApi } from './scene-player-api.model';
import { ScenePlayerCapabilityRegistryCoordinator } from './scene-player-capability-registry-coordinator';
import {
  ScenePlayerCommandPort,
  ScenePlayerIntegrationPort,
  ScenePlayerMediaDetailPort,
  ScenePlayerNavigationPort,
  ScenePlayerPlaybackPort,
  ScenePlayerSessionPort,
  ScenePlayerTravelPort
} from './scene-player-ports.model';
import { ScenePlayerRuntimePort } from './scene-player-runtime.model';
import { ScenePlayerStateStorePort } from './scene-player-state-store';
import { ScenePlayerStateSurface } from './scene-player-state-surface.model';

export interface ScenePlayerApiFactoryDependencies {
  readonly stateSurface: ScenePlayerStateSurface;
  readonly stateStore: ScenePlayerStateStorePort;
  readonly runtime: ScenePlayerRuntimePort;
  readonly commands: ScenePlayerCommandPort;
  readonly navigation: ScenePlayerNavigationPort;
  readonly playback: ScenePlayerPlaybackPort;
  readonly mediaDetail: ScenePlayerMediaDetailPort;
  readonly integration: ScenePlayerIntegrationPort;
  readonly session: ScenePlayerSessionPort;
  readonly travel: ScenePlayerTravelPort;
  readonly capabilityRegistry: ScenePlayerCapabilityRegistryCoordinator;
  readonly destroy: () => void;
}

export class ScenePlayerApiFactory {
  create(dependencies: ScenePlayerApiFactoryDependencies): ScenePlayerApi {
    const capabilityRegistry = dependencies.capabilityRegistry;
    return {
      ...dependencies.stateSurface,
      viewModel$: dependencies.stateStore.state$,
      commands: dependencies.commands,
      navigation: dependencies.navigation,
      playback: dependencies.playback,
      mediaDetail: dependencies.mediaDetail,
      integration: dependencies.integration,
      session: dependencies.session,
      travel: dependencies.travel,
      capabilityManifest$: capabilityRegistry.capabilityManifest$,
      registerExtension: extension => capabilityRegistry.registerExtension(extension),
      registerCommand: command => capabilityRegistry.registerCommand(command),
      executeCommand: (id, payload) => capabilityRegistry.executeCommand(id, payload),
      listCommands: () => capabilityRegistry.listCommands(),
      registerIntegration: registration => capabilityRegistry.registerIntegration(registration),
      getIntegration: id => capabilityRegistry.getIntegration(id),
      listIntegrations: () => capabilityRegistry.listIntegrations(),
      getCapabilityManifest: () => capabilityRegistry.getCapabilityManifest(),
      events$: capabilityRegistry.extensionRegistry.events$,
      lifecycle$: dependencies.runtime.lifecycle$,
      destroy: dependencies.destroy,
      syncViewModel: viewModel => dependencies.stateStore.sync(viewModel)
    };
  }
}
