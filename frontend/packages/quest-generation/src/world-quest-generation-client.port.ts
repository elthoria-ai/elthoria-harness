import { Observable } from 'rxjs';

import {
  WorldQuestHook,
  WorldQuestMaterializationInput,
  WorldQuestMaterializationResult
} from './world-quest-generation.model';

export interface WorldQuestGenerationClientPort {
  generateHooks(simulationId: number, count?: number): Observable<WorldQuestHook[]>;
  materializeHook(
    simulationId: number,
    hook: WorldQuestMaterializationInput
  ): Observable<WorldQuestMaterializationResult>;
}
