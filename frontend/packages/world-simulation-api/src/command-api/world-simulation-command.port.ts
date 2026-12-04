import type { Observable } from 'rxjs';
import type {
  WorldSimulationAdvanceCommand, WorldSimulationAdvanceInput, WorldSimulationAdvanceResult,
  WorldSimulationCommandSummary, WorldSimulationCreateCommand, WorldSimulationCreateInput,
  WorldSimulationDeleteResult, WorldSimulationSetPrimaryCommand, WorldSimulationSetPrimaryInput
} from './world-simulation-command-api.model';

export interface WorldSimulationCommandPort {
  create(gameId: number, input: WorldSimulationCreateInput): Observable<WorldSimulationCommandSummary>;
  advance(simulationId: number, input: WorldSimulationAdvanceInput): Observable<WorldSimulationAdvanceResult>;
  setPrimary(simulationId: number, input: WorldSimulationSetPrimaryInput): Observable<WorldSimulationCommandSummary>;
  delete(simulationId: number): Observable<WorldSimulationDeleteResult>;
}
export interface WorldSimulationCommandSource {
  create(gameId: number, command: WorldSimulationCreateCommand): Observable<WorldSimulationCommandSummary>;
  advance(simulationId: number, command: WorldSimulationAdvanceCommand): Observable<WorldSimulationAdvanceResult>;
  setPrimary(simulationId: number, command: WorldSimulationSetPrimaryCommand): Observable<WorldSimulationCommandSummary>;
  delete(simulationId: number): Observable<WorldSimulationDeleteResult>;
}
