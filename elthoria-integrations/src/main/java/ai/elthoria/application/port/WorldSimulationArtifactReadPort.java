package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationArtifact;

import java.util.List;

/**
 * Read-only application boundary for persisted world-simulation artifacts.
 *
 * <p>Play, Studio, MCP, and external integrations can inspect deterministic
 * simulation outputs without depending on persistence DTOs or repositories.</p>
 */
public interface WorldSimulationArtifactReadPort {

    List<WorldSimulationArtifact> list(Long simulationId, String kind, Integer week);

    WorldSimulationArtifact artifact(Long simulationId, Long artifactId);

    WorldSimulationArtifact plans(Long simulationId, int week);

    byte[] graphArchive(Long simulationId, int week);
}
