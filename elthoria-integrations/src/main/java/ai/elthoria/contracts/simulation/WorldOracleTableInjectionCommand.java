package ai.elthoria.contracts.simulation;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Versioned command for snapshotting a Mythic, custom, or inline table into the oracle.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldOracleTableInjectionCommand(
        String schemaVersion,
        String source,
        String name,
        String concept,
        Double magnitude,
        Double weight,
        String applyTo,
        List<String> domains,
        List<Entry> entries
) {
    public static final String SCHEMA_VERSION = "elthoria.world-oracle-table-injection.v1";

    public WorldOracleTableInjectionCommand {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        domains = domains == null ? List.of() : List.copyOf(domains);
        entries = entries == null ? List.of() : List.copyOf(entries);
    }

    public record Entry(String value, Integer weight) {
    }
}
