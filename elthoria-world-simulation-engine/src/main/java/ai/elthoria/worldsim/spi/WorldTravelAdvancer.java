package ai.elthoria.worldsim.spi;

import ai.elthoria.worldsim.model.WorldSimState;

/**
 * Host extension point for applying persisted travel plans during a simulation tick.
 */
@FunctionalInterface
public interface WorldTravelAdvancer {

    void advanceTravel(WorldSimState state);
}
