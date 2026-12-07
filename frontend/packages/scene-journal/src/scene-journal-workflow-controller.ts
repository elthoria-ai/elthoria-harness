import { Observable } from 'rxjs';

import {
  DEFAULT_SCENE_JOURNAL_WORKFLOW_COPY,
  SceneJournalWorkflowCopy
} from './scene-journal-capability';
import { SceneJournalController } from './scene-journal-controller';
import {
  SceneJournalControllerState,
  SceneJournalEntry,
  SceneJournalScene
} from './scene-journal.model';

export class SceneJournalWorkflowController {
  readonly state$: Observable<SceneJournalControllerState> =
    this.sceneJournalController.state$;

  constructor(
    private readonly sceneJournalController: SceneJournalController,
    private readonly copy: Readonly<SceneJournalWorkflowCopy> =
      DEFAULT_SCENE_JOURNAL_WORKFLOW_COPY
  ) {}

  toggleBookmark(
    scene: SceneJournalScene,
    simulationId: number | undefined
  ): string {
    this.ensureSimulation(simulationId);
    this.sceneJournalController.toggleBookmark(scene);
    return this.sceneJournalController.currentState.journalEntry?.bookmarked
      ? this.copy.bookmarkedNotice
      : this.copy.unbookmarkedNotice;
  }

  saveNote(
    scene: SceneJournalScene,
    note: string,
    simulationId: number | undefined
  ): string {
    this.ensureSimulation(simulationId);
    this.sceneJournalController.saveNote(scene, note);
    return note.trim() ? this.copy.noteSavedNotice : this.copy.noteClearedNotice;
  }

  journalFor(
    scene: SceneJournalScene,
    simulationId: number | undefined
  ): SceneJournalEntry {
    this.ensureSimulation(simulationId);
    return this.sceneJournalController.journalFor(scene);
  }

  destroy(): void {
    this.sceneJournalController.destroy();
  }

  private ensureSimulation(simulationId: number | undefined): void {
    if (
      simulationId !== undefined &&
      this.sceneJournalController.currentState.simulationId !== simulationId
    ) {
      this.sceneJournalController.setSimulation(simulationId);
    }
  }
}
