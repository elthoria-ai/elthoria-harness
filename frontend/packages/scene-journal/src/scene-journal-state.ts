import {
  SceneJournalEntries,
  SceneJournalEntry,
  SceneJournalMutation,
  SceneJournalScene
} from './scene-journal.model';
import { SceneJournalRepository } from './scene-journal-repository';

export interface SceneJournalStatePort {
  entryFor(
    simulationId: number | undefined,
    scene: SceneJournalScene,
    entries: SceneJournalEntries
  ): SceneJournalEntry;
  refreshEntries(
    simulationId: number | undefined,
    scenes: readonly SceneJournalScene[],
    existingEntries: SceneJournalEntries
  ): SceneJournalEntries;
  toggleBookmark(
    simulationId: number | undefined,
    scene: SceneJournalScene,
    entries: SceneJournalEntries
  ): SceneJournalMutation;
  saveNote(
    simulationId: number | undefined,
    scene: SceneJournalScene,
    note: string,
    entries: SceneJournalEntries
  ): SceneJournalMutation;
}

export class SceneJournalState implements SceneJournalStatePort {
  constructor(private readonly repository: SceneJournalRepository) {}

  entryFor(
    simulationId: number | undefined,
    scene: SceneJournalScene,
    entries: SceneJournalEntries
  ): SceneJournalEntry {
    const key = this.repository.sceneKey(simulationId, scene);
    return entries[key] || this.repository.get(simulationId, scene);
  }

  refreshEntries(
    simulationId: number | undefined,
    scenes: readonly SceneJournalScene[],
    existingEntries: SceneJournalEntries
  ): SceneJournalEntries {
    const refreshedEntries = { ...existingEntries };
    for (const scene of scenes) {
      const key = this.repository.sceneKey(simulationId, scene);
      refreshedEntries[key] = existingEntries[key] || this.repository.get(simulationId, scene);
    }
    return refreshedEntries;
  }

  toggleBookmark(
    simulationId: number | undefined,
    scene: SceneJournalScene,
    entries: SceneJournalEntries
  ): SceneJournalMutation {
    return this.persistedMutation(
      this.repository.toggleBookmark(simulationId, scene),
      entries
    );
  }

  saveNote(
    simulationId: number | undefined,
    scene: SceneJournalScene,
    note: string,
    entries: SceneJournalEntries
  ): SceneJournalMutation {
    return this.persistedMutation(
      this.repository.saveNote(simulationId, scene, note),
      entries
    );
  }

  private persistedMutation(
    entry: SceneJournalEntry,
    entries: SceneJournalEntries
  ): SceneJournalMutation {
    return {
      entry,
      entries: {
        ...entries,
        [entry.sceneKey]: entry
      }
    };
  }
}
