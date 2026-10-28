package ai.elthoria.application.port;

import ai.elthoria.contracts.scene.SceneExperience;

import java.util.List;

/**
 * Read-only source port for playable scene experiences.
 *
 * <p>The world-simulation adapter maps persistence-backed turns into the public
 * scene contract before they cross this boundary.</p>
 */
public interface WorldSimulationReadPort {

    List<SceneExperience> listForSimulation(Long simulationId);

    List<SceneExperience> forWeek(Long simulationId, int week);
}
