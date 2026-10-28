package dev.elthoria.worldsim.advanceprojection;

import ai.elthoria.contracts.simulation.WorldSimulationAdvanceCommand;
import ai.elthoria.contracts.simulation.WorldSimulationAdvanceResult;
import ai.elthoria.worldsim.advanceprojection.WorldSimulationAdvanceProjector;
import ai.elthoria.worldsim.dto.AdvanceWeekRequest;
import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.model.WeekResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorldSimulationAdvanceProjectorTest {

    @Test
    void mapsNeutralCommandToLegacyRequest() {
        WorldSimulationAdvanceCommand command = new WorldSimulationAdvanceCommand(
                null,
                new WorldSimulationAdvanceCommand.PartyActionInput(
                        "GatherInformation", "npc.7", 0.8, "Follow the trail",
                        "choice.2", "Ask around", "investigate",
                        List.of("event.1"), List.of("pressure.1"),
                        List.of("situation.1"), List.of("quiet")),
                2,
                "MCP");

        AdvanceWeekRequest request = WorldSimulationAdvanceProjector.request(command);

        assertEquals(2, request.getWeeks());
        assertEquals("MCP", request.getSource());
        assertEquals(PartyAction.ActionId.GatherInformation, request.getPartyAction().getActionId());
        assertEquals(List.of("event.1"), request.getPartyAction().getSourceEventIds());
    }

    @Test
    void mapsLegacyWeeksToStableResultAndAppliesDefaults() {
        WorldSimulationAdvanceResult result = WorldSimulationAdvanceProjector.result(
                9L, 4, List.of(WeekResult.builder().week(4).title("The bell tower burns").build()));

        assertEquals(WorldSimulationAdvanceResult.SCHEMA_VERSION, result.schemaVersion());
        assertEquals(9L, result.simulationId());
        assertEquals(4, result.fromWeek());
        assertEquals(5, result.toWeek());
        assertEquals("The bell tower burns", result.weeks().get(0).title());

        AdvanceWeekRequest request = WorldSimulationAdvanceProjector.request(null);
        assertEquals(1, request.getWeeks());
        assertEquals(PartyAction.ActionId.WaitAndObserve, request.getPartyAction().getActionId());
    }
}
