package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationRumorFeed;

public interface WorldSimulationRumorFeedPort {

    WorldSimulationRumorFeed read(Long simulationId);
}
