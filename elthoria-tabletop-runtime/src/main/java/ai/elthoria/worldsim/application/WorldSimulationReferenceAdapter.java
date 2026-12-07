package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationReferencePort;
import ai.elthoria.contracts.simulation.WorldSimulationReference;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.reference.WorldSimulationReferenceInput;
import ai.elthoria.worldsim.reference.WorldSimulationReferenceProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WorldSimulationReferenceAdapter implements WorldSimulationReferencePort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldSimulationReference simulation(Long simulationId) {
        return toReference(simulationService.simulation(simulationId));
    }

    @Override
    public WorldSimulationReference activeForGame(Long gameId) {
        return toReference(simulationService.activeSimForGame(gameId));
    }

    private WorldSimulationReference toReference(WorldSimulation simulation) {
        if (simulation == null) {
            return null;
        }
        return WorldSimulationReferenceProjector.project(new WorldSimulationReferenceInput(
                null,
                simulation.getId(),
                simulation.getGameId(),
                simulation.getName(),
                simulation.getCurrentWeek(),
                simulation.getSeason(),
                simulation.getStatus() == null ? null : simulation.getStatus().name(),
                simulation.isPrimary()));
    }
}
