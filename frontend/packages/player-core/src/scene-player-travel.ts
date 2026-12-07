import type { WorldTravelPlanRequest } from '@elthoria/world-travel';
import { ScenePlayerTravelWorkflowPort } from './scene-player-capability-ports.model';
import { ScenePlayerTravelPort } from './scene-player-core-ports.model';
import { ScenePlayerStateStorePort } from './scene-player-state-store';

export class ScenePlayerTravelService {
  constructor(
    private readonly workflow: ScenePlayerTravelWorkflowPort | undefined,
    private readonly stateStore: ScenePlayerStateStorePort
  ) {}

  createPort(): ScenePlayerTravelPort {
    return {
      refresh: () => this.withSimulation(simulationId => this.workflow?.load(simulationId)),
      plan: request => this.withSimulation(
        simulationId => this.workflow?.plan(simulationId, request)
      ),
      cancel: () => this.withSimulation(simulationId => this.workflow?.cancel(simulationId))
    };
  }

  private withSimulation(
    action: (simulationId: number) => boolean | undefined
  ): boolean {
    const simulationId = this.stateStore.snapshot.simulationId;
    if (!this.workflow || simulationId === undefined) {
      return false;
    }
    return action(simulationId) ?? false;
  }
}
