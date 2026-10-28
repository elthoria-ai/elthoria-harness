package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.QuestHook;
import ai.elthoria.contracts.simulation.QuestMaterializationResult;

import java.util.List;

/**
 * Transport-neutral use cases for proposing and materializing deterministic quests.
 */
public interface QuestGenerationPort {

    List<QuestHook> generateHooks(Long simulationId, int count);

    QuestMaterializationResult materializeHook(Long simulationId, QuestHook hook);
}
