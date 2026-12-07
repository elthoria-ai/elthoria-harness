import {
  ScenePlayerCheckpointPort,
  ScenePlayerIntegrationContext
} from './scene-player-integration-dependencies.model';

describe('ScenePlayer integration dependencies', () => {
  it('exposes framework-neutral context and checkpoint contracts', () => {
    const context = {
      scenes: [],
      sceneEvents: [],
      sceneEventsHasMore: false
    } as unknown as ScenePlayerIntegrationContext;
    const checkpointPort: ScenePlayerCheckpointPort = {
      get: () => undefined
    };

    expect(context.sceneEventsHasMore).toBeFalse();
    expect(checkpointPort.get(42)).toBeUndefined();
  });
});
