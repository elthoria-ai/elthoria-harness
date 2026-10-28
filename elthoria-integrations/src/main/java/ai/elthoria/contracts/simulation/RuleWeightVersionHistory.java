package ai.elthoria.contracts.simulation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Versioned, provider-neutral view of learned simulation rule weights.
 */
public record RuleWeightVersionHistory(
        String schemaVersion,
        String programId,
        List<Integer> versions,
        Integer latestVersion,
        Map<String, Double> latestWeights
) {
    public static final String SCHEMA_VERSION =
            "elthoria.rule-weight-version-history.v1";

    public RuleWeightVersionHistory {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        versions = versions == null ? List.of() : List.copyOf(versions);
        latestWeights = latestWeights == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(latestWeights));
    }
}
