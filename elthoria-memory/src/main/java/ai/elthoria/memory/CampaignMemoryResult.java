package ai.elthoria.memory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Structured retrieval result that preserves graph entities, relationships, and citations.
 */
public record CampaignMemoryResult(
        String answer,
        String context,
        long durationMs,
        List<Map<String, Object>> entities,
        List<Map<String, Object>> relationships,
        List<Map<String, Object>> communities,
        List<String> sourceChunks,
        List<Map<String, Object>> sourceChunkRefs,
        Map<String, Object> raw) {

    public CampaignMemoryResult {
        entities = immutableMaps(entities);
        relationships = immutableMaps(relationships);
        communities = immutableMaps(communities);
        sourceChunks = sourceChunks == null
                ? List.of()
                : Collections.unmodifiableList(new ArrayList<>(sourceChunks));
        sourceChunkRefs = immutableMaps(sourceChunkRefs);
        raw = raw == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(raw));
    }

    public boolean available() {
        return !Boolean.FALSE.equals(raw.get("available"))
                && !raw.containsKey("error");
    }

    public static CampaignMemoryResult from(Map<String, Object> response) {
        if (response == null) {
            return new CampaignMemoryResult("", "", 0, List.of(), List.of(), List.of(),
                    List.of(), List.of(), Map.of("available", false, "error", "No response"));
        }
        String answer = stringValue(response.get("answer"));
        String context = stringValue(response.get("context"));
        long durationMs = numberValue(response.get("durationMs"));
        return new CampaignMemoryResult(
                answer,
                context,
                durationMs,
                mapList(response.get("entities")),
                mapList(response.get("relationships")),
                mapList(response.get("communities")),
                stringList(response.get("sourceChunks")),
                mapList(response.get("sourceChunkRefs")),
                response);
    }

    private static List<Map<String, Object>> immutableMaps(List<Map<String, Object>> values) {
        if (values == null) {
            return List.of();
        }
        List<Map<String, Object>> copy = new ArrayList<>();
        for (Map<String, Object> value : values) {
            copy.add(value == null
                    ? Map.of()
                    : Collections.unmodifiableMap(new LinkedHashMap<>(value)));
        }
        return Collections.unmodifiableList(copy);
    }

    private static List<Map<String, Object>> mapList(Object value) {
        if (!(value instanceof Iterable<?> values)) {
            return List.of();
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object item : values) {
            if (item instanceof Map<?, ?> map) {
                Map<String, Object> converted = new LinkedHashMap<>();
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    if (entry.getKey() != null) {
                        converted.put(String.valueOf(entry.getKey()), entry.getValue());
                    }
                }
                result.add(converted);
            }
        }
        return result;
    }

    private static List<String> stringList(Object value) {
        if (!(value instanceof Iterable<?> values)) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (Object item : values) {
            if (item != null) {
                result.add(String.valueOf(item));
            }
        }
        return result;
    }

    private static String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static long numberValue(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }
}
