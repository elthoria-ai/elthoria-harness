import { SceneIntegrationAdapterContract } from './scene-integration-adapter.model';
import { ScenePlayerIntegrationRegistry } from './scene-player-integration-registry';

export const SCENE_PLAYER_BUILTIN_INTEGRATION_IDS = {
  browser: 'player.integration.browser'
} as const;

export type ScenePlayerBuiltinIntegrationId =
  typeof SCENE_PLAYER_BUILTIN_INTEGRATION_IDS[keyof typeof SCENE_PLAYER_BUILTIN_INTEGRATION_IDS];

export const SCENE_PLAYER_BROWSER_INTEGRATION_CAPABILITIES = [
  'story-export',
  'scene-export',
  'scene-event-export',
  'integration-manifest',
  'session-export',
  'media-sharing'
] as const;

export function registerScenePlayerBuiltinIntegration(
  registry: ScenePlayerIntegrationRegistry,
  adapter: SceneIntegrationAdapterContract
): () => void {
  return registry.register({
    id: SCENE_PLAYER_BUILTIN_INTEGRATION_IDS.browser,
    label: 'Browser player integration',
    capabilities: SCENE_PLAYER_BROWSER_INTEGRATION_CAPABILITIES,
    adapter
  });
}