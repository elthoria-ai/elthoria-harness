import { Observable, Subscription } from 'rxjs';

import { SceneMediaPlaybackState } from './media/scene-media-playback-state.model';
import {
  SceneEventFeedState,
  SceneExperienceLoadControllerState,
  SceneJournalControllerState,
  SceneMediaDetailControllerState,
  SceneMediaGenerationState,
  SceneMediaLoadState,
  SceneMediaPreferencesControllerState,
  SceneMediaProviderControllerState,
  SceneSelectionControllerState,
  SceneStoryAdvanceState
} from './scene-player-state-contracts.model';
import { SceneSessionTransferState } from './scene-player-port-contracts.model';
import {
  ScenePlayerActivityPort,
  ScenePlayerFragmentPort,
  ScenePlayerIntegrationWorkflowPort,
  ScenePlayerJournalPort,
  ScenePlayerMediaPlaybackPort,
  ScenePlayerMediaPreferencesPort,
  ScenePlayerSessionImportPort,
  ScenePlayerStoryAdvancePort,
  ScenePlayerTravelWorkflowPort
} from './scene-player-capability-dependencies.model';
import {
  ScenePlaybackFragmentWorkflowContext,
  ScenePlayerRoute
} from './scene-player-runtime.model';
import { SceneExperience } from './scene/scene-experience.model';
import { ScenePlayerStateProjection } from './scene-player-state-projection';

export interface ScenePlayerRuntimeStateController<State> {
  readonly state$: Observable<State>;
  destroy(): void;
}

export interface ScenePlayerRuntimeMediaProviderController
  extends ScenePlayerRuntimeStateController<SceneMediaProviderControllerState> {
  load(): void;
}

export interface ScenePlayerRuntimeStoryAdvanceController
  extends ScenePlayerRuntimeStateController<SceneStoryAdvanceState>,
    ScenePlayerStoryAdvancePort {
  readonly scenes$: Observable<SceneExperience[]>;
}

export interface ScenePlayerRuntimeExperienceLoadController
  extends ScenePlayerRuntimeStateController<SceneExperienceLoadControllerState> {
  readonly scenes$: Observable<SceneExperience[]>;
  loadRoute(route: ScenePlayerRoute): void;
}

export interface ScenePlayerRuntimeIntegrationController
  extends ScenePlayerIntegrationWorkflowPort {
  destroy(): void;
}

export interface ScenePlayerRuntimeSessionController
  extends ScenePlayerSessionImportPort {
  destroy(): void;
}

export interface ScenePlayerRuntimeFragmentController
  extends ScenePlayerFragmentPort {
  subscribe(
    route: ScenePlayerRoute,
    contextFactory: () => ScenePlaybackFragmentWorkflowContext
  ): Subscription;
}

export interface ScenePlayerRuntimeDependencies {
  mediaLoadController: ScenePlayerRuntimeStateController<SceneMediaLoadState>;
  mediaGenerationController: ScenePlayerRuntimeStateController<SceneMediaGenerationState>;
  mediaProviderController: ScenePlayerRuntimeMediaProviderController;
  mediaPlaybackWorkflowController: ScenePlayerRuntimeStateController<SceneMediaPlaybackState> & ScenePlayerMediaPlaybackPort;
  activityWorkflowController: ScenePlayerRuntimeStateController<SceneEventFeedState> & ScenePlayerActivityPort;
  journalWorkflowController: ScenePlayerRuntimeStateController<SceneJournalControllerState> & ScenePlayerJournalPort;
  mediaPreferencesWorkflowController: ScenePlayerRuntimeStateController<SceneMediaPreferencesControllerState> & ScenePlayerMediaPreferencesPort;
  mediaDetailController: ScenePlayerRuntimeStateController<SceneMediaDetailControllerState>;
  selectionController: ScenePlayerRuntimeStateController<SceneSelectionControllerState>;
  storyAdvanceWorkflowController: ScenePlayerRuntimeStoryAdvanceController;
  experienceLoadWorkflowController: ScenePlayerRuntimeExperienceLoadController;
  integrationWorkflowController: ScenePlayerRuntimeIntegrationController;
  sessionImportWorkflowController: ScenePlayerRuntimeSessionController;
  playbackFragmentWorkflowController: ScenePlayerRuntimeFragmentController;
  travelWorkflowController?: ScenePlayerTravelWorkflowPort;
}

export interface ScenePlayerRuntimeFactoryDependencies extends ScenePlayerRuntimeDependencies {
  stateProjection: ScenePlayerStateProjection;
}
