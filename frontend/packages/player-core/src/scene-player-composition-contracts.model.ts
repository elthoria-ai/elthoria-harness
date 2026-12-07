import { ScenePlayerCapabilityRegistryCoordinatorDependencies } from './scene-player-capability-registry-coordinator';
import { ScenePlayerCommandRegistry } from './scene-player-command-registry';
import { ScenePlayerCompositionCapabilityDependencies } from './scene-player-capability-dependencies.model';
import { ScenePlayerCompositionSurface } from './scene-player-composition.model';
import { ScenePlayerExtensionRegistry } from './scene-player-extension';
import { ScenePlayerIntegrationRegistry } from './scene-player-integration-registry';
import { ScenePlayerHostAdapter } from './scene-player-host-adapter';
import { ScenePlayerMediaService } from './scene-player-media';
import { ScenePlayerRuntimeDependencies } from './scene-player-runtime-dependencies.model';
import { ScenePlayerRuntimeService } from './scene-player-runtime';
import { ScenePlayerSessionService } from './scene-player-session';

export interface ScenePlayerCompositionDependencies
  extends ScenePlayerRuntimeDependencies,
    ScenePlayerCompositionCapabilityDependencies,
    ScenePlayerCapabilityRegistryCoordinatorDependencies {}

export interface ScenePlayerComposition extends ScenePlayerCompositionSurface {
  readonly runtime: ScenePlayerRuntimeService;
  readonly sessionService: ScenePlayerSessionService;
  readonly mediaService: ScenePlayerMediaService;
  readonly hostService: ScenePlayerHostAdapter;
  readonly extensionRegistry: ScenePlayerExtensionRegistry;
  readonly commandRegistry: ScenePlayerCommandRegistry;
  readonly integrationRegistry: ScenePlayerIntegrationRegistry;
}
