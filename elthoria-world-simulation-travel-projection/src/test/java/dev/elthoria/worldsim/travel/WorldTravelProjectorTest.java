package dev.elthoria.worldsim.travel;

import ai.elthoria.contracts.simulation.WorldTravelCommandResult;
import ai.elthoria.contracts.simulation.WorldTravelPlan;
import ai.elthoria.contracts.simulation.WorldTravelPlanCommand;
import ai.elthoria.contracts.simulation.WorldTravelStatus;
import ai.elthoria.worldsim.model.TravelPlan;
import ai.elthoria.worldsim.travel.WorldTravelProjectionInput;
import ai.elthoria.worldsim.travel.WorldTravelProjector;
import ai.elthoria.worldsim.model.TravelStep;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WorldTravelProjectorTest {

    @Test
    void projectsStatusAndAffectedJourney() {
        TravelPlan travel = travel(TravelPlan.Status.IN_PROGRESS);
        WorldTravelStatus status = WorldTravelProjector.status(new WorldTravelProjectionInput(Map.of(
                "simulationId", 7L,
                "mapEntityId", 42L,
                "currentRegionId", "region.north",
                "currentHexMapAttributes", Map.of("weather", "rain"),
                "activeTravel", travel,
                "travelHistory", List.of(travel)), "plannedTravel"));

        assertEquals(7L, status.simulationId());
        assertEquals(42L, status.mapEntityId());
        assertEquals("IN_PROGRESS", status.activeTravel().status());
        assertEquals("2,3", status.activeTravel().route().get(0).toHex());
        assertEquals("rain", status.currentHexMapAttributes().get("weather"));
        assertEquals(1, status.travelHistory().size());

        TravelPlan planned = travel(TravelPlan.Status.PLANNED);
        WorldTravelCommandResult result = WorldTravelProjector.commandResult(
                new WorldTravelProjectionInput(Map.of("simulationId", 7L, "plannedTravel", planned), "plannedTravel"));
        assertEquals("PLANNED", result.travel().status());
        assertEquals(7L, result.status().simulationId());
    }

    @Test
    void preservesLegacyRequestFieldNamesAndNullSafety() {
        WorldTravelPlanCommand command = new WorldTravelPlanCommand(
                null, "1,2", "settlement.origin", "2,3", "settlement.destination",
                "region.south", "South Gate", 40.0, false);

        Map<String, Object> request = WorldTravelProjector.legacyRequest(command);
        assertEquals("1,2", request.get("originHex"));
        assertEquals("settlement.origin", request.get("originSettlementId"));
        assertEquals("2,3", request.get("destinationHex"));
        assertEquals(40.0, request.get("weeklyTravelBudget"));
        assertEquals(false, request.get("start"));
        assertEquals(Map.of(), WorldTravelProjector.legacyRequest(null));
        assertNull(WorldTravelProjector.commandResult(null).travel());
    }

    private TravelPlan travel(TravelPlan.Status status) {
        return TravelPlan.builder()
                .id("travel.4.1")
                .status(status)
                .originHex("1,2")
                .destinationHex("2,3")
                .originRegionId("region.north")
                .destinationRegionId("region.south")
                .currentHex("1,2")
                .currentStepIndex(0)
                .progressCost(8.0)
                .totalCost(24.0)
                .remainingCost(16.0)
                .weeklyTravelBudget(12.0)
                .risk(0.25)
                .difficulty(0.4)
                .encounterRate(0.25)
                .startedWeek(4)
                .etaWeek(6)
                .route(List.of(TravelStep.builder()
                        .fromHex("1,2")
                        .toHex("2,3")
                        .terrain("road")
                        .cost(24.0)
                        .metadata(Map.of("road", "king's way"))
                        .build()))
                .notes(List.of("Route planned"))
                .build();
    }
}
