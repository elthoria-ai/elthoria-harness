import {
  ScenePlayerSessionDependencies,
  ScenePlayerSessionImportContext
} from './scene-player-capability-dependencies.model';
import {
  SceneSessionRestoreResult,
  SceneSessionTransferState
} from './scene-player-port-contracts.model';
import { ScenePlayerSessionPort } from './scene-player-ports.model';
import { ScenePlayerStateStorePort } from './scene-player-state-store';

export class ScenePlayerSessionService {
  constructor(
    private readonly dependencies: ScenePlayerSessionDependencies,
    private readonly stateStore: ScenePlayerStateStorePort
  ) {}

  createPort(): ScenePlayerSessionPort {
    const workflow = this.dependencies.sessionImportWorkflowController;
    return {
      state$: workflow.state$,
      importFile: file => workflow.importFile(file, this.context()),
      importText: raw => workflow.importText(raw, this.context()),
      restore: () => this.restore()
    };
  }

  handleImport(state: SceneSessionTransferState): void {
    this.stateStore.patch({ importNotice: state.notice });
    const restored = this.restore();
    if (!restored || !state.session) {
      return;
    }
    this.stateStore.patch({
      importedMediaAssets: restored.importedMediaAssets,
      mediaAssets: restored.mediaAssets,
      sceneEventsCursor: restored.sceneEventCursor,
      importNotice: `Imported local state from ${state.session.scenes.length} scene${state.session.scenes.length === 1 ? '' : 's'}.`
    });
  }

  private restore(): SceneSessionRestoreResult | undefined {
    const workflow = this.dependencies.sessionImportWorkflowController;
    const state = workflow.currentState;
    if (!state.session || !state.importedState) {
      return undefined;
    }
    return workflow.restore(state, this.context());
  }

  private context(): ScenePlayerSessionImportContext {
    const state = this.stateStore.snapshot;
    return {
      simulationId: state.simulationId,
      generatedMediaAssets: state.generatedMediaAssets,
      scenes: state.scenes,
      currentScene: state.scene,
      journalEntries: state.journalEntries
    };
  }
}