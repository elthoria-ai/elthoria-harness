package ai.elthoria.contracts.simulation;

/**
 * Versioned outcome of a world-entity create, update, or remove command.
 */
public record WorldEntityMutationResult(
        String schemaVersion,
        String entityId,
        Operation operation
) {
    public static final String SCHEMA_VERSION = "elthoria.world-entity-mutation-result.v1";

    public enum Operation {
        CREATED,
        UPDATED,
        REMOVED
    }

    public WorldEntityMutationResult {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }
}
