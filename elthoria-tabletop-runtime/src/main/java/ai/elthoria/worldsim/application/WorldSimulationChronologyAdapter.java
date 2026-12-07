package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationChronologyPort;
import ai.elthoria.contracts.simulation.WorldSimulationChronology;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.reporting.WorldSimulationChronologyProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Projects persisted week results and the mutable event ledger into a stable chronology.
 */
@Service
@RequiredArgsConstructor
public class WorldSimulationChronologyAdapter implements WorldSimulationChronologyPort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldSimulationChronology read(Long simulationId, int eventLimit) {
        return WorldSimulationChronologyProjector.project(
                simulationId,
                simulationService.listWeekResults(simulationId),
                simulationService.getState(simulationId),
                eventLimit);
    }
}
