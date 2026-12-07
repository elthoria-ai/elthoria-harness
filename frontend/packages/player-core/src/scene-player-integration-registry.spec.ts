import {
  SceneIntegrationAdapterContract,
  SceneIntegrationStoryAdapterContract
} from './scene-integration-adapter.model';
import {
  ScenePlayerIntegrationRegistry,
  ScenePlayerIntegrationRegistration
} from './scene-player-integration-registry';

describe('ScenePlayerIntegrationRegistry', () => {
  const adapter = {} as SceneIntegrationAdapterContract;

  it('registers, discovers and unregisters external adapters', () => {
    const registry = new ScenePlayerIntegrationRegistry();
    const registration: ScenePlayerIntegrationRegistration = {
      id: 'foundry',
      label: 'Foundry VTT',
      capabilities: ['scene-export', 'media-links'],
      adapter
    };

    const dispose = registry.register(registration);

    expect(registry.size).toBe(1);
    expect(registry.get('foundry')).toBe(adapter);
    expect(registry.list()).toEqual([
      {
        id: 'foundry',
        label: 'Foundry VTT',
        capabilities: ['scene-export', 'media-links']
      }
    ]);

    dispose();

    expect(registry.size).toBe(0);
    expect(registry.get('foundry')).toBeUndefined();
  });

  it('copies registration metadata and protects the registry from caller mutation', () => {
    const registry = new ScenePlayerIntegrationRegistry();
    const capabilities = ['journal'];
    registry.register({ id: 'obsidian', capabilities, adapter });

    capabilities.push('scene-export');
    const listed = registry.list();

    expect(listed[0].capabilities).toEqual(['journal']);
    expect(() => (listed[0].capabilities as string[]).push('mutated')).not.toThrow();
    expect(registry.list()[0].capabilities).toEqual(['journal']);
  });

  it('rejects invalid and duplicate registrations', () => {
    const registry = new ScenePlayerIntegrationRegistry();

    expect(() => registry.register({
      id: ' ',
      adapter
    })).toThrowError('Player integrations require a non-empty id.');
    expect(() => registry.register({
      id: 'missing-adapter',
      adapter: undefined as never
    })).toThrowError('Player integration "missing-adapter" requires an adapter.');

    registry.register({ id: 'duplicate', adapter });
    expect(() => registry.register({ id: 'duplicate', adapter }))
      .toThrowError('Player integration "duplicate" is already registered.');
  });

  it('can remove unknown adapters and clear all registrations', () => {
    const registry = new ScenePlayerIntegrationRegistry();

    expect(registry.unregister('unknown')).toBeFalse();
    registry.register({ id: 'one', adapter });
    registry.register({ id: 'two', adapter });

    registry.clear();

    expect(registry.size).toBe(0);
    expect(registry.list()).toEqual([]);
  });

  it('keeps capability contracts independently implementable', async () => {
    const storyAdapter: SceneIntegrationStoryAdapterContract = {
      exportStory: () => undefined,
      copyStory: async () => true
    };

    expect(await storyAdapter.copyStory([])).toBeTrue();
  });
});
