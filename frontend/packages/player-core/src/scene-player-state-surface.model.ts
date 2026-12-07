import { Observable } from 'rxjs';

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
import { SceneExperience } from './scene/scene-experience.model';

export interface ScenePlayerStateSurfaceSources {
  readonly mediaLoadState$: Observable<SceneMediaLoadState>;
  readonly mediaGenerationState$: Observable<SceneMediaGenerationState>;
  readonly mediaProviderState$: Observable<SceneMediaProviderControllerState>;
  readonly mediaPlaybackState$: Observable<SceneMediaPlaybackState>;
  readonly activityState$: Observable<SceneEventFeedState>;
  readonly journalState$: Observable<SceneJournalControllerState>;
  readonly mediaPreferencesState$: Observable<SceneMediaPreferencesControllerState>;
  readonly mediaDetailState$: Observable<SceneMediaDetailControllerState>;
  readonly selectionState$: Observable<SceneSelectionControllerState>;
  readonly storyAdvanceState$: Observable<SceneStoryAdvanceState>;
  readonly storyAdvanceScenes$: Observable<SceneExperience[]>;
  readonly experienceLoadState$: Observable<SceneExperienceLoadControllerState>;
  readonly experienceLoadScenes$: Observable<SceneExperience[]>;
  readonly integrationManifestState$: Observable<SceneIntegrationManifestState>;
  readonly integrationState$: Observable<SceneIntegrationControllerState>;
  readonly travelState$: Observable<SceneTravelState>;
}

/** Compatibility alias for callers that used the pre-port dependency name. */
export type ScenePlayerStateSurfaceDependencies = ScenePlayerStateSurfaceSources;

export interface ScenePlayerStateSurface {
  readonly mediaLoadState$: Observable<SceneMediaLoadState>;
  readonly mediaGenerationState$: Observable<SceneMediaGenerationState>;
  readonly mediaProviderState$: Observable<SceneMediaProviderControllerState>;
  readonly mediaPlaybackState$: Observable<SceneMediaPlaybackState>;
  readonly activityState$: Observable<SceneEventFeedState>;
  readonly journalState$: Observable<SceneJournalControllerState>;
  readonly mediaPreferencesState$: Observable<SceneMediaPreferencesControllerState>;
  readonly mediaDetailState$: Observable<SceneMediaDetailControllerState>;
  readonly selectionState$: Observable<SceneSelectionControllerState>;
  readonly storyAdvanceState$: Observable<SceneStoryAdvanceState>;
  readonly storyAdvanceScenes$: Observable<SceneExperience[]>;
  readonly experienceLoadState$: Observable<SceneExperienceLoadControllerState>;
  readonly experienceLoadScenes$: Observable<SceneExperience[]>;
  readonly integrationManifestState$: Observable<SceneIntegrationManifestState>;
  readonly integrationState$: Observable<SceneIntegrationControllerState>;
  readonly travelState$: Observable<SceneTravelState>;
}
