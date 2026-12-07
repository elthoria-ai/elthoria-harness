import {
  ScenePlayerMediaIntegrationPort,
  ScenePlayerStoryIntegrationPort
} from './scene-player-integration-ports.model';

describe('ScenePlayer integration ports', () => {
  it('keeps story and media surfaces independently implementable', async () => {
    const storyPort: ScenePlayerStoryIntegrationPort = {
      exportStory: () => undefined,
      copyStory: async () => undefined
    };
    const mediaPort: ScenePlayerMediaIntegrationPort = {
      copyMediaAsset: async () => undefined,
      copyMediaAssetLink: async () => undefined,
      copyMediaManifest: async () => undefined,
      downloadMediaManifest: () => undefined
    };

    expect(await storyPort.copyStory()).toBeUndefined();
    expect(await mediaPort.copyMediaAsset({} as never)).toBeUndefined();
  });
});
