package ai.elthoria.worldsim.reference;

import ai.elthoria.contracts.simulation.WorldSimulationReference;

/**
 * Projects neutral simulation identity metadata into the stable player reference contract.
 */
public final class WorldSimulationReferenceProjector {

    private WorldSimulationReferenceProjector() {
    }

    public static WorldSimulationReference project(WorldSimulationReferenceInput source) {
        if (source == null) {
            return null;
        }
        return new WorldSimulationReference(
                source.schemaVersion(),
                source.simulationId(),
                source.gameId(),
                source.name(),
                source.currentWeek(),
                source.season(),
                source.status(),
                source.primary());
    }
}
