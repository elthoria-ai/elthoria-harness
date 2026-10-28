package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldLoreApplyCommand;
import ai.elthoria.contracts.simulation.WorldLoreApplyResult;
import ai.elthoria.contracts.simulation.WorldLoreConstraintResolutionCommand;
import ai.elthoria.contracts.simulation.WorldLoreConstraintResolutionResult;

/**
 * Provider-neutral command boundary for applying lore and adjudicating drift.
 */
public interface WorldLoreCommandPort {

    WorldLoreApplyResult apply(Long simulationId, WorldLoreApplyCommand command);

    WorldLoreConstraintResolutionResult resolveConstraint(
            Long simulationId,
            WorldLoreConstraintResolutionCommand command
    );
}
