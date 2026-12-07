package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.SceneMapGenerationPort;
import ai.elthoria.contracts.simulation.SceneGridGenerationRequest;
import ai.elthoria.contracts.simulation.SceneGridGenerationResult;
import ai.elthoria.contracts.simulation.SceneMapGenerationRequest;
import ai.elthoria.contracts.simulation.SceneMapGenerationResult;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.dto.WorldSimSummaryDTO;
import ai.elthoria.worldsim.mapping.SceneMapGenerator;
import ai.elthoria.worldsim.model.WorldSimState;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * Adapts the legacy scene-map generator to provider-neutral application contracts.
 */
@Service
@RequiredArgsConstructor
public class SceneMapGenerationAdapter implements SceneMapGenerationPort {

    private final WorldSimulationService simulationService;
    private final SceneMapGenerator sceneMapGenerator;

    @Override
    public SceneMapGenerationResult generateMap(
            Long simulationId, SceneMapGenerationRequest request) {
        Objects.requireNonNull(request, "request");
        WorldSimSummaryDTO summary = simulationService.summary(simulationId);
        WorldSimState state = simulationService.getState(simulationId);
        Long mapEntityId = sceneMapGenerator.generateSceneMap(
                summary.getGameId(),
                state,
                request.sceneRef(),
                request.width(),
                request.height());
        simulationService.recordManagedMap(simulationId, mapEntityId);
        return new SceneMapGenerationResult(null, simulationId, mapEntityId, true);
    }

    @Override
    public SceneGridGenerationResult generateGrid(
            Long simulationId, SceneGridGenerationRequest request) {
        Objects.requireNonNull(request, "request");
        WorldSimState state = simulationService.getState(simulationId);
        String gridId = sceneMapGenerator.generateSceneGrid(
                state,
                request.sceneRef(),
                request.width(),
                request.height(),
                request.algorithm());
        return new SceneGridGenerationResult(null, simulationId, gridId);
    }
}
