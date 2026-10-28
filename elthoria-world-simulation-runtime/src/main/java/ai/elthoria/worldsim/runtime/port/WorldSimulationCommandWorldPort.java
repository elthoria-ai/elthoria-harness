package ai.elthoria.worldsim.runtime.port;

import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.List;
import java.util.Map;

/**
 * Host-neutral world-state operations required by the deterministic command runtime.
 */
public interface WorldSimulationCommandWorldPort {

    List<WeekResult> advance(Long simulationId, PartyAction action);

    WorldSimState getState(Long simulationId);

    List<WeekResult> listWeekResults(Long simulationId);

    Map<String, Object> fateCheck(
            Long simulationId,
            String question,
            String odds,
            boolean logAsCanon);

    Map<String, Object> oracleState(Long simulationId);

    Map<String, Object> setOracleChaos(
            Long simulationId,
            Integer level,
            Boolean autoAdjust);
}
