package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldEntityCommandPort;
import ai.elthoria.contracts.simulation.WorldEntityMutationCommand;
import ai.elthoria.contracts.simulation.WorldEntityMutationResult;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.dto.WorldEntityRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Compatibility adapter that keeps mutable simulation DTOs and persistence side effects
 * behind the stable world-entity command port.
 */
@Service
@RequiredArgsConstructor
public class WorldEntityAdapter implements WorldEntityCommandPort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldEntityMutationResult create(
            Long simulationId,
            WorldEntityMutationCommand command
    ) {
        Map<String, Object> legacy = simulationService.addEntity(simulationId, toLegacy(command));
        return result(legacy.get("entityId"), WorldEntityMutationResult.Operation.CREATED);
    }

    @Override
    public WorldEntityMutationResult update(
            Long simulationId,
            String entityId,
            WorldEntityMutationCommand command
    ) {
        Map<String, Object> legacy =
                simulationService.updateEntity(simulationId, entityId, toLegacy(command));
        return result(legacy.get("entityId"), WorldEntityMutationResult.Operation.UPDATED);
    }

    @Override
    public WorldEntityMutationResult remove(Long simulationId, String entityId) {
        simulationService.removeEntity(simulationId, entityId);
        return result(entityId, WorldEntityMutationResult.Operation.REMOVED);
    }

    private static WorldEntityMutationResult result(
            Object entityId,
            WorldEntityMutationResult.Operation operation
    ) {
        return new WorldEntityMutationResult(
                null,
                entityId == null ? null : String.valueOf(entityId),
                operation
        );
    }

    private static WorldEntityRequest toLegacy(WorldEntityMutationCommand command) {
        WorldEntityMutationCommand value = command == null
                ? new WorldEntityMutationCommand(
                        null, null, null, null, null, null, null, null,
                        null, null, null, null, null, null, null, null, null)
                : command;
        return WorldEntityRequest.builder()
                .kind(value.kind())
                .name(value.name())
                .description(value.description())
                .regionId(value.regionId())
                .factionId(value.factionId())
                .hexCoordinate(value.hexCoordinate())
                .role(value.role())
                .persistent(value.persistent())
                .importance(value.importance())
                .importanceTags(value.importanceTags())
                .skills(value.skills())
                .experience(value.experience())
                .power(value.power())
                .danger(value.danger())
                .truthValue(value.truthValue())
                .summary(value.summary())
                .build();
    }
}
