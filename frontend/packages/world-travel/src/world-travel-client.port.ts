import type { Observable } from 'rxjs';
import type {
  WorldTravelCancelResponse,
  WorldTravelPlanRequest,
  WorldTravelPlanResponse,
  WorldTravelStatusSnapshot
} from './world-travel.model';

export interface WorldTravelClientPort {
  status(simulationId: number): Observable<WorldTravelStatusSnapshot>;
  plan(simulationId: number, request: WorldTravelPlanRequest): Observable<WorldTravelPlanResponse>;
  cancel(simulationId: number): Observable<WorldTravelCancelResponse>;
}
