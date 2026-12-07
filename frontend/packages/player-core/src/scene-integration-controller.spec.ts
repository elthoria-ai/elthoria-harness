import { SceneIntegrationController } from './scene-integration-controller';
import { SceneIntegrationManifestController } from './scene-integration-manifest-controller';
import { SceneIntegrationManifestStateService } from './scene-integration-manifest-state';
import {
  SceneIntegrationControllerAdapterContract,
  SceneIntegrationManifestAdapterContract
} from './scene-integration-adapter.model';

describe('Framework-neutral integration controllers', () => {
  it('accept plain contract implementations without requiring adapter inheritance', () => {
    const integrationAdapter = {} as SceneIntegrationControllerAdapterContract;
    const manifestAdapter = {} as SceneIntegrationManifestAdapterContract;
    const integrationController = new SceneIntegrationController(integrationAdapter);
    const manifestController = new SceneIntegrationManifestController(
      manifestAdapter,
      new SceneIntegrationManifestStateService()
    );

    expect(integrationController.currentState).toEqual({});
    expect(manifestController.currentState.loading).toBeFalse();

    integrationController.destroy();
    manifestController.destroy();
  });
});
