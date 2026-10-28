package ai.elthoria.worldsim.model;

import java.util.List;

/** Internal candidate snapshot produced by the deterministic simulation engine. */
public record NarrativeCandidateSet(
        String candidateSetId,
        Long simulationId,
        String simulationRunId,
        int week,
        String basisToken,
        List<NarrativeCandidate> candidates
) {
    public NarrativeCandidateSet {
        if (candidateSetId == null || candidateSetId.isBlank()) {
            throw new IllegalArgumentException("candidateSetId must not be blank");
        }
        if (basisToken == null || basisToken.isBlank()) {
            throw new IllegalArgumentException("basisToken must not be blank");
        }
        candidates = candidates == null ? List.of() : List.copyOf(candidates);
    }
}
