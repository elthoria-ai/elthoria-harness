package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import ai.kompile.graph.reasoning.learning.FileWeightStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleWeightLearningServiceTest {

    @TempDir
    Path tempDir;

    @Test
    @SuppressWarnings("unchecked")
    void feedbackUsesPslLearnerWithDeterministicGuardrails() {
        RuleWeightLearningService service = new RuleWeightLearningService(new FileWeightStore(tempDir));
        WorldSimState state = WorldSimState.builder().seed("rule_weight_learning").build();
        GameSettings.GraphReasoning graph = state.getGameSettings().getGraphReasoning();
        double fearBefore = graph.getFearSpreadWeight();
        double suspicionBefore = graph.getSuspicionFromSecretWeight();
        double skepticBefore = graph.getSkepticPriorWeight();

        int version = service.applyFeedback(77L, state, List.of(
                Map.of("kind", "fear", "plausible", true),
                Map.of("kind", "suspicion", "plausible", false)));

        assertEquals(1, version);
        assertTrue(graph.getFearSpreadWeight() > fearBefore);
        assertTrue(graph.getSuspicionFromSecretWeight() < suspicionBefore);
        assertTrue(graph.getSkepticPriorWeight() > skepticBefore);
        Map<String, Object> versions = service.describeVersions(77L);
        assertEquals(1, versions.get("latestVersion"));
        Map<String, Double> latestWeights = (Map<String, Double>) versions.get("latestWeights");
        assertEquals(graph.getFearSpreadWeight(), latestWeights.get("fearSpreadWeight"), 1.0e-9);
        assertEquals(graph.getSuspicionFromSecretWeight(),
                latestWeights.get("suspicionFromSecretWeight"), 1.0e-9);
    }

    @Test
    void disabledLearningIsNoop() {
        RuleWeightLearningService service = new RuleWeightLearningService(new FileWeightStore(tempDir));
        WorldSimState state = WorldSimState.builder().seed("rule_weight_disabled").build();
        GameSettings.GraphReasoning graph = state.getGameSettings().getGraphReasoning();
        graph.setWeightLearningEnabled(false);
        double rumorBefore = graph.getRumorSpreadWeight();

        int version = service.applyFeedback(78L, state, List.of(
                Map.of("kind", "rumor", "plausible", false)));

        assertEquals(-1, version);
        assertEquals(rumorBefore, graph.getRumorSpreadWeight(), 1.0e-9);
    }
}
