import {
  ScenePlayerCommandDescriptor,
  ScenePlayerCommandRegistry
} from './scene-player-command-registry';
import {
  ScenePlayerExtensionDescriptor,
  ScenePlayerExtensionRegistry
} from './scene-player-extension';
import {
  ScenePlayerIntegrationDescriptor,
  ScenePlayerIntegrationRegistry
} from './scene-player-integration-registry';

export const SCENE_PLAYER_CAPABILITY_MANIFEST_VERSION = 1 as const;

export interface ScenePlayerCapabilityManifest {
  readonly schemaVersion: typeof SCENE_PLAYER_CAPABILITY_MANIFEST_VERSION;
  readonly commands: readonly ScenePlayerCommandDescriptor[];
  readonly integrations: readonly ScenePlayerIntegrationDescriptor[];
  readonly extensions: readonly ScenePlayerExtensionDescriptor[];
}

export function createScenePlayerCapabilityManifest(
  commandRegistry: ScenePlayerCommandRegistry,
  integrationRegistry: ScenePlayerIntegrationRegistry,
  extensionRegistry: ScenePlayerExtensionRegistry
): ScenePlayerCapabilityManifest {
  return {
    schemaVersion: SCENE_PLAYER_CAPABILITY_MANIFEST_VERSION,
    commands: commandRegistry.list(),
    integrations: integrationRegistry.list(),
    extensions: extensionRegistry.list()
  };
}