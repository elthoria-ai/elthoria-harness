package ai.elthoria.contracts.simulation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Versioned, player-visible travel status for Play, transports, and external integrations.
 */
public record WorldTravelStatus(
        String schemaVersion,
        Long simulationId,
        Long mapEntityId,
        String currentRegionId,
        String currentRegionName,
        String currentHexCoordinate,
        String currentSettlementId,
        String currentSettlementName,
        Map<String, Object> currentHexMapAttributes,
        WorldTravelPlan activeTravel,
        List<WorldTravelPlan> travelHistory
) {
    public static final String SCHEMA_VERSION = "elthoria.world-travel-status.v1";

    public WorldTravelStatus {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        currentHexMapAttributes = currentHexMapAttributes == null
                || currentHexMapAttributes.isEmpty()
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(currentHexMapAttributes));
        travelHistory = travelHistory == null ? List.of() : List.copyOf(travelHistory);
    }
}
