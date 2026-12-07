package ai.elthoria.worldsim.application;

import ai.elthoria.worldsim.WorldQuestGenerationService;
import ai.elthoria.worldsim.dto.QuestHook;
import ai.elthoria.worldsim.runtime.port.WorldSimulationCommandQuestPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Host adapter for command-facing quest generation and materialization.
 */
@Service
@RequiredArgsConstructor
public class WorldSimulationCommandQuestAdapter implements WorldSimulationCommandQuestPort {

    private final WorldQuestGenerationService questGenerationService;

    @Override
    public List<QuestHook> generateHooks(Long simulationId, int count) {
        return questGenerationService.generateHooks(simulationId, count);
    }

    @Override
    public Map<String, Object> materializeHook(Long simulationId, QuestHook hook) {
        return questGenerationService.materializeHook(simulationId, hook);
    }
}
