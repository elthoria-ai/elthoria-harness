package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.model.WorldFact;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TruthMaintenanceServiceTest {

    private final TruthMaintenanceService service = new TruthMaintenanceService();

    @Test
    @SuppressWarnings("unchecked")
    void explainIncludesReasoningTraceAndGapAnalysis() {
        WorldSimState state = WorldSimState.builder().seed("trace_seed").week(4).build();
        state.getWorldFacts().add(WorldFact.builder()
                .atomKey("DerivedFact(agent.a)")
                .confidence(0.8)
                .supportingFactKeys(List.of("ObservedFact(agent.a)", "MissingFact(agent.b)"))
                .supportingRuleIds(List.of("test.rule"))
                .runId("trace_seed:4")
                .week(4)
                .build());
        state.getWorldFacts().add(WorldFact.builder()
                .atomKey("ObservedFact(agent.a)")
                .confidence(0.9)
                .observed(true)
                .week(4)
                .build());

        Map<String, Object> explanation = service.explain(state, "DerivedFact(agent.a)");

        assertEquals("DerivedFact(agent.a)", explanation.get("atomKey"));
        Map<String, Object> trace = (Map<String, Object>) explanation.get("reasoningTrace");
        assertNotNull(trace);
        assertEquals("DerivedFact(agent.a)", trace.get("conclusion"));
        assertTrue(((Number) trace.get("size")).intValue() >= 3);
        assertFalse(((String) explanation.get("reasoningTraceContext")).isBlank());
        List<Map<String, Object>> gaps = (List<Map<String, Object>>) explanation.get("traceGaps");
        assertFalse(gaps.isEmpty(), "missing support should surface as a trace gap");
        assertFalse(((List<String>) explanation.get("verificationQuestions")).isEmpty());
    }

    @Test
    void aConfidentChainIsTracedFurtherBackThanAShakyOne() {
        // Identical structure, different confidence: how far back the "Why?" goes is
        // decided by what survives the per-hop decay, not by a fixed number of rules.
        int deepConfident = deepest(service.explain(chainOfLength(8, 0.95), "fact.0"));
        int deepShaky = deepest(service.explain(chainOfLength(8, 0.4), "fact.0"));

        assertEquals(5, deepConfident);
        assertEquals(2, deepShaky);
    }

    @Test
    void aFainterDecayShortensEveryChainWithoutTouchingAnyDepth() {
        WorldSimState state = chainOfLength(8, 0.95);
        state.getGameSettings().getGraphReasoning().setPropagationHopDecay(0.3);

        assertEquals(2, deepest(service.explain(state, "fact.0")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void aCircularJustificationIsWalkedOnceAndDoesNotHang() {
        WorldSimState state = WorldSimState.builder().seed("cycle_seed").week(1).build();
        state.getWorldFacts().add(WorldFact.builder()
                .atomKey("fact.a").confidence(0.9)
                .supportingFactKeys(List.of("fact.b")).week(1).build());
        state.getWorldFacts().add(WorldFact.builder()
                .atomKey("fact.b").confidence(0.9)
                .supportingFactKeys(List.of("fact.a")).week(1).build());

        Map<String, Object> explanation = service.explain(state, "fact.a");

        assertEquals(2, deepest(explanation));
        Map<String, Object> viaB = ((List<Map<String, Object>>) explanation.get("children")).get(0);
        Map<String, Object> backToA = ((List<Map<String, Object>>) viaB.get("children")).get(0);
        assertEquals("fact.a", backToA.get("atomKey"));
        assertEquals(Boolean.TRUE, backToA.get("observedLeaf"));
    }

    // ------------------------------------------------------------------

    /** fact.0 is justified by fact.1, which is justified by fact.2, and so on. */
    private WorldSimState chainOfLength(int length, double confidence) {
        WorldSimState state = WorldSimState.builder().seed("chain_seed").week(1).build();
        for (int i = 0; i < length; i++) {
            state.getWorldFacts().add(WorldFact.builder()
                    .atomKey("fact." + i)
                    .confidence(confidence)
                    .supportingFactKeys(i + 1 < length ? List.of("fact." + (i + 1)) : List.of())
                    .supportingRuleIds(List.of("test.rule"))
                    .week(1)
                    .build());
        }
        return state;
    }

    /** Rules between the conclusion and the furthest premise the explanation still names. */
    @SuppressWarnings("unchecked")
    private int deepest(Map<String, Object> node) {
        List<Map<String, Object>> children = (List<Map<String, Object>>) node.get("children");
        if (children == null || children.isEmpty()) {
            return 0;
        }
        return 1 + children.stream().mapToInt(this::deepest).max().orElse(0);
    }
}
