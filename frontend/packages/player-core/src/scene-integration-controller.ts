import { BehaviorSubject, Observable } from 'rxjs';

import { MediaAsset } from './media/media-asset.model';
import { SceneEventExportOptions } from './scene/scene-event-export.model';
import { SceneExperience } from './scene/scene-experience.model';
import { SceneExperienceEvent } from './scene/scene-experience-event.model';
import { SceneSessionExportOptions } from './scene/scene-session-export.model';
import {
  SceneExportFormat,
  SceneIntegrationControllerState,
  SceneSessionStateContext
} from './scene-player-port-contracts.model';
import { SceneIntegrationControllerAdapterContract } from './scene-integration-adapter.model';

/**
 * Framework-neutral integration workflow state machine.
 *
 * Hosts provide the adapter for their own export, clipboard, deep-link and
 * session-transfer mechanisms while this controller owns the player-facing
 * state and status semantics.
 */
export class SceneIntegrationController {
  private state: SceneIntegrationControllerState;
  private readonly stateSubject: BehaviorSubject<SceneIntegrationControllerState>;

  readonly state$: Observable<SceneIntegrationControllerState>;

  constructor(
    private readonly sceneIntegrationAdapter: SceneIntegrationControllerAdapterContract
  ) {
    this.state = {};
    this.stateSubject = new BehaviorSubject(this.state);
    this.state$ = this.stateSubject.asObservable();
  }

  get currentState(): SceneIntegrationControllerState {
    return this.state;
  }

  exportStory(scenes: SceneExperience[], format: SceneExportFormat): void {
    if (!scenes.length) {
      return;
    }
    this.sceneIntegrationAdapter.exportStory(scenes, format);
    this.update({
      ...this.state,
      exportNotice: `Exported ${scenes.length} scene${scenes.length === 1 ? '' : 's'}.`
    });
  }

  async copyStory(scenes: SceneExperience[]): Promise<void> {
    if (!scenes.length) {
      return;
    }
    try {
      const copied = await this.sceneIntegrationAdapter.copyStory(scenes);
      this.setShareNotice(
        copied ? 'Story JSON copied for an external tool.' :
          'Unable to copy the story JSON in this browser.'
      );
    } catch {
      this.setShareNotice('Unable to copy the story JSON in this browser.');
    }
  }

  exportCurrentScene(scene?: SceneExperience): void {
    if (!scene) {
      return;
    }
    this.sceneIntegrationAdapter.exportCurrentScene(scene);
    this.update({
      ...this.state,
      exportNotice: 'Downloaded current scene JSON.'
    });
  }

  exportSceneEvents(
    events: SceneExperienceEvent[],
    options: SceneEventExportOptions
  ): void {
    this.sceneIntegrationAdapter.exportSceneEvents(events, options);
    this.update({
      ...this.state,
      exportNotice: `Downloaded ${events.length} activity event${events.length === 1 ? '' : 's'}.`
    });
  }

  async copySceneEvents(
    events: SceneExperienceEvent[],
    options: SceneEventExportOptions
  ): Promise<void> {
    try {
      const copied = await this.sceneIntegrationAdapter.copySceneEvents(events, options);
      this.setShareNotice(
        copied ? 'Activity events copied for an external tool.' :
          'Unable to copy the activity events in this browser.'
      );
    } catch {
      this.setShareNotice('Unable to copy the activity events in this browser.');
    }
  }

  sessionOptions(context: SceneSessionStateContext): SceneSessionExportOptions {
    return this.sceneIntegrationAdapter.sessionOptions(context);
  }

  exportSessionFromContext(
    scenes: SceneExperience[],
    context: SceneSessionStateContext
  ): void {
    this.exportSession(scenes, this.sessionOptions(context));
  }

  async copySessionFromContext(
    scenes: SceneExperience[],
    context: SceneSessionStateContext
  ): Promise<void> {
    await this.copySession(scenes, this.sessionOptions(context));
  }

  exportSession(scenes: SceneExperience[], options: SceneSessionExportOptions): void {
    if (!scenes.length) {
      return;
    }
    this.sceneIntegrationAdapter.exportSession(scenes, options);
    this.update({
      ...this.state,
      exportNotice: `Saved a portable session with ${scenes.length} scene${scenes.length === 1 ? '' : 's'}.`
    });
  }

  async copySession(
    scenes: SceneExperience[],
    options: SceneSessionExportOptions
  ): Promise<void> {
    if (!scenes.length) {
      return;
    }
    try {
      const copied = await this.sceneIntegrationAdapter.copySession(scenes, options);
      this.setShareNotice(
        copied ? 'Portable session copied for an external tool.' :
          'Unable to copy the portable session in this browser.'
      );
    } catch {
      this.setShareNotice('Unable to copy the portable session in this browser.');
    }
  }

  async copyScene(scene?: SceneExperience, simulationId?: number): Promise<void> {
    if (!scene) {
      return;
    }
    try {
      const copied = await this.sceneIntegrationAdapter.copyScene(scene, simulationId);
      this.setShareNotice(
        copied ? 'Scene payload copied for an external tool.' :
          'Unable to copy the scene payload in this browser.'
      );
    } catch {
      this.setShareNotice('Unable to copy the scene payload in this browser.');
    }
  }

  async copySceneLink(scene?: SceneExperience, simulationId?: number): Promise<void> {
    if (!scene) {
      return;
    }
    try {
      const copied = await this.sceneIntegrationAdapter.copySceneLink(scene, simulationId);
      this.setShareNotice(
        copied ? 'Scene link copied to the clipboard.' :
          'Unable to copy the scene link in this browser.'
      );
    } catch {
      this.setShareNotice('Unable to copy the scene link in this browser.');
    }
  }

  async copyMediaAsset(
    asset: MediaAsset,
    simulationId?: number,
    sceneKey?: string
  ): Promise<void> {
    try {
      const copied = await this.sceneIntegrationAdapter.copyMediaAsset(
        asset,
        simulationId,
        sceneKey
      );
      this.setShareNotice(
        copied ? 'Media asset copied for an external tool.' :
          'Unable to copy the media asset in this browser.'
      );
    } catch {
      this.setShareNotice('Unable to copy the media asset in this browser.');
    }
  }

  async copyMediaAssetLink(
    asset: MediaAsset,
    simulationId?: number,
    sceneKey?: string
  ): Promise<void> {
    try {
      const copied = await this.sceneIntegrationAdapter.copyMediaAssetLink(
        asset,
        simulationId,
        sceneKey
      );
      this.setShareNotice(
        copied ? 'Media link copied to the clipboard.' :
          'Unable to copy the media link in this browser.'
      );
    } catch {
      this.setShareNotice('Unable to copy the media link in this browser.');
    }
  }

  async copyMediaManifest(
    assets: MediaAsset[],
    sceneKey?: string,
    simulationId?: number
  ): Promise<void> {
    try {
      const copied = await this.sceneIntegrationAdapter.copyMediaManifest(
        assets,
        sceneKey,
        simulationId
      );
      this.setShareNotice(
        copied ? 'Media manifest copied for an external tool.' :
          'Unable to copy the media manifest in this browser.'
      );
    } catch {
      this.setShareNotice('Unable to copy the media manifest in this browser.');
    }
  }

  downloadMediaManifest(
    assets: MediaAsset[],
    sceneKey?: string,
    simulationId?: number
  ): void {
    try {
      const downloaded = this.sceneIntegrationAdapter.downloadMediaManifest(
        assets,
        sceneKey,
        simulationId
      );
      this.setShareNotice(
        downloaded ? 'Media manifest downloaded for an external tool.' :
          'Unable to download the media manifest in this browser.'
      );
    } catch {
      this.setShareNotice('Unable to download the media manifest in this browser.');
    }
  }

  destroy(): void {
    // Integration state is synchronous; this hook keeps controller lifecycle uniform.
  }

  private setShareNotice(message: string): void {
    this.update({
      ...this.state,
      shareNotice: message
    });
  }

  private update(state: SceneIntegrationControllerState): void {
    this.state = state;
    this.stateSubject.next(state);
  }
}
