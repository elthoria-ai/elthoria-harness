package ai.elthoria.memory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Normalized rows returned by a conjunctive campaign-memory query. */
public record CampaignMemoryBindings(
        List<Binding> bindings,
        boolean truncated,
        Map<String, Object> raw) {

    public CampaignMemoryBindings {
        bindings = bindings == null
                ? List.of()
                : Collections.unmodifiableList(new ArrayList<>(bindings));
        raw = raw == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(raw));
    }

    public boolean available() {
        return !Boolean.FALSE.equals(raw.get("available")) && !raw.containsKey("error");
    }

    public static CampaignMemoryBindings unavailable(String reason) {
        return new CampaignMemoryBindings(
                List.of(),
                false,
                Map.of("available", false, "error", reason == null ? "Unavailable" : reason));
    }

    public static CampaignMemoryBindings from(Map<String, Object> response) {
        if (response == null) {
            return unavailable("No response");
        }
        List<Binding> rows = new ArrayList<>();
        Object bindingsValue = response.get("bindings");
        if (bindingsValue instanceof Iterable<?> values) {
            for (Object value : values) {
                if (!(value instanceof Map<?, ?> row)) {
                    continue;
                }
                Map<String, String> variables = stringMap(row.get("variables"));
                double confidence = row.get("confidence") instanceof Number number
                        ? number.doubleValue()
                        : 0.0;
                rows.add(new Binding(variables, confidence));
            }
        }
        return new CampaignMemoryBindings(rows, Boolean.TRUE.equals(response.get("truncated")), response);
    }

    private static Map<String, String> stringMap(Object value) {
        if (!(value instanceof Map<?, ?> map)) {
            return Map.of();
        }
        Map<String, String> converted = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                converted.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
            }
        }
        return converted;
    }

    /** One variable binding row and its weakest-link confidence. */
    public record Binding(Map<String, String> variables, double confidence) {
        public Binding {
            variables = variables == null
                    ? Map.of()
                    : Collections.unmodifiableMap(new LinkedHashMap<>(variables));
        }
    }
}
