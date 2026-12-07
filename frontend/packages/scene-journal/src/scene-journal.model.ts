export interface SceneJournalTurn {
  index: number;
  actorId?: string | number;
  actorName?: string;
  speech?: string;
  action?: string;
  tone?: string;
}

export interface SceneJournalScene {
  id?: string;
  week: number;
  index: number;
  title?: string;
  scenario?: string;
  turns: readonly SceneJournalTurn[];
  worldChanges: readonly string[];
  characterChanges: readonly string[];
  groupChanges: readonly string[];
  placeChanges: readonly string[];
}

export interface SceneJournalEntry {
  sceneKey: string;
  bookmarked: boolean;
  note: string;
  updatedAt?: string;
}

export type SceneJournalEntries = Record<string, SceneJournalEntry>;
export type SceneJournalEntriesSnapshot = Readonly<Record<string, SceneJournalEntry>>;

export interface SceneJournalMutation {
  entry: SceneJournalEntry;
  entries: SceneJournalEntries;
}

export interface SceneJournalControllerState {
  simulationId?: number;
  journalEntries: SceneJournalEntries;
  journalEntry?: SceneJournalEntry;
}
