import {
  ScenePlayerCommandPort,
  ScenePlayerNavigationPort
} from './scene-player-core-ports.model';

describe('ScenePlayer core ports', () => {
  it('keeps command and navigation surfaces independently implementable', () => {
    const commandPort: ScenePlayerCommandPort = {
      showScenes: () => undefined,
      selectScene: () => undefined,
      generateMedia: () => true,
      continueStory: () => undefined,
      toggleSceneEventPolling: () => undefined,
      loadSceneEvents: () => undefined,
      handleSceneCommand: () => undefined,
      toggleBookmark: () => undefined,
      saveNote: () => undefined,
      setOptionalMediaEnabled: () => undefined,
      setSoundEnabled: () => undefined,
      setReducedMotion: () => undefined,
      resetMediaPreferences: () => undefined,
      shouldRenderCue: () => true,
      journalFor: () => ({}) as never
    };
    const navigationPort: ScenePlayerNavigationPort = {
      resolveInput: () => undefined,
      dispatch: () => undefined,
      sceneIndexForFragment: () => -1,
      mediaAssetKeyForFragment: () => undefined
    };

    expect(commandPort.shouldRenderCue({} as never)).toBeTrue();
    expect(navigationPort.sceneIndexForFragment()).toBe(-1);
  });
});
