package ai.elthoria.contracts.simulation;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Versioned command for changing the oracle's live chaos configuration.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldOracleChaosCommand(
        String schemaVersion,
        Integer level,
        @JsonAlias("auto_adjust") Boolean autoAdjust
) {
    public static final String SCHEMA_VERSION = "elthoria.world-oracle-chaos-command.v1";

    public WorldOracleChaosCommand {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }
}
