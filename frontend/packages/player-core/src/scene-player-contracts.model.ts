import { MediaAsset } from './media/media-asset.model';
import { SceneMediaPreferences } from './media/scene-media-preferences.model';
import { SceneExperience, SceneMediaCue } from './scene/scene-experience.model';
import { SceneExperienceEvent } from './scene/scene-experience-event.model';
import { SceneIntegrationManifest } from './scene/scene-integration-manifest.model';
import { SceneJournalEntry } from '@elthoria/scene-journal';
import { SceneMediaPlaybackState } from './media/scene-media-playback-state.model';
import { SceneTravelState } from './scene-player-state-contracts.model';

export type ScenePlayerMediaMap = Record<string, MediaAsset>;
export type ScenePlayerFailureMap = Record<string, boolean>;
export type ScenePlayerJournalMap = Record<string, SceneJournalEntry>;

export interface ScenePlayerSceneState {
  scene?: SceneExperience;
  scenes: SceneExperience[];
  selectedSceneIndex: number;
  simulationId?: number;
  loading: boolean;
  advancing: boolean;
  pendingSceneFragment?: string;
  restoreCheckpointOnLoad: boolean;
  restoreSelectionFromRoute: boolean;
  error?: string;
}

export interface ScenePlayerMediaState {
  mediaAssets: MediaAsset[];
  mediaProviders: string[];
  generatedMediaAssets: ScenePlayerMediaMap;
  mediaFailures: ScenePlayerFailureMap;
  mediaShelfFailures: ScenePlayerFailureMap;
  mediaPlaybackState: SceneMediaPlaybackState;
  selectedMediaAsset?: MediaAsset;
  mediaLoading: boolean;
  generatingCueKey?: string;
  mediaNotice?: string;
  importedMediaAssets: MediaAsset[];
  pendingImportedSceneKey?: string;
  mediaPreferences: SceneMediaPreferences;
  preferencesNotice?: string;
  pendingMediaAssetKey?: string;
}

export interface ScenePlayerActivityState {
  sceneEvents: SceneExperienceEvent[];
  sceneEventsHasMore: boolean;
  sceneEventsLoading: boolean;
  sceneEventsCursor: number;
  sceneEventsError?: string;
  sceneEventPolling: boolean;
}

export interface ScenePlayerJournalState {
  journalNotice?: string;
  journalEntry?: SceneJournalEntry;
  journalEntries: ScenePlayerJournalMap;
}

export interface ScenePlayerIntegrationState {
  exportNotice?: string;
  integrationManifest?: SceneIntegrationManifest;
  integrationManifestLoading: boolean;
  integrationManifestNotice?: string;
  shareNotice?: string;
  importNotice?: string;
}

export interface ScenePlayerTravelState {
  travel: SceneTravelState;
}

/**
 * The complete, host-neutral state required to render a solo player.
 *
 * The flat aggregate remains the compatibility surface while each domain can
 * be consumed independently by reusable hosts and development tooling.
 */
export interface ScenePlayerViewModel
  extends ScenePlayerSceneState,
    ScenePlayerMediaState,
    ScenePlayerActivityState,
    ScenePlayerJournalState,
    ScenePlayerIntegrationState,
    ScenePlayerTravelState {}

export interface ScenePlayerCommandMap {
  selectScene: { index: number; syncRoute?: boolean };
  continueStory: undefined;
  generateMedia: { cue: SceneMediaCue };
  toggleSceneEventPolling: { enabled: boolean };
  loadSceneEvents: undefined;
  toggleBookmark: undefined;
  saveNote: { note: string };
  setOptionalMediaEnabled: { enabled: boolean };
  setSoundEnabled: { enabled: boolean };
  setReducedMotion: { enabled: boolean };
  resetMediaPreferences: undefined;
}

export type ScenePlayerCommandName = keyof ScenePlayerCommandMap;

export type ScenePlayerCommand<K extends ScenePlayerCommandName = ScenePlayerCommandName> = {
  type: K;
  payload: ScenePlayerCommandMap[K];
};
