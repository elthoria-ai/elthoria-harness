package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationSeedPreviewPort;
import ai.elthoria.contracts.simulation.WorldSimulationSeedPreview;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.seedpreview.WorldSimulationSeedPreviewProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class WorldSimulationSeedPreviewAdapter implements WorldSimulationSeedPreviewPort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldSimulationSeedPreview preview(Long gameId) {
        Map<String, Object> legacy = simulationService.seedPreview(gameId);
        return WorldSimulationSeedPreviewProjector.project(gameId, legacy);
    }
}
