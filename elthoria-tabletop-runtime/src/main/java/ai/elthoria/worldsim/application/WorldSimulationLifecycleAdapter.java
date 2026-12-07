package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationLifecyclePort;
import ai.elthoria.contracts.simulation.WorldSimulationCreateCommand;
import ai.elthoria.contracts.simulation.WorldSimulationSummary;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.contracts.WorldSimulationCreateProjector;
import ai.elthoria.worldsim.contracts.WorldSimulationSummaryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Legacy world-simulation adapter for the reusable lifecycle application boundary.
 */
@Service
@RequiredArgsConstructor
public class WorldSimulationLifecycleAdapter implements WorldSimulationLifecyclePort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldSimulationSummary create(Long gameId, WorldSimulationCreateCommand command) {
        return WorldSimulationSummaryMapper.toContract(
                simulationService.create(gameId, WorldSimulationCreateProjector.toRequest(command)));
    }

    @Override
    public void delete(Long simulationId) {
        simulationService.delete(simulationId);
    }

    @Override
    public WorldSimulationSummary setPrimary(Long simulationId, boolean primary) {
        return WorldSimulationSummaryMapper.toContract(
                simulationService.setPrimary(simulationId, primary));
    }

}
