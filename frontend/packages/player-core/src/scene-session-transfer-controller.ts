import { BehaviorSubject, Observable } from 'rxjs';

import { SceneJournalEntry } from '@elthoria/scene-journal';
import { SceneSessionExport } from './scene/scene-session-export.model';
import {
  SceneSessionImportState,
  SceneSessionTransferState
} from './scene-player-port-contracts.model';

export { SceneSessionTransferState } from './scene-player-port-contracts.model';

export interface SceneSessionParserPort {
  parseSessionJson(raw: string): SceneSessionExport;
}

export interface SceneSessionStatePort {
  applyImport(
    session: SceneSessionExport,
    currentSimulationId?: number,
    existingJournalEntries?: { [sceneKey: string]: SceneJournalEntry }
  ): SceneSessionImportState;
}

export interface SceneTextFileReaderPort {
  readText(file: Blob): Promise<string>;
}

/**
 * Framework-neutral session file/text transfer lifecycle.
 *
 * Parsing, state validation and file reading are ports so browser, desktop and
 * server hosts can provide their own implementations.
 */
export class SceneSessionTransferController {
  private state: SceneSessionTransferState = {
    importing: false,
    notice: undefined,
    session: undefined,
    importedState: undefined
  };
  private readonly stateSubject = new BehaviorSubject(this.state);

  readonly state$: Observable<SceneSessionTransferState> = this.stateSubject.asObservable();

  constructor(
    private readonly sceneSessionParser: SceneSessionParserPort,
    private readonly sceneSessionState: SceneSessionStatePort,
    private readonly textFileReader: SceneTextFileReaderPort
  ) {}

  get currentState(): SceneSessionTransferState {
    return this.state;
  }

  importFile(
    file: Blob,
    currentSimulationId?: number,
    existingJournalEntries: { [sceneKey: string]: SceneJournalEntry } = {}
  ): Promise<void> {
    this.beginImport();
    return this.textFileReader.readText(file).then(
      raw => this.importText(raw, currentSimulationId, existingJournalEntries),
      () => this.update({
        importing: false,
        notice: 'Unable to read that session file.',
        session: undefined,
        importedState: undefined
      })
    );
  }

  importText(
    raw: string,
    currentSimulationId?: number,
    existingJournalEntries: { [sceneKey: string]: SceneJournalEntry } = {}
  ): void {
    this.beginImport();

    try {
      const session = this.sceneSessionParser.parseSessionJson(raw);
      const importedState = this.sceneSessionState.applyImport(
        session,
        currentSimulationId,
        existingJournalEntries
      );
      this.update({
        importing: false,
        notice: undefined,
        session,
        importedState
      });
    } catch (error) {
      this.update({
        importing: false,
        notice: error instanceof Error
          ? error.message
          : 'Unable to import that session file.'
      });
    }
  }

  destroy(): void {
    this.stateSubject.complete();
  }

  private beginImport(): void {
    this.update({
      importing: true,
      notice: undefined,
      session: undefined,
      importedState: undefined
    });
  }

  private update(state: SceneSessionTransferState): void {
    this.state = state;
    this.stateSubject.next(state);
  }
}
