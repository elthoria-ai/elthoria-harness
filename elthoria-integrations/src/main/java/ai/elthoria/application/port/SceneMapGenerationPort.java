package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.SceneGridGenerationRequest;
import ai.elthoria.contracts.simulation.SceneGridGenerationResult;
import ai.elthoria.contracts.simulation.SceneMapGenerationRequest;
import ai.elthoria.contracts.simulation.SceneMapGenerationResult;

/**
 * Provider-neutral generation boundary for maps and tactical grids derived from
 * a playable simulation scene.
 */
public interface SceneMapGenerationPort {

    SceneMapGenerationResult generateMap(
            Long simulationId, SceneMapGenerationRequest request);

    SceneGridGenerationResult generateGrid(
            Long simulationId, SceneGridGenerationRequest request);
}
