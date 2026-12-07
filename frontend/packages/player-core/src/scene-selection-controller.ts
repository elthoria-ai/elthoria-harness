import { BehaviorSubject, Observable } from 'rxjs';

import { SceneExperience } from './scene/scene-experience.model';
import { SceneSelectionControllerState } from './scene-player-state-contracts.model';

export { SceneSelectionControllerState } from './scene-player-state-contracts.model';

export interface SceneSelectionResolverPort {
  resolveInitialIndex(
    scenes: SceneExperience[],
    fragment: string | undefined,
    importedSceneKey: string | undefined,
    checkpointIndex: number
  ): number;
}

export interface SceneSelectionCheckpointPort {
  findIndex(simulationId: number, scenes: SceneExperience[]): number;
}

export interface SceneSelectionControllerDependencies {
  selection: SceneSelectionResolverPort;
  checkpoint: SceneSelectionCheckpointPort;
}

/**
 * Framework-neutral scene selection state and initial-index resolution.
 *
 * Fragment parsing and checkpoint persistence are supplied through ports so
 * hosts can reuse selection without Angular services or browser routing.
 */
export class SceneSelectionController {
  private state: SceneSelectionControllerState = {
    scenes: [],
    selectedSceneIndex: -1,
    restoreCheckpointOnLoad: true,
    restoreSelectionFromRoute: true
  };
  private readonly stateSubject = new BehaviorSubject(this.state);

  readonly state$: Observable<SceneSelectionControllerState> =
    this.stateSubject.asObservable();

  constructor(
    private readonly dependencies: SceneSelectionControllerDependencies
  ) {}

  get currentState(): SceneSelectionControllerState {
    return this.state;
  }

  setPendingSceneFragment(pendingSceneFragment?: string): void {
    this.update({
      ...this.state,
      pendingSceneFragment
    });
  }

  setPendingImportedSceneKey(pendingImportedSceneKey?: string): void {
    this.update({
      ...this.state,
      pendingImportedSceneKey
    });
  }

  prepareSimulation(): void {
    this.update({
      ...this.state,
      restoreCheckpointOnLoad: true,
      restoreSelectionFromRoute: true,
      pendingImportedSceneKey: undefined
    });
  }

  beginStoryAdvance(): void {
    this.update({
      ...this.state,
      restoreCheckpointOnLoad: false,
      restoreSelectionFromRoute: false,
      pendingSceneFragment: undefined
    });
  }

  setScenes(scenes: SceneExperience[], simulationId?: number): SceneExperience | undefined {
    const checkpointIndex =
      this.state.restoreCheckpointOnLoad && simulationId !== undefined
        ? this.dependencies.checkpoint.findIndex(simulationId, scenes)
        : -1;
    const selectedSceneIndex = this.dependencies.selection.resolveInitialIndex(
      scenes,
      this.state.restoreSelectionFromRoute ? this.state.pendingSceneFragment : undefined,
      this.state.pendingImportedSceneKey,
      checkpointIndex
    );
    const selectedScene = scenes.length ? scenes[selectedSceneIndex] : undefined;

    this.update({
      ...this.state,
      scenes,
      selectedSceneIndex,
      selectedScene,
      restoreCheckpointOnLoad: false,
      restoreSelectionFromRoute: false,
      pendingImportedSceneKey: undefined
    });
    return selectedScene;
  }

  select(index: number, scenes = this.state.scenes): SceneExperience | undefined {
    if (index < 0 || index >= scenes.length) {
      return undefined;
    }
    const selectedScene = scenes[index];
    this.update({
      ...this.state,
      scenes,
      selectedSceneIndex: index,
      selectedScene
    });
    return selectedScene;
  }

  destroy(): void {
    // Selection state is synchronous; this hook keeps controller lifecycle uniform.
  }

  private update(state: SceneSelectionControllerState): void {
    this.state = state;
    this.stateSubject.next(state);
  }
}