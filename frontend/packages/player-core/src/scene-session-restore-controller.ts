import { MediaAsset } from './media/media-asset.model';
import { SceneMediaPreferences } from './media/scene-media-preferences.model';
import { SceneExperience } from './scene/scene-experience.model';
import { SceneJournalEntry } from '@elthoria/scene-journal';
import { ScenePlaybackCheckpoint } from './scene/scene-playback-checkpoint.model';
import {
  ScenePlaybackLifecycleContext,
  SceneSessionImportState,
  SceneSessionRestoreContext,
  SceneSessionRestoreResult
} from './scene-player-port-contracts.model';

export {
  ScenePlaybackLifecycleContext,
  SceneSessionRestoreContext,
  SceneSessionRestoreResult
} from './scene-player-port-contracts.model';

export interface SceneSessionJournalPort {
  readonly simulationId?: number;
  setSimulation(simulationId: number): void;
  replaceEntries(entries: Record<string, SceneJournalEntry>): void;
}

export interface SceneSessionMediaPreferencesPort {
  replace(preferences: SceneMediaPreferences): void;
}

export interface SceneSessionCheckpointPort {
  restore(checkpoint: ScenePlaybackCheckpoint): boolean;
}

export interface SceneSessionSelectionPort {
  setPendingImportedSceneKey(sceneKey?: string): void;
}

export interface SceneSessionSelectionLookupPort {
  sceneIndexForKey(sceneKey: string | undefined, scenes: SceneExperience[]): number;
}

export interface SceneSessionPlaybackLifecyclePort {
  selectScene(
    index: number,
    scenes: SceneExperience[],
    context: ScenePlaybackLifecycleContext
  ): SceneExperience | undefined;
  reloadScene(scene: SceneExperience, context: ScenePlaybackLifecycleContext): void;
}

export interface SceneSessionRestoreControllerDependencies {
  journal: SceneSessionJournalPort;
  mediaPreferences: SceneSessionMediaPreferencesPort;
  checkpoint: SceneSessionCheckpointPort;
  selection: SceneSessionSelectionPort;
  selectionLookup: SceneSessionSelectionLookupPort;
  playbackLifecycle: SceneSessionPlaybackLifecyclePort;
}

/**
 * Framework-neutral session restoration orchestration.
 *
 * Hosts provide ports for journal, preference, checkpoint, selection and
 * playback lifecycle state so imported sessions can be restored without a
 * dependency on Angular services.
 */
export class SceneSessionRestoreController {
  constructor(
    private readonly dependencies: SceneSessionRestoreControllerDependencies
  ) {}

  restore(
    importedState: SceneSessionImportState,
    scenes: SceneExperience[],
    currentScene: SceneExperience | undefined,
    context: SceneSessionRestoreContext
  ): SceneSessionRestoreResult {
    this.prepareJournal(context.simulationId);
    this.dependencies.journal.replaceEntries(importedState.journalEntries);
    this.dependencies.mediaPreferences.replace(importedState.mediaPreferences);
    if (importedState.checkpoint) {
      this.dependencies.checkpoint.restore(importedState.checkpoint);
    }

    this.dependencies.selection.setPendingImportedSceneKey(importedState.selectedSceneKey);
    const importedIndex = this.dependencies.selectionLookup.sceneIndexForKey(
      importedState.selectedSceneKey,
      scenes
    );
    const lifecycleContext: ScenePlaybackLifecycleContext = {
      simulationId: context.simulationId,
      importedMediaAssets: importedState.importedMediaAssets,
      generatedMediaAssets: context.generatedMediaAssets
    };
    if (importedIndex >= 0) {
      this.dependencies.selection.setPendingImportedSceneKey(undefined);
      this.dependencies.playbackLifecycle.selectScene(
        importedIndex,
        scenes,
        lifecycleContext
      );
    } else if (currentScene) {
      this.dependencies.playbackLifecycle.reloadScene(currentScene, lifecycleContext);
    }

    return {
      importedMediaAssets: importedState.importedMediaAssets,
      mediaAssets: importedState.mediaAssets,
      sceneEventCursor: importedState.sceneEventCursor
    };
  }

  private prepareJournal(simulationId?: number): void {
    if (
      simulationId !== undefined &&
      this.dependencies.journal.simulationId !== simulationId
    ) {
      this.dependencies.journal.setSimulation(simulationId);
    }
  }
}
