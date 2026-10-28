package ai.elthoria.contracts.simulation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Versioned, provider-neutral catalog of entities available to world-authoring clients.
 *
 * <p>The catalog exposes only stable identifiers and display names. Mutable simulation
 * internals remain behind the read port.</p>
 */
public record WorldEntityCatalog(
        String schemaVersion,
        Long simulationId,
        Map<String, List<Entry>> entitiesByKind,
        Map<String, Integer> countsByKind
) {
    public static final String SCHEMA_VERSION = "elthoria.world-entity-catalog.v1";

    public WorldEntityCatalog {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        entitiesByKind = immutableEntries(entitiesByKind);
        countsByKind = countsByKind == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(countsByKind));
    }

    private static Map<String, List<Entry>> immutableEntries(
            Map<String, List<Entry>> source
    ) {
        if (source == null || source.isEmpty()) {
            return Map.of();
        }
        Map<String, List<Entry>> copy = new LinkedHashMap<>();
        source.forEach((kind, entries) ->
                copy.put(kind, entries == null ? List.of() : List.copyOf(entries)));
        return Collections.unmodifiableMap(copy);
    }

    public record Entry(String id, String name) {
    }
}
