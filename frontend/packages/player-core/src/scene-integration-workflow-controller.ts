import { Observable } from 'rxjs';

import { MediaAsset } from './media/media-asset.model';
import { SceneExperience } from './scene/scene-experience.model';
import { SceneIntegrationManifest } from './scene/scene-integration-manifest.model';
import {
  SceneExportFormat,
  SceneIntegrationControllerState,
  SceneIntegrationManifestState
} from './scene-player-port-contracts.model';
import {
  SceneIntegrationControllerPort,
  SceneIntegrationManifestControllerPort,
  SceneIntegrationWorkflowContext
} from './scene-integration-workflow-ports.model';

export {
  SceneIntegrationControllerPort,
  SceneIntegrationManifestControllerPort,
  SceneIntegrationWorkflowContext,
  SceneIntegrationWorkflowMediaPort,
  SceneIntegrationWorkflowScenePort,
  SceneIntegrationWorkflowSessionPort,
  SceneIntegrationWorkflowStoryPort
} from './scene-integration-workflow-ports.model';

/**
 * Framework-neutral orchestration façade for integration actions.
 *
 * It composes the export/share controller and manifest controller without
 * depending on Angular injection, routing, or browser APIs.
 */
export class SceneIntegrationWorkflowController {
  readonly integrationState$: Observable<SceneIntegrationControllerState> =
    this.sceneIntegrationController.state$;
  readonly manifestState$: Observable<SceneIntegrationManifestState> =
    this.sceneIntegrationManifestController.state$;

  constructor(
    private readonly sceneIntegrationController: SceneIntegrationControllerPort,
    private readonly sceneIntegrationManifestController: SceneIntegrationManifestControllerPort
  ) {}

  exportStory(context: SceneIntegrationWorkflowContext, format: SceneExportFormat): void {
    this.sceneIntegrationController.exportStory(context.scenes, format);
  }

  async copyStory(context: SceneIntegrationWorkflowContext): Promise<void> {
    await this.sceneIntegrationController.copyStory(context.scenes);
  }

  downloadCurrentScene(context: SceneIntegrationWorkflowContext): void {
    this.sceneIntegrationController.exportCurrentScene(context.scene);
  }

  downloadSceneEvents(context: SceneIntegrationWorkflowContext): void {
    this.sceneIntegrationController.exportSceneEvents(context.sceneEvents, {
      simulationId: context.simulationId,
      cursor: context.sceneEventCursor,
      hasMore: context.sceneEventsHasMore
    });
  }

  async copySceneEvents(context: SceneIntegrationWorkflowContext): Promise<void> {
    await this.sceneIntegrationController.copySceneEvents(context.sceneEvents, {
      simulationId: context.simulationId,
      cursor: context.sceneEventCursor,
      hasMore: context.sceneEventsHasMore
    });
  }

  downloadIntegrationManifest(): void {
    this.sceneIntegrationManifestController.download();
  }

  async copyIntegrationManifest(manifest?: SceneIntegrationManifest): Promise<void> {
    await this.sceneIntegrationManifestController.copy(manifest);
  }

  exportSession(context: SceneIntegrationWorkflowContext): void {
    this.sceneIntegrationController.exportSessionFromContext(context.scenes, context);
  }

  async copySession(context: SceneIntegrationWorkflowContext): Promise<void> {
    await this.sceneIntegrationController.copySessionFromContext(context.scenes, context);
  }

  async copyScenePayload(context: SceneIntegrationWorkflowContext): Promise<void> {
    await this.sceneIntegrationController.copyScene(context.scene, context.simulationId);
  }

  async copySceneLink(context: SceneIntegrationWorkflowContext): Promise<void> {
    await this.sceneIntegrationController.copySceneLink(context.scene, context.simulationId);
  }

  async copyMediaAsset(asset: MediaAsset, context: SceneIntegrationWorkflowContext): Promise<void> {
    await this.sceneIntegrationController.copyMediaAsset(
      asset,
      context.simulationId,
      this.sceneKey(context.scene)
    );
  }

  async copyMediaAssetLink(asset: MediaAsset, context: SceneIntegrationWorkflowContext): Promise<void> {
    await this.sceneIntegrationController.copyMediaAssetLink(
      asset,
      context.simulationId,
      this.sceneKey(context.scene)
    );
  }

  async copyMediaManifest(context: SceneIntegrationWorkflowContext): Promise<void> {
    if (!context.scene) {
      return;
    }
    await this.sceneIntegrationController.copyMediaManifest(
      context.mediaAssets,
      this.sceneKey(context.scene),
      context.simulationId
    );
  }

  downloadMediaManifest(context: SceneIntegrationWorkflowContext): void {
    if (!context.scene) {
      return;
    }
    this.sceneIntegrationController.downloadMediaManifest(
      context.mediaAssets,
      this.sceneKey(context.scene),
      context.simulationId
    );
  }

  destroy(): void {
    this.sceneIntegrationController.destroy();
    this.sceneIntegrationManifestController.destroy();
  }

  private sceneKey(scene?: SceneExperience): string | undefined {
    return scene
      ? scene.id || `${scene.week}:${scene.index}`
      : undefined;
  }
}
