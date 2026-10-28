package ai.elthoria.worldsim.seedpreview;

import ai.elthoria.contracts.simulation.WorldSimulationSeedPreview;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Normalizes legacy campaign seed metadata into the provider-neutral seed-preview contract.
 */
public final class WorldSimulationSeedPreviewProjector {

    private WorldSimulationSeedPreviewProjector() {
    }

    public static WorldSimulationSeedPreview project(Long gameId, Map<String, Object> legacy) {
        Map<String, Object> values = legacy == null ? Map.of() : legacy;
        return new WorldSimulationSeedPreview(
                null,
                gameId,
                count(values, "campaignFactions"),
                count(values, "campaignRegions"),
                count(values, "campaignPois"),
                count(values, "registeredNpcAgents"),
                count(values, "loreEntityCount"),
                counts(values.get("loreEntitiesByType")),
                count(values, "loreRelationCount"),
                names(values.get("loreEntityNames"))
        );
    }

    private static int count(Map<String, Object> values, String key) {
        Object value = values.get(key);
        return value instanceof Number number ? Math.max(0, number.intValue()) : 0;
    }

    private static Map<String, Integer> counts(Object value) {
        if (!(value instanceof Map<?, ?> source)) {
            return Map.of();
        }
        Map<String, Integer> result = new LinkedHashMap<>();
        source.forEach((key, count) -> {
            if (key != null && count instanceof Number number) {
                result.put(String.valueOf(key), Math.max(0, number.intValue()));
            }
        });
        return result;
    }

    private static List<String> names(Object value) {
        if (!(value instanceof List<?> source)) {
            return List.of();
        }
        return source.stream()
                .filter(item -> item != null)
                .map(String::valueOf)
                .toList();
    }
}
