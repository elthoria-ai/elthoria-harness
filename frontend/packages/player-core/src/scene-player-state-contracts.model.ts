import { MediaAsset } from './media/media-asset.model';
import { SceneMediaPreferences } from './media/scene-media-preferences.model';
import { SceneExperience } from './scene/scene-experience.model';
import { SceneExperienceEvent } from './scene/scene-experience-event.model';
import type { SceneTravelState } from '@elthoria/world-travel';

export type { SceneJournalControllerState } from '@elthoria/scene-journal';
export type { SceneTravelState } from '@elthoria/world-travel';

export interface SceneMediaLoadState {
  mediaAssets: MediaAsset[];
  loading: boolean;
  sequence: number;
}

export interface SceneMediaGenerationState {
  generatedMediaAssets: Record<string, MediaAsset>;
  mediaAssets: MediaAsset[];
  generatingCueKey?: string;
  notice?: string;
}

export interface SceneMediaProviderControllerState {
  providers: string[];
  loading: boolean;
  error?: string;
}

export interface SceneEventFeedState {
  events: SceneExperienceEvent[];
  hasMore: boolean;
  loading: boolean;
  cursor: number;
  error?: string;
  polling: boolean;
}

export interface SceneMediaPreferencesControllerState {
  preferences: SceneMediaPreferences;
  notice?: string;
}

export interface SceneMediaDetailControllerState {
  selectedMediaAsset?: MediaAsset;
  pendingMediaAssetKey?: string;
}

export interface SceneSelectionControllerState {
  scenes: SceneExperience[];
  selectedSceneIndex: number;
  selectedScene?: SceneExperience;
  pendingSceneFragment?: string;
  pendingImportedSceneKey?: string;
  restoreCheckpointOnLoad: boolean;
  restoreSelectionFromRoute: boolean;
}

export interface SceneStoryAdvanceState {
  advancing: boolean;
  error?: string;
}

export interface SceneExperienceLoadControllerState {
  loading: boolean;
  refreshing: boolean;
  simulationId?: number;
  error?: string;
}

export {
  SceneIntegrationControllerState,
  SceneIntegrationManifestState
} from './scene-player-port-contracts.model';
