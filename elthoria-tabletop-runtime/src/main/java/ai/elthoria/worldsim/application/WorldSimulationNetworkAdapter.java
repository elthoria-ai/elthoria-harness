package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationNetworkPort;
import ai.elthoria.contracts.simulation.WorldSimulationNetwork;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.network.WorldSimulationNetworkProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Spring adapter that loads live state before delegating network shaping to the reusable projector.
 */
@Service
@RequiredArgsConstructor
public class WorldSimulationNetworkAdapter implements WorldSimulationNetworkPort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldSimulationNetwork read(Long simulationId) {
        return WorldSimulationNetworkProjector.project(
                simulationId, simulationService.getState(simulationId));
    }
}
