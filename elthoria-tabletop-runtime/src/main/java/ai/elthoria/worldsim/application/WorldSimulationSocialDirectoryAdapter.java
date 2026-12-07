package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationSocialDirectoryPort;
import ai.elthoria.contracts.simulation.WorldSimulationSocialDirectory;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.social.WorldSimulationSocialDirectoryProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WorldSimulationSocialDirectoryAdapter implements WorldSimulationSocialDirectoryPort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldSimulationSocialDirectory read(Long simulationId) {
        return WorldSimulationSocialDirectoryProjector.project(simulationId, simulationService.getState(simulationId));
    }
}
