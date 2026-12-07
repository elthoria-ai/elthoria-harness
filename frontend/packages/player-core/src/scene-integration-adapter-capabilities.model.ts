import { Observable } from 'rxjs';

import { MediaAsset } from './media/media-asset.model';
import { SceneEventExportOptions } from './scene/scene-event-export.model';
import { SceneExperience } from './scene/scene-experience.model';
import { SceneExperienceEvent } from './scene/scene-experience-event.model';
import { SceneIntegrationManifest } from './scene/scene-integration-manifest.model';
import { SceneSessionExport, SceneSessionExportOptions } from './scene/scene-session-export.model';
import {
  SceneExportFormat,
  SceneSessionStateContext
} from './scene-player-port-contracts.model';

export type SceneIntegrationSessionExportContext = SceneSessionStateContext;

export interface SceneIntegrationStoryAdapterContract {
  exportStory(scenes: SceneExperience[], format: SceneExportFormat): void;
  copyStory(scenes: SceneExperience[]): Promise<boolean>;
}

export interface SceneIntegrationSceneAdapterContract {
  exportCurrentScene(scene: SceneExperience): void;
  exportSceneEvents(events: SceneExperienceEvent[], options: SceneEventExportOptions): void;
  copySceneEvents(events: SceneExperienceEvent[], options: SceneEventExportOptions): Promise<boolean>;
  copyScene(scene: SceneExperience, simulationId?: number): Promise<boolean>;
  copySceneLink(scene: SceneExperience, simulationId?: number): Promise<boolean>;
}

export interface SceneIntegrationManifestAdapterContract {
  loadIntegrationManifest(): Observable<SceneIntegrationManifest>;
  exportIntegrationManifest(manifest: SceneIntegrationManifest): void;
  copyIntegrationManifest(manifest: SceneIntegrationManifest): Promise<boolean>;
}

export interface SceneIntegrationSessionAdapterContract {
  sessionOptions(context: SceneIntegrationSessionExportContext): SceneSessionExportOptions;
  exportSession(scenes: SceneExperience[], options: SceneSessionExportOptions): void;
  copySession(scenes: SceneExperience[], options: SceneSessionExportOptions): Promise<boolean>;
  parseSession(raw: string): SceneSessionExport;
}

export interface SceneIntegrationMediaAdapterContract {
  copyMediaAsset(asset: MediaAsset, simulationId?: number, sceneKey?: string): Promise<boolean>;
  copyMediaAssetLink(asset: MediaAsset, simulationId?: number, sceneKey?: string): Promise<boolean>;
  copyMediaManifest(assets: MediaAsset[], sceneKey?: string, simulationId?: number): Promise<boolean>;
  downloadMediaManifest(assets: MediaAsset[], sceneKey?: string, simulationId?: number): boolean;
}

export interface SceneIntegrationControllerAdapterContract extends
  SceneIntegrationStoryAdapterContract,
  SceneIntegrationSceneAdapterContract,
  SceneIntegrationSessionAdapterContract,
  SceneIntegrationMediaAdapterContract {}
