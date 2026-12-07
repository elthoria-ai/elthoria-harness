import { Observable } from 'rxjs';

import { SceneExperience } from './scene/scene-experience.model';
import { SceneStoryAdvanceState } from './scene-player-state-contracts.model';

export { SceneStoryAdvanceState } from './scene-player-state-contracts.model';

export interface SceneStoryAdvanceWorkflowContext {
  simulationId?: number;
  advancing: boolean;
}

export interface SceneStoryAdvanceWorkflowAdvancePort {
  readonly state$: Observable<SceneStoryAdvanceState>;
  readonly scenes$: Observable<SceneExperience[]>;
  destroy(): void;
}

export interface SceneStoryAdvanceWorkflowContinuationPort {
  continueStory(
    simulationId: number | undefined,
    advancing: boolean
  ): boolean;
}

export interface SceneStoryAdvanceWorkflowDependencies {
  advance: SceneStoryAdvanceWorkflowAdvancePort;
  continuation: SceneStoryAdvanceWorkflowContinuationPort;
}

/**
 * Framework-neutral composition boundary for the single-player story loop.
 *
 * Hosts provide the advance stream and continuation command so the player can
 * expose the same progression contract across Angular, desktop and embedded
 * runtimes.
 */
export class SceneStoryAdvanceWorkflowController {
  readonly state$: Observable<SceneStoryAdvanceState>;
  readonly scenes$: Observable<SceneExperience[]>;

  constructor(
    private readonly dependencies: SceneStoryAdvanceWorkflowDependencies
  ) {
    this.state$ = dependencies.advance.state$;
    this.scenes$ = dependencies.advance.scenes$;
  }

  continueStory(context: SceneStoryAdvanceWorkflowContext): void {
    this.dependencies.continuation.continueStory(
      context.simulationId,
      context.advancing
    );
  }

  destroy(): void {
    this.dependencies.advance.destroy();
  }
}