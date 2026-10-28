package ai.elthoria.contracts.simulation;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Versioned, transport-neutral request for a live-chaos fate check.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldOracleFateCheckCommand(
        String schemaVersion,
        String question,
        String odds,
        @JsonAlias("log_as_canon") Boolean logAsCanon
) {
    public static final String SCHEMA_VERSION = "elthoria.world-oracle-fate-check.v1";

    public WorldOracleFateCheckCommand {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }
}
