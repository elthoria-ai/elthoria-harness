package dev.elthoria.worldsim.ruleweightprojection;

import ai.elthoria.contracts.simulation.RuleWeightFeedbackResult;
import ai.elthoria.contracts.simulation.RuleWeightFeedbackSignal;
import ai.elthoria.contracts.simulation.RuleWeightVersionHistory;
import ai.elthoria.worldsim.ruleweightprojection.RuleWeightProjector;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RuleWeightProjectorTest {

    @Test
    void normalizesFeedbackHistoryAndWeights() {
        List<Map<String, Object>> labels = RuleWeightProjector.legacyLabels(
                List.of(new RuleWeightFeedbackSignal("rumor", true)));
        assertEquals("rumor", labels.get(0).get("kind"));
        assertEquals(true, labels.get(0).get("plausible"));

        RuleWeightVersionHistory history = RuleWeightProjector.history(Map.of(
                "programId", "program-1",
                "versions", List.of(1, 2),
                "latestVersion", 2,
                "latestWeights", Map.of("rumor", 0.7)));
        assertEquals("program-1", history.programId());
        assertEquals(List.of(1, 2), history.versions());
        assertEquals(0.7, history.latestWeights().get("rumor"));
    }

    @Test
    void constructsStableResultAndHandlesAbsentFeedback() {
        RuleWeightFeedbackResult result = RuleWeightProjector.feedbackResult(9L, 4);
        assertEquals(RuleWeightFeedbackResult.SCHEMA_VERSION, result.schemaVersion());
        assertEquals(9L, result.simulationId());
        assertEquals(4, result.version());
        assertEquals(null, RuleWeightProjector.legacyLabels(null));
        assertEquals(Map.of(), RuleWeightProjector.weights(null));
    }
}
