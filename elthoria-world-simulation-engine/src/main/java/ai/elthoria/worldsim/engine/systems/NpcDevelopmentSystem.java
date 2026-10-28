package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentContinuity;
import ai.elthoria.worldsim.model.AgentPersonalEvent;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.PublicVector;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimKeys;
import ai.elthoria.worldsim.model.SimRegion;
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

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Long-term development for persistent and important NPCs: importance, experience,
 * skill growth, and personal event history. Runs after NPC planning so current goals
 * and faction/party pressure can influence what happens offscreen this week.
 */
@Component
public class NpcDevelopmentSystem {

    private static final String MODULE = "sim.npc_development";
    private static final int PERSONAL_EVENT_HISTORY_LIMIT = 40;

    public void updatePersistentNpcDevelopment(WorldSimState state, SimRng rng) {
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null || !agent.isActive() || agent.getRole() == AgentRole.PARTY) {
                continue;
            }
            normalizeDevelopmentCollections(agent);
            ImportanceSnapshot importance = calculateImportance(state, agent);
            applyImportance(state, agent, importance);
            if (agent.isPersistent() || agent.getImportance() >= 0.55) {
                maybeGeneratePersonalEvent(state, agent, rng);
            }
        }
    }

    private ImportanceSnapshot calculateImportance(WorldSimState state, SimAgent agent) {
        double score = 0.10;
        LinkedHashSet<String> tags = new LinkedHashSet<>();
        if (agent.getImportanceTags() != null) {
            tags.addAll(agent.getImportanceTags());
        }

        if (agent.getTier() == ActorTier.A) {
            score += 0.35;
            tags.add("tier_a");
        } else if (agent.getTier() == ActorTier.B) {
            score += 0.18;
            tags.add("tier_b");
        }
        if (agent.getSourceNpcId() != null || agent.getSourceNpcAgentId() != null) {
            score += 0.30;
            tags.add("campaign_npc");
        }
        if (importantRole(agent.getRole())) {
            score += switch (agent.getRole()) {
                case FACTION_HEAD -> 0.28;
                case ANTAGONIST_CANDIDATE -> 0.25;
                case ALLY, RIVAL -> 0.22;
                case QUEST_TARGET -> 0.20;
                case FAMILY -> 0.18;
                default -> 0.0;
            };
            tags.add("important_role");
        }
        if (isFactionHead(state, agent.getId())) {
            score += 0.20;
            tags.add("faction_head");
        }

        double partyScore = partyScore(agent);
        if (Math.abs(partyScore) > 0.35) {
            score += 0.20;
            tags.add("party_related");
        }
        if (Math.abs(partyScore) > 0.65) {
            score += 0.08;
        }
        if (partyRelationshipStrength(state, agent) > 0.20) {
            score += 0.12;
            tags.add("party_related");
        }
        if (referencesPartyGoal(state, agent)) {
            score += 0.08;
            tags.add("party_related");
        }
        if (agent.getPersonalEvents() != null && !agent.getPersonalEvents().isEmpty()) {
            score += 0.10;
            tags.add("recurring");
        }
        if (pressureFor(state, agent) > 0.45) {
            score += 0.08;
            tags.add("under_pressure");
        }
        if (agent.isPersistent()) {
            score = Math.max(score, Math.max(0.55, agent.getImportance()));
            tags.add("persistent");
        }

        boolean persistent = agent.isPersistent()
                || score >= 0.55
                || agent.getSourceNpcAgentId() != null;
        if (persistent) {
            tags.add("persistent");
            score = Math.max(score, 0.55);
        }
        return new ImportanceSnapshot(clamp01(score), persistent, new ArrayList<>(tags));
    }

    private void applyImportance(WorldSimState state, SimAgent agent, ImportanceSnapshot importance) {
        double oldImportance = agent.getImportance();
        boolean oldPersistent = agent.isPersistent();
        agent.setImportance(importance.score());
        agent.setPersistent(importance.persistent());
        agent.setImportanceTags(importance.tags());

        boolean material = oldPersistent || importance.persistent()
                || oldImportance >= 0.50 || importance.score() >= 0.50;
        if (!material || (Math.abs(oldImportance - importance.score()) < 0.04
                && oldPersistent == importance.persistent())) {
            return;
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("summary", agent.getName() + " is now tracked at " + pct(importance.score())
                + " importance" + (importance.persistent() ? " as a persistent NPC." : "."));
        payload.put("oldImportance", oldImportance);
        payload.put("importance", importance.score());
        payload.put("persistent", importance.persistent());
        payload.put("importanceTags", importance.tags());
        state.appendEvent(SimEvent.builder()
                .type(SimEvent.Type.NPC_IMPORTANCE_UPDATED)
                .actorId(agent.getId())
                .severity(importance.score())
                .visibility(0.05)
                .tags(List.of("npc_importance"))
                .payload(payload)
                .build());
    }

    private void maybeGeneratePersonalEvent(WorldSimState state, SimAgent agent, SimRng rng) {
        int week = state.getWeek();
        if (agent.getLastPersonalEventWeek() == week) {
            return;
        }
        if (agent.getLastPersonalEventWeek() >= week - 1 && agent.getImportance() < 0.75) {
            return;
        }

        double directPressure = pressureFor(state, agent);
        double chance = 0.08 + agent.getImportance() * 0.32 + directPressure * 0.18;
        if (agent.getRole() == AgentRole.FACTION_HEAD && factionPressure(state, agent) > 0.55) {
            chance += 0.15;
        }
        chance = Math.min(0.68, chance);
        if (rng.rollFloat(MODULE, agent.getId(), "personal_event.chance") > chance) {
            return;
        }

        AgentPersonalEvent event = buildPersonalEvent(state, agent, rng, directPressure);
        applyPersonalEvent(state, agent, event);
    }

    private AgentPersonalEvent buildPersonalEvent(WorldSimState state, SimAgent agent,
                                                  SimRng rng, double directPressure) {
        AgentPersonalEvent.Source source = chooseSource(state, agent, rng);
        double severity = clamp01(0.20 + agent.getImportance() * 0.20 + directPressure * 0.25);
        double visibility = source == AgentPersonalEvent.Source.PARTY ? 0.45 : 0.22;
        RelationshipTarget relationshipTarget = strongestRelationshipTarget(state, agent.getId());
        String partyId = state.getParty() == null ? null : state.getParty().getPartyAgentId();
        String factionId = agent.getFactionId();
        String regionId = agent.getLocationId();
        String targetId = null;
        boolean partyRelated = false;
        String summary;
        AgentPersonalEvent.Type type;
        Map<String, Double> skillDeltas = new LinkedHashMap<>();
        Map<String, Double> experienceDeltas = new LinkedHashMap<>();
        List<String> tags = new ArrayList<>();
        tags.add(source.name().toLowerCase(Locale.ROOT));

        switch (source) {
            case FACTION -> {
                SimFaction faction = factionId == null ? null : state.getFactions().get(factionId);
                boolean pressure = factionPressure(state, agent) > 0.55 || directPressure > 0.55;
                type = pressure ? AgentPersonalEvent.Type.FACTION_PRESSURE
                        : AgentPersonalEvent.Type.FACTION_ASSIGNMENT;
                targetId = factionId;
                severity = clamp01(severity + (pressure ? 0.15 : 0.05));
                visibility = 0.30;
                String factionName = faction == null ? "their faction" : faction.getName();
                summary = pressure
                        ? agent.getName() + " is pulled into a crisis inside " + factionName + "."
                        : agent.getName() + " takes on new work for " + factionName + ".";
                addDelta(skillDeltas, skillForFaction(faction, agent, rng), 0.020 + severity * 0.030);
                addDelta(skillDeltas, "politics", 0.015 + severity * 0.020);
                addDelta(experienceDeltas, "faction", 1.0 + severity * 2.0);
            }
            case PARTY -> {
                targetId = partyId;
                partyRelated = true;
                tags.add("party_related");
                if (partyScore(agent) >= 0) {
                    type = AgentPersonalEvent.Type.PARTY_ALLY_SUPPORT;
                    summary = agent.getName() + " quietly strengthens ties with the party.";
                    addDelta(skillDeltas, "charisma", 0.020 + severity * 0.025);
                    addDelta(skillDeltas, "resilience", 0.010 + severity * 0.015);
                    addDelta(experienceDeltas, "party_alliance", 1.0 + severity * 2.0);
                } else {
                    type = AgentPersonalEvent.Type.PARTY_RIVALRY;
                    summary = agent.getName() + " sharpens a rivalry with the party.";
                    addDelta(skillDeltas, "politics", 0.020 + severity * 0.025);
                    addDelta(skillDeltas, "stealth", 0.010 + severity * 0.015);
                    addDelta(experienceDeltas, "party_rivalry", 1.0 + severity * 2.0);
                }
                visibility = 0.50;
            }
            case RELATIONSHIP -> {
                type = AgentPersonalEvent.Type.RELATIONSHIP_SHIFT;
                targetId = relationshipTarget == null ? null : relationshipTarget.agentId();
                String targetName = targetId == null ? "a contact" : agentName(state, targetId);
                summary = agent.getName() + " has a consequential exchange with " + targetName + ".";
                addDelta(skillDeltas, "charisma", 0.018 + severity * 0.020);
                addDelta(skillDeltas, "etiquette", 0.014 + severity * 0.018);
                addDelta(experienceDeltas, "social", 1.0 + severity * 1.6);
            }
            case WORLD -> {
                type = AgentPersonalEvent.Type.WORLD_INCIDENT;
                String regionName = regionName(state, regionId);
                summary = agent.getName() + " is tested by unrest around " + regionName + ".";
                addDelta(skillDeltas, "resilience", 0.020 + severity * 0.030);
                addDelta(skillDeltas, worldSkill(state, agent, rng), 0.012 + severity * 0.020);
                addDelta(experienceDeltas, "survival", 1.0 + severity * 2.0);
                visibility = 0.35;
            }
            case PERSONAL -> {
                double roll = rng.rollFloat(MODULE, agent.getId(), "personal_event.personal_kind");
                if (roll < 0.45) {
                    type = AgentPersonalEvent.Type.PERSONAL_TRAINING;
                    summary = agent.getName() + " devotes time to training.";
                } else if (roll < 0.82) {
                    type = AgentPersonalEvent.Type.PERSONAL_OPPORTUNITY;
                    summary = agent.getName() + " finds a private opportunity.";
                } else {
                    type = AgentPersonalEvent.Type.PERSONAL_SETBACK;
                    summary = agent.getName() + " suffers a private setback.";
                    severity = clamp01(severity + 0.10);
                    tags.add("setback");
                }
                addDelta(skillDeltas, developmentSkill(agent, rng), 0.015 + severity * 0.025);
                addDelta(experienceDeltas, "personal", 0.8 + severity * 1.5);
            }
            default -> throw new IllegalStateException("Unhandled source: " + source);
        }

        String eventId = "npc_event." + state.getWeek() + "." + agent.getId() + "."
                + (agent.getPersonalEvents() == null ? 0 : agent.getPersonalEvents().size());
        return AgentPersonalEvent.builder()
                .id(eventId)
                .week(state.getWeek())
                .type(type)
                .source(source)
                .summary(summary)
                .actorId(agent.getId())
                .targetId(targetId)
                .factionId(factionId)
                .regionId(regionId)
                .partyRelated(partyRelated)
                .severity(severity)
                .visibility(visibility)
                .skillDeltas(skillDeltas)
                .experienceDeltas(experienceDeltas)
                .tags(tags)
                .build();
    }

    private AgentPersonalEvent.Source chooseSource(WorldSimState state, SimAgent agent, SimRng rng) {
        Map<String, Double> weights = new LinkedHashMap<>();
        double factionPressure = factionPressure(state, agent);
        if (agent.getFactionId() != null) {
            weights.put(AgentPersonalEvent.Source.FACTION.name(), 0.25 + factionPressure * 0.70);
        }
        double partyScore = Math.abs(partyScore(agent));
        double partyRelationship = partyRelationshipStrength(state, agent);
        if (partyScore > 0.30 || partyRelationship > 0.20 || referencesPartyGoal(state, agent)) {
            weights.put(AgentPersonalEvent.Source.PARTY.name(), 0.20 + partyScore * 0.55 + partyRelationship * 0.35);
        }
        RelationshipTarget strongest = strongestRelationshipTarget(state, agent.getId());
        if (strongest != null && strongest.score() > 0.20) {
            weights.put(AgentPersonalEvent.Source.RELATIONSHIP.name(), 0.18 + strongest.score() * 0.45);
        }
        double regionPressure = regionPressure(state, agent);
        if (regionPressure > 0.30) {
            weights.put(AgentPersonalEvent.Source.WORLD.name(), 0.15 + regionPressure * 0.55);
        }
        weights.put(AgentPersonalEvent.Source.PERSONAL.name(), 0.20);
        String picked = rng.pickWeighted(MODULE, agent.getId(), "personal_event.source", weights);
        return AgentPersonalEvent.Source.valueOf(picked);
    }

    public void applyPersonalEvent(WorldSimState state, SimAgent agent, AgentPersonalEvent event) {
        if (state == null || agent == null || event == null) {
            return;
        }
        if (event.getType() == null) {
            event.setType(AgentPersonalEvent.Type.PERSONAL_OPPORTUNITY);
        }
        if (event.getSource() == null) {
            event.setSource(AgentPersonalEvent.Source.PERSONAL);
        }
        normalizeDevelopmentCollections(agent);
        for (Map.Entry<String, Double> entry : event.getSkillDeltas().entrySet()) {
            if (entry.getKey() != null && SimKeys.SKILLS.contains(entry.getKey()) && entry.getValue() != null) {
                agent.getSkills().put(entry.getKey(), clamp01(agent.skill(entry.getKey()) + entry.getValue()));
            }
        }
        for (Map.Entry<String, Double> entry : event.getExperienceDeltas().entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                agent.getExperience().merge(entry.getKey(), entry.getValue(),
                        (oldValue, delta) -> Math.min(50.0, Math.max(0.0, oldValue + delta)));
            }
        }
        if (agent.getPublicVector() == null) {
            agent.setPublicVector(new PublicVector());
        }
        agent.getPublicVector().setAttention(clamp01(
                agent.getPublicVector().getAttention() + event.getVisibility() * 0.03));
        agent.getPersonalEvents().add(event);
        if (agent.getPersonalEvents().size() > PERSONAL_EVENT_HISTORY_LIMIT) {
            agent.setPersonalEvents(new ArrayList<>(agent.getPersonalEvents().subList(
                    agent.getPersonalEvents().size() - PERSONAL_EVENT_HISTORY_LIMIT,
                    agent.getPersonalEvents().size())));
        }
        agent.setLastPersonalEventWeek(state.getWeek());

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("summary", event.getSummary());
        payload.put("eventId", event.getId());
        payload.put("eventType", event.getType());
        payload.put("source", event.getSource());
        payload.put("partyRelated", event.isPartyRelated());
        payload.put("importance", agent.getImportance());
        payload.put("skillDeltas", event.getSkillDeltas());
        payload.put("experienceDeltas", event.getExperienceDeltas());
        state.appendEvent(SimEvent.builder()
                .type(SimEvent.Type.NPC_PERSONAL_EVENT)
                .actorId(agent.getId())
                .targetId(event.getTargetId())
                .sourceId(event.getFactionId())
                .severity(event.getSeverity())
                .visibility(event.getVisibility())
                .tags(event.getTags())
                .payload(payload)
                .build());
    }

    private void normalizeDevelopmentCollections(SimAgent agent) {
        if (agent.getSkills() == null) {
            agent.setSkills(new LinkedHashMap<>());
        }
        if (agent.getImportanceTags() == null) {
            agent.setImportanceTags(new ArrayList<>());
        }
        if (agent.getExperience() == null) {
            agent.setExperience(new LinkedHashMap<>());
        }
        if (agent.getPersonalEvents() == null) {
            agent.setPersonalEvents(new ArrayList<>());
        }
    }

    private boolean importantRole(AgentRole role) {
        return role == AgentRole.ALLY
                || role == AgentRole.RIVAL
                || role == AgentRole.ANTAGONIST_CANDIDATE
                || role == AgentRole.QUEST_TARGET
                || role == AgentRole.FACTION_HEAD
                || role == AgentRole.FAMILY;
    }

    private boolean isFactionHead(WorldSimState state, String agentId) {
        return state.getFactions().values().stream()
                .filter(Objects::nonNull)
                .anyMatch(faction -> agentId.equals(faction.getHeadAgentId()));
    }

    private double partyScore(SimAgent agent) {
        AgentContinuity continuity = agent.getContinuity();
        return continuity == null ? 0.0 : continuity.getPartyPredispositionScore();
    }

    private boolean referencesPartyGoal(WorldSimState state, SimAgent agent) {
        if (state.getParty() == null || state.getParty().getPartyAgentId() == null
                || agent.getContinuity() == null) {
            return false;
        }
        String partyId = state.getParty().getPartyAgentId();
        AgentContinuity continuity = agent.getContinuity();
        if (partyId.equals(continuity.getTargetId())) {
            return true;
        }
        String goalId = continuity.getCurrentGoalId();
        return goalId != null && (goalId.contains(partyId) || goalId.toLowerCase(Locale.ROOT).contains("party"));
    }

    private double partyRelationshipStrength(WorldSimState state, SimAgent agent) {
        if (state.getParty() == null || state.getParty().getPartyAgentId() == null) {
            return 0.0;
        }
        String partyId = state.getParty().getPartyAgentId();
        double forward = relationshipIntensity(state.relationship(agent.getId(), partyId));
        double reverse = relationshipIntensity(state.relationship(partyId, agent.getId()));
        return Math.max(forward, reverse);
    }

    private double relationshipIntensity(RelationshipVector vector) {
        if (vector == null) {
            return 0.0;
        }
        return Math.max(Math.max(Math.max(Math.abs(vector.getAffinity() - 0.5), Math.abs(vector.getTrust() - 0.5)),
                        Math.max(Math.abs(vector.getRespect() - 0.5), vector.getObligation())),
                Math.max(Math.max(vector.getSuspicion(), vector.getFear()), vector.getEnvy()));
    }

    private RelationshipTarget strongestRelationshipTarget(WorldSimState state, String agentId) {
        if (state.getRelationships() == null || state.getParty() == null) {
            return null;
        }
        String partyId = state.getParty().getPartyAgentId();
        Map<String, RelationshipVector> row = state.getRelationships().get(agentId);
        if (row == null || row.isEmpty()) {
            return null;
        }
        return row.entrySet().stream()
                .filter(entry -> entry.getKey() != null && !entry.getKey().equals(partyId))
                .filter(entry -> state.getAgents().containsKey(entry.getKey()))
                .map(entry -> new RelationshipTarget(entry.getKey(), relationshipIntensity(entry.getValue())))
                .filter(target -> target.score() > 0.15)
                .sorted(Comparator.comparingDouble(RelationshipTarget::score).reversed()
                        .thenComparing(RelationshipTarget::agentId))
                .findFirst()
                .orElse(null);
    }

    private double pressureFor(WorldSimState state, SimAgent agent) {
        double max = 0.0;
        for (PressurePacket packet : state.getPressurePackets()) {
            if (packet == null) {
                continue;
            }
            boolean affects = safeList(packet.getAffectedAgents()).contains(agent.getId())
                    || (agent.getFactionId() != null && safeList(packet.getAffectedFactions()).contains(agent.getFactionId()))
                    || (agent.getLocationId() != null && safeList(packet.getAffectedLocations()).contains(agent.getLocationId()));
            if (affects) {
                max = Math.max(max, clamp01(packet.getMagnitude() * 0.65 + packet.getUrgency() * 0.35));
            }
        }
        return Math.max(max, Math.max(factionPressure(state, agent), regionPressure(state, agent) * 0.85));
    }

    private double factionPressure(WorldSimState state, SimAgent agent) {
        if (agent.getFactionId() == null) {
            return 0.0;
        }
        SimFaction faction = state.getFactions().get(agent.getFactionId());
        if (faction == null) {
            return 0.0;
        }
        double corruption = faction.getCorruption() == null ? 0.0 : Math.max(
                Math.max(faction.getCorruption().getBriberyExposure(), faction.getCorruption().getEmbezzlementRisk()),
                Math.max(faction.getCorruption().getPatronageCapture(), faction.getCorruption().getWitnessTamperingReach()));
        double moraleStress = faction.getMorale() == null ? 0.0 : Math.max(
                faction.getMorale().getFatigue(), faction.getMorale().getGrievance());
        return clamp01(Math.max(Math.max(faction.getDesperation(), faction.getOpportunity()),
                Math.max(corruption, moraleStress)));
    }

    private double regionPressure(WorldSimState state, SimAgent agent) {
        if (agent.getLocationId() == null) {
            return 0.0;
        }
        SimRegion region = state.getRegions().get(agent.getLocationId());
        if (region == null) {
            return 0.0;
        }
        return clamp01(Math.max(region.getLocalUnrest(), region.getLocalFear()));
    }

    private String skillForFaction(SimFaction faction, SimAgent agent, SimRng rng) {
        String type = faction == null || faction.getType() == null ? "" : faction.getType().toLowerCase(Locale.ROOT);
        if (type.contains("merchant") || type.contains("trade")) {
            return "commerce";
        }
        if (type.contains("temple") || type.contains("faith")) {
            return "divinePower";
        }
        if (type.contains("military") || type.contains("guard") || type.contains("army")) {
            return "swordplay";
        }
        if (type.contains("spy") || type.contains("criminal")) {
            return "stealth";
        }
        if (type.contains("academy") || type.contains("mage")) {
            return "magic";
        }
        return developmentSkill(agent, rng);
    }

    private String worldSkill(WorldSimState state, SimAgent agent, SimRng rng) {
        SimRegion region = agent.getLocationId() == null ? null : state.getRegions().get(agent.getLocationId());
        if (region != null && region.getLocalFear() > region.getLocalUnrest()) {
            return "swordplay";
        }
        return rng.pickOne(MODULE, agent.getId(), "world_skill", List.of("intelligence", "resilience", "stealth"));
    }

    private String developmentSkill(SimAgent agent, SimRng rng) {
        String context = ((agent.getContinuity() == null ? "" : agent.getContinuity().getCurrentActionLabel())
                + " " + agent.getRole()).toLowerCase(Locale.ROOT);
        if (context.contains("rumor") || context.contains("investigat") || context.contains("secret")) {
            return "intelligence";
        }
        if (context.contains("scheme") || context.contains("spy") || context.contains("covert")) {
            return "stealth";
        }
        if (context.contains("trade") || context.contains("merchant") || context.contains("resource")) {
            return "commerce";
        }
        if (context.contains("temple") || context.contains("prayer") || context.contains("faith")) {
            return "divinePower";
        }
        if (context.contains("magic") || context.contains("arcane")) {
            return "magic";
        }
        if (context.contains("guard") || context.contains("fight") || context.contains("war")) {
            return "swordplay";
        }
        if (context.contains("court") || context.contains("noble") || context.contains("politic")) {
            return "politics";
        }
        if (context.contains("recover") || context.contains("surviv")) {
            return "resilience";
        }
        return rng.pickOne(MODULE, agent.getId(), "development_skill", SimKeys.SKILLS);
    }

    private void addDelta(Map<String, Double> deltas, String key, double value) {
        if (key != null && value > 0) {
            deltas.merge(key, value, Double::sum);
        }
    }

    private List<String> safeList(List<String> values) {
        return values == null ? List.of() : values;
    }

    private String agentName(WorldSimState state, String agentId) {
        SimAgent agent = state.getAgents().get(agentId);
        return agent == null || agent.getName() == null ? agentId : agent.getName();
    }

    private String regionName(WorldSimState state, String regionId) {
        SimRegion region = regionId == null ? null : state.getRegions().get(regionId);
        return region == null || region.getName() == null ? "their region" : region.getName();
    }

    private String pct(double value) {
        return Math.round(clamp01(value) * 100) + "%";
    }

    private record ImportanceSnapshot(double score, boolean persistent, List<String> tags) {
    }

    private record RelationshipTarget(String agentId, double score) {
    }
}
