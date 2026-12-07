import { ScenePlayerCommandRegistry } from './scene-player-command-registry';
import {
  createScenePlayerCapabilityManifest,
  SCENE_PLAYER_CAPABILITY_MANIFEST_VERSION
} from './scene-player-capability-manifest';
import { ScenePlayerExtensionRegistry } from './scene-player-extension';
import { SceneIntegrationAdapterContract } from './scene-integration-adapter.model';
import { ScenePlayerIntegrationRegistry } from './scene-player-integration-registry';

describe('createScenePlayerCapabilityManifest', () => {
  it('summarizes registered commands, integrations, and extensions', () => {
    const commands = new ScenePlayerCommandRegistry();
    commands.register({
      id: 'test.command',
      description: 'Test command',
      execute: () => undefined
    });
    const integrations = new ScenePlayerIntegrationRegistry();
    integrations.register({
      id: 'test.integration',
      label: 'Test integration',
      capabilities: ['test'],
      adapter: {} as SceneIntegrationAdapterContract
    });
    const extensions = new ScenePlayerExtensionRegistry();
    extensions.register({
      id: 'test.extension',
      onEvent: () => undefined
    });

    const manifest = createScenePlayerCapabilityManifest(commands, integrations, extensions);

    expect(manifest).toEqual({
      schemaVersion: SCENE_PLAYER_CAPABILITY_MANIFEST_VERSION,
      commands: [{
        id: 'test.command',
        description: 'Test command'
      }],
      integrations: [{
        id: 'test.integration',
        label: 'Test integration',
        capabilities: ['test']
      }],
      extensions: [{ id: 'test.extension' }]
    });
  });

  it('returns fresh registry snapshots on every call', () => {
    const commands = new ScenePlayerCommandRegistry();
    const integrations = new ScenePlayerIntegrationRegistry();
    const extensions = new ScenePlayerExtensionRegistry();

    const first = createScenePlayerCapabilityManifest(commands, integrations, extensions);
    commands.register({ id: 'later.command', execute: () => undefined });

    const second = createScenePlayerCapabilityManifest(commands, integrations, extensions);

    expect(first.commands).toEqual([]);
    expect(second.commands.map(command => command.id)).toEqual(['later.command']);
  });
});
