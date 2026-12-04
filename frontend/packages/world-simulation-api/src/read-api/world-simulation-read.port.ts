import type { Observable } from 'rxjs';
import type { WorldSimulationLatestWeek } from '../contracts/world-simulation-latest-week.model';
import type { WorldOverviewTravel, WorldSimulationOverview } from '../contracts/world-overview.model';
import type { WorldSimSummary } from '../contracts/world-simulation-session-contract.model';
import type { WorldTravelPlan, WorldTravelStep } from '@elthoria/world-travel';

export type WorldSimulationReadTravelStep = Omit<WorldTravelStep, 'metadata'>;
export type WorldSimulationReadTravelPlan = Omit<WorldTravelPlan, 'route' | 'notes'> & {
  readonly route: readonly WorldSimulationReadTravelStep[] | null;
  readonly notes: readonly string[] | null;
};
export type WorldSimulationReadOverviewTravel = Omit<WorldOverviewTravel, 'activeTravel'> & {
  readonly activeTravel: WorldSimulationReadTravelPlan | null;
};
export type WorldSimulationReadOverview = Omit<WorldSimulationOverview, 'travel'> & {
  readonly travel: WorldSimulationReadOverviewTravel;
};
export interface WorldSimulationReadPort {
  list(gameId: number): Observable<readonly WorldSimSummary[]>;
  summary(simulationId: number): Observable<WorldSimSummary>;
  overview(simulationId: number): Observable<WorldSimulationReadOverview>;
  latestWeek(simulationId: number): Observable<WorldSimulationLatestWeek | null>;
}
export interface WorldSimulationSessionReadSource {
  list(gameId: number): Observable<readonly WorldSimSummary[]>;
  summary(simulationId: number): Observable<WorldSimSummary>;
  latestWeek(simulationId: number): Observable<WorldSimulationLatestWeek | null>;
}
export interface WorldSimulationOverviewReadSource {
  read(simulationId: number): Observable<WorldSimulationOverview>;
}
