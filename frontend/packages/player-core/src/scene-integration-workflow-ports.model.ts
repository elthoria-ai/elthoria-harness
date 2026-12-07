import { Observable } from 'rxjs';

import { MediaAsset } from './media/media-asset.model';
import { SceneEventExportOptions } from './scene/scene-event-export.model';
import { SceneIntegrationManifest } from './scene/scene-integration-manifest.model';
import { SceneExperience } from './scene/scene-experience.model';
import { SceneExperienceEvent } from './scene/scene-experience-event.model';
import {
  SceneExportFormat,
  SceneIntegrationControllerState,
  SceneIntegrationManifestState,
  SceneSessionStateContext
} from './scene-player-port-contracts.model';

export interface SceneIntegrationWorkflowContext extends SceneSessionStateContext {
  scenes: SceneExperience[];
  sceneEvents: SceneExperienceEvent[];
  sceneEventsHasMore: boolean;
}

export interface SceneIntegrationWorkflowStoryPort {
  exportStory(scenes: SceneExperience[], format: SceneExportFormat): void;
  copyStory(scenes: SceneExperience[]): Promise<void>;
}

export interface SceneIntegrationWorkflowScenePort {
  exportCurrentScene(scene?: SceneExperience): void;
  exportSceneEvents(events: SceneExperienceEvent[], options: SceneEventExportOptions): void;
  copySceneEvents(events: SceneExperienceEvent[], options: SceneEventExportOptions): Promise<void>;
  copyScene(scene?: SceneExperience, simulationId?: number): Promise<void>;
  copySceneLink(scene?: SceneExperience, simulationId?: number): Promise<void>;
}

export interface SceneIntegrationWorkflowSessionPort {
  exportSessionFromContext(scenes: SceneExperience[], context: SceneSessionStateContext): void;
  copySessionFromContext(scenes: SceneExperience[], context: SceneSessionStateContext): Promise<void>;
}

export interface SceneIntegrationWorkflowMediaPort {
  copyMediaAsset(asset: MediaAsset, simulationId?: number, sceneKey?: string): Promise<void>;
  copyMediaAssetLink(asset: MediaAsset, simulationId?: number, sceneKey?: string): Promise<void>;
  copyMediaManifest(assets: MediaAsset[], sceneKey?: string, simulationId?: number): Promise<void>;
  downloadMediaManifest(assets: MediaAsset[], sceneKey?: string, simulationId?: number): void;
}

export interface SceneIntegrationControllerPort extends
  SceneIntegrationWorkflowStoryPort,
  SceneIntegrationWorkflowScenePort,
  SceneIntegrationWorkflowSessionPort,
  SceneIntegrationWorkflowMediaPort {
  readonly state$: Observable<SceneIntegrationControllerState>;
  destroy(): void;
}

export interface SceneIntegrationManifestControllerPort {
  readonly state$: Observable<SceneIntegrationManifestState>;
  download(): void;
  copy(manifest?: SceneIntegrationManifest): Promise<void>;
  destroy(): void;
}

