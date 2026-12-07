import { MediaAsset } from './media/media-asset.model';
import { SceneExperience } from './scene/scene-experience.model';
import {
  ScenePlaybackLifecycleContext
} from './scene-player-port-contracts.model';

export { ScenePlaybackLifecycleContext } from './scene-player-port-contracts.model';

export interface ScenePlaybackLifecycleSelectionPort {
  setScenes(
    scenes: SceneExperience[],
    simulationId?: number
  ): SceneExperience | undefined;
  select(index: number, scenes: SceneExperience[]): SceneExperience | undefined;
}

export interface ScenePlaybackLifecycleJournalPort {
  readonly simulationId?: number;
  setSimulation(simulationId: number): void;
  refreshEntries(scenes: SceneExperience[]): void;
  setActive(scene?: SceneExperience): void;
}

export interface ScenePlaybackLifecycleCheckpointPort {
  remember(simulationId: number, scene: SceneExperience): unknown;
}

export interface ScenePlaybackLifecycleMediaDetailPort {
  readonly currentState: { selectedMediaAsset?: MediaAsset };
  close(): void;
}

export interface ScenePlaybackLifecycleMediaLoadPort {
  load(
    scene: SceneExperience | undefined,
    importedAssets: MediaAsset[],
    generatedAssets: Record<string, MediaAsset>
  ): void;
}

export interface ScenePlaybackLifecycleMediaPlaybackPort {
  reset(): void;
}

export interface ScenePlaybackLifecycleEventPollingPort {
  loadPage(simulationId: number): void;
}

export interface ScenePlaybackLifecycleControllerDependencies {
  selection: ScenePlaybackLifecycleSelectionPort;
  journal: ScenePlaybackLifecycleJournalPort;
  checkpoint: ScenePlaybackLifecycleCheckpointPort;
  mediaDetail: ScenePlaybackLifecycleMediaDetailPort;
  mediaLoad: ScenePlaybackLifecycleMediaLoadPort;
  mediaPlayback: ScenePlaybackLifecycleMediaPlaybackPort;
  eventPolling: ScenePlaybackLifecycleEventPollingPort;
}

/**
 * Framework-neutral scene playback lifecycle orchestration.
 *
 * Hosts provide selection, journal, media, checkpoint and event-feed ports so
 * scene playback can be reused outside Angular.
 */
export class ScenePlaybackLifecycleController {
  constructor(
    private readonly dependencies: ScenePlaybackLifecycleControllerDependencies
  ) {}

  showScenes(
    scenes: SceneExperience[],
    context: ScenePlaybackLifecycleContext
  ): SceneExperience | undefined {
    this.prepareJournal(context.simulationId);
    const selectedScene = this.dependencies.selection.setScenes(
      scenes,
      context.simulationId
    );
    this.dependencies.journal.refreshEntries(scenes);
    this.dependencies.journal.setActive(selectedScene);
    this.rememberScene(selectedScene, context.simulationId);
    this.loadScene(selectedScene, context);
    if (context.simulationId !== undefined) {
      this.dependencies.eventPolling.loadPage(context.simulationId);
    }
    return selectedScene;
  }

  selectScene(
    index: number,
    scenes: SceneExperience[],
    context: ScenePlaybackLifecycleContext
  ): SceneExperience | undefined {
    const selectedScene = this.dependencies.selection.select(index, scenes);
    if (!selectedScene) {
      return undefined;
    }
    if (this.dependencies.mediaDetail.currentState.selectedMediaAsset) {
      this.dependencies.mediaDetail.close();
    }
    this.prepareJournal(context.simulationId);
    this.dependencies.journal.setActive(selectedScene);
    this.rememberScene(selectedScene, context.simulationId);
    this.loadScene(selectedScene, context);
    return selectedScene;
  }

  reloadScene(
    scene: SceneExperience,
    context: ScenePlaybackLifecycleContext
  ): void {
    this.prepareJournal(context.simulationId);
    this.dependencies.journal.setActive(scene);
    this.loadScene(scene, context);
  }

  private loadScene(
    scene: SceneExperience | undefined,
    context: ScenePlaybackLifecycleContext
  ): void {
    this.dependencies.mediaPlayback.reset();
    this.dependencies.mediaLoad.load(
      scene,
      context.importedMediaAssets,
      context.generatedMediaAssets
    );
  }

  private prepareJournal(simulationId?: number): void {
    if (
      simulationId !== undefined &&
      this.dependencies.journal.simulationId !== simulationId
    ) {
      this.dependencies.journal.setSimulation(simulationId);
    }
  }

  private rememberScene(
    scene: SceneExperience | undefined,
    simulationId?: number
  ): void {
    if (simulationId && scene) {
      this.dependencies.checkpoint.remember(simulationId, scene);
    }
  }
}