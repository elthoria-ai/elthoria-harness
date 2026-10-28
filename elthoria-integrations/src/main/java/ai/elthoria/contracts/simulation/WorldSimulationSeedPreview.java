package ai.elthoria.contracts.simulation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Versioned, provider-neutral preview of campaign material available to seed a world.
 */
public record WorldSimulationSeedPreview(
        String schemaVersion,
        Long gameId,
        int campaignFactionCount,
        int campaignRegionCount,
        int campaignPointOfInterestCount,
        int registeredNpcAgentCount,
        int loreEntityCount,
        Map<String, Integer> loreEntitiesByType,
        int loreRelationCount,
        List<String> loreEntityNames
) {
    public static final String SCHEMA_VERSION = "elthoria.world-simulation-seed-preview.v1";

    public WorldSimulationSeedPreview {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        campaignFactionCount = Math.max(0, campaignFactionCount);
        campaignRegionCount = Math.max(0, campaignRegionCount);
        campaignPointOfInterestCount = Math.max(0, campaignPointOfInterestCount);
        registeredNpcAgentCount = Math.max(0, registeredNpcAgentCount);
        loreEntityCount = Math.max(0, loreEntityCount);
        loreRelationCount = Math.max(0, loreRelationCount);
        loreEntitiesByType = loreEntitiesByType == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(loreEntitiesByType));
        loreEntityNames = loreEntityNames == null ? List.of() : List.copyOf(loreEntityNames);
    }
}
