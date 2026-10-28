package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationSummary;

import java.util.List;

/**
 * Read-only catalog boundary for discovering playable world simulations.
 */
public interface WorldSimulationCatalogPort {

    List<WorldSimulationSummary> listForGame(Long gameId);

    WorldSimulationSummary summary(Long simulationId);

    /**
     * Returns the primary running world, or the current running fallback when no primary is flagged.
     */
    WorldSimulationSummary primaryForGame(Long gameId);
}
