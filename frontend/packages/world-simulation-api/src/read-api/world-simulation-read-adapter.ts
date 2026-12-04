import { map } from 'rxjs/operators';
import type { WorldSimulationOverview } from '../contracts/world-overview.model';
import type {
  WorldSimulationOverviewReadSource, WorldSimulationReadOverview, WorldSimulationReadPort,
  WorldSimulationReadTravelPlan, WorldSimulationSessionReadSource
} from './world-simulation-read.port';

export class WorldSimulationReadAdapter implements WorldSimulationReadPort {
  readonly #sessions: WorldSimulationSessionReadSource;
  readonly #overviews: WorldSimulationOverviewReadSource;
  constructor(sessions: WorldSimulationSessionReadSource, overviews: WorldSimulationOverviewReadSource) {
    this.#sessions = sessions; this.#overviews = overviews;
  }
  list(gameId: number) { return this.#sessions.list(gameId); }
  summary(simulationId: number) { return this.#sessions.summary(simulationId); }
  overview(simulationId: number) { return this.#overviews.read(simulationId).pipe(map(toWorldSimulationReadOverview)); }
  latestWeek(simulationId: number) { return this.#sessions.latestWeek(simulationId); }
}

function toWorldSimulationReadOverview(overview: WorldSimulationOverview): WorldSimulationReadOverview {
  return {
    schemaVersion: overview.schemaVersion, simulationId: overview.simulationId, name: overview.name,
    week: overview.week, season: overview.season,
    realm: overview.realm ? { ...overview.realm } : null,
    macro: { ...overview.macro }, partyReputation: overview.partyReputation,
    travel: {
      currentRegionId: overview.travel.currentRegionId, currentHexCoordinate: overview.travel.currentHexCoordinate,
      currentSettlementId: overview.travel.currentSettlementId,
      activeTravel: toWorldSimulationReadTravelPlan(overview.travel.activeTravel)
    },
    map: {
      mapEntityId: overview.map.mapEntityId, managedMapEntityIds: [...overview.map.managedMapEntityIds],
      regions: overview.map.regions.map(r => ({ ...r })), settlements: overview.map.settlements.map(s => ({ ...s }))
    },
    counts: { ...overview.counts },
    oracle: {
      chaosFactor: overview.oracle.chaosFactor, autoAdjustChaos: overview.oracle.autoAdjustChaos,
      activeConcepts: overview.oracle.activeConcepts.map(c => ({ ...c })),
      thisWeeksDecrees: [...overview.oracle.thisWeeksDecrees]
    },
    latestWeek: overview.latestWeek ? {
      title: overview.latestWeek.title, highlights: [...overview.latestWeek.highlights],
      terminalForecasts: overview.latestWeek.terminalForecasts.map(f => ({ ...f, drivers: [...f.drivers] })),
      worldHingesOn: overview.latestWeek.worldHingesOn
    } : null
  };
}

function toWorldSimulationReadTravelPlan(
  plan: WorldSimulationOverview['travel']['activeTravel']
): WorldSimulationReadTravelPlan | null {
  if (!plan) return null;
  return {
    id: plan.id, status: plan.status, originHex: plan.originHex, destinationHex: plan.destinationHex,
    originRegionId: plan.originRegionId, destinationRegionId: plan.destinationRegionId,
    originSettlementId: plan.originSettlementId, destinationSettlementId: plan.destinationSettlementId,
    currentHex: plan.currentHex, currentStepIndex: plan.currentStepIndex, progressCost: plan.progressCost,
    totalCost: plan.totalCost, remainingCost: plan.remainingCost, weeklyTravelBudget: plan.weeklyTravelBudget,
    risk: plan.risk, difficulty: plan.difficulty, encounterRate: plan.encounterRate,
    startedWeek: plan.startedWeek, etaWeek: plan.etaWeek, completedWeek: plan.completedWeek,
    route: plan.route?.map(step => ({
      fromHex: step.fromHex, toHex: step.toHex, terrain: step.terrain, cost: step.cost,
      difficulty: step.difficulty, connectionId: step.connectionId, connectionType: step.connectionType,
      condition: step.condition, encounterRate: step.encounterRate, regionId: step.regionId, settlementId: step.settlementId
    })) ?? null,
    notes: plan.notes ? [...plan.notes] : null
  };
}
