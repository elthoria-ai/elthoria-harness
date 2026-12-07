package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationCatalogPort;
import ai.elthoria.contracts.simulation.WorldSimulationSummary;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.contracts.WorldSimulationSummaryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Legacy world-simulation adapter for the reusable read-only catalog boundary.
 */
@Service
@RequiredArgsConstructor
public class WorldSimulationCatalogAdapter implements WorldSimulationCatalogPort {

    private final WorldSimulationService simulationService;

    @Override
    public List<WorldSimulationSummary> listForGame(Long gameId) {
        return simulationService.listForGame(gameId).stream()
                .map(WorldSimulationSummaryMapper::toContract)
                .toList();
    }

    @Override
    public WorldSimulationSummary summary(Long simulationId) {
        return WorldSimulationSummaryMapper.toContract(simulationService.summary(simulationId));
    }

    @Override
    public WorldSimulationSummary primaryForGame(Long gameId) {
        return WorldSimulationSummaryMapper.toContract(simulationService.primaryForGame(gameId));
    }
}
