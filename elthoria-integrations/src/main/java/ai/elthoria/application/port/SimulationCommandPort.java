package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.SimulationCommandResult;
import ai.elthoria.contracts.simulation.SimulationCommandSpec;

import java.util.List;

/**
 * Provider-neutral command and autocomplete port for simulation interactions.
 */
public interface SimulationCommandPort {

    List<SimulationCommandSpec> catalog();

    SimulationCommandResult execute(Long simulationId, String rawText);

    SimulationCommandResult hexWhisper(Long simulationId, String coordinate);
}
