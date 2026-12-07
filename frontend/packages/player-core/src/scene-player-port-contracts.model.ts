import { MediaAsset } from './media/media-asset.model';
import { SceneMediaPreferences } from './media/scene-media-preferences.model';
import { SceneExperience } from './scene/scene-experience.model';
import { SceneIntegrationManifest } from './scene/scene-integration-manifest.model';
import { SceneJournalEntry } from '@elthoria/scene-journal';
import { ScenePlaybackCheckpoint } from './scene/scene-playback-checkpoint.model';
import { SceneSessionExport } from './scene/scene-session-export.model';

export type SceneExportFormat = 'markdown' | 'json';

export interface SceneIntegrationControllerState {
  exportNotice?: string;
  shareNotice?: string;
}

export interface SceneIntegrationManifestState {
  manifest?: SceneIntegrationManifest;
  loading: boolean;
  notice?: string;
}

export interface SceneSessionStateContext {
  simulationId?: number;
  scene?: SceneExperience;
  journalEntries: Record<string, SceneJournalEntry>;
  mediaAssets: MediaAsset[];
  generatedMediaAssets: Record<string, MediaAsset>;
  mediaPreferences: SceneMediaPreferences;
  checkpoint?: ScenePlaybackCheckpoint;
  sceneEventCursor: number;
}

export interface SceneSessionImportState {
  selectedSceneKey?: string;
  journalEntries: Record<string, SceneJournalEntry>;
  importedMediaAssets: MediaAsset[];
  mediaAssets: MediaAsset[];
  mediaPreferences: SceneMediaPreferences;
  checkpoint?: ScenePlaybackCheckpoint;
  sceneEventCursor?: number;
}

export interface SceneSessionTransferState {
  importing: boolean;
  notice?: string;
  session?: SceneSessionExport;
  importedState?: SceneSessionImportState;
}

export interface SceneSessionRestoreContext {
  simulationId?: number;
  generatedMediaAssets: Record<string, MediaAsset>;
}

export interface ScenePlaybackLifecycleContext {
  simulationId?: number;
  importedMediaAssets: MediaAsset[];
  generatedMediaAssets: Record<string, MediaAsset>;
}

export interface SceneSessionRestoreResult {
  importedMediaAssets: MediaAsset[];
  mediaAssets: MediaAsset[];
  sceneEventCursor?: number;
}

export type SceneMediaDetailKeyboardAction = 'close' | 'previous' | 'next' | 'first' | 'last';

export type ScenePlaybackInputAction =
  | { kind: 'focus-trap' }
  | { kind: 'media'; action: SceneMediaDetailKeyboardAction }
  | { kind: 'scene'; targetIndex: number };
