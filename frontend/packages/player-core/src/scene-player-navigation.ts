import { ScenePlayerNavigationDependencies } from './scene-player-capability-dependencies.model';
import {
  ScenePlayerCommandPort,
  ScenePlayerMediaDetailPort,
  ScenePlayerNavigationPort
} from './scene-player-ports.model';
import { ScenePlayerStateStorePort } from './scene-player-state-store';

export class ScenePlayerNavigationService {
  constructor(
    private readonly dependencies: ScenePlayerNavigationDependencies,
    private readonly stateStore: ScenePlayerStateStorePort
  ) {}

  createPort(
    commands: ScenePlayerCommandPort,
    mediaDetail: ScenePlayerMediaDetailPort
  ): ScenePlayerNavigationPort {
    return {
      resolveInput: event => {
        const state = this.stateStore.snapshot;
        return this.dependencies.playbackInputController.resolve(
          event,
          state.selectedMediaAsset,
          state.mediaAssets,
          state.scenes.length,
          state.selectedSceneIndex
        );
      },
      dispatch: action => {
        if (action.kind === 'scene') {
          commands.selectScene(action.targetIndex);
          return;
        }
        if (action.kind !== 'media') {
          return;
        }
        switch (action.action) {
          case 'close':
            mediaDetail.close();
            break;
          case 'previous':
            mediaDetail.previous();
            break;
          case 'next':
            mediaDetail.next();
            break;
          case 'first':
            mediaDetail.first();
            break;
          case 'last':
            mediaDetail.last();
            break;
        }
      },
      sceneIndexForFragment: fragment => this.dependencies.playbackFragmentWorkflowController.sceneIndexForFragment(
        fragment,
        this.stateStore.snapshot.scenes
      ),
      mediaAssetKeyForFragment: fragment => this.dependencies.playbackFragmentWorkflowController.mediaAssetKeyForFragment(fragment)
    };
  }
}