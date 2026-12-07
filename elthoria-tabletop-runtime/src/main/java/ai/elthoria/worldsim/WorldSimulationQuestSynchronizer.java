package ai.elthoria.worldsim;

import ai.elthoria.models.Thread;
import ai.elthoria.repositories.ThreadRepository;
import ai.elthoria.worldsim.model.QuestNode;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Projects campaign threads into simulation-owned quest state.
 *
 * <p>Database lookup stays in this host adapter; the simulation service only coordinates when
 * synchronization should happen.</p>
 */
@Service
@RequiredArgsConstructor
public class WorldSimulationQuestSynchronizer {

    private final ThreadRepository threadRepository;

    public void synchronize(Long gameId, WorldSimState state) {
        if (state == null) {
            return;
        }
        if (gameId == null) {
            state.setQuests(new LinkedHashMap<>());
            return;
        }
        List<Thread> threads = threadRepository.findByGameId(gameId);
        threads.sort(Comparator.comparingLong(Thread::getId));
        Map<String, QuestNode> previous = state.getQuests() == null
                ? Map.of() : new LinkedHashMap<>(state.getQuests());
        Map<String, QuestNode> quests = new LinkedHashMap<>();
        for (Thread thread : threads) {
            String questId = "quest." + thread.getId();
            String description = thread.getDescription();
            String targetAgentId = resolveAgentByNameInText(state, description, List.of());
            String giverAgentId = resolveAgentByNameInText(state, description,
                    targetAgentId == null ? List.of() : List.of(targetAgentId));
            QuestNode quest = QuestNode.builder()
                    .id(questId)
                    .threadId(thread.getId())
                    .name(thread.getName())
                    .status(thread.getStatus())
                    .description(description)
                    .targetAgentId(targetAgentId)
                    .giverAgentId(giverAgentId)
                    .locationSettlementId(resolveSettlementByNameInText(state, description))
                    .build();
            carryStoryState(previous.get(questId), quest);
            quests.put(questId, quest);
        }
        state.setQuests(quests);
    }

    private void carryStoryState(QuestNode previous, QuestNode next) {
        if (previous == null || next == null) {
            return;
        }
        next.setStoryPressure(previous.getStoryPressure());
        next.setRumorPressure(previous.getRumorPressure());
        next.setInformationPressure(previous.getInformationPressure());
        next.setLastStoryWeek(previous.getLastStoryWeek());
        next.setCurrentStoryBeat(previous.getCurrentStoryBeat());
        next.setLinkedRumorIds(previous.getLinkedRumorIds() == null
                ? new ArrayList<>() : new ArrayList<>(previous.getLinkedRumorIds()));
        next.setLinkedInformationIds(previous.getLinkedInformationIds() == null
                ? new ArrayList<>() : new ArrayList<>(previous.getLinkedInformationIds()));
        next.setStorySignals(previous.getStorySignals() == null
                ? new ArrayList<>() : new ArrayList<>(previous.getStorySignals()));
        next.setObjectiveHexCoordinate(previous.getObjectiveHexCoordinate());
        next.setObjectiveKind(previous.getObjectiveKind());
        next.setObjectiveLabel(previous.getObjectiveLabel());
        next.setObjectiveLoreObjectId(previous.getObjectiveLoreObjectId());
    }

    private String resolveAgentByNameInText(WorldSimState state, String text, List<String> excludedIds) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        List<String> excluded = excludedIds == null ? List.of() : excludedIds;
        for (String agentId : state.sortedAgentIds()) {
            if (excluded.contains(agentId)) {
                continue;
            }
            SimAgent agent = state.getAgents().get(agentId);
            if (agent != null && agent.getName() != null && !agent.getName().isEmpty()
                    && lower.contains(agent.getName().toLowerCase(Locale.ROOT))) {
                return agentId;
            }
        }
        return null;
    }

    private String resolveSettlementByNameInText(WorldSimState state, String text) {
        if (text == null || text.isEmpty() || state.getSettlements() == null) {
            return null;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        for (String settlementId : state.sortedSettlementIds()) {
            SimSettlement settlement = state.getSettlements().get(settlementId);
            if (settlement != null && settlement.getName() != null && !settlement.getName().isEmpty()
                    && lower.contains(settlement.getName().toLowerCase(Locale.ROOT))) {
                return settlementId;
            }
        }
        return null;
    }
}
