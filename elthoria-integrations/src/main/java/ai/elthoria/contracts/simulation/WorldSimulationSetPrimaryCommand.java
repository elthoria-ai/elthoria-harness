package ai.elthoria.contracts.simulation;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Versioned, transport-neutral command for selecting a campaign's primary world.
 */
public record WorldSimulationSetPrimaryCommand(
        String schemaVersion,
        boolean primary
) {
    public static final String SCHEMA_VERSION =
            "elthoria.world-simulation-set-primary.v1";

    @JsonCreator
    public static WorldSimulationSetPrimaryCommand fromJson(
            @JsonProperty("schemaVersion") String schemaVersion,
            @JsonProperty("primary") Boolean primary
    ) {
        if (schemaVersion == null || schemaVersion.isBlank()) {
            throw new IllegalArgumentException(
                    "World-simulation set-primary command requires schemaVersion.");
        }
        if (primary == null) {
            throw new IllegalArgumentException(
                    "World-simulation set-primary command requires primary.");
        }
        return new WorldSimulationSetPrimaryCommand(schemaVersion, primary);
    }

    public WorldSimulationSetPrimaryCommand {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }
}
