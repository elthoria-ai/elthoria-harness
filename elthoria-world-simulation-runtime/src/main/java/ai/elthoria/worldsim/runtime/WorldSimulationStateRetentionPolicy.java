package ai.elthoria.worldsim.runtime;

import ai.elthoria.worldsim.model.DelayedConsequence;
import ai.elthoria.worldsim.model.QuestStorySignal;
import ai.elthoria.worldsim.model.QuestNode;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Applies the bounded-retention rules that keep a persisted world state usable over long runs.
 *
 * <p>The policy is deliberately free of persistence and framework concerns so batch runners,
 * hosted services, and the single-player application can share the same retention behavior.</p>
 */
public final class WorldSimulationStateRetentionPolicy {

    public void retain(WorldSimState state) {
        if (state == null) {
            return;
        }
        if (state.getEventLedger() != null && state.getEventLedger().size() > 220) {
            state.setEventLedger(new ArrayList<>(state.getEventLedger()
                    .subList(state.getEventLedger().size() - 200, state.getEventLedger().size())));
        }

        if (state.getRumors() != null) {
            List<String> deadRumors = state.sortedRumorIds().stream()
                    .filter(id -> {
                        Rumor rumor = state.getRumors().get(id);
                        return rumor != null
                                && rumor.getVirality() < 0.03
                                && state.getWeek() - rumor.getCreatedWeek() > 4;
                    })
                    .toList();
            for (String rumorId : deadRumors) {
                state.getRumors().remove(rumorId);
                if (state.getRumorBeliefs() != null) {
                    state.getRumorBeliefs().values().forEach(beliefs -> beliefs.remove(rumorId));
                }
            }
        }

        if (state.getActiveIncidents() != null) {
            state.getActiveIncidents().removeIf(incident ->
                    incident != null && state.getWeek() - incident.getWeek() > 4);
        }
        if (state.getDelayedConsequences() != null) {
            state.getDelayedConsequences().removeIf(consequence ->
                    consequence != null
                            && consequence.getStatus() != DelayedConsequence.Status.Pending
                            && state.getWeek() - consequence.getCreatedWeek() > 8);
        }
        if (state.getQuests() != null) {
            state.getQuests().values().forEach(this::retainQuestSignals);
        }
        if (state.getPressurePackets() != null) {
            state.getPressurePackets().removeIf(packet ->
                    packet != null && packet.getMagnitude() < 0.03);
        }
        if (state.getWorldFacts() != null && state.getWorldFacts().size() > 400) {
            state.setWorldFacts(new ArrayList<>(state.getWorldFacts()
                    .subList(state.getWorldFacts().size() - 350, state.getWorldFacts().size())));
        }
    }

    private void retainQuestSignals(QuestNode quest) {
        if (quest == null || quest.getStorySignals() == null || quest.getStorySignals().size() <= 10) {
            return;
        }
        quest.setStorySignals(new ArrayList<>(quest.getStorySignals().stream()
                .sorted(Comparator.comparingInt(QuestStorySignal::getWeek).reversed()
                        .thenComparing(Comparator.comparingDouble(QuestStorySignal::getPressure).reversed()))
                .limit(10)
                .toList()));
    }
}
