package ai.elthoria.worldsim.factexplanation;

import ai.elthoria.contracts.simulation.WorldFactExplanation;

import java.util.List;
import java.util.Map;

public final class WorldFactExplanationProjector {

    private WorldFactExplanationProjector() {
    }

    public static WorldFactExplanation project(WorldFactExplanationInput input) {
        WorldFactExplanationInput source = input == null
                ? new WorldFactExplanationInput(null, Map.of())
                : input;
        Map<String, Object> payload = source.payload();
        WorldFactExplanation.DerivationNode root = derivation(payload);
        return new WorldFactExplanation(
                null,
                source.simulationId(),
                root.atomKey(),
                root.title(),
                root.value(),
                root.confidence(),
                root.rule(),
                root.observedLeaf(),
                root.children(),
                trace(payload.get("reasoningTrace")),
                text(payload.get("reasoningTraceContext")),
                list(payload.get("traceGaps"), WorldFactExplanationProjector::gap),
                strings(payload.get("verificationQuestions")));
    }

    private static WorldFactExplanation.DerivationNode derivation(Object value) {
        Map<?, ?> node = map(value);
        return new WorldFactExplanation.DerivationNode(
                text(node.get("atomKey")),
                text(node.get("title")),
                number(node.get("value")),
                number(node.get("confidence")),
                text(node.get("rule")),
                bool(node.get("observedLeaf")),
                list(node.get("children"), WorldFactExplanationProjector::derivation));
    }

    private static WorldFactExplanation.ReasoningTrace trace(Object value) {
        Map<?, ?> trace = map(value);
        if (trace.isEmpty()) {
            return null;
        }
        return new WorldFactExplanation.ReasoningTrace(
                integer(trace.get("size")),
                integer(trace.get("depth")),
                text(trace.get("conclusion")),
                step(trace.get("tree")),
                strings(trace.get("leaves")),
                list(trace.get("attributionIndex"), WorldFactExplanationProjector::attribution));
    }

    private static WorldFactExplanation.ReasoningStep step(Object value) {
        Map<?, ?> step = map(value);
        if (step.isEmpty()) {
            return null;
        }
        return new WorldFactExplanation.ReasoningStep(
                text(step.get("kind")),
                text(step.get("conclusion")),
                text(step.get("operation")),
                primitive(step.get("confidence")),
                text(step.get("source")),
                list(step.get("premises"), WorldFactExplanationProjector::step));
    }

    private static WorldFactExplanation.AttributionStep attribution(Object value) {
        Map<?, ?> step = map(value);
        return new WorldFactExplanation.AttributionStep(
                text(step.get("stepId")),
                text(step.get("kind")),
                text(step.get("conclusion")),
                text(step.get("operation")),
                primitive(step.get("confidence")),
                text(step.get("source")));
    }

    private static WorldFactExplanation.TraceGap gap(Object value) {
        Map<?, ?> gap = map(value);
        return new WorldFactExplanation.TraceGap(
                text(gap.get("gapType")),
                text(gap.get("severity")),
                text(gap.get("question")),
                text(gap.get("reason")),
                strings(gap.get("relatedStepIds")));
    }

    private static Map<?, ?> map(Object value) {
        return value instanceof Map<?, ?> result ? result : Map.of();
    }

    private static <T> List<T> list(Object value, java.util.function.Function<Object, T> mapper) {
        if (!(value instanceof List<?> values)) {
            return List.of();
        }
        return values.stream().map(mapper).toList();
    }

    private static List<String> strings(Object value) {
        return list(value, WorldFactExplanationProjector::text).stream()
                .filter(item -> item != null && !item.isBlank())
                .toList();
    }

    private static String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static Double number(Object value) {
        return value instanceof Number number ? number.doubleValue() : null;
    }

    private static double primitive(Object value) {
        Double number = number(value);
        return number == null ? 0.0 : number;
    }

    private static int integer(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private static boolean bool(Object value) {
        return value instanceof Boolean flag && flag;
    }
}
