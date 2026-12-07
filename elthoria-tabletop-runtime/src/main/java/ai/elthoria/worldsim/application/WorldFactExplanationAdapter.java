package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldFactExplanationPort;
import ai.elthoria.contracts.simulation.WorldFactExplanation;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.factexplanation.WorldFactExplanationInput;
import ai.elthoria.worldsim.factexplanation.WorldFactExplanationProjector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Loads the legacy reasoning payload and delegates its reusable contract projection.
 */
@Service
@RequiredArgsConstructor
public class WorldFactExplanationAdapter implements WorldFactExplanationPort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldFactExplanation explain(Long simulationId, String atomKey) {
        return WorldFactExplanationProjector.project(new WorldFactExplanationInput(
                simulationId, simulationService.explain(simulationId, atomKey)));
    }
}
