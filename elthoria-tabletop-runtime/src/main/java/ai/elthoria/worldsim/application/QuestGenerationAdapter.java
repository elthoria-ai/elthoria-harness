package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.QuestGenerationPort;
import ai.elthoria.contracts.simulation.QuestHook;
import ai.elthoria.contracts.simulation.QuestMaterializationResult;
import ai.elthoria.worldsim.WorldQuestGenerationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Application adapter that publishes deterministic quest generation without leaking
 * mutable world-simulation DTOs or map-shaped materialization responses.
 */
@Service
@RequiredArgsConstructor
public class QuestGenerationAdapter implements QuestGenerationPort {

    private final WorldQuestGenerationService questGenerationService;
    private final QuestGenerationMapper mapper;

    @Override
    public List<QuestHook> generateHooks(Long simulationId, int count) {
        return mapper.toContracts(questGenerationService.generateHooks(simulationId, count));
    }

    @Override
    public QuestMaterializationResult materializeHook(Long simulationId, QuestHook hook) {
        return mapper.toMaterializationResult(
                questGenerationService.materializeHook(simulationId, mapper.toLegacy(hook)));
    }
}
