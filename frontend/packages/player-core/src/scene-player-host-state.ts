import { MediaAsset } from './media/media-asset.model';
import { SceneMediaPreferences } from './media/scene-media-preferences.model';
import { SceneExperience } from './scene/scene-experience.model';
import { SceneExperienceEvent } from './scene/scene-experience-event.model';
import { SceneIntegrationManifest } from './scene/scene-integration-manifest.model';
import { SceneJournalEntry } from '@elthoria/scene-journal';
import { SceneMediaPlaybackState } from './media/scene-media-playback-state.model';
import { ScenePlayerViewModel } from './scene-player-contracts.model';
import { SceneTravelState } from './scene-player-state-contracts.model';
import { createInitialScenePlayerViewModel } from './scene-player-state-factory';

/**
 * Reusable host-side state adapter for the solo player.
 *
 * Angular, desktop and future embedded hosts can inherit the same state
 * projection without each rebuilding the view-model field mapping.
 */
export class ScenePlayerHostState implements ScenePlayerViewModel {
  declare scene?: SceneExperience;
  declare scenes: SceneExperience[];
  declare mediaAssets: MediaAsset[];
  declare mediaProviders: string[];
  declare generatedMediaAssets: Record<string, MediaAsset>;
  declare mediaFailures: Record<string, boolean>;
  declare mediaShelfFailures: Record<string, boolean>;
  declare mediaPlaybackState: SceneMediaPlaybackState;
  declare selectedMediaAsset?: MediaAsset;
  declare selectedSceneIndex: number;
  declare simulationId?: number;
  declare loading: boolean;
  declare mediaLoading: boolean;
  declare advancing: boolean;
  declare generatingCueKey?: string;
  declare mediaNotice?: string;
  declare exportNotice?: string;
  declare integrationManifest?: SceneIntegrationManifest;
  declare integrationManifestLoading: boolean;
  declare integrationManifestNotice?: string;
  declare shareNotice?: string;
  declare importNotice?: string;
  declare importedMediaAssets: MediaAsset[];
  declare pendingImportedSceneKey?: string;
  declare sceneEvents: SceneExperienceEvent[];
  declare sceneEventsHasMore: boolean;
  declare sceneEventsLoading: boolean;
  declare sceneEventsCursor: number;
  declare sceneEventsError?: string;
  declare sceneEventPolling: boolean;
  declare journalNotice?: string;
  declare preferencesNotice?: string;
  declare mediaPreferences: SceneMediaPreferences;
  declare journalEntry?: SceneJournalEntry;
  declare journalEntries: Record<string, SceneJournalEntry>;
  declare pendingSceneFragment?: string;
  declare pendingMediaAssetKey?: string;
  declare restoreCheckpointOnLoad: boolean;
  declare restoreSelectionFromRoute: boolean;
  declare travel: SceneTravelState;
  declare error?: string;

  constructor() {
    this.applyPlayerViewModel(createInitialScenePlayerViewModel());
  }

  applyPlayerViewModel(viewModel: ScenePlayerViewModel): void {
    Object.assign(this, viewModel);
  }

  get viewModel(): ScenePlayerViewModel {
    return {
      scene: this.scene,
      scenes: this.scenes,
      mediaAssets: this.mediaAssets,
      mediaProviders: this.mediaProviders,
      generatedMediaAssets: this.generatedMediaAssets,
      mediaFailures: this.mediaFailures,
      mediaShelfFailures: this.mediaShelfFailures,
      mediaPlaybackState: this.mediaPlaybackState,
      selectedMediaAsset: this.selectedMediaAsset,
      selectedSceneIndex: this.selectedSceneIndex,
      simulationId: this.simulationId,
      loading: this.loading,
      mediaLoading: this.mediaLoading,
      advancing: this.advancing,
      generatingCueKey: this.generatingCueKey,
      mediaNotice: this.mediaNotice,
      exportNotice: this.exportNotice,
      integrationManifest: this.integrationManifest,
      integrationManifestLoading: this.integrationManifestLoading,
      integrationManifestNotice: this.integrationManifestNotice,
      shareNotice: this.shareNotice,
      importNotice: this.importNotice,
      importedMediaAssets: this.importedMediaAssets,
      pendingImportedSceneKey: this.pendingImportedSceneKey,
      sceneEvents: this.sceneEvents,
      sceneEventsHasMore: this.sceneEventsHasMore,
      sceneEventsCursor: this.sceneEventsCursor,
      sceneEventsLoading: this.sceneEventsLoading,
      sceneEventsError: this.sceneEventsError,
      sceneEventPolling: this.sceneEventPolling,
      journalNotice: this.journalNotice,
      preferencesNotice: this.preferencesNotice,
      mediaPreferences: this.mediaPreferences,
      journalEntry: this.journalEntry,
      journalEntries: this.journalEntries,
      pendingSceneFragment: this.pendingSceneFragment,
      pendingMediaAssetKey: this.pendingMediaAssetKey,
      restoreCheckpointOnLoad: this.restoreCheckpointOnLoad,
      restoreSelectionFromRoute: this.restoreSelectionFromRoute,
      travel: this.travel,
      error: this.error
    };
  }

  mediaPlaybackStateForView(): SceneMediaPlaybackState {
    return this.mediaPlaybackState;
  }
}
