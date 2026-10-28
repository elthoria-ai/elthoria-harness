package ai.elthoria.contracts.simulation;

/**
 * Versioned result of a travel mutation, including the refreshed status and affected journey.
 */
public record WorldTravelCommandResult(
        String schemaVersion,
        WorldTravelStatus status,
        WorldTravelPlan travel
) {
    public static final String SCHEMA_VERSION = "elthoria.world-travel-command-result.v1";

    public WorldTravelCommandResult {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }
}
