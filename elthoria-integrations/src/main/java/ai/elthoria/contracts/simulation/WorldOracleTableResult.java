package ai.elthoria.contracts.simulation;

import java.util.List;

/**
 * Versioned result returned after injecting or retuning an oracle table.
 */
public record WorldOracleTableResult(
        String schemaVersion,
        String tableId,
        String name,
        String source,
        String concept,
        Double magnitude,
        Double weight,
        String applyTo,
        List<String> domains,
        Integer entryCount,
        Integer chaosFactor
) {
    public static final String SCHEMA_VERSION = "elthoria.world-oracle-table-result.v1";

    public WorldOracleTableResult {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        domains = domains == null ? List.of() : List.copyOf(domains);
    }
}
