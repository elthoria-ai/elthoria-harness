import { Observable } from 'rxjs';

import { MediaAsset } from './media/media-asset.model';
import {
  SceneExportFormat,
  SceneIntegrationControllerState,
  SceneIntegrationManifestState
} from './scene-player-port-contracts.model';

export interface ScenePlayerStoryIntegrationPort {
  exportStory(format: SceneExportFormat): void;
  copyStory(): Promise<void>;
}

export interface ScenePlayerSceneIntegrationPort {
  downloadCurrentScene(): void;
  downloadSceneEvents(): void;
  copySceneEvents(): Promise<void>;
  copyScenePayload(): Promise<void>;
  copySceneLink(): Promise<void>;
}

export interface ScenePlayerManifestIntegrationPort {
  downloadIntegrationManifest(): void;
  copyIntegrationManifest(): Promise<void>;
}

export interface ScenePlayerSessionIntegrationPort {
  exportSession(): void;
  copySession(): Promise<void>;
}

export interface ScenePlayerMediaIntegrationPort {
  copyMediaAsset(asset: MediaAsset): Promise<void>;
  copyMediaAssetLink(asset: MediaAsset): Promise<void>;
  copyMediaManifest(): Promise<void>;
  downloadMediaManifest(): void;
}

export interface ScenePlayerIntegrationPort
  extends ScenePlayerStoryIntegrationPort,
    ScenePlayerSceneIntegrationPort,
    ScenePlayerManifestIntegrationPort,
    ScenePlayerSessionIntegrationPort,
    ScenePlayerMediaIntegrationPort {
  readonly manifestState$: Observable<SceneIntegrationManifestState>;
  readonly state$: Observable<SceneIntegrationControllerState>;
}
