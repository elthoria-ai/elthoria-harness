package dev.elthoria.worldsim.factexplanation;

import ai.elthoria.contracts.simulation.WorldFactExplanation;
import ai.elthoria.worldsim.factexplanation.WorldFactExplanationInput;
import ai.elthoria.worldsim.factexplanation.WorldFactExplanationProjector;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldFactExplanationProjectorTest {

    @Test
    void projectsNestedDerivationAndReasoningGaps() {
        WorldFactExplanation result = WorldFactExplanationProjector.project(
                new WorldFactExplanationInput(7L, Map.of(
                        "atomKey", "Trusts(mara,party)",
                        "title", "Mara trusts the party",
                        "value", 1.0,
                        "confidence", 0.84,
                        "rule", "earned_trust",
                        "children", List.of(Map.of(
                                "atomKey", "Helped(party,mara)",
                                "title", "The party helped Mara",
                                "observedLeaf", true)),
                        "reasoningTrace", Map.of(
                                "size", 2,
                                "depth", 2,
                                "conclusion", "Trusts(mara,party)",
                                "tree", Map.of(
                                        "kind", "RULE",
                                        "conclusion", "Trusts(mara,party)",
                                        "operation", "earned_trust",
                                        "confidence", 0.84,
                                        "premises", List.of()),
                                "leaves", List.of("Helped(party,mara)"),
                                "attributionIndex", List.of()),
                        "reasoningTraceContext", "The party helped Mara.",
                        "traceGaps", List.of(Map.of(
                                "gapType", "SOURCE",
                                "severity", "MEDIUM",
                                "question", "Who observed the help?",
                                "reason", "The source is implicit.",
                                "relatedStepIds", List.of("step-1"))),
                        "verificationQuestions", List.of("Who observed the help?"))));

        assertEquals(WorldFactExplanation.SCHEMA_VERSION, result.schemaVersion());
        assertEquals(7L, result.simulationId());
        assertEquals("Helped(party,mara)", result.children().get(0).atomKey());
        assertTrue(result.children().get(0).observedLeaf());
        assertEquals(2, result.reasoningTrace().depth());
        assertEquals("Who observed the help?", result.traceGaps().get(0).question());
    }

    @Test
    void handlesMissingPayloadAsAnEmptyStableContract() {
        WorldFactExplanation result = WorldFactExplanationProjector.project(null);

        assertEquals(WorldFactExplanation.SCHEMA_VERSION, result.schemaVersion());
        assertEquals(0, result.children().size());
        assertEquals(0, result.reasoningTrace() == null ? 0 : result.reasoningTrace().size());
    }
}
