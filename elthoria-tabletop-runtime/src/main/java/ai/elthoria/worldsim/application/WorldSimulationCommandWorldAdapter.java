package ai.elthoria.worldsim.application;

import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.dto.AdvanceWeekRequest;
import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.runtime.port.WorldSimulationCommandWorldPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Host adapter for the command-facing world-simulation operations.
 */
@Service
@RequiredArgsConstructor
public class WorldSimulationCommandWorldAdapter implements WorldSimulationCommandWorldPort {

    private final WorldSimulationService simulationService;

    @Override
    public List<WeekResult> advance(Long simulationId, PartyAction action) {
        return simulationService.advance(
                simulationId,
                AdvanceWeekRequest.builder()
                        .partyAction(action)
                        .build());
    }

    @Override
    public WorldSimState getState(Long simulationId) {
        return simulationService.getState(simulationId);
    }

    @Override
    public List<WeekResult> listWeekResults(Long simulationId) {
        return simulationService.listWeekResults(simulationId);
    }

    @Override
    public Map<String, Object> fateCheck(
            Long simulationId,
            String question,
            String odds,
            boolean logAsCanon) {
        return simulationService.fateCheck(simulationId, question, odds, logAsCanon);
    }

    @Override
    public Map<String, Object> oracleState(Long simulationId) {
        return simulationService.oracleState(simulationId);
    }

    @Override
    public Map<String, Object> setOracleChaos(
            Long simulationId,
            Integer level,
            Boolean autoAdjust) {
        return simulationService.setOracleChaos(simulationId, level, autoAdjust);
    }
}
