package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationChronology;

/**
 * Read-only application boundary for reusable world-history and timeline clients.
 */
public interface WorldSimulationChronologyPort {

    int DEFAULT_EVENT_LIMIT = 100;
    int MAX_EVENT_LIMIT = 500;

    WorldSimulationChronology read(Long simulationId, int eventLimit);

    default WorldSimulationChronology read(Long simulationId) {
        return read(simulationId, DEFAULT_EVENT_LIMIT);
    }
}
