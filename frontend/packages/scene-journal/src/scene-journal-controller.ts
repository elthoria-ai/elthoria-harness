import { BehaviorSubject, Observable } from 'rxjs';

import {
  SceneJournalControllerState,
  SceneJournalEntries,
  SceneJournalEntry,
  SceneJournalMutation,
  SceneJournalScene
} from './scene-journal.model';
import { SceneJournalStatePort } from './scene-journal-state';

export class SceneJournalController {
  private state: SceneJournalControllerState = {
    journalEntries: {}
  };
  private readonly stateSubject = new BehaviorSubject(this.state);
  private destroyed = false;

  readonly state$: Observable<SceneJournalControllerState> =
    this.stateSubject.asObservable();

  constructor(private readonly journalState: SceneJournalStatePort) {}

  get currentState(): SceneJournalControllerState {
    return this.state;
  }

  setSimulation(simulationId: number): void {
    if (this.destroyed) {
      return;
    }
    this.update({
      simulationId,
      journalEntries: {},
      journalEntry: undefined
    });
  }

  replaceEntries(journalEntries: SceneJournalEntries): void {
    this.update({
      ...this.state,
      journalEntries: Object.fromEntries(
        Object.entries(journalEntries).map(([key, entry]) => [key, { ...entry }])
      )
    });
  }

  refreshEntries(scenes: readonly SceneJournalScene[]): void {
    this.update({
      ...this.state,
      journalEntries: this.journalState.refreshEntries(
        this.state.simulationId,
        scenes,
        this.state.journalEntries
      )
    });
  }

  setActive(scene?: SceneJournalScene): void {
    this.update({
      ...this.state,
      journalEntry: scene
        ? this.journalState.entryFor(
            this.state.simulationId,
            scene,
            this.state.journalEntries
          )
        : undefined
    });
  }

  journalFor(scene: SceneJournalScene): SceneJournalEntry {
    return this.journalState.entryFor(
      this.state.simulationId,
      scene,
      this.state.journalEntries
    );
  }

  toggleBookmark(scene: SceneJournalScene): void {
    this.updateMutation(
      this.journalState.toggleBookmark(
        this.state.simulationId,
        scene,
        this.state.journalEntries
      )
    );
  }

  saveNote(scene: SceneJournalScene, note: string): void {
    this.updateMutation(
      this.journalState.saveNote(
        this.state.simulationId,
        scene,
        note,
        this.state.journalEntries
      )
    );
  }

  destroy(): void {
    if (this.destroyed) {
      return;
    }
    this.destroyed = true;
    this.stateSubject.complete();
  }

  private updateMutation(mutation: SceneJournalMutation): void {
    this.update({
      ...this.state,
      journalEntries: mutation.entries,
      journalEntry: mutation.entry
    });
  }

  private update(state: SceneJournalControllerState): void {
    if (this.destroyed) {
      return;
    }
    this.state = state;
    this.stateSubject.next(state);
  }
}
