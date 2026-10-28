package ai.elthoria.contracts.simulation;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Versioned, persistence-neutral reference to a campaign world simulation.
 *
 * <p>The contract exposes only stable lookup and display metadata so transport
 * and integration clients do not need the world-simulation entity model.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldSimulationReference(
        String schemaVersion,
        Long simulationId,
        Long gameId,
        String name,
        int currentWeek,
        String season,
        String status,
        boolean primary
) {
    public static final String SCHEMA_VERSION = "elthoria.world-simulation-reference.v1";

    public WorldSimulationReference {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }
}
