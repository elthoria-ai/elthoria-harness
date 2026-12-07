import { ScenePlayerViewModel } from './scene-player-contracts.model';
import { createInitialSceneTravelState } from '@elthoria/world-travel';

export const createInitialScenePlayerViewModel = (): ScenePlayerViewModel => ({
  scenes: [],
  mediaAssets: [],
  mediaProviders: [],
  generatedMediaAssets: {},
  mediaFailures: {},
  mediaShelfFailures: {},
  mediaPlaybackState: { cueFailures: {}, shelfFailures: {} },
  selectedSceneIndex: -1,
  loading: true,
  mediaLoading: false,
  advancing: false,
  integrationManifestLoading: false,
  importedMediaAssets: [],
  sceneEvents: [],
  sceneEventsHasMore: false,
  sceneEventsLoading: false,
  sceneEventsCursor: 0,
  sceneEventPolling: false,
  mediaPreferences: {
    showOptionalMedia: true,
    soundEnabled: true,
    reducedMotion: false
  },
  journalEntries: {},
  travel: createInitialSceneTravelState(),
  restoreCheckpointOnLoad: true,
  restoreSelectionFromRoute: true
});
