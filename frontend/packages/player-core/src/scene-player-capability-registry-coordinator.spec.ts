import { ScenePlayerCommandPort } from './scene-player-ports.model';
import { ScenePlayerCapabilityRegistryCoordinator } from './scene-player-capability-registry-coordinator';

describe('ScenePlayer capability registry coordinator', () => {
  it('keeps registry lifecycle and manifest refresh reusable', () => {
    const coordinator = new ScenePlayerCapabilityRegistryCoordinator(
      {
        registerBuiltinCommands: false,
        registerBuiltinIntegrations: false
      },
      {} as ScenePlayerCommandPort
    );
    const manifestSizes: number[] = [];
    const subscription = coordinator.capabilityManifest$.subscribe(manifest => {
      manifestSizes.push(manifest.commands.length + manifest.integrations.length + manifest.extensions.length);
    });

    const disposeExtension = coordinator.registerExtension({
      id: 'test.extension',
      onEvent: () => undefined
    });
    const disposeCommand = coordinator.registerCommand({
      id: 'test.command',
      execute: () => 'ok'
    });
    const disposeIntegration = coordinator.registerIntegration({
      id: 'test.integration',
      adapter: {} as any
    });

    expect(coordinator.extensionRegistry.size).toBe(1);
    expect(coordinator.commandRegistry.size).toBe(1);
    expect(coordinator.integrationRegistry.size).toBe(1);
    expect(coordinator.getCapabilityManifest().extensions.length).toBe(1);
    expect(coordinator.getCapabilityManifest().commands.length).toBe(1);
    expect(coordinator.getCapabilityManifest().integrations.length).toBe(1);
    expect(manifestSizes).toEqual([0, 1, 2, 3]);

    disposeIntegration();
    disposeCommand();
    disposeExtension();
    expect(coordinator.getCapabilityManifest().extensions.length).toBe(0);
    expect(coordinator.getCapabilityManifest().commands.length).toBe(0);
    expect(coordinator.getCapabilityManifest().integrations.length).toBe(0);

    coordinator.destroy();
    coordinator.destroy();
    expect(coordinator.extensionRegistry.size).toBe(0);
    expect(coordinator.commandRegistry.size).toBe(0);
    expect(coordinator.integrationRegistry.size).toBe(0);
    subscription.unsubscribe();
  });
});
