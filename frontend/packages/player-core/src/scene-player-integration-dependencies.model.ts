import { Observable } from 'rxjs';

import { MediaAsset } from './media/media-asset.model';
import { SceneExperience } from './scene/scene-experience.model';
import { SceneExperienceEvent } from './scene/scene-experience-event.model';
import { SceneIntegrationManifest } from './scene/scene-integration-manifest.model';
import {
  SceneExportFormat,
  SceneIntegrationControllerState,
  SceneIntegrationManifestState,
  SceneSessionStateContext
} from './scene-player-port-contracts.model';

export interface ScenePlayerIntegrationContext extends SceneSessionStateContext {
  scenes: SceneExperience[];
  sceneEvents: SceneExperienceEvent[];
  sceneEventsHasMore: boolean;
}

export interface ScenePlayerIntegrationWorkflowPort {
  readonly integrationState$: Observable<SceneIntegrationControllerState>;
  readonly manifestState$: Observable<SceneIntegrationManifestState>;
  exportStory(context: ScenePlayerIntegrationContext, format: SceneExportFormat): void;
  copyStory(context: ScenePlayerIntegrationContext): Promise<void>;
  downloadCurrentScene(context: ScenePlayerIntegrationContext): void;
  downloadSceneEvents(context: ScenePlayerIntegrationContext): void;
  copySceneEvents(context: ScenePlayerIntegrationContext): Promise<void>;
  downloadIntegrationManifest(): void;
  copyIntegrationManifest(manifest?: SceneIntegrationManifest): Promise<void>;
  exportSession(context: ScenePlayerIntegrationContext): void;
  copySession(context: ScenePlayerIntegrationContext): Promise<void>;
  copyScenePayload(context: ScenePlayerIntegrationContext): Promise<void>;
  copySceneLink(context: ScenePlayerIntegrationContext): Promise<void>;
  copyMediaAsset(asset: MediaAsset, context: ScenePlayerIntegrationContext): Promise<void>;
  copyMediaAssetLink(asset: MediaAsset, context: ScenePlayerIntegrationContext): Promise<void>;
  copyMediaManifest(context: ScenePlayerIntegrationContext): Promise<void>;
  downloadMediaManifest(context: ScenePlayerIntegrationContext): void;
}

export interface ScenePlayerCheckpointPort {
  get(simulationId: number): import('./scene/scene-playback-checkpoint.model').ScenePlaybackCheckpoint | undefined;
}

export interface ScenePlayerIntegrationDependencies {
  integrationWorkflowController: ScenePlayerIntegrationWorkflowPort;
  playbackCheckpointService: ScenePlayerCheckpointPort;
}
