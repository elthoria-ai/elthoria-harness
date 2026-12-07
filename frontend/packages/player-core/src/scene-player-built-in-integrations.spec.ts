import { SceneIntegrationAdapterContract } from './scene-integration-adapter.model';
import {
  registerScenePlayerBuiltinIntegration,
  SCENE_PLAYER_BROWSER_INTEGRATION_CAPABILITIES,
  SCENE_PLAYER_BUILTIN_INTEGRATION_IDS
} from './scene-player-built-in-integrations';
import { ScenePlayerIntegrationRegistry } from './scene-player-integration-registry';

describe('registerScenePlayerBuiltinIntegration', () => {
  it('publishes the browser adapter with stable metadata', () => {
    const adapter = {} as SceneIntegrationAdapterContract;
    const registry = new ScenePlayerIntegrationRegistry();

    const dispose = registerScenePlayerBuiltinIntegration(registry, adapter);

    expect(registry.get(SCENE_PLAYER_BUILTIN_INTEGRATION_IDS.browser)).toBe(adapter);
    expect(registry.list()).toEqual([{
      id: SCENE_PLAYER_BUILTIN_INTEGRATION_IDS.browser,
      label: 'Browser player integration',
      capabilities: [...SCENE_PLAYER_BROWSER_INTEGRATION_CAPABILITIES]
    }]);

    dispose();

    expect(registry.size).toBe(0);
  });

  it('does not replace an existing browser registration', () => {
    const registry = new ScenePlayerIntegrationRegistry();
    registry.register({
      id: SCENE_PLAYER_BUILTIN_INTEGRATION_IDS.browser,
      adapter: {} as SceneIntegrationAdapterContract
    });

    expect(() => registerScenePlayerBuiltinIntegration(
      registry,
      {} as SceneIntegrationAdapterContract
    )).toThrowError(
      'Player integration "player.integration.browser" is already registered.'
    );
  });
});