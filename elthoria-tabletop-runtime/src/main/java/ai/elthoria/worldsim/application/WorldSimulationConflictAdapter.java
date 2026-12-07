package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationConflictPort;
import ai.elthoria.contracts.simulation.WorldSimulationConflict;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.conflict.WorldSimulationConflictProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Projects the mutable pressure systems and derived predicament graph into one stable contract.
 */
@Service
@RequiredArgsConstructor
public class WorldSimulationConflictAdapter implements WorldSimulationConflictPort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldSimulationConflict read(Long simulationId) {
        return WorldSimulationConflictProjector.project(simulationId, simulationService.getState(simulationId));
    }
}
