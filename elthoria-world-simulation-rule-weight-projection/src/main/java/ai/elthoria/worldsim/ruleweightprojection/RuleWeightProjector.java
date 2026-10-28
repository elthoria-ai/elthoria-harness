package ai.elthoria.worldsim.ruleweightprojection;

import ai.elthoria.contracts.simulation.RuleWeightFeedbackResult;
import ai.elthoria.contracts.simulation.RuleWeightFeedbackSignal;
import ai.elthoria.contracts.simulation.RuleWeightVersionHistory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RuleWeightProjector {

    private RuleWeightProjector() {
    }

    public static List<Map<String, Object>> legacyLabels(List<RuleWeightFeedbackSignal> feedback) {
        if (feedback == null) {
            return null;
        }
        return feedback.stream().map(signal -> {
            Map<String, Object> label = new LinkedHashMap<>();
            label.put("kind", signal.kind());
            label.put("plausible", signal.plausible());
            return label;
        }).toList();
    }

    public static RuleWeightFeedbackResult feedbackResult(Long simulationId, int version) {
        return new RuleWeightFeedbackResult(null, simulationId, version);
    }

    public static RuleWeightVersionHistory history(Map<String, Object> description) {
        Map<String, Object> value = description == null ? Map.of() : description;
        return new RuleWeightVersionHistory(
                null,
                String.valueOf(value.get("programId")),
                integerList(value.get("versions")),
                integer(value.get("latestVersion")),
                weightMap(value.get("latestWeights")));
    }

    public static Map<String, Double> weights(Map<String, Double> values) {
        if (values == null) {
            return Map.of();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    private static List<Integer> integerList(Object value) {
        if (!(value instanceof Iterable<?> values)) {
            return List.of();
        }
        List<Integer> result = new ArrayList<>();
        for (Object item : values) {
            Integer number = integer(item);
            if (number != null) {
                result.add(number);
            }
        }
        return List.copyOf(result);
    }

    private static Integer integer(Object value) {
        return value instanceof Number number ? number.intValue() : null;
    }

    private static Map<String, Double> weightMap(Object value) {
        if (!(value instanceof Map<?, ?> values)) {
            return Map.of();
        }
        Map<String, Double> result = new LinkedHashMap<>();
        values.forEach((key, weight) -> {
            if (weight instanceof Number number) {
                result.put(String.valueOf(key), number.doubleValue());
            }
        });
        return result;
    }
}
