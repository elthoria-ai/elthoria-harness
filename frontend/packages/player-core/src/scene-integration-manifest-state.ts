import { SceneIntegrationManifest } from './scene/scene-integration-manifest.model';
import { SceneIntegrationManifestState } from './scene-player-port-contracts.model';

export { SceneIntegrationManifestState } from './scene-player-port-contracts.model';

/**
 * Framework-neutral state transition helper for integration manifests.
 */
export class SceneIntegrationManifestStateService {
  initial(): SceneIntegrationManifestState {
    return {
      manifest: undefined,
      loading: false,
      notice: undefined
    };
  }

  begin(state: SceneIntegrationManifestState): SceneIntegrationManifestState {
    return {
      ...state,
      loading: true,
      notice: undefined
    };
  }

  loaded(
    state: SceneIntegrationManifestState,
    manifest: SceneIntegrationManifest,
    notice: string
  ): SceneIntegrationManifestState {
    return {
      ...state,
      manifest,
      loading: false,
      notice
    };
  }

  failed(state: SceneIntegrationManifestState, notice: string): SceneIntegrationManifestState {
    return {
      ...state,
      loading: false,
      notice
    };
  }

  complete(state: SceneIntegrationManifestState): SceneIntegrationManifestState {
    return {
      ...state,
      loading: false
    };
  }
}