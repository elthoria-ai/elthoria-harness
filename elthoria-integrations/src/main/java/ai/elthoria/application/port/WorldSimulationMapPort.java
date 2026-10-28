package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationMapExportResult;

/**
 * Provider-neutral lifecycle boundary for persistent world-simulation map snapshots.
 */
public interface WorldSimulationMapPort {

    WorldSimulationMapExportResult export(Long simulationId);

    void registerManagedMap(Long simulationId, Long mapEntityId);

    void refreshManagedMap(Long simulationId, Long mapEntityId);

    void refreshManagedMaps(Long simulationId);
}
