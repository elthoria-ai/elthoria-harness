export interface SceneStoryContinuationAdvancePort {
  advance(simulationId: number): void;
}

export interface SceneStoryContinuationSelectionPort {
  beginStoryAdvance(): void;
}

/**
 * Framework-neutral command boundary for continuing a single-player story.
 *
 * The selection and advance ports let hosts preserve the same guard and
 * transition semantics while choosing their own player framework and transport.
 */
export class SceneStoryContinuationController {
  constructor(
    private readonly advancePort: SceneStoryContinuationAdvancePort,
    private readonly selectionPort: SceneStoryContinuationSelectionPort
  ) {}

  continueStory(
    simulationId: number | undefined,
    advancing: boolean
  ): boolean {
    if (simulationId === undefined || advancing) {
      return false;
    }

    this.selectionPort.beginStoryAdvance();
    this.advancePort.advance(simulationId);
    return true;
  }
}