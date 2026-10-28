package ai.elthoria.contracts.simulation;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

/**
 * Versioned deterministic collection of story possibilities for one simulation snapshot.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({
        "schemaVersion", "candidateSetId", "simulationId", "simulationRunId", "week",
        "basisToken", "candidates"
})
public record WorldNarrativeCandidateSet(
        String schemaVersion,
        String candidateSetId,
        Long simulationId,
        String simulationRunId,
        int week,
        String basisToken,
        List<WorldNarrativeCandidate> candidates
) {
    public static final String SCHEMA_VERSION = "elthoria.world-narrative-candidate-set.v1";

    public WorldNarrativeCandidateSet {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        if (candidateSetId == null || candidateSetId.isBlank()) {
            throw new IllegalArgumentException("candidateSetId must not be blank");
        }
        if (basisToken == null || basisToken.isBlank()) {
            throw new IllegalArgumentException("basisToken must not be blank");
        }
        candidates = candidates == null ? List.of() : List.copyOf(candidates);
    }
}
