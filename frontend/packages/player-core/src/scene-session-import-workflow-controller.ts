import { Observable } from 'rxjs';

import { SceneExperience } from './scene/scene-experience.model';
import { SceneJournalEntry } from '@elthoria/scene-journal';
import {
  SceneSessionRestoreContext,
  SceneSessionRestoreResult,
  SceneSessionTransferState
} from './scene-player-port-contracts.model';

export interface SceneSessionImportWorkflowContext extends SceneSessionRestoreContext {
  scenes: SceneExperience[];
  currentScene?: SceneExperience;
  journalEntries: Record<string, SceneJournalEntry>;
}

export interface SceneSessionImportTransferPort {
  readonly state$: Observable<SceneSessionTransferState>;
  readonly currentState: SceneSessionTransferState;
  importFile(
    file: Blob,
    currentSimulationId?: number,
    existingJournalEntries?: Record<string, SceneJournalEntry>
  ): Promise<void>;
  importText(
    raw: string,
    currentSimulationId?: number,
    existingJournalEntries?: Record<string, SceneJournalEntry>
  ): void;
  destroy(): void;
}

export interface SceneSessionImportRestorePort {
  restore(
    importedState: NonNullable<SceneSessionTransferState['importedState']>,
    scenes: SceneExperience[],
    currentScene: SceneExperience | undefined,
    context: SceneSessionRestoreContext
  ): SceneSessionRestoreResult;
}

export interface SceneSessionImportWorkflowDependencies {
  transfer: SceneSessionImportTransferPort;
  restore: SceneSessionImportRestorePort;
}

export interface SceneSessionImportWorkflowPort {
  readonly state$: Observable<SceneSessionTransferState>;
  readonly currentState: SceneSessionTransferState;
  importFile(
    file: Blob,
    context: SceneSessionImportWorkflowContext
  ): Promise<void>;
  importText(
    raw: string,
    context: SceneSessionImportWorkflowContext
  ): void;
  restore(
    state: SceneSessionTransferState,
    context: SceneSessionImportWorkflowContext
  ): SceneSessionRestoreResult | undefined;
}

/**
 * Framework-neutral session import workflow.
 *
 * File acquisition remains a host concern; after a Blob or text payload is
 * supplied, this controller coordinates transfer state and playback restoration.
 */
export class SceneSessionImportWorkflowController implements SceneSessionImportWorkflowPort {
  readonly state$: Observable<SceneSessionTransferState>;

  constructor(
    private readonly dependencies: SceneSessionImportWorkflowDependencies
  ) {
    this.state$ = dependencies.transfer.state$;
  }

  get currentState(): SceneSessionTransferState {
    return this.dependencies.transfer.currentState;
  }

  importFile(
    file: Blob,
    context: SceneSessionImportWorkflowContext
  ): Promise<void> {
    return this.dependencies.transfer.importFile(
      file,
      context.simulationId,
      context.journalEntries
    );
  }

  importText(
    raw: string,
    context: SceneSessionImportWorkflowContext
  ): void {
    this.dependencies.transfer.importText(
      raw,
      context.simulationId,
      context.journalEntries
    );
  }

  restore(
    state: SceneSessionTransferState,
    context: SceneSessionImportWorkflowContext
  ): SceneSessionRestoreResult | undefined {
    if (!state.session || !state.importedState) {
      return undefined;
    }
    return this.dependencies.restore.restore(
      state.importedState,
      context.scenes,
      context.currentScene,
      context
    );
  }

  destroy(): void {
    this.dependencies.transfer.destroy();
  }
}
