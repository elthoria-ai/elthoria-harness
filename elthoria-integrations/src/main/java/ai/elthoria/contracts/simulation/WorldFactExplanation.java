package ai.elthoria.contracts.simulation;

import java.util.List;

/**
 * Versioned, provider-neutral explanation of why the living world believes a fact.
 *
 * <p>The recursive derivation is bounded by the simulation's configured confidence decay and
 * attribution floor, rather than by a fixed hop count.</p>
 */
public record WorldFactExplanation(
        String schemaVersion,
        Long simulationId,
        String atomKey,
        String title,
        Double value,
        Double confidence,
        String rule,
        boolean observedLeaf,
        List<DerivationNode> children,
        ReasoningTrace reasoningTrace,
        String reasoningTraceContext,
        List<TraceGap> traceGaps,
        List<String> verificationQuestions
) {
    public static final String SCHEMA_VERSION = "elthoria.world-fact-explanation.v1";

    public WorldFactExplanation {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        children = immutable(children);
        traceGaps = immutable(traceGaps);
        verificationQuestions = immutable(verificationQuestions);
    }

    public record DerivationNode(
            String atomKey,
            String title,
            Double value,
            Double confidence,
            String rule,
            boolean observedLeaf,
            List<DerivationNode> children
    ) {
        public DerivationNode {
            children = immutable(children);
        }
    }

    public record ReasoningTrace(
            int size,
            int depth,
            String conclusion,
            ReasoningStep tree,
            List<String> leaves,
            List<AttributionStep> attributionIndex
    ) {
        public ReasoningTrace {
            leaves = immutable(leaves);
            attributionIndex = immutable(attributionIndex);
        }
    }

    public record ReasoningStep(
            String kind,
            String conclusion,
            String operation,
            double confidence,
            String source,
            List<ReasoningStep> premises
    ) {
        public ReasoningStep {
            premises = immutable(premises);
        }
    }

    public record AttributionStep(
            String stepId,
            String kind,
            String conclusion,
            String operation,
            double confidence,
            String source
    ) {}

    public record TraceGap(
            String gapType,
            String severity,
            String question,
            String reason,
            List<String> relatedStepIds
    ) {
        public TraceGap {
            relatedStepIds = immutable(relatedStepIds);
        }
    }

    private static <T> List<T> immutable(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }
}
