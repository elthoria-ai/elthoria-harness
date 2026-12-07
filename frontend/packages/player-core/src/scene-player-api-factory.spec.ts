import { EMPTY } from 'rxjs';

import { ScenePlayerCommandPort, ScenePlayerTravelPort } from './scene-player-ports.model';
import { ScenePlayerCapabilityRegistryCoordinator } from './scene-player-capability-registry-coordinator';
import { ScenePlayerApiFactory } from './scene-player-api-factory';
import { ScenePlayerRuntimePort } from './scene-player-runtime.model';
import { ScenePlayerStateStorePort } from './scene-player-state-store';
import { ScenePlayerStateSurface } from './scene-player-state-surface.model';

describe('ScenePlayer API factory', () => {
  it('publishes the stable player API from reusable composition parts', () => {
    const commands = {} as ScenePlayerCommandPort;
    const travel = {} as ScenePlayerTravelPort;
    const capabilityRegistry = new ScenePlayerCapabilityRegistryCoordinator(
      {
        registerBuiltinCommands: false,
        registerBuiltinIntegrations: false
      },
      commands
    );
    const syncViewModel = jasmine.createSpy('syncViewModel');
    const stateStore = {
      state$: EMPTY,
      sync: syncViewModel
    } as unknown as ScenePlayerStateStorePort;
    const destroy = jasmine.createSpy('destroy');
    const api = new ScenePlayerApiFactory().create({
      stateSurface: {} as ScenePlayerStateSurface,
      stateStore,
      runtime: {
        lifecycle$: EMPTY,
        start: () => undefined,
        stop: () => undefined
      } as ScenePlayerRuntimePort,
      commands,
      navigation: {} as any,
      playback: {} as any,
      mediaDetail: {} as any,
      integration: {} as any,
      session: {} as any,
      travel,
      capabilityRegistry,
      destroy
    });

    expect(api.commands).toBe(commands);
    expect(api.travel).toBe(travel);
    expect(api.capabilityManifest$).toBe(capabilityRegistry.capabilityManifest$);
    expect(api.getCapabilityManifest().commands.length).toBe(0);

    const viewModel = {} as any;
    api.syncViewModel(viewModel);
    api.destroy();
    expect(syncViewModel).toHaveBeenCalledWith(viewModel);
    expect(destroy).toHaveBeenCalled();
    capabilityRegistry.destroy();
  });
});
