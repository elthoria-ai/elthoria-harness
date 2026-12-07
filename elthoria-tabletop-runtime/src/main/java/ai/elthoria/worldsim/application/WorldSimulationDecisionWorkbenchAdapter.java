package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationDecisionWorkbenchPort;
import ai.elthoria.contracts.simulation.WorldSimulationDecisionWorkbench;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.decision.WorldSimulationDecisionWorkbenchProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WorldSimulationDecisionWorkbenchAdapter
        implements WorldSimulationDecisionWorkbenchPort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldSimulationDecisionWorkbench read(Long simulationId) {
        return WorldSimulationDecisionWorkbenchProjector.project(
                simulationId,
                simulationService.latestWeekResult(simulationId).orElse(null));
    }
}
