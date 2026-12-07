import {
  SceneIntegrationWorkflowMediaPort,
  SceneIntegrationWorkflowStoryPort
} from './scene-integration-workflow-ports.model';

describe('SceneIntegrationWorkflow ports', () => {
  it('keeps workflow capabilities independently implementable', async () => {
    const storyPort: SceneIntegrationWorkflowStoryPort = {
      exportStory: () => undefined,
      copyStory: async () => undefined
    };
    const mediaPort: SceneIntegrationWorkflowMediaPort = {
      copyMediaAsset: async () => undefined,
      copyMediaAssetLink: async () => undefined,
      copyMediaManifest: async () => undefined,
      downloadMediaManifest: () => undefined
    };

    expect(await storyPort.copyStory([])).toBeUndefined();
    expect(await mediaPort.copyMediaAsset({} as never)).toBeUndefined();
  });
});
