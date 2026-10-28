package ai.elthoria.worldsim.runtime.port;

import ai.elthoria.worldsim.dto.QuestHook;

import java.util.List;
import java.util.Map;

/**
 * Host-neutral quest operations required by the deterministic command runtime.
 */
public interface WorldSimulationCommandQuestPort {

    List<QuestHook> generateHooks(Long simulationId, int count);

    Map<String, Object> materializeHook(Long simulationId, QuestHook hook);
}
