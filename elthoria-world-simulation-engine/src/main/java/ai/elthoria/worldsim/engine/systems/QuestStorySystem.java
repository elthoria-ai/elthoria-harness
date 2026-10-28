package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.QuestNode;
import ai.elthoria.worldsim.model.QuestStorySignal;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Turns rumor ecology and graph information flow into durable quest/story pressure.
 */
@Component
public class QuestStorySystem {

    private static final int MAX_LINKED_RUMORS = 5;
    private static final int MAX_LINKED_INFORMATION = 5;
    private static final int MAX_SIGNALS_PER_QUEST = 10;

    public void updateQuestStorySignals(WorldSimState state) {
        if (state == null || state.getQuests() == null || state.getQuests().isEmpty()) {
            return;
        }
        int updated = 0;
        for (String questId : new TreeSet<>(state.getQuests().keySet())) {
            QuestNode quest = state.getQuests().get(questId);
            if (quest == null) {
                continue;
            }
            QuestStoryUpdate update = buildUpdate(state, quest);
            applyUpdate(state, quest, update);
            if (update.storyPressure >= 0.18 && !update.newSignals.isEmpty()) {
                updated++;
                String storyBeat = quest.getCurrentStoryBeat() == null ? "" : quest.getCurrentStoryBeat();
                state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.QUEST_STORY_UPDATED)
                        .targetId(quest.getId())
                        .sourceId(update.primarySourceId())
                        .severity(update.storyPressure)
                        .visibility(clamp01(update.storyPressure * 0.7))
                        .tags(List.of("quest", "story", "information_flow"))
                        .payload(Map.of(
                                "summary", storyBeat,
                                "questName", quest.getName() == null ? quest.getId() : quest.getName(),
                                "rumorPressure", update.rumorPressure,
                                "informationPressure", update.informationPressure))
                        .build());
            }
        }
        if (updated > 0 && state.getParty() != null) {
            double progressGain = Math.min(0.03, updated * 0.006);
            state.getParty().setQuestProgress(clamp01(state.getParty().getQuestProgress() + progressGain));
        }
    }

    private QuestStoryUpdate buildUpdate(WorldSimState state, QuestNode quest) {
        QuestStoryUpdate update = new QuestStoryUpdate();
        List<Rumor> rumors = relevantRumors(state, quest);
        update.linkedRumorIds = rumors.stream().map(Rumor::getId).limit(MAX_LINKED_RUMORS).toList();
        for (Rumor rumor : rumors.stream().limit(3).toList()) {
            double pressure = rumorPressure(state, rumor);
            update.rumorPressure = Math.max(update.rumorPressure, pressure);
            if (pressure >= 0.18) {
                update.newSignals.add(QuestStorySignal.builder()
                        .id(signalId(state, quest, "rumor", rumor.getId()))
                        .kind(QuestStorySignal.Kind.Rumor)
                        .questId(quest.getId())
                        .threadId(quest.getThreadId())
                        .title("Rumor pressure: " + questLabel(quest))
                        .description(rumor.getSummary() == null ? String.valueOf(rumor.getClaimType()) : rumor.getSummary())
                        .sourceRumorId(rumor.getId())
                        .subjectId(rumor.getSubject())
                        .targetId(rumor.getTarget())
                        .pressure(pressure)
                        .visibility(clamp01(rumor.getVirality()))
                        .urgency(clamp01(rumor.getEmotionality() + rumor.getScandalValue() * 0.5))
                        .week(state.getWeek())
                        .tags(List.of("rumor", String.valueOf(rumor.getClaimType())))
                        .build());
            }
        }

        GraphSnapshot graph = state.getGraphSnapshot();
        if (graph != null && graph.getInformationUpdates() != null) {
            List<GraphSnapshot.Influence> infoUpdates = graph.getInformationUpdates().stream()
                    .filter(info -> relevantInformationUpdate(info, quest, update.linkedRumorIds))
                    .sorted(Comparator.comparingDouble(GraphSnapshot.Influence::getKnowledge).reversed()
                            .thenComparing(info -> info.getId() == null ? "" : info.getId()))
                    .limit(MAX_LINKED_INFORMATION)
                    .toList();
            update.linkedInformationIds = infoUpdates.stream()
                    .map(info -> info.getId() == null ? influenceFallbackId(info) : info.getId())
                    .toList();
            for (GraphSnapshot.Influence info : infoUpdates.stream().limit(3).toList()) {
                update.informationPressure = Math.max(update.informationPressure, clamp01(info.getKnowledge()));
                update.newSignals.add(QuestStorySignal.builder()
                        .id(signalId(state, quest, "info", info.getId() == null ? influenceFallbackId(info) : info.getId()))
                        .kind(QuestStorySignal.Kind.InformationFlow)
                        .questId(quest.getId())
                        .threadId(quest.getThreadId())
                        .title("Information surfaced: " + questLabel(quest))
                        .description(informationDescription(state, info))
                        .sourceRumorId(info.getRumorId())
                        .sourceGraphInfluenceId(info.getId())
                        .actorId(info.getTargetAgentId())
                        .subjectId(info.getSourceNodeId())
                        .pressure(clamp01(info.getKnowledge()))
                        .visibility(clamp01(info.getKnowledge() * 0.8))
                        .urgency(clamp01(info.getAffectedness()))
                        .week(state.getWeek())
                        .tags(withDefaultTag(info.getTags(), "information_flow"))
                        .build());
            }
        }

        for (ObservableIncident incident : relevantIncidents(state, quest).stream().limit(2).toList()) {
            double pressure = clamp01(Math.max(incident.getSeverity(), incident.getUrgency()));
            update.incidentPressure = Math.max(update.incidentPressure, pressure);
            update.newSignals.add(QuestStorySignal.builder()
                    .id(signalId(state, quest, "incident", incident.getId()))
                    .kind(QuestStorySignal.Kind.Incident)
                    .questId(quest.getId())
                    .threadId(quest.getThreadId())
                    .title("Quest-relevant incident: " + questLabel(quest))
                    .description(incident.getType())
                    .sourceEventId(incident.getId())
                    .locationId(incident.getLocationId())
                    .pressure(pressure)
                    .visibility(clamp01(incident.getVisibility()))
                    .urgency(clamp01(incident.getUrgency()))
                    .week(state.getWeek())
                    .tags(withDefaultTag(incident.getSourcePressureTags(), "incident"))
                    .build());
        }
        update.storyPressure = clamp01(Math.max(update.incidentPressure,
                update.rumorPressure * 0.7 + update.informationPressure * 0.8));
        return update;
    }

    private void applyUpdate(WorldSimState state, QuestNode quest, QuestStoryUpdate update) {
        quest.setLinkedRumorIds(new ArrayList<>(update.linkedRumorIds));
        quest.setLinkedInformationIds(new ArrayList<>(update.linkedInformationIds));
        quest.setRumorPressure(round3(update.rumorPressure));
        quest.setInformationPressure(round3(update.informationPressure));
        quest.setStoryPressure(round3(update.storyPressure));

        Map<String, QuestStorySignal> signals = new LinkedHashMap<>();
        if (quest.getStorySignals() != null) {
            for (QuestStorySignal signal : quest.getStorySignals()) {
                if (signal != null && signal.getId() != null) {
                    signals.put(signal.getId(), signal);
                }
            }
        }
        for (QuestStorySignal signal : update.newSignals) {
            signals.putIfAbsent(signal.getId(), signal);
        }
        List<QuestStorySignal> merged = signals.values().stream()
                .sorted(Comparator.comparingInt(QuestStorySignal::getWeek).reversed()
                        .thenComparing(Comparator.comparingDouble(QuestStorySignal::getPressure).reversed())
                        .thenComparing(signal -> signal.getId() == null ? "" : signal.getId()))
                .limit(MAX_SIGNALS_PER_QUEST)
                .toList();
        quest.setStorySignals(new ArrayList<>(merged));
        QuestStorySignal top = merged.stream().findFirst().orElse(null);
        if (top != null) {
            quest.setCurrentStoryBeat(top.getDescription());
            quest.setLastStoryWeek(top.getWeek());
        }
        if (update.informationPressure >= 0.35 && state.getParty() != null) {
            state.getParty().setQuestProgress(clamp01(state.getParty().getQuestProgress()
                    + Math.min(0.02, update.informationPressure * 0.01)));
        }
    }

    private List<Rumor> relevantRumors(WorldSimState state, QuestNode quest) {
        if (state.getRumors() == null || state.getRumors().isEmpty()) {
            return List.of();
        }
        Set<String> directIds = directQuestEntityIds(quest);
        Set<String> keywords = questKeywords(state, quest);
        return state.sortedRumorIds().stream()
                .map(id -> state.getRumors().get(id))
                .filter(Objects::nonNull)
                .filter(rumor -> directIds.contains(rumor.getSubject())
                        || directIds.contains(rumor.getTarget())
                        || textMatchesKeywords(rumor.getSummary(), keywords))
                .sorted(Comparator.comparingDouble((Rumor rumor) -> rumorPressure(state, rumor)).reversed()
                        .thenComparing(rumor -> rumor.getId() == null ? "" : rumor.getId()))
                .limit(MAX_LINKED_RUMORS)
                .toList();
    }

    private List<ObservableIncident> relevantIncidents(WorldSimState state, QuestNode quest) {
        if (state.getActiveIncidents() == null || state.getActiveIncidents().isEmpty()) {
            return List.of();
        }
        Set<String> directIds = directQuestEntityIds(quest);
        String locationId = quest.getLocationSettlementId();
        String regionId = null;
        if (locationId != null) {
            SimSettlement settlement = state.getSettlements().get(locationId);
            regionId = settlement == null ? null : settlement.getRegionId();
        }
        String finalRegionId = regionId;
        return state.getActiveIncidents().stream()
                .filter(Objects::nonNull)
                .filter(incident -> incident.getPresentationMode() != ObservableIncident.PresentationMode.Hidden)
                .filter(incident -> incident.getParticipants().stream().anyMatch(directIds::contains)
                        || incident.getSourcePressureTags().contains(quest.getId())
                        || Objects.equals(incident.getLocationId(), locationId)
                        || Objects.equals(incident.getLocationId(), finalRegionId))
                .sorted(Comparator.comparingDouble((ObservableIncident incident) ->
                                Math.max(incident.getSeverity(), incident.getUrgency())).reversed()
                        .thenComparing(incident -> incident.getId() == null ? "" : incident.getId()))
                .toList();
    }

    private boolean relevantInformationUpdate(GraphSnapshot.Influence info, QuestNode quest,
                                              List<String> linkedRumorIds) {
        if (info == null || info.getKnowledge() < 0.2) {
            return false;
        }
        Set<String> directIds = directQuestEntityIds(quest);
        return linkedRumorIds.contains(info.getRumorId())
                || directIds.contains(info.getTargetAgentId())
                || directIds.contains(info.getSourceNodeId())
                || quest.getId().equals(info.getSourceNodeId());
    }

    private Set<String> directQuestEntityIds(QuestNode quest) {
        Set<String> ids = new LinkedHashSet<>();
        addIfPresent(ids, quest.getTargetAgentId());
        addIfPresent(ids, quest.getGiverAgentId());
        addIfPresent(ids, quest.getLocationSettlementId());
        return ids;
    }

    private Set<String> questKeywords(WorldSimState state, QuestNode quest) {
        Set<String> keywords = new LinkedHashSet<>();
        addWords(keywords, quest.getName());
        addWords(keywords, quest.getDescription());
        addWords(keywords, labelFor(state, quest.getTargetAgentId()));
        addWords(keywords, labelFor(state, quest.getGiverAgentId()));
        addWords(keywords, labelFor(state, quest.getLocationSettlementId()));
        return keywords;
    }

    private double rumorPressure(WorldSimState state, Rumor rumor) {
        double reach = rumorReach(state, rumor.getId());
        return clamp01(rumor.getVirality() * 0.55
                + rumor.getScandalValue() * 0.2
                + rumor.getEmotionality() * 0.15
                + reach * 0.1);
    }

    private double rumorReach(WorldSimState state, String rumorId) {
        if (rumorId == null || state.getRumorBeliefs() == null || state.getRumorBeliefs().isEmpty()) {
            return 0.0;
        }
        int heard = 0;
        int agents = 0;
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null || !agent.isActive()) {
                continue;
            }
            agents++;
            Map<String, RumorBelief> beliefs = state.getRumorBeliefs().get(agentId);
            RumorBelief belief = beliefs == null ? null : beliefs.get(rumorId);
            if (belief != null && belief.isHeard()) {
                heard++;
            }
        }
        return agents == 0 ? 0.0 : clamp01((double) heard / (double) agents);
    }

    private String informationDescription(WorldSimState state, GraphSnapshot.Influence info) {
        if (info.getRumorId() != null && state.getRumors().containsKey(info.getRumorId())) {
            Rumor rumor = state.getRumors().get(info.getRumorId());
            return rumor.getSummary() == null ? info.getRumorId() : rumor.getSummary();
        }
        String target = labelFor(state, info.getTargetAgentId());
        String source = labelFor(state, info.getSourceNodeId());
        return "Information reached " + (target == null ? "a quest actor" : target)
                + (source == null ? "" : " from " + source);
    }

    private String labelFor(WorldSimState state, String id) {
        if (id == null || state == null) {
            return null;
        }
        SimAgent agent = state.getAgents().get(id);
        if (agent != null && agent.getName() != null) {
            return agent.getName();
        }
        SimSettlement settlement = state.getSettlements().get(id);
        if (settlement != null && settlement.getName() != null) {
            return settlement.getName();
        }
        if (state.getRegions().containsKey(id) && state.getRegions().get(id).getName() != null) {
            return state.getRegions().get(id).getName();
        }
        if (state.getFactions().containsKey(id) && state.getFactions().get(id).getName() != null) {
            return state.getFactions().get(id).getName();
        }
        return id;
    }

    private boolean textMatchesKeywords(String text, Set<String> keywords) {
        if (text == null || keywords.isEmpty()) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        for (String keyword : keywords) {
            if (keyword.length() >= 4 && lower.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private void addWords(Set<String> target, String text) {
        if (text == null) {
            return;
        }
        for (String word : text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (word.length() >= 4 && !stopWords().contains(word)) {
                target.add(word);
            }
        }
    }

    private Set<String> stopWords() {
        return Set.of("that", "with", "from", "this", "into", "about", "quest", "thread");
    }

    private void addIfPresent(Set<String> target, String value) {
        if (value != null && !value.isBlank()) {
            target.add(value);
        }
    }

    private List<String> withDefaultTag(List<String> tags, String fallback) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        if (tags != null) {
            result.addAll(tags);
        }
        result.add(fallback);
        return new ArrayList<>(result);
    }

    private String questLabel(QuestNode quest) {
        return quest.getName() == null || quest.getName().isBlank() ? quest.getId() : quest.getName();
    }

    private String signalId(WorldSimState state, QuestNode quest, String kind, String sourceId) {
        return "questsig." + state.getWeek() + "." + safeId(quest.getId()) + "." + kind + "." + safeId(sourceId);
    }

    private String influenceFallbackId(GraphSnapshot.Influence info) {
        return safeId(info.getTargetAgentId()) + "." + safeId(info.getSourceNodeId()) + "." + safeId(info.getRumorId());
    }

    private String safeId(String value) {
        return value == null ? "none" : value.replaceAll("[^A-Za-z0-9_.-]", "_");
    }

    private double round3(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }

    private static class QuestStoryUpdate {
        private double storyPressure = 0.0;
        private double rumorPressure = 0.0;
        private double informationPressure = 0.0;
        private double incidentPressure = 0.0;
        private List<String> linkedRumorIds = List.of();
        private List<String> linkedInformationIds = List.of();
        private List<QuestStorySignal> newSignals = new ArrayList<>();

        private String primarySourceId() {
            return newSignals.isEmpty() ? null : firstNonNull(
                    newSignals.get(0).getSourceRumorId(),
                    newSignals.get(0).getSourceGraphInfluenceId(),
                    newSignals.get(0).getSourceEventId());
        }

        private String firstNonNull(String... values) {
            for (String value : values) {
                if (value != null) {
                    return value;
                }
            }
            return null;
        }
    }
}
