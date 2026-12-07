import { MediaAsset } from '../media/media-asset.model';
import { SceneMediaPreferences } from '../media/scene-media-preferences.model';
import { SceneExperience } from './scene-experience.model';
import { SceneJournalEntry } from '@elthoria/scene-journal';
import { ScenePlaybackCheckpoint } from './scene-playback-checkpoint.model';

export interface SceneSessionExport {
  schemaVersion: string;
  exportedAt: string;
  simulationId?: number;
  selectedSceneKey?: string;
  scenes: SceneExperience[];
  journalEntries: { [sceneKey: string]: SceneJournalEntry };
  mediaAssets: MediaAsset[];
  mediaPreferences: SceneMediaPreferences;
  checkpoint?: ScenePlaybackCheckpoint;
  sceneEventCursor?: number;
}

export interface SceneSessionExportOptions {
  simulationId?: number;
  selectedSceneKey?: string;
  journalEntries?: { [sceneKey: string]: SceneJournalEntry };
  mediaAssets?: MediaAsset[];
  mediaPreferences?: SceneMediaPreferences;
  checkpoint?: ScenePlaybackCheckpoint;
  sceneEventCursor?: number;
}
