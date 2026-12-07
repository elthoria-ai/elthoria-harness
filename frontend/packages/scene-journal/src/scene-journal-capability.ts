import {
  SceneJournalEntriesSnapshot,
  SceneJournalScene
} from './scene-journal.model';

export const DEFAULT_SCENE_JOURNAL_STORAGE_KEY = 'elthoria.play.journal.v1';

export interface SceneJournalPersistence {
  load(): SceneJournalEntriesSnapshot | undefined;
  save(entries: SceneJournalEntriesSnapshot): void;
}

export interface SceneJournalScope {
  sceneKey(simulationId: number | undefined, scene: SceneJournalScene): string;
}

export const DEFAULT_SCENE_JOURNAL_SCOPE: SceneJournalScope = {
  sceneKey(simulationId: number | undefined, scene: SceneJournalScene): string {
    const simulationKey = simulationId && Number.isFinite(simulationId) ? simulationId : 'local';
    const sceneKey = scene.id || `${scene.week}:${scene.index}`;
    return `${simulationKey}:${sceneKey}`;
  }
};

export interface SceneJournalClock {
  nowIso(): string;
}

export const SYSTEM_SCENE_JOURNAL_CLOCK: SceneJournalClock = {
  nowIso(): string {
    return new Date().toISOString();
  }
};

export interface SceneJournalPanelCopy {
  heading: string;
  scopeDescription: string;
  bookmarkLabel: string;
  noteAriaLabel: string;
  notePlaceholder: string;
  transcriptHeading: string;
  defaultActorName: string;
  defaultTone: string;
  consequencesHeading: string;
}

export const DEFAULT_SCENE_JOURNAL_PANEL_COPY: Readonly<SceneJournalPanelCopy> = {
  heading: 'Your memory',
  scopeDescription: 'Private to this browser while Play is in single-player mode.',
  bookmarkLabel: 'Bookmarked',
  noteAriaLabel: 'Note for this scene',
  notePlaceholder: 'What do you want to remember, question, or revisit?',
  transcriptHeading: 'What unfolds',
  defaultActorName: 'The world',
  defaultTone: 'observant',
  consequencesHeading: 'The world remembers'
};

export interface SceneJournalWorkflowCopy {
  bookmarkedNotice: string;
  unbookmarkedNotice: string;
  noteSavedNotice: string;
  noteClearedNotice: string;
}

export const DEFAULT_SCENE_JOURNAL_WORKFLOW_COPY: Readonly<SceneJournalWorkflowCopy> = {
  bookmarkedNotice: 'Saved to your story bookmarks.',
  unbookmarkedNotice: 'Removed from story bookmarks.',
  noteSavedNotice: 'Note saved locally.',
  noteClearedNotice: 'Note cleared.'
};
