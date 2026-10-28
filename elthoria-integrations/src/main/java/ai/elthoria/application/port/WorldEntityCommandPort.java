package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldEntityMutationCommand;
import ai.elthoria.contracts.simulation.WorldEntityMutationResult;

/**
 * Provider-neutral command boundary for manual world authoring.
 */
public interface WorldEntityCommandPort {

    WorldEntityMutationResult create(Long simulationId, WorldEntityMutationCommand command);

    WorldEntityMutationResult update(
            Long simulationId,
            String entityId,
            WorldEntityMutationCommand command
    );

    WorldEntityMutationResult remove(Long simulationId, String entityId);
}
