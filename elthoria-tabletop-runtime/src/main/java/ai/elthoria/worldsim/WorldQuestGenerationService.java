package ai.elthoria.worldsim;

import ai.elthoria.models.Thread;
import ai.elthoria.repositories.ThreadRepository;
import ai.elthoria.worldsim.dto.QuestHook;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.InboundWorldEvent;
import ai.elthoria.worldsim.model.WorldSimState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Host adapter for reusable quest policy and campaign-backed materialization.
 *
 * <p>The world-simulation artifact owns deterministic proposal generation. This adapter
 * supplies the persisted state snapshot, writes accepted hooks to campaign Threads,
 * anchors their objectives back into simulation state, and publishes the canon event.</p>
 */
@Slf4j
@Service
public class WorldQuestGenerationService {

    @Autowired
    private WorldSimulationService worldSimulationService;

    @Autowired
    private ThreadRepository threadRepository;

    @Autowired
    private WorldQuestGenerator questGenerator;

    /** Generate a bounded proposal list from the simulation's current state. */
    public List<QuestHook> generateHooks(Long simulationId, int count) {
        return questGenerator.generateHooks(worldSimulationService.getState(simulationId), count);
    }

    /**
     * Turn an accepted hook into a campaign Thread, resync sim quests so it appears as
     * a QuestNode immediately, and queue a canon event so the world knows the party
     * took it up.
     */
    @Transactional
    public Map<String, Object> materializeHook(Long simulationId, QuestHook hook) {
        if (hook == null || hook.getTitle() == null || hook.getTitle().isBlank()) {
            throw new IllegalArgumentException("A quest hook needs at least a title.");
        }
        WorldSimulation sim = worldSimulationService.simulation(simulationId);

        StringBuilder description = new StringBuilder();
        if (hook.getSummary() != null && !hook.getSummary().isBlank()) {
            description.append(hook.getSummary().trim());
        }
        if (hook.getLead() != null && !hook.getLead().isBlank()) {
            description.append("\n\nOpening lead: ").append(hook.getLead().trim());
        }
        if (hook.getTwist() != null && !hook.getTwist().isBlank()) {
            description.append("\n\nComplication: ").append(hook.getTwist().trim());
        }
        description.append("\n\n[Forged from the living world — ")
                .append(hook.getSourceKind() != null ? hook.getSourceKind() : "world state")
                .append(hook.getSourceId() != null ? " " + hook.getSourceId() : "")
                .append(", week ").append(worldSimulationService.getState(simulationId).getWeek())
                .append(']');

        if (hook.getObjectiveLabel() != null && !hook.getObjectiveLabel().isBlank()) {
            description.append("\n\nObjective: ").append(hook.getObjectiveLabel().trim());
            if (hook.getHexCoordinate() != null) {
                description.append(" — word places it near hex ").append(hook.getHexCoordinate());
            }
        }

        Thread thread = new Thread();
        thread.setGameId(sim.getGameId());
        thread.setName(hook.getTitle().trim());
        thread.setStatus("ongoing");
        thread.setDescription(description.toString());
        thread = threadRepository.save(thread);

        worldSimulationService.refreshQuestNodes(simulationId);
        String loreObjectId = anchorObjectiveInWorld(simulationId, thread.getId(), hook);
        worldSimulationService.queueWorldEvent(simulationId, InboundWorldEvent.builder()
                .type(InboundWorldEvent.Type.CUSTOM_GM_EVENT)
                .source(InboundWorldEvent.Source.API)
                .description("The party takes up a new thread: \"" + hook.getTitle().trim()
                        + "\"" + (hook.getTargetName() != null
                        ? ", concerning " + hook.getTargetName() : "")
                        + (hook.getHexCoordinate() != null
                        ? ". Word places the objective near hex " + hook.getHexCoordinate() : "")
                        + ".")
                .severity(clamp01(0.25 + hook.getMagnitude() * 0.3))
                .build());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("threadId", thread.getId());
        result.put("questKey", "quest." + thread.getId());
        result.put("title", thread.getName());
        result.put("status", thread.getStatus());
        result.put("objectiveKind", hook.getObjectiveKind());
        result.put("objectiveLabel", hook.getObjectiveLabel());
        result.put("objectiveHexCoordinate", hook.getHexCoordinate());
        if (loreObjectId != null) {
            result.put("objectiveLoreObjectId", loreObjectId);
        }
        return result;
    }

    /**
     * Write the objective into simulation state: placement on the quest node survives
     * re-sync, while item objectives become real lore objects owned by the world.
     */
    private String anchorObjectiveInWorld(Long simulationId, long threadId, QuestHook hook) {
        WorldSimState state = worldSimulationService.getState(simulationId);
        ai.elthoria.worldsim.model.QuestNode quest = state.getQuests().get("quest." + threadId);
        if (quest == null) {
            log.warn("Materialized thread {} did not sync into sim quests; objective not anchored",
                    threadId);
            return null;
        }
        quest.setObjectiveHexCoordinate(hook.getHexCoordinate());
        quest.setObjectiveKind(hook.getObjectiveKind());
        quest.setObjectiveLabel(hook.getObjectiveLabel());

        String loreObjectId = null;
        if ("item".equals(hook.getObjectiveKind()) && hook.getObjectiveLabel() != null) {
            loreObjectId = "artifact.quest_" + threadId;
            ai.elthoria.worldsim.model.SimLoreObject item =
                    ai.elthoria.worldsim.model.SimLoreObject.builder()
                            .id(loreObjectId)
                            .name(hook.getObjectiveLabel())
                            .ontologyType("Artifact")
                            .holderId(hook.getTargetAgentId())
                            .sourceKey("quest_forge.thread." + threadId)
                            .build();
            state.getLoreObjects().put(loreObjectId, item);
            quest.setObjectiveLoreObjectId(loreObjectId);
        }
        worldSimulationService.saveState(simulationId, state);
        return loreObjectId;
    }
}
