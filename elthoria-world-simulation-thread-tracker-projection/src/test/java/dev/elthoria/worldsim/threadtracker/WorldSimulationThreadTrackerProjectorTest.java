package dev.elthoria.worldsim.threadtracker;

import ai.elthoria.contracts.simulation.RuleWeightVersionHistory;
import ai.elthoria.contracts.simulation.WorldSimulationThreadTracker;
import ai.elthoria.worldsim.model.ObjectiveLedgerState;
import ai.elthoria.worldsim.model.QuestStorySignal;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.threadtracker.WorldSimulationThreadTrackerInput;
import ai.elthoria.worldsim.threadtracker.WorldSimulationThreadTrackerProjector;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationThreadTrackerProjectorTest {

    @Test
    void projectsThreadsSignalsObjectivesConnectionsAndLearning() {
        QuestStorySignal signal = QuestStorySignal.builder()
                .id("signal.crossing")
                .kind(QuestStorySignal.Kind.Clue)
                .threadId(12L)
                .questId("quest.12")
                .title("Smoke follows the caravan")
                .description("A second ash-marked wagon vanished.")
                .pressure(0.82)
                .urgency(0.78)
                .visibility(0.7)
                .week(8)
                .tags(List.of("crossing", "caravan"))
                .build();
        ObjectiveLedgerState.ObjectiveFlagship flagship =
                ObjectiveLedgerState.ObjectiveFlagship.builder()
                        .id("objective.pass")
                        .label("Hold the pass")
                        .summary("Keep the crossing open.")
                        .status("Active")
                        .progress(0.55)
                        .risk(0.42)
                        .build();
        ObjectiveLedgerState ledger = ObjectiveLedgerState.builder()
                .flagshipObjective(flagship)
                .generatedWeek(8)
                .lastOutcomeTier("PartialSuccess")
                .build();
        WeekResult.EmergingTie tie = WeekResult.EmergingTie.builder()
                .fromId("agent.scout")
                .fromLabel("The Scout")
                .toId("agent.warden")
                .toLabel("The Warden")
                .relationType("BETRAYS")
                .plausibility(0.81)
                .kgeBackfeed(true)
                .kgeRelationType("Betrays")
                .kgeBelief(0.72)
                .kgeUncertainty(0.18)
                .kgeExpectation(0.63)
                .note("The scout concealed the second trail.")
                .build();
        WeekResult latest = WeekResult.builder()
                .week(8)
                .title("Ash at the crossing")
                .questStorySignals(List.of(signal))
                .objectiveLedger(ledger)
                .emergingTies(List.of(tie))
                .build();

        WorldSimulationThreadTracker result = WorldSimulationThreadTrackerProjector.project(
                new WorldSimulationThreadTrackerInput(
                        7L,
                        3L,
                        "Emberfall",
                        4,
                        latest,
                        new RuleWeightVersionHistory(
                                null,
                                "world-sim-7",
                                List.of(0, 1, 2),
                                2,
                                Map.of("trustSpreadWeight", 1.25)),
                        List.of(
                                new WorldSimulationThreadTrackerInput.CampaignThread(
                                        10L, "Resolved crossing", "done", "resolved"),
                                new WorldSimulationThreadTrackerInput.CampaignThread(
                                        12L, "Ash at the crossing", "open", "ongoing")
                        )));

        assertEquals(WorldSimulationThreadTracker.SCHEMA_VERSION, result.schemaVersion());
        assertEquals(3L, result.gameId());
        assertEquals(8, result.week());
        assertEquals(1, result.summary().activeThreadCount());
        assertEquals("Ash at the crossing", result.campaignThreads().get(0).title());
        assertEquals("urgent", result.narrativeSignals().get(0).status());
        assertEquals("Hold the pass", result.objectives().flagship().label());
        assertEquals("suspicion", result.emergingConnections().get(0).feedbackKind());
        assertEquals("Trust carries information", result.learningProfile().weights().get(0).label());
        assertTrue(result.learningProfile().revert().enabled());
    }

    @Test
    void returnsAnEmptyVersionedWorkspaceForMissingInput() {
        WorldSimulationThreadTracker result =
                WorldSimulationThreadTrackerProjector.project(null);

        assertEquals(WorldSimulationThreadTracker.SCHEMA_VERSION, result.schemaVersion());
        assertEquals(0, result.week());
        assertTrue(result.campaignThreads().isEmpty());
        assertTrue(result.narrativeSignals().isEmpty());
        assertTrue(result.emergingConnections().isEmpty());
        assertTrue(result.learningProfile().weights().isEmpty());
    }
}
