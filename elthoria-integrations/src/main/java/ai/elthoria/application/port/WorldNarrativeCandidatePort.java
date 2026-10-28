package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldNarrativeCandidateSet;

/**
 * Read-only application boundary for deterministic world-story possibilities.
 */
public interface WorldNarrativeCandidatePort {

    WorldNarrativeCandidateSet candidates(Long simulationId, int limit);
}
