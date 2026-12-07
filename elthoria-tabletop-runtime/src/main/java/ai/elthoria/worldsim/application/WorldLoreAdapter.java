package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldLoreCommandPort;
import ai.elthoria.application.port.WorldLoreReadPort;
import ai.elthoria.contracts.simulation.WorldLoreApplyCommand;
import ai.elthoria.contracts.simulation.WorldLoreApplyResult;
import ai.elthoria.contracts.simulation.WorldLoreConstraintReport;
import ai.elthoria.contracts.simulation.WorldLoreConstraintResolutionCommand;
import ai.elthoria.contracts.simulation.WorldLoreConstraintResolutionResult;
import ai.elthoria.contracts.simulation.WorldLoreIntakePreview;
import ai.elthoria.contracts.simulation.WorldLorePreviewCommand;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.loreprojection.WorldLoreProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Compatibility adapter that keeps mutable simulation DTOs and persistence side effects
 * behind stable lore read and command ports.
 */
@Service
@RequiredArgsConstructor
public class WorldLoreAdapter implements WorldLoreReadPort, WorldLoreCommandPort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldLoreIntakePreview preview(Long simulationId, WorldLorePreviewCommand command) {
        return WorldLoreProjector.preview(simulationService.previewLoreIntake(
                simulationId, WorldLoreProjector.previewRequest(command)));
    }

    @Override
    public WorldLoreConstraintReport validateConstraints(Long simulationId) {
        return WorldLoreProjector.validate(simulationService.validateLoreConstraints(simulationId));
    }

    @Override
    public WorldLoreApplyResult apply(Long simulationId, WorldLoreApplyCommand command) {
        return WorldLoreProjector.apply(simulationService.applyLoreIntake(
                simulationId, WorldLoreProjector.applyRequest(command)));
    }

    @Override
    public WorldLoreConstraintResolutionResult resolveConstraint(
            Long simulationId,
            WorldLoreConstraintResolutionCommand command
    ) {
        return WorldLoreProjector.resolve(simulationService.resolveLoreConstraint(
                simulationId, WorldLoreProjector.resolutionRequest(command)));
    }
}
