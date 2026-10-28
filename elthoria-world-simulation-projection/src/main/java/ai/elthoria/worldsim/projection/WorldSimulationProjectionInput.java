package ai.elthoria.worldsim.projection;

import ai.elthoria.worldsim.model.SimStatus;
import ai.elthoria.worldsim.model.WorldSimState;

/**
 * Host-neutral metadata envelope for projecting one loaded simulation state.
 *
 * <p>The executable host supplies persistence identity and status; projection logic only reads
 * this value object and the reusable {@link WorldSimState}.</p>
 */
public record WorldSimulationProjectionInput(
        Long simulationId,
        Long gameId,
        String name,
        SimStatus status,
        boolean primary,
        Long mapEntityIdFallback,
        WorldSimState state) {
}
