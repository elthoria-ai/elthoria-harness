package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.engine.systems.GraphReasoningSystem;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.WorldFact;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import ai.kompile.graph.reasoning.fol.MebnInferenceService;
import ai.kompile.graph.reasoning.mebn.MTheory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * MEBN-based narrative inference: for each significant narrative event this week, runs a
 * propagation theory over the relevant intrigue graph edges to compute per-agent posteriors
 * for likely beneficiaries or operators, then seeds suspicion Rumors and world facts.
 *
 * <p>DETERMINISM CONTRACT: all iteration over posteriors is sorted (value desc, then key asc);
 * rumor ids embed the week number so same-seed re-runs produce the same ids. No wall-clock
 * or Random is consumed.
 *
 * <p>MEBN propagation strength defaults to {@link #DEFAULT_PROPAGATION_STRENGTH} and can be
 * tuned via {@link RuleWeightLearningService} ({@code kind="mebn.*"} or {@code learnMebnTheory}).
 */
@Slf4j
@Component
public class NarrativeInferenceService {

    private static final double POSTERIOR_THRESHOLD = 0.55;
    private static final int MAX_SUSPECTS_PER_EVENT = 3;
    private static final double DEFAULT_PROPAGATION_STRENGTH = 0.6;
    private volatile double propagationStrength = DEFAULT_PROPAGATION_STRENGTH;

    public void setPropagationStrength(double strength) {
        this.propagationStrength = Double.isFinite(strength)
                ? Math.max(0.15, Math.min(0.95, strength))
                : DEFAULT_PROPAGATION_STRENGTH;
    }

    public double getPropagationStrength() {
        return propagationStrength;
    }
    private static final List<String> BETRAYAL_TERMS = List.of(
            "betray", "betrayal", "traitor", "treason", "defect", "turncoat", "double agent");
    private static final List<String> COUP_TERMS = List.of(
            "coup", "overthrow", "usurp", "usurper", "succession", "throne", "regime", "leadership vacuum");
    private static final List<String> SABOTAGE_TERMS = List.of(
            "sabotage", "sabotaged", "ambush", "derail", "undermine", "false evidence", "witness tampering");

    /**
     * Run MEBN inference for narrative events this week. Rebuilds the graph internally
     * (same pattern as ForesightService) so the Build stays encapsulated.
     */
    public void runNarrativeInference(WorldSimState state, GraphReasoningSystem graphSystem) {
        GameSettings.GraphReasoning settings = state.getGameSettings().getGraphReasoning();
        if (!settings.isMebnEnabled()) {
            return;
        }

        // Gather this week's narrative events, sorted for determinism, capped by maxSsbnPerWeek.
        List<NarrativeEvent> narrativeEvents = state.getEventLedger().stream()
                .filter(e -> e.getWeek() == state.getWeek())
                .map(e -> classifyEvent(state, e))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing((NarrativeEvent e) -> e.kind().sortKey)
                        .thenComparing(NarrativeEvent::eventKey)
                        .thenComparing(NarrativeEvent::focusId))
                .limit(settings.getMaxSsbnPerWeek())
                .toList();

        if (narrativeEvents.isEmpty()) {
            return;
        }

        // Build the graph once for all MEBN passes this week (same pattern as ForesightService)
        GraphReasoningSystem.Build build;
        try {
            build = graphSystem.buildGraph(state);
        } catch (RuntimeException e) {
            log.warn("MEBN pass skipped — graph build failed: {}", e.getMessage());
            return;
        }

        String runId = state.getSeed() + ":" + state.getWeek();
        MebnInferenceService mebn = new MebnInferenceService();
        List<WorldFact> mebnFacts = new ArrayList<>();

        for (NarrativeEvent event : narrativeEvents) {
            if (event.focusId() == null || !build.graph.containsEntity(event.focusId())) {
                continue;
            }
            try {
                processNarrativeEvent(state, build, mebn, event, runId, mebnFacts);
            } catch (RuntimeException e) {
                // MEBN inference is advisory; never fail the tick
                log.debug("MEBN inference skipped for {} around {}: {}",
                        event.kind().sortKey, event.focusId(), e.getMessage());
            }
        }

        // Append mebn facts (no duplicates by atomKey)
        Set<String> existingKeys = new LinkedHashSet<>();
        state.getWorldFacts().forEach(f -> existingKeys.add(f.getAtomKey()));
        for (WorldFact fact : mebnFacts) {
            if (existingKeys.add(fact.getAtomKey())) {
                state.getWorldFacts().add(fact);
            }
        }
    }

    private void processNarrativeEvent(WorldSimState state, GraphReasoningSystem.Build build,
                                       MebnInferenceService mebn,
                                       NarrativeEvent event, String runId,
                                       List<WorldFact> mebnFacts) {
        Map<String, Double> posteriors = inferPosteriors(state, build, mebn, event);

        // Sort deterministically: value desc, then key asc (no wall-clock, no HashMap iteration)
        List<Map.Entry<String, Double>> candidates = posteriors.entrySet().stream()
                .filter(e -> !e.getKey().equals(event.focusId())
                        && e.getValue() > POSTERIOR_THRESHOLD
                        && state.getAgents().containsKey(e.getKey()))
                .sorted(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(MAX_SUSPECTS_PER_EVENT)
                .toList();

        String focusName = labelFor(state, event.focusId());

        for (Map.Entry<String, Double> entry : candidates) {
            String candidateId = entry.getKey();
            double posterior = entry.getValue();
            SimAgent candidate = state.getAgents().get(candidateId);
            if (candidate == null) {
                continue;
            }

            // Seed suspicion rumor (idempotent: skip if already exists for this event+candidate)
            String rumorId = rumorId(state, event, candidateId);
            if (!state.getRumors().containsKey(rumorId)) {
                state.getRumors().put(rumorId, Rumor.builder()
                        .id(rumorId)
                        .claimType(event.kind().claimType)
                        .subject(candidateId)
                        .summary(summaryFor(event, candidate, focusName))
                        .truthValue(0.3)
                        .virality(clamp01(0.3 + 0.4 * posterior))
                        .evidenceQuality(0.2)
                        .scandalValue(0.4)
                        .createdWeek(state.getWeek())
                        .build());
            }

            // Project posterior as a world fact for explain/TMS layer
            String atomKey = atomKey(event, candidateId);
            mebnFacts.add(WorldFact.builder()
                    .atomKey(atomKey)
                    .value(posterior)
                    .confidence(posterior)
                    .supportingFactKeys(List.of(supportKey(event)))
                    .supportingRuleIds(List.of(ruleId(event)))
                    .runId(runId)
                    .week(state.getWeek())
                    .build());
        }
    }

    private Map<String, Double> inferPosteriors(WorldSimState state, GraphReasoningSystem.Build build,
                                                MebnInferenceService mebn,
                                                NarrativeEvent event) {
        String entityType = build.graph.entity(event.focusId())
                .map(entity -> entity.type())
                .filter(type -> type != null && !type.isBlank())
                .orElse(null);
        Map<String, Double> merged = new LinkedHashMap<>();
        if (entityType == null) {
            mergeStructuralPosteriors(state, event, merged);
            return merged;
        }
        Map<String, Integer> findings = new LinkedHashMap<>();
        findings.put(event.kind().predicate + "(" + event.focusId() + ")", 1);

        for (String relationType : event.relationTypes()) {
            MTheory theory = MebnInferenceService.buildPropagationTheory(
                    build.graph, entityType, relationType, event.kind().predicate, propagationStrength);
            Map<String, Double> posteriors = mebn.infer(build.graph, theory, findings);
            posteriors.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(e -> {
                        String entityId = projectPosteriorEntity(event, e.getKey());
                        if (entityId != null && state.getAgents().containsKey(entityId)) {
                            merged.merge(entityId, e.getValue(), Math::max);
                        }
                    });
        }
        mergeStructuralPosteriors(state, event, merged);
        return merged;
    }

    private String projectPosteriorEntity(NarrativeEvent event, String atomKey) {
        String[] prefixes = {
                event.kind().predicate + "Prop(",
                event.kind().predicate + "("
        };
        for (String prefix : prefixes) {
            if (atomKey.startsWith(prefix) && atomKey.endsWith(")")) {
                String entityId = atomKey.substring(prefix.length(), atomKey.length() - 1);
                if (!entityId.isBlank() && !entityId.contains(",")) {
                    return entityId;
                }
            }
        }
        return null;
    }

    private void mergeStructuralPosteriors(WorldSimState state, NarrativeEvent event,
                                           Map<String, Double> merged) {
        if (event.kind() == NarrativeKind.DEATH) {
            return;
        }
        for (String relationType : event.relationTypes()) {
            switch (relationType) {
                case "relationship" -> mergeRelationshipPosteriors(state, event.focusId(), merged);
                case "faction_membership" -> mergeFactionMembershipPosteriors(state, event.focusId(), merged);
                case "household" -> mergeHouseholdPosteriors(state, event.focusId(), merged);
                case "questTargets", "questGiver" -> mergeQuestPosteriors(state, event.focusId(), merged);
                default -> {
                }
            }
        }
    }

    private void mergeRelationshipPosteriors(WorldSimState state, String focusId,
                                             Map<String, Double> merged) {
        Map<String, Double> scores = new LinkedHashMap<>();
        Map<String, ai.elthoria.worldsim.model.RelationshipVector> outgoing = state.getRelationships().get(focusId);
        if (outgoing != null) {
            outgoing.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(e -> scores.merge(e.getKey(), relationshipScore(e.getValue()), Math::max));
        }
        for (String fromId : sortedKeys(state.getRelationships())) {
            Map<String, ai.elthoria.worldsim.model.RelationshipVector> row = state.getRelationships().get(fromId);
            if (row != null && row.containsKey(focusId)) {
                scores.merge(fromId, relationshipScore(row.get(focusId)), Math::max);
            }
        }
        scores.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> mergeAgentPosterior(state, focusId, merged, e.getKey(), e.getValue()));
    }

    private double relationshipScore(ai.elthoria.worldsim.model.RelationshipVector vector) {
        if (vector == null) {
            return 0.0;
        }
        double strength = clamp01((vector.getTrust() + vector.getAffinity()) / 2.0);
        return clamp01(0.3 + strength * 0.5);
    }

    private void mergeFactionMembershipPosteriors(WorldSimState state, String focusId,
                                                  Map<String, Double> merged) {
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null) {
                continue;
            }
            boolean member = focusId.equals(agent.getFactionId())
                    || (agent.getFactionIds() != null && agent.getFactionIds().contains(focusId));
            if (member) {
                mergeAgentPosterior(state, focusId, merged, agentId, clamp01(0.58 + agent.getImportance() * 0.2));
            }
        }
    }

    private void mergeHouseholdPosteriors(WorldSimState state, String focusId,
                                          Map<String, Double> merged) {
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent != null && focusId.equals(agent.getHouseId())) {
                mergeAgentPosterior(state, focusId, merged, agentId, clamp01(0.58 + agent.getImportance() * 0.2));
            }
        }
    }

    private void mergeQuestPosteriors(WorldSimState state, String focusId,
                                      Map<String, Double> merged) {
        var quest = state.getQuests().get(focusId);
        if (quest == null) {
            return;
        }
        mergeAgentPosterior(state, focusId, merged, quest.getTargetAgentId(), 0.68);
        mergeAgentPosterior(state, focusId, merged, quest.getGiverAgentId(), 0.62);
    }

    private void mergeAgentPosterior(WorldSimState state, String focusId, Map<String, Double> merged,
                                     String agentId, double score) {
        if (agentId == null || agentId.equals(focusId) || !state.getAgents().containsKey(agentId)) {
            return;
        }
        merged.merge(agentId, clamp01(score), Math::max);
    }

    private List<String> sortedKeys(Map<String, ?> map) {
        return map == null ? List.of() : map.keySet().stream().sorted().toList();
    }

    private NarrativeEvent classifyEvent(WorldSimState state, SimEvent event) {
        if (event.getType() == SimEvent.Type.AGENT_DEATH_APPLIED) {
            String focusId = directKnownEntityId(state, event.getActorId());
            return focusId == null ? null : new NarrativeEvent(
                    NarrativeKind.DEATH, event, focusId, List.of("relationship"));
        }

        String text = eventText(event);
        boolean narrativeTextEvent = isNarrativeTextEvent(event.getType());
        if (narrativeTextEvent && containsAny(text, BETRAYAL_TERMS)) {
            String focusId = focusForAgentEvent(state, event, text);
            if (focusId != null) {
                return new NarrativeEvent(NarrativeKind.BETRAYAL, event, focusId, List.of("relationship"));
            }
        }

        if (isCoupType(event.getType()) || (narrativeTextEvent && containsAny(text, COUP_TERMS))) {
            String focusId = focusForInstitutionalEvent(state, event, text);
            if (focusId != null) {
                return new NarrativeEvent(NarrativeKind.COUP, event, focusId, relationTypesForCoup(state, focusId));
            }
        }

        if (narrativeTextEvent && containsAny(text, SABOTAGE_TERMS)) {
            String focusId = focusForQuestEvent(state, event, text);
            if (focusId != null) {
                return new NarrativeEvent(NarrativeKind.SABOTAGE, event, focusId, relationTypesForSabotage(state, focusId));
            }
        }

        return null;
    }

    private boolean isCoupType(SimEvent.Type type) {
        return type == SimEvent.Type.GOVERNMENT_COLLAPSE_UPDATED
                || type == SimEvent.Type.HOUSE_COLLAPSE_UPDATED
                || type == SimEvent.Type.FACTION_COLLAPSE_UPDATED;
    }

    private boolean isNarrativeTextEvent(SimEvent.Type type) {
        return type == SimEvent.Type.WORLD_EVENT_INGESTED
                || type == SimEvent.Type.QUEST_STORY_UPDATED
                || type == SimEvent.Type.FACTION_RELATION_UPDATED
                || type == SimEvent.Type.FACTION_POLICY_UPDATED
                || type == SimEvent.Type.COVERT_INFO_LEAK
                || type == SimEvent.Type.PARTY_ACTION;
    }

    private String focusForAgentEvent(WorldSimState state, SimEvent event, String text) {
        String direct = firstAgentId(state, event.getTargetId(), event.getActorId(), event.getSourceId());
        return direct != null ? direct : mentionedAgentId(state, text);
    }

    private String focusForInstitutionalEvent(WorldSimState state, SimEvent event, String text) {
        String direct = firstKnownEntityId(state, event.getTargetId(), event.getActorId(), event.getSourceId());
        if (direct != null) {
            return direct;
        }
        String institution = mentionedInstitutionId(state, text);
        return institution != null ? institution : mentionedAgentId(state, text);
    }

    private String focusForQuestEvent(WorldSimState state, SimEvent event, String text) {
        String directQuest = firstQuestId(state, event.getTargetId(), event.getSourceId(), event.getActorId());
        if (directQuest != null) {
            return directQuest;
        }
        String mentionedQuest = mentionedQuestId(state, text);
        if (mentionedQuest != null) {
            return mentionedQuest;
        }
        return focusForAgentEvent(state, event, text);
    }

    private List<String> relationTypesForCoup(WorldSimState state, String focusId) {
        if (state.getFactions().containsKey(focusId)) {
            return List.of("faction_membership", "faction_relation");
        }
        if (state.getHouses().containsKey(focusId)) {
            return List.of("household");
        }
        return List.of("relationship");
    }

    private List<String> relationTypesForSabotage(WorldSimState state, String focusId) {
        if (state.getQuests().containsKey(focusId)) {
            return List.of("questTargets", "questGiver", "questStorySignal");
        }
        return List.of("relationship");
    }

    private String firstKnownEntityId(WorldSimState state, String... ids) {
        for (String id : ids) {
            String knownId = directKnownEntityId(state, id);
            if (knownId != null) {
                return knownId;
            }
        }
        return null;
    }

    private String firstAgentId(WorldSimState state, String... ids) {
        for (String id : ids) {
            if (id != null && state.getAgents().containsKey(id)) {
                return id;
            }
        }
        return null;
    }

    private String firstQuestId(WorldSimState state, String... ids) {
        for (String id : ids) {
            if (id != null && state.getQuests().containsKey(id)) {
                return id;
            }
        }
        return null;
    }

    private String directKnownEntityId(WorldSimState state, String id) {
        if (id == null) {
            return null;
        }
        if (state.getAgents().containsKey(id)
                || state.getFactions().containsKey(id)
                || state.getHouses().containsKey(id)
                || state.getRegions().containsKey(id)
                || state.getSettlements().containsKey(id)
                || state.getQuests().containsKey(id)
                || state.getLoreObjects().containsKey(id)) {
            return id;
        }
        return null;
    }

    private String mentionedAgentId(WorldSimState state, String text) {
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            String name = agent == null ? null : agent.getName();
            if (name != null && name.length() >= 3 && text.contains(name.toLowerCase(Locale.ROOT))) {
                return agentId;
            }
        }
        return null;
    }

    private String mentionedInstitutionId(WorldSimState state, String text) {
        for (String factionId : state.sortedFactionIds()) {
            String name = state.getFactions().get(factionId).getName();
            if (name != null && name.length() >= 3 && text.contains(name.toLowerCase(Locale.ROOT))) {
                return factionId;
            }
        }
        for (String houseId : state.sortedHouseIds()) {
            String name = state.getHouses().get(houseId).getName();
            if (name != null && name.length() >= 3 && text.contains(name.toLowerCase(Locale.ROOT))) {
                return houseId;
            }
        }
        return null;
    }

    private String mentionedQuestId(WorldSimState state, String text) {
        for (String questId : new TreeSet<>(state.getQuests().keySet())) {
            String name = state.getQuests().get(questId).getName();
            if (name != null && name.length() >= 3 && text.contains(name.toLowerCase(Locale.ROOT))) {
                return questId;
            }
        }
        return null;
    }

    private boolean containsAny(String text, List<String> terms) {
        for (String term : terms) {
            if (text.contains(term)) {
                return true;
            }
        }
        return false;
    }

    private String eventText(SimEvent event) {
        StringBuilder text = new StringBuilder(event.getType() == null ? "" : event.getType().name());
        if (event.getTags() != null) {
            event.getTags().forEach(tag -> text.append(' ').append(tag));
        }
        if (event.getPayload() != null) {
            event.getPayload().forEach((key, value) -> text.append(' ')
                    .append(key == null ? "" : key)
                    .append(' ')
                    .append(value == null ? "" : value));
        }
        return text.toString().toLowerCase(Locale.ROOT);
    }

    private String labelFor(WorldSimState state, String entityId) {
        if (state.getAgents().containsKey(entityId)) {
            SimAgent agent = state.getAgents().get(entityId);
            return agent.getName() == null ? entityId : agent.getName();
        }
        if (state.getFactions().containsKey(entityId)) {
            String name = state.getFactions().get(entityId).getName();
            return name == null ? entityId : name;
        }
        if (state.getHouses().containsKey(entityId)) {
            String name = state.getHouses().get(entityId).getName();
            return name == null ? entityId : name;
        }
        if (state.getQuests().containsKey(entityId)) {
            String name = state.getQuests().get(entityId).getName();
            return name == null ? entityId : name;
        }
        return entityId;
    }

    private String summaryFor(NarrativeEvent event, SimAgent candidate, String focusName) {
        String candidateName = candidate.getName() == null ? candidate.getId() : candidate.getName();
        return switch (event.kind()) {
            case DEATH -> "Whispers say " + candidateName
                    + " stood to gain from " + focusName + "'s death";
            case BETRAYAL -> "Whispers say " + candidateName
                    + " may have exploited the betrayal around " + focusName;
            case COUP -> "Whispers say " + candidateName
                    + " stood to gain from the coup around " + focusName;
            case SABOTAGE -> "Whispers say " + candidateName
                    + " may have steered the sabotage around " + focusName;
        };
    }

    private String rumorId(WorldSimState state, NarrativeEvent event, String candidateId) {
        if (event.kind() == NarrativeKind.DEATH) {
            return "rum.mebn." + state.getWeek() + "." + candidateId;
        }
        return "rum.mebn." + event.kind().sortKey + "." + state.getWeek()
                + "." + event.eventKey() + "." + candidateId;
    }

    private String atomKey(NarrativeEvent event, String candidateId) {
        if (event.kind() == NarrativeKind.DEATH) {
            return "mebn.benefits." + candidateId;
        }
        return "mebn." + event.kind().sortKey + "." + event.eventKey() + "." + candidateId;
    }

    private String supportKey(NarrativeEvent event) {
        if (event.kind() == NarrativeKind.DEATH) {
            return "AgentDeath(" + event.focusId() + ")";
        }
        return "NarrativeEvent(" + event.kind().sortKey + "," + event.focusId() + "," + event.eventKey() + ")";
    }

    private String ruleId(NarrativeEvent event) {
        if (event.kind() == NarrativeKind.DEATH) {
            return "mebn.propagation";
        }
        return "mebn.propagation." + event.kind().sortKey;
    }

    private enum NarrativeKind {
        DEATH("death", "benefitsFrom", Rumor.ClaimType.treason),
        BETRAYAL("betrayal", "exploitsBetrayal", Rumor.ClaimType.double_agent),
        COUP("coup", "benefitsFromCoup", Rumor.ClaimType.office_purge),
        SABOTAGE("sabotage", "sabotagesQuest", Rumor.ClaimType.false_evidence);

        private final String sortKey;
        private final String predicate;
        private final Rumor.ClaimType claimType;

        NarrativeKind(String sortKey, String predicate, Rumor.ClaimType claimType) {
            this.sortKey = sortKey;
            this.predicate = predicate;
            this.claimType = claimType;
        }
    }

    private record NarrativeEvent(NarrativeKind kind, SimEvent source, String focusId,
                                  List<String> relationTypes) {

        private String eventKey() {
            if (source.getId() != null && !source.getId().isBlank()) {
                return sanitizeKey(source.getId());
            }
            String basis = kind.sortKey + ":" + focusId + ":" + source.getWeek() + ":" + source.getType();
            return kind.sortKey + "." + Integer.toUnsignedString(basis.hashCode());
        }

        private static String sanitizeKey(String value) {
            return value.replaceAll("[^A-Za-z0-9_.-]", "_");
        }
    }
}
