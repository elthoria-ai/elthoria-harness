package dev.elthoria.worldsim.latestweek;

import ai.elthoria.contracts.simulation.WorldSimulationLatestWeek;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.latestweek.WorldSimulationLatestWeekProjector;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WorldSimulationLatestWeekProjectorTest {

    @Test
    void readsOneLatestRowAndBoundsThePresentationPayload() {
        List<String> worldChanges = new ArrayList<>(List.of(
                "Bridge opened", "Market moved", "Guard doubled", "Should be hidden"));
        List<String> deadlines = new ArrayList<>(List.of(
                "The envoy arrives", "The debt comes due", "Should be hidden"));
        WeekResult latest = WeekResult.builder()
                .week(4)
                .title("The Accord Moves")
                .majorEvents(List.of(
                        event("incident.1", "First"),
                        event("incident.2", "Second"),
                        event("incident.3", "Third"),
                        event("incident.4", "Should be hidden")))
                .worldChanges(worldChanges)
                .deadlineChanges(deadlines)
                .build();

        WorldSimulationLatestWeek result =
                WorldSimulationLatestWeekProjector.project(7L, latest);

        assertEquals(WorldSimulationLatestWeek.SCHEMA_VERSION, result.schemaVersion());
        assertEquals(7L, result.simulationId());
        assertEquals(4, result.week());
        assertEquals("The Accord Moves", result.title());
        assertEquals(List.of("First", "Second", "Third"), result.majorEvents().stream()
                .map(WorldSimulationLatestWeek.VisibleEvent::summary)
                .toList());
        assertEquals(List.of("Bridge opened", "Market moved", "Guard doubled"),
                result.worldChanges());
        assertEquals(List.of("The envoy arrives", "The debt comes due"),
                result.deadlineChanges());
        worldChanges.set(0, "Mutated");
        assertEquals("Bridge opened", result.worldChanges().get(0));
        assertThrows(UnsupportedOperationException.class,
                () -> result.deadlineChanges().add("Late mutation"));

    }

    @Test
    void returnsAVersionedEmptyProjectionWhenNoWeekHasRun() {
        WorldSimulationLatestWeek result =
                WorldSimulationLatestWeekProjector.project(9L, null);

        assertEquals(WorldSimulationLatestWeek.SCHEMA_VERSION, result.schemaVersion());
        assertEquals(9L, result.simulationId());
        assertNull(result.week());
        assertNull(result.title());
        assertEquals(List.of(), result.majorEvents());
        assertEquals(List.of(), result.worldChanges());
        assertEquals(List.of(), result.deadlineChanges());
    }

    private static WeekResult.VisibleEvent event(String id, String summary) {
        return WeekResult.VisibleEvent.builder()
                .incidentId(id)
                .type("MACRO")
                .summary(summary)
                .hexCoordinate("1,2")
                .build();
    }
}
