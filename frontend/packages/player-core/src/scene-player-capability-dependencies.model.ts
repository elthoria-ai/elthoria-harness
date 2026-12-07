import { ScenePlayerStateStorePort } from './scene-player-state-store';
import {
  ScenePlayerCommandDependencies,
  ScenePlayerMediaDependencies,
  ScenePlayerNavigationDependencies,
  ScenePlayerSessionDependencies,
  ScenePlayerTravelDependencies
} from './scene-player-capability-ports.model';
import { ScenePlayerIntegrationDependencies } from './scene-player-integration-dependencies.model';

export {
  ScenePlayerActivityPort,
  ScenePlayerCommandDependencies,
  ScenePlayerFragmentPort,
  ScenePlayerInputPort,
  ScenePlayerJournalPort,
  ScenePlayerMediaDependencies,
  ScenePlayerMediaDetailWorkflowPort,
  ScenePlayerMediaGenerationContext,
  ScenePlayerMediaGenerationPort,
  ScenePlayerMediaPlaybackContext,
  ScenePlayerMediaPlaybackPort,
  ScenePlayerMediaPreferencesPort,
  ScenePlayerNavigationDependencies,
  ScenePlayerPlaybackLifecycleContext,
  ScenePlayerPlaybackLifecyclePort,
  ScenePlayerSessionDependencies,
  ScenePlayerSessionImportContext,
  ScenePlayerSessionImportPort,
  ScenePlayerStoryAdvancePort,
  ScenePlayerTravelDependencies,
  ScenePlayerTravelWorkflowPort
} from './scene-player-capability-ports.model';

export {
  ScenePlayerCheckpointPort,
  ScenePlayerIntegrationContext,
  ScenePlayerIntegrationDependencies,
  ScenePlayerIntegrationWorkflowPort
} from './scene-player-integration-dependencies.model';

export interface ScenePlayerCapabilityDependencies
  extends ScenePlayerCommandDependencies,
    ScenePlayerMediaDependencies,
    ScenePlayerSessionDependencies,
    ScenePlayerIntegrationDependencies,
    ScenePlayerNavigationDependencies,
    ScenePlayerTravelDependencies {
  stateStore: ScenePlayerStateStorePort;
}

export type ScenePlayerCompositionCapabilityDependencies = Pick<
  ScenePlayerCapabilityDependencies,
  | 'playbackLifecycleController'
  | 'mediaGenerationWorkflowController'
  | 'mediaDetailWorkflowController'
  | 'playbackWorkflowController'
  | 'routeAdapter'
  | 'route'
  | 'playbackCheckpointService'
  | 'playbackInputController'
  | 'travelWorkflowController'
  | 'stateStore'
>;
