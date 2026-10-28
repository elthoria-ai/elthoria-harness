package ai.elthoria.worldsim.reporting;

import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WorldSimulationReportingTest {

    @Test
    void mapsPlayerReportAndPreservesNestedChoices() {
        WeekResult result = WeekResult.builder()
                .week(4)
                .title("A hard-won week")
                .worldChanges(List.of("The border closes"))
                .gameplayChoices(List.of(WeekResult.GameplayChoice.builder()
                        .id("choice-1")
                        .label("Warn the envoy")
                        .importanceScore(0.8)
                        .build()))
                .oracle(WeekResult.OracleSummary.builder()
                        .enabled(true)
                        .chaosFactor(6)
                        .events(List.of(WeekResult.OracleEventView.builder()
                                .id("oracle-1")
                                .entry("A bell tolls")
                                .build()))
                        .build())
                .build();

        var report = WorldSimulationReportMapper.toReport(result);

        assertEquals(4, report.week());
        assertEquals("A hard-won week", report.title());
        assertEquals(List.of("The border closes"), report.worldChanges());
        assertEquals("Warn the envoy", report.gameplayChoices().get(0).label());
        assertEquals("A bell tolls", report.oracle().events().get(0).entry());
    }

    @Test
    void projectsChronologyWithSortedWeeksAndBoundedLedger() {
        WorldSimState state = WorldSimState.builder()
                .week(7)
                .eventLedger(List.of(
                        SimEvent.builder().id("old").week(1).type(SimEvent.Type.MACRO_EVENT)
                                .payload(Map.of("n", 1)).build(),
                        SimEvent.builder().id("new").week(7).type(SimEvent.Type.PARTY_ACTION)
                                .payload(Map.of("n", 2)).build()))
                .build();
        WeekResult later = WeekResult.builder().week(5).title("later").build();
        WeekResult earlier = WeekResult.builder().week(2).title("earlier").build();

        var chronology = WorldSimulationChronologyProjector.project(
                42L, List.of(later, earlier), state, 1);

        assertEquals(7, chronology.currentWeek());
        assertEquals(List.of(2, 5), chronology.weeks().stream()
                .map(report -> report.week()).toList());
        assertEquals(2, chronology.totalEventCount());
        assertEquals(List.of("new"), chronology.recentEvents().stream()
                .map(event -> event.id()).toList());
    }

    @Test
    void acceptsNullInputsWithoutHostState() {
        var chronology = WorldSimulationChronologyProjector.project(9L, null, null, 0);
        assertEquals(9L, chronology.simulationId());
        assertEquals(0, chronology.currentWeek());
        assertNull(WorldSimulationReportMapper.toReport(null));
    }
}
