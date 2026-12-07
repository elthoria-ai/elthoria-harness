import {
  ScenePlayerInputPort,
  ScenePlayerPlaybackLifecyclePort
} from './scene-player-capability-ports.model';

describe('ScenePlayer capability ports', () => {
  it('keeps lifecycle and input surfaces independently implementable', () => {
    const lifecyclePort: ScenePlayerPlaybackLifecyclePort = {
      showScenes: () => undefined,
      selectScene: () => undefined
    };
    const inputPort: ScenePlayerInputPort = {
      resolve: () => undefined
    };

    expect(lifecyclePort.showScenes([], {} as never)).toBeUndefined();
    expect(inputPort.resolve({} as KeyboardEvent, undefined, [], 0, -1)).toBeUndefined();
  });
});
