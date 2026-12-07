import { Observable } from 'rxjs';

import { MediaAsset } from './media/media-asset.model';
import { SceneEventExportOptions } from './scene/scene-event-export.model';
import { SceneExperience } from './scene/scene-experience.model';
import { SceneExperienceEvent } from './scene/scene-experience-event.model';
import { SceneIntegrationManifest } from './scene/scene-integration-manifest.model';
import { SceneSessionExport, SceneSessionExportOptions } from './scene/scene-session-export.model';
import {
  SceneIntegrationAdapterContract,
  SceneIntegrationSessionExportContext
} from './scene-integration-adapter.model';
import { SceneExportFormat } from './scene-player-port-contracts.model';

export {
  SceneIntegrationAdapterContract,
  SceneIntegrationControllerAdapterContract,
  SceneIntegrationMediaAdapterContract,
  SceneIntegrationManifestAdapterContract,
  SceneIntegrationSceneAdapterContract,
  SceneIntegrationSessionAdapterContract,
  SceneIntegrationSessionExportContext,
  SceneIntegrationStoryAdapterContract
} from './scene-integration-adapter.model';

export abstract class SceneIntegrationAdapter implements SceneIntegrationAdapterContract {
  abstract exportStory(scenes: SceneExperience[], format: SceneExportFormat): void;
  abstract copyStory(scenes: SceneExperience[]): Promise<boolean>;
  abstract exportCurrentScene(scene: SceneExperience): void;
  abstract exportSceneEvents(events: SceneExperienceEvent[], options: SceneEventExportOptions): void;
  abstract copySceneEvents(events: SceneExperienceEvent[], options: SceneEventExportOptions): Promise<boolean>;
  abstract loadIntegrationManifest(): Observable<SceneIntegrationManifest>;
  abstract exportIntegrationManifest(manifest: SceneIntegrationManifest): void;
  abstract copyIntegrationManifest(manifest: SceneIntegrationManifest): Promise<boolean>;
  abstract sessionOptions(context: SceneIntegrationSessionExportContext): SceneSessionExportOptions;
  abstract exportSession(scenes: SceneExperience[], options: SceneSessionExportOptions): void;
  abstract copySession(scenes: SceneExperience[], options: SceneSessionExportOptions): Promise<boolean>;
  abstract parseSession(raw: string): SceneSessionExport;
  abstract copyScene(scene: SceneExperience, simulationId?: number): Promise<boolean>;
  abstract copySceneLink(scene: SceneExperience, simulationId?: number): Promise<boolean>;
  abstract copyMediaAsset(asset: MediaAsset, simulationId?: number, sceneKey?: string): Promise<boolean>;
  abstract copyMediaAssetLink(asset: MediaAsset, simulationId?: number, sceneKey?: string): Promise<boolean>;
  abstract copyMediaManifest(assets: MediaAsset[], sceneKey?: string, simulationId?: number): Promise<boolean>;
  abstract downloadMediaManifest(assets: MediaAsset[], sceneKey?: string, simulationId?: number): boolean;
}
