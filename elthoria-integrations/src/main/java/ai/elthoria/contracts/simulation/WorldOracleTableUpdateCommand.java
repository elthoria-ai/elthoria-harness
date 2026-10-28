package ai.elthoria.contracts.simulation;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Versioned partial update for an injected oracle table.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldOracleTableUpdateCommand(
        String schemaVersion,
        String concept,
        Double magnitude,
        Double weight,
        String applyTo,
        List<String> domains
) {
    public static final String SCHEMA_VERSION = "elthoria.world-oracle-table-update.v1";

    public WorldOracleTableUpdateCommand {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        domains = domains == null ? null : List.copyOf(domains);
    }
}
