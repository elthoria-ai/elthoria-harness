package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldSimulationLatestWeek;

/**
 * Application boundary for the bounded latest-week presentation projection.
 */
public interface WorldSimulationLatestWeekPort {

    WorldSimulationLatestWeek read(Long simulationId);
}
