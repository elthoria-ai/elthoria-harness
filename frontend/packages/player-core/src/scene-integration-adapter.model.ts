import {
  SceneIntegrationMediaAdapterContract,
  SceneIntegrationManifestAdapterContract,
  SceneIntegrationSceneAdapterContract,
  SceneIntegrationSessionAdapterContract,
  SceneIntegrationSessionExportContext,
  SceneIntegrationStoryAdapterContract
} from './scene-integration-adapter-capabilities.model';

export {
  SceneIntegrationControllerAdapterContract,
  SceneIntegrationMediaAdapterContract,
  SceneIntegrationManifestAdapterContract,
  SceneIntegrationSceneAdapterContract,
  SceneIntegrationSessionAdapterContract,
  SceneIntegrationSessionExportContext,
  SceneIntegrationStoryAdapterContract
} from './scene-integration-adapter-capabilities.model';

/**
 * Host-facing integration contract for the reusable player runtime.
 *
 * Web, desktop and development-tool hosts can implement this contract without
 * importing Angular services or the default browser integration provider.
 *
 * The aggregate remains convenient for existing hosts while the capability
 * contracts let smaller integrations implement only the surface they need.
 */
export interface SceneIntegrationAdapterContract extends
  SceneIntegrationStoryAdapterContract,
  SceneIntegrationSceneAdapterContract,
  SceneIntegrationManifestAdapterContract,
  SceneIntegrationSessionAdapterContract,
  SceneIntegrationMediaAdapterContract {}
