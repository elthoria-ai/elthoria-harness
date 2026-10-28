package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationSeedPreview;

/**
 * Read-only application boundary for inspecting campaign inputs before world creation.
 */
public interface WorldSimulationSeedPreviewPort {

    WorldSimulationSeedPreview preview(Long gameId);
}
