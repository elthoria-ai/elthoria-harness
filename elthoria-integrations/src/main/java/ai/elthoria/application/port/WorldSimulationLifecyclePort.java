package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationCreateCommand;
import ai.elthoria.contracts.simulation.WorldSimulationSummary;

/**
 * Application boundary for creating, selecting, and removing playable worlds.
 *
 * <p>REST, MCP, plugins, and future developer tooling share this lifecycle without
 * depending on the persistence-backed world-simulation service or its transport DTOs.</p>
 */
public interface WorldSimulationLifecyclePort {

    WorldSimulationSummary create(Long gameId, WorldSimulationCreateCommand command);

    void delete(Long simulationId);

    WorldSimulationSummary setPrimary(Long simulationId, boolean primary);
}
