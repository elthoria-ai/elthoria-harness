import {
  SceneEventFeedState,
  SceneExperienceLoadControllerState,
  SceneIntegrationControllerState,
  SceneIntegrationManifestState,
  SceneJournalControllerState,
  SceneMediaDetailControllerState,
  SceneMediaGenerationState,
  SceneMediaLoadState,
  SceneMediaPreferencesControllerState,
  SceneMediaProviderControllerState,
  SceneSelectionControllerState,
  SceneStoryAdvanceState,
  SceneTravelState
} from './scene-player-state-contracts.model';
import { SceneMediaPlaybackState } from './media/scene-media-playback-state.model';
import { ScenePlayerStateStorePort } from './scene-player-state-store';

export class ScenePlayerStateProjection {
  constructor(private readonly stateStore: ScenePlayerStateStorePort) {}

  mediaLoad(state: SceneMediaLoadState): void {
    this.patch({
      mediaAssets: state.mediaAssets,
      mediaLoading: state.loading
    });
  }

  mediaGeneration(state: SceneMediaGenerationState): void {
    this.patch({
      generatedMediaAssets: state.generatedMediaAssets,
      mediaAssets: state.mediaAssets,
      generatingCueKey: state.generatingCueKey,
      mediaNotice: state.notice
    });
  }

  mediaProviders(state: SceneMediaProviderControllerState): void {
    this.patch({ mediaProviders: state.providers });
  }

  mediaPlayback(state: SceneMediaPlaybackState): void {
    this.patch({
      mediaPlaybackState: state,
      mediaFailures: state.cueFailures,
      mediaShelfFailures: state.shelfFailures
    });
  }

  activity(state: SceneEventFeedState): void {
    this.patch({
      sceneEvents: state.events,
      sceneEventsHasMore: state.hasMore,
      sceneEventsLoading: state.loading,
      sceneEventsCursor: state.cursor,
      sceneEventsError: state.error,
      sceneEventPolling: state.polling
    });
  }

  journal(state: SceneJournalControllerState): void {
    this.patch({
      journalEntries: state.journalEntries,
      journalEntry: state.journalEntry
    });
    if (state.simulationId !== undefined) {
      this.patch({ simulationId: state.simulationId });
    }
  }

  preferences(state: SceneMediaPreferencesControllerState): void {
    this.patch({
      mediaPreferences: state.preferences,
      preferencesNotice: state.notice
    });
  }

  mediaDetail(state: SceneMediaDetailControllerState): void {
    this.patch({
      selectedMediaAsset: state.selectedMediaAsset,
      pendingMediaAssetKey: state.pendingMediaAssetKey
    });
  }

  selection(state: SceneSelectionControllerState): void {
    this.patch({
      scenes: state.scenes,
      selectedSceneIndex: state.selectedSceneIndex,
      scene: state.selectedScene,
      pendingSceneFragment: state.pendingSceneFragment,
      pendingImportedSceneKey: state.pendingImportedSceneKey,
      restoreCheckpointOnLoad: state.restoreCheckpointOnLoad,
      restoreSelectionFromRoute: state.restoreSelectionFromRoute
    });
  }

  storyAdvance(state: SceneStoryAdvanceState): void {
    this.patch({
      advancing: state.advancing,
      error: state.error
    });
  }

  experienceLoad(state: SceneExperienceLoadControllerState): void {
    this.patch({
      error: state.error,
      simulationId: state.simulationId
    });
    if (state.error) {
      this.patch({ loading: false });
    } else if (state.loading && !this.stateStore.snapshot.scenes.length) {
      this.patch({ loading: true });
    }
  }

  travel(state: SceneTravelState): void {
    this.patch({ travel: state });
  }

  integrationManifest(state: SceneIntegrationManifestState): void {
    this.patch({
      integrationManifest: state.manifest,
      integrationManifestLoading: state.loading,
      integrationManifestNotice: state.notice
    });
  }

  integration(state: SceneIntegrationControllerState): void {
    this.patch({
      exportNotice: state.exportNotice,
      shareNotice: state.shareNotice
    });
  }

  private patch(partial: Parameters<ScenePlayerStateStorePort['patch']>[0]): void {
    this.stateStore.patch(partial);
  }
}
