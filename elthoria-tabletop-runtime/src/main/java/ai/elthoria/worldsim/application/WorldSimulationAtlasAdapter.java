package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationAtlasPort;
import ai.elthoria.contracts.simulation.WorldSimulationAtlas;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.atlas.WorldSimulationAtlasProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Spring adapter that loads live state before delegating atlas shaping to the reusable projector.
 */
@Service
@RequiredArgsConstructor
public class WorldSimulationAtlasAdapter implements WorldSimulationAtlasPort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldSimulationAtlas read(Long simulationId) {
        return WorldSimulationAtlasProjector.project(
                simulationId, simulationService.getState(simulationId));
    }
}
