package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationThreadTracker;

/**
 * Provider-neutral read boundary for the world-simulation story-thread workspace.
 */
public interface WorldSimulationThreadTrackerPort {

    WorldSimulationThreadTracker read(Long simulationId);
}
