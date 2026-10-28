package ai.elthoria.application.port;

import ai.elthoria.contracts.scene.SceneExperience;

import java.util.List;

/**
 * Provider-neutral read port for playable scene experiences.
 *
 * <p>Play, Studio, REST, and MCP consume this contract without depending on the
 * world-simulation persistence or orchestration service.</p>
 */
public interface SceneExperiencePort {

    List<SceneExperience> listForSimulation(Long simulationId);

    List<SceneExperience> forWeek(Long simulationId, int week);
}
