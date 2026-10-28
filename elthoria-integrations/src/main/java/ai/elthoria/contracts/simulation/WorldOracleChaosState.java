package ai.elthoria.contracts.simulation;

/**
 * Versioned result of a chaos-factor mutation.
 */
public record WorldOracleChaosState(
        String schemaVersion,
        int chaosFactor,
        boolean autoAdjustChaos
) {
    public static final String SCHEMA_VERSION = "elthoria.world-oracle-chaos-state.v1";

    public WorldOracleChaosState {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }
}
