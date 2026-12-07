import { SceneSessionTransferState } from './scene-player-port-contracts.model';
import {
  ScenePlayerCommandPort
} from './scene-player-ports.model';
import { ScenePlayerRuntimeHost } from './scene-player-runtime.model';
import { ScenePlayerStateStorePort } from './scene-player-state-store';

export interface ScenePlayerHostAdapterMediaActions {
  openPendingMediaAsset(): void;
  closeMediaDetail(syncRoute: boolean): void;
}

export interface ScenePlayerHostAdapterDependencies {
  commands: Pick<ScenePlayerCommandPort, 'showScenes' | 'selectScene'>;
  mediaService: ScenePlayerHostAdapterMediaActions;
  stateStore: ScenePlayerStateStorePort;
}

export class ScenePlayerHostAdapter {
  constructor(private readonly dependencies: ScenePlayerHostAdapterDependencies) {}

  createRuntimeHost(
    handleSessionImport: (state: SceneSessionTransferState) => void
  ): ScenePlayerRuntimeHost {
    return {
      openPendingMediaAsset: () => this.dependencies.mediaService.openPendingMediaAsset(),
      publishScenes: (scenes, callbacks) => {
        this.dependencies.commands.showScenes(scenes);
        callbacks.onScenes?.(scenes);
      },
      handleSessionImport,
      playbackFragmentWorkflowContext: () => this.playbackFragmentWorkflowContext()
    };
  }

  private playbackFragmentWorkflowContext() {
    const state = this.dependencies.stateStore.snapshot;
    return {
      scenes: state.scenes,
      selectedSceneIndex: state.selectedSceneIndex,
      selectedMediaAsset: state.selectedMediaAsset,
      loading: state.loading,
      applyScene: (sceneIndex: number) => {
        this.dependencies.commands.selectScene(sceneIndex, false);
        this.dependencies.mediaService.openPendingMediaAsset();
      },
      closeMediaDetail: (syncRoute: boolean) => this.dependencies.mediaService.closeMediaDetail(syncRoute)
    };
  }
}