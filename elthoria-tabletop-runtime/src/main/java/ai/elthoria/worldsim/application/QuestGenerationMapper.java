package ai.elthoria.worldsim.application;

import ai.elthoria.contracts.simulation.QuestHook;
import ai.elthoria.contracts.simulation.QuestMaterializationResult;
import ai.elthoria.worldsim.quest.QuestGenerationContractProjector;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Spring compatibility wrapper for the reusable quest contract boundary.
 */
@Component
public class QuestGenerationMapper {

    public QuestHook toContract(ai.elthoria.worldsim.dto.QuestHook hook) {
        return QuestGenerationContractProjector.toContract(hook);
    }

    public List<QuestHook> toContracts(List<ai.elthoria.worldsim.dto.QuestHook> hooks) {
        return QuestGenerationContractProjector.toContracts(hooks);
    }

    public ai.elthoria.worldsim.dto.QuestHook toLegacy(QuestHook hook) {
        return QuestGenerationContractProjector.toLegacy(hook);
    }

    public QuestMaterializationResult toMaterializationResult(Map<String, Object> result) {
        return QuestGenerationContractProjector.toMaterializationResult(result);
    }
}
