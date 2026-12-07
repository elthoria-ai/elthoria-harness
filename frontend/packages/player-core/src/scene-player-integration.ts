import { Observable } from 'rxjs';

import {
  ScenePlayerIntegrationContext,
  ScenePlayerIntegrationDependencies
} from './scene-player-capability-dependencies.model';
import {
  SceneIntegrationControllerState,
  SceneIntegrationManifestState
} from './scene-player-port-contracts.model';
import { ScenePlayerIntegrationPort } from './scene-player-ports.model';
import { ScenePlayerStateStorePort } from './scene-player-state-store';

export class ScenePlayerIntegrationService {
  readonly manifestState$: Observable<SceneIntegrationManifestState>;
  readonly state$: Observable<SceneIntegrationControllerState>;

  constructor(
    private readonly dependencies: ScenePlayerIntegrationDependencies,
    private readonly stateStore: ScenePlayerStateStorePort
  ) {
    this.manifestState$ = dependencies.integrationWorkflowController.manifestState$;
    this.state$ = dependencies.integrationWorkflowController.integrationState$;
  }

  createPort(): ScenePlayerIntegrationPort {
    const workflow = this.dependencies.integrationWorkflowController;
    return {
      manifestState$: this.manifestState$,
      state$: this.state$,
      exportStory: format => workflow.exportStory(this.context(), format),
      copyStory: () => workflow.copyStory(this.context()),
      downloadCurrentScene: () => workflow.downloadCurrentScene(this.context()),
      downloadSceneEvents: () => workflow.downloadSceneEvents(this.context()),
      copySceneEvents: () => workflow.copySceneEvents(this.context()),
      downloadIntegrationManifest: () => workflow.downloadIntegrationManifest(),
      copyIntegrationManifest: () => workflow.copyIntegrationManifest(
        this.stateStore.snapshot.integrationManifest
      ),
      exportSession: () => workflow.exportSession(this.context()),
      copySession: () => workflow.copySession(this.context()),
      copyScenePayload: () => workflow.copyScenePayload(this.context()),
      copySceneLink: () => workflow.copySceneLink(this.context()),
      copyMediaAsset: asset => workflow.copyMediaAsset(asset, this.context()),
      copyMediaAssetLink: asset => workflow.copyMediaAssetLink(asset, this.context()),
      copyMediaManifest: () => workflow.copyMediaManifest(this.context()),
      downloadMediaManifest: () => workflow.downloadMediaManifest(this.context())
    };
  }

  private context(): ScenePlayerIntegrationContext {
    const state = this.stateStore.snapshot;
    return {
      scenes: state.scenes,
      sceneEvents: state.sceneEvents,
      sceneEventsHasMore: state.sceneEventsHasMore,
      simulationId: state.simulationId,
      scene: state.scene,
      journalEntries: state.journalEntries,
      mediaAssets: state.mediaAssets,
      generatedMediaAssets: state.generatedMediaAssets,
      mediaPreferences: state.mediaPreferences,
      checkpoint: state.simulationId !== undefined
        ? this.dependencies.playbackCheckpointService.get(state.simulationId)
        : undefined,
      sceneEventCursor: state.sceneEventsCursor
    };
  }
}