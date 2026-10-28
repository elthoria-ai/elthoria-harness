package ai.elthoria.worldsim.contracts;

import ai.elthoria.contracts.simulation.WorldTravelPlan;
import ai.elthoria.worldsim.model.TravelPlan;
import ai.elthoria.worldsim.model.TravelStep;

import java.util.List;

/**
 * Projects persisted engine travel models into the provider-neutral player contract.
 */
public final class WorldTravelPlanProjector {

    private WorldTravelPlanProjector() {
    }

    public static WorldTravelPlan project(TravelPlan travel) {
        if (travel == null) {
            return null;
        }
        List<WorldTravelPlan.WorldTravelStep> route = travel.getRoute() == null
                ? List.of()
                : travel.getRoute().stream()
                        .map(WorldTravelPlanProjector::project)
                        .toList();
        return new WorldTravelPlan(
                travel.getId(),
                travel.getStatus() == null ? null : travel.getStatus().name(),
                travel.getOriginHex(),
                travel.getDestinationHex(),
                travel.getOriginRegionId(),
                travel.getDestinationRegionId(),
                travel.getOriginSettlementId(),
                travel.getDestinationSettlementId(),
                travel.getCurrentHex(),
                travel.getCurrentStepIndex(),
                travel.getProgressCost(),
                travel.getTotalCost(),
                travel.getRemainingCost(),
                travel.getWeeklyTravelBudget(),
                travel.getRisk(),
                travel.getDifficulty(),
                travel.getEncounterRate(),
                travel.getStartedWeek(),
                travel.getEtaWeek(),
                travel.getCompletedWeek(),
                route,
                travel.getNotes()
        );
    }

    private static WorldTravelPlan.WorldTravelStep project(TravelStep step) {
        return new WorldTravelPlan.WorldTravelStep(
                step.getFromHex(),
                step.getToHex(),
                step.getTerrain(),
                step.getCost(),
                step.getDifficulty(),
                step.getConnectionId(),
                step.getConnectionType(),
                step.getCondition(),
                step.getEncounterRate(),
                step.getRegionId(),
                step.getSettlementId(),
                step.getMetadata()
        );
    }
}
