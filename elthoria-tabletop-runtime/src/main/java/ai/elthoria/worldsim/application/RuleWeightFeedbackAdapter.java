package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.RuleWeightFeedbackPort;
import ai.elthoria.application.port.RuleWeightHistoryReadPort;
import ai.elthoria.application.port.RuleWeightRuntimeLoadPort;
import ai.elthoria.contracts.simulation.RuleWeightFeedbackResult;
import ai.elthoria.contracts.simulation.RuleWeightFeedbackSignal;
import ai.elthoria.contracts.simulation.RuleWeightVersionHistory;
import ai.elthoria.repositories.WorldSimulationRepository;
import ai.elthoria.worldsim.WorldSimArtifactService;
import ai.elthoria.worldsim.engine.reasoning.RuleWeightLearningService;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.ruleweightprojection.RuleWeightProjector;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Application adapter that owns simulation-state persistence around the legacy learner.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RuleWeightFeedbackAdapter implements
        RuleWeightFeedbackPort,
        RuleWeightHistoryReadPort,
        RuleWeightRuntimeLoadPort {

    private final WorldSimulationRepository simulationRepository;
    private final ObjectMapper objectMapper;
    private final RuleWeightLearningService weightLearningService;
    private final WorldSimArtifactService artifactService;

    @Override
    @Transactional
    public RuleWeightFeedbackResult applyFeedback(
            Long simulationId, List<RuleWeightFeedbackSignal> feedback) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        int version = weightLearningService.applyFeedback(
                simulationId, state, RuleWeightProjector.legacyLabels(feedback));
        persist(entity, state, true);
        return RuleWeightProjector.feedbackResult(simulationId, version);
    }

    @Override
    @Transactional(readOnly = true)
    public RuleWeightVersionHistory history(Long simulationId) {
        Map<String, Object> description =
                weightLearningService.describeVersions(simulationId);
        return RuleWeightProjector.history(description);
    }

    @Override
    @Transactional
    public Map<String, Double> revert(Long simulationId, int version) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        Map<String, Double> weights =
                weightLearningService.revertTo(simulationId, version, state);
        persist(entity, state, true);
        return RuleWeightProjector.weights(weights);
    }

    @Override
    @Transactional
    public void reset(Long simulationId) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        weightLearningService.reset(simulationId, state);
        persist(entity, state, true);
    }

    @Override
    @Transactional
    public void synchronizeLatest(Long simulationId) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        weightLearningService.loadLatest(simulationId, state);
        persist(entity, state, false);
    }

    private void persist(
            WorldSimulation entity, WorldSimState state, boolean persistArtifact) {
        entity.setStateJson(writeJson(state));
        entity.setSettingsJson(writeJson(state.getGameSettings()));
        entity.setCurrentWeek(state.getWeek());
        simulationRepository.save(entity);
        if (persistArtifact) {
            artifactService.persistSimulationState(entity, state);
        }
    }

    private WorldSimulation require(Long simulationId) {
        return simulationRepository.findById(simulationId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown world simulation: " + simulationId));
    }

    private WorldSimState readState(WorldSimulation entity) {
        WorldSimState state = readJson(entity.getStateJson(), WorldSimState.class);
        if (state == null) {
            throw new IllegalStateException(
                    "Corrupt state for simulation " + entity.getId());
        }
        return state;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            log.error("World sim serialization failed: {}", e.getMessage());
            throw new IllegalStateException("World sim serialization failed", e);
        }
    }

    private <T> T readJson(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            log.error("World sim deserialization failed: {}", e.getMessage());
            return null;
        }
    }
}
