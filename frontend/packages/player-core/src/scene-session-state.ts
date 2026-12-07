import { SceneJournalEntry } from '@elthoria/scene-journal';
import { SceneSessionExport, SceneSessionExportOptions } from './scene/scene-session-export.model';
import {
  SceneSessionImportState,
  SceneSessionStateContext
} from './scene-player-port-contracts.model';

export {
  SceneSessionImportState,
  SceneSessionStateContext
} from './scene-player-port-contracts.model';

/**
 * Framework-neutral session portability rules.
 *
 * This service deliberately performs no persistence or browser work. It only
 * builds portable session payload options and validates/applies imported state.
 */
export class SceneSessionStateService {
  sessionOptions(context: SceneSessionStateContext): SceneSessionExportOptions {
    const selectedSceneKey = context.scene
      ? context.scene.id || `${context.scene.week}:${context.scene.index}`
      : undefined;
    const mediaAssets = [...context.mediaAssets];

    for (const asset of Object.values(context.generatedMediaAssets)) {
      if (!mediaAssets.some(existing => existing.id === asset.id)) {
        mediaAssets.push(asset);
      }
    }

    return {
      simulationId: context.simulationId,
      selectedSceneKey,
      journalEntries: context.journalEntries,
      mediaAssets,
      mediaPreferences: context.mediaPreferences,
      checkpoint: context.checkpoint,
      sceneEventCursor: context.sceneEventCursor
    };
  }

  applyImport(
    session: SceneSessionExport,
    currentSimulationId?: number,
    existingJournalEntries: { [sceneKey: string]: SceneJournalEntry } = {}
  ): SceneSessionImportState {
    if (
      session.simulationId !== undefined &&
      currentSimulationId !== undefined &&
      session.simulationId !== currentSimulationId
    ) {
      throw new Error('That session belongs to a different simulation.');
    }

    const checkpoint = session.checkpoint &&
      (!currentSimulationId || session.checkpoint.simulationId === currentSimulationId)
      ? { ...session.checkpoint }
      : undefined;

    return {
      selectedSceneKey: session.selectedSceneKey,
      journalEntries: { ...existingJournalEntries, ...session.journalEntries },
      importedMediaAssets: [...session.mediaAssets],
      mediaAssets: [...session.mediaAssets],
      mediaPreferences: { ...session.mediaPreferences },
      checkpoint,
      sceneEventCursor: session.sceneEventCursor
    };
  }
}
