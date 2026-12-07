import {
  DEFAULT_SCENE_JOURNAL_SCOPE,
  DEFAULT_SCENE_JOURNAL_STORAGE_KEY,
  SceneJournalClock,
  SceneJournalPersistence,
  SceneJournalScope,
  SYSTEM_SCENE_JOURNAL_CLOCK
} from './scene-journal-capability';
import {
  SceneJournalEntries,
  SceneJournalEntry,
  SceneJournalScene
} from './scene-journal.model';

export class SceneJournalRepository {
  static readonly STORAGE_KEY = DEFAULT_SCENE_JOURNAL_STORAGE_KEY;

  constructor(
    private readonly persistence: SceneJournalPersistence,
    private readonly scope: SceneJournalScope = DEFAULT_SCENE_JOURNAL_SCOPE,
    private readonly clock: SceneJournalClock = SYSTEM_SCENE_JOURNAL_CLOCK
  ) {}

  sceneKey(simulationId: number | undefined, scene: SceneJournalScene): string {
    return this.scope.sceneKey(simulationId, scene);
  }

  get(simulationId: number | undefined, scene: SceneJournalScene): SceneJournalEntry {
    const key = this.sceneKey(simulationId, scene);
    return this.readAll()[key] || this.emptyEntry(key);
  }

  saveNote(
    simulationId: number | undefined,
    scene: SceneJournalScene,
    note: string
  ): SceneJournalEntry {
    const key = this.sceneKey(simulationId, scene);
    const entry: SceneJournalEntry = {
      ...this.get(simulationId, scene),
      sceneKey: key,
      note: note || '',
      updatedAt: this.clock.nowIso()
    };
    this.writeEntry(entry);
    return entry;
  }

  toggleBookmark(
    simulationId: number | undefined,
    scene: SceneJournalScene
  ): SceneJournalEntry {
    const key = this.sceneKey(simulationId, scene);
    const current = this.get(simulationId, scene);
    const entry: SceneJournalEntry = {
      ...current,
      sceneKey: key,
      bookmarked: !current.bookmarked,
      updatedAt: this.clock.nowIso()
    };
    this.writeEntry(entry);
    return entry;
  }

  snapshot(): SceneJournalEntries {
    return { ...this.readAll() };
  }

  private emptyEntry(sceneKey: string): SceneJournalEntry {
    return { sceneKey, bookmarked: false, note: '' };
  }

  private readAll(): SceneJournalEntries {
    const parsed = this.persistence.load();
    return parsed && typeof parsed === 'object' && !Array.isArray(parsed)
      ? { ...parsed }
      : {};
  }

  private writeEntry(entry: SceneJournalEntry): void {
    this.persistence.save({
      ...this.readAll(),
      [entry.sceneKey]: entry
    });
  }
}
