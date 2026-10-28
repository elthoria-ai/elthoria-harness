package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.engine.systems.GraphReasoningSystem;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.confidence.OpinionStore;
import ai.kompile.graph.reasoning.embedding.kge.StubKgeTripleScorer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForesightServiceTest {

    private final ForesightService service = new ForesightService();

    @Test
    void kgeBackfeedOpinionEnrichesEmergingTie() {
        ForesightService.ForecastCandidate candidate = new ForesightService.ForecastCandidate(
                "agent.a", "Agent A", "agent.b", "Agent B", "ALLIED_WITH", "relationship", 0.72);
        StubKgeTripleScorer scorer = StubKgeTripleScorer.builder()
                .withKnownEntity("agent.a")
                .withKnownEntity("agent.b")
                .withKnownRelation("relationship")
                .withScore("agent.a", "relationship", "agent.b", 0.72)
                .build();

        OpinionStore store = service.buildKgeBackfeedOpinions(scorer, List.of(candidate));
        WeekResult.EmergingTie tie = service.toEmergingTie(candidate, store);

        assertTrue(tie.isKgeBackfeed());
        assertEquals("relationship", tie.getKgeRelationType());
        assertEquals("agent.a|relationship|agent.b", tie.getKgeOpinionKey());
        assertEquals(ForesightService.KGE_BACKFEED_UNCERTAINTY, tie.getKgeUncertainty());
        assertTrue(tie.getKgeBelief() > 0.0);
        assertTrue(tie.getKgeExpectation() > 0.0);
        assertTrue(tie.getNote().contains("KGE backfeed belief="));
    }

    @Test
    void disabledBackfeedKeepsLegacyEmergingTieShape() {
        ForesightService.ForecastCandidate candidate = new ForesightService.ForecastCandidate(
                "agent.a", "Agent A", "agent.b", "Agent B", "TARGETS", "policy_target", 0.64);

        WeekResult.EmergingTie tie = service.toEmergingTie(candidate, null);

        assertFalse(tie.isKgeBackfeed());
        assertNull(tie.getKgeRelationType());
        assertNull(tie.getKgeOpinionKey());
        assertEquals(0.0, tie.getKgeBelief());
        assertEquals(1.0, tie.getKgeUncertainty());
        assertEquals("Latent-structure forecast; not yet an actual tie", tie.getNote());
    }

    @Test
    void realKgeTrainingHonorsCadenceAndRetrainsWithBackfeed() {
        WorldSimState state = tinyKgeWorld();
        state.getGameSettings().getGraphReasoning().setKgeCadenceWeeks(2);
        state.getGameSettings().getGraphReasoning().setKgeDim(4);
        state.getGameSettings().getGraphReasoning().setKgeEpochs(1);
        state.getGameSettings().getGraphReasoning().setKgeTopK(2);
        state.getGameSettings().getGraphReasoning().setKgeBackfeedEnabled(true);
        CountingGraphReasoningSystem graphSystem = new CountingGraphReasoningSystem();

        service.forecastEmergingTies(state, graphSystem);
        assertEquals(0, state.getLastKgeWeek());
        assertEquals(1, graphSystem.buildCount);
        assertFalse(state.getEmergingTies().isEmpty(), "real training should produce bounded candidates");
        assertTrue(state.getEmergingTies().stream().allMatch(WeekResult.EmergingTie::isKgeBackfeed));

        state.setWeek(1);
        service.forecastEmergingTies(state, graphSystem);
        assertEquals(0, state.getLastKgeWeek(), "week 1 is inside the two-week cadence");
        assertEquals(1, graphSystem.buildCount, "not-due week must not rebuild or retrain");

        state.setWeek(2);
        service.forecastEmergingTies(state, graphSystem);
        assertEquals(2, state.getLastKgeWeek());
        assertEquals(2, graphSystem.buildCount, "due week must rebuild and retrain the real model");
        assertFalse(state.getEmergingTies().isEmpty());
        assertTrue(state.getEmergingTies().stream().allMatch(WeekResult.EmergingTie::isKgeBackfeed));
    }

    @Test
    void failedKgeTrainingDoesNotConsumeCadenceSlot() {
        WorldSimState state = tinyKgeWorld();
        state.getGameSettings().getGraphReasoning().setKgeCadenceWeeks(2);

        service.forecastEmergingTies(state, new GraphReasoningSystem() {
            @Override
            public GraphReasoningSystem.Build buildGraph(WorldSimState ignored) {
                // Let the real RotatE learner reject an unusable graph; cadence must remain due.
                return new GraphReasoningSystem.Build();
            }
        });

        assertEquals(-1, state.getLastKgeWeek(), "failed training must remain due on the next attempt");
    }

    private WorldSimState tinyKgeWorld() {
        WorldSimState state = WorldSimState.builder()
                .runId("foresight-cadence-test")
                .seed("foresight-cadence-seed")
                .week(0)
                .build();
        for (String id : List.of("agent.a", "agent.b", "agent.c")) {
            state.getAgents().put(id, SimAgent.builder()
                    .id(id)
                    .name(id)
                    .tier(ActorTier.A)
                    .build());
        }
        state.getRelationships().computeIfAbsent("agent.a", ignored -> new java.util.LinkedHashMap<>())
                .put("agent.b", RelationshipVector.builder().trust(0.9).affinity(0.9).build());
        state.getRelationships().computeIfAbsent("agent.b", ignored -> new java.util.LinkedHashMap<>())
                .put("agent.c", RelationshipVector.builder().trust(0.8).affinity(0.8).build());
        return state;
    }

    private static final class CountingGraphReasoningSystem extends GraphReasoningSystem {
        private int buildCount;

        @Override
        public GraphReasoningSystem.Build buildGraph(WorldSimState state) {
            buildCount++;
            return super.buildGraph(state);
        }
    }
}
