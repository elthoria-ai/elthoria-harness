package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationArtifactReadPort;
import ai.elthoria.contracts.simulation.WorldSimulationArtifact;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.dto.WorldSimArtifactDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Compatibility adapter from the legacy simulation service to the reusable
 * artifact read boundary.
 */
@Service
@RequiredArgsConstructor
public class WorldSimulationArtifactReadAdapter implements WorldSimulationArtifactReadPort {

    private final WorldSimulationService simulationService;

    @Override
    public List<WorldSimulationArtifact> list(Long simulationId, String kind, Integer week) {
        List<WorldSimArtifactDTO> artifacts =
                simulationService.listArtifacts(simulationId, kind, week);
        return artifacts == null ? null : artifacts.stream()
                .map(WorldSimulationArtifactReadAdapter::toContract)
                .toList();
    }

    @Override
    public WorldSimulationArtifact artifact(Long simulationId, Long artifactId) {
        return toContract(simulationService.artifact(simulationId, artifactId));
    }

    @Override
    public WorldSimulationArtifact plans(Long simulationId, int week) {
        return toContract(simulationService.plans(simulationId, week));
    }

    @Override
    public byte[] graphArchive(Long simulationId, int week) {
        return simulationService.graphArchive(simulationId, week);
    }

    private static WorldSimulationArtifact toContract(WorldSimArtifactDTO artifact) {
        if (artifact == null) {
            return null;
        }
        return new WorldSimulationArtifact(
                null,
                artifact.getId(),
                artifact.getGameId(),
                artifact.getSimulationId(),
                artifact.getWeek(),
                artifact.getKind(),
                artifact.getArtifactKey(),
                artifact.getName(),
                artifact.getContentType(),
                artifact.isHasJsonPayload(),
                artifact.isHasBinaryPayload(),
                artifact.getBinarySize(),
                artifact.getBinaryPayloadBase64(),
                artifact.getPayload(),
                artifact.getCreatedAt(),
                artifact.getUpdatedAt());
    }
}
