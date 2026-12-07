import {
  ScenePlayerApiFactory,
  ScenePlayerCommandRegistry,
  ScenePlayerExtensionRegistry,
  ScenePlayerPresenter
} from '.';
import type {
  ScenePlayerApi,
  ScenePlayerHostApi,
  ScenePlayerRuntimePort,
  ScenePlayerStatePersistence
} from '.';

type PlayerContractSurface = {
  api: ScenePlayerApi;
  host: ScenePlayerHostApi;
  runtime: ScenePlayerRuntimePort;
  persistence: ScenePlayerStatePersistence;
};

describe('scene player package entrypoint', () => {
  it('publishes the neutral player factories and extension registries', () => {
    expect(new ScenePlayerCommandRegistry().size).toBe(0);
    expect(new ScenePlayerExtensionRegistry().size).toBe(0);
    expect(ScenePlayerApiFactory).toBeDefined();
    expect(ScenePlayerPresenter).toBeDefined();
  });

  it('publishes the framework-neutral host and persistence contracts', () => {
    const contracts: PlayerContractSurface | null = null;

    expect(contracts).toBeNull();
  });
});
