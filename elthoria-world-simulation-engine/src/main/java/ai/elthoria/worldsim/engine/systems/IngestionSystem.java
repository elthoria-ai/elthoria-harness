package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimMath;
import ai.elthoria.worldsim.model.AgentContinuity;
import ai.elthoria.worldsim.model.AgentStatus;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.DelayedConsequence;
import ai.elthoria.worldsim.model.InboundWorldEvent;
import ai.elthoria.worldsim.model.PartyState;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.RelationshipProvenance;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Stateless system that processes GM-submitted InboundWorldEvents in submission
 * order (no sorting — submission order is the deterministic contract for
 * external events), applying state mutations and appending WORLD_EVENT_INGESTED
 * for every processed event.
 */
@Component
public class IngestionSystem {

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    /**
     * Drain all pending world events, apply their state mutations, and clear the
     * pending queue. Each event appends WORLD_EVENT_INGESTED (and type-specific
     * events such as AGENT_DEATH_APPLIED). Order matches list order — do NOT sort.
     *
     * <p>Events whose local truth was already written on arrival
     * ({@link InboundWorldEvent#isImmediateApplied()}) skip the local mutation here and
     * contribute only the world's reaction, so live application never double-writes.
     */
    public void applyInboundWorldEvents(WorldSimState state) {
        List<InboundWorldEvent> events = new ArrayList<>(state.getPendingWorldEvents());

        for (InboundWorldEvent event : events) {
            boolean localOwed = !event.isImmediateApplied();
            try {
                switch (event.getType()) {
                    case NPC_DEATH -> {
                        if (localOwed) {
                            applyNpcDeathLocal(state, event);
                        }
                        reactToNpcDeath(state, event);
                    }
                    case NPC_STATUS_CHANGE -> {
                        if (localOwed) {
                            applyNpcStatusLocal(state, event);
                        }
                        reactToNpcStatusChange(state, event);
                    }
                    case LOCATION_STATUS_CHANGE -> {
                        if (localOwed) {
                            applyLocationStatusLocal(state, event);
                        }
                        reactToLocationStatusChange(state, event);
                    }
                    case FACTION_EVENT -> {
                        if (localOwed) {
                            applyFactionEventLocal(state, event);
                        }
                        reactToFactionEvent(state, event);
                    }
                    case PARTY_MEMBER_DEATH, PARTY_MEMBER_STATUS -> {
                        if (localOwed) {
                            applyPartyMemberStatusLocal(state, event);
                        }
                        reactToPartyMemberStatus(state, event);
                    }
                    case CUSTOM_GM_EVENT -> handleCustomGmEvent(state, event);
                }
            } catch (Exception ignored) {
                // Never crash the tick; log via event and move on.
            }
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.WORLD_EVENT_INGESTED)
                    .severity(event.getSeverity())
                    .visibility(0.5)
                    .payload(Map.of(
                            "type", event.getType().name(),
                            "description", event.getDescription() != null
                                    ? event.getDescription() : ""))
                    .build());
        }

        state.getPendingWorldEvents().clear();
    }

    /**
     * Write only the local, order-independent truth of an event into the world right now:
     * this NPC is dead, this town burned, this party member fell. No rumors, no pressure,
     * no succession — those need the tick's ordering and seeded RNG to stay reproducible,
     * and are applied when {@link #applyInboundWorldEvents} next runs.
     *
     * <p>Marks the event so the tick does not repeat the mutation. Safe to call outside a
     * tick; never throws.
     *
     * @return true when the world state actually changed (worth persisting and pushing)
     */
    public boolean applyImmediateEffects(WorldSimState state, InboundWorldEvent event) {
        if (state == null || event == null || event.isImmediateApplied()) {
            return false;
        }
        boolean changed;
        try {
            changed = switch (event.getType()) {
                case NPC_DEATH -> applyNpcDeathLocal(state, event);
                case NPC_STATUS_CHANGE -> applyNpcStatusLocal(state, event);
                case LOCATION_STATUS_CHANGE -> applyLocationStatusLocal(state, event);
                case FACTION_EVENT -> applyFactionEventLocal(state, event);
                case PARTY_MEMBER_DEATH, PARTY_MEMBER_STATUS ->
                        applyPartyMemberStatusLocal(state, event);
                // A freeform GM event has no local truth to write — it is pure reaction.
                case CUSTOM_GM_EVENT -> false;
            };
        } catch (RuntimeException e) {
            return false;
        }
        event.setImmediateApplied(true);
        if (changed) {
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.WORLD_EVENT_APPLIED_LIVE)
                    .severity(event.getSeverity())
                    .visibility(0.6)
                    .payload(Map.of(
                            "type", event.getType().name(),
                            "description", event.getDescription() != null
                                    ? event.getDescription() : ""))
                    .build());
        }
        return changed;
    }

    // -----------------------------------------------------------------------
    // Per-type handlers — each split into the local truth (applied the moment the
    // event arrives) and the world's reaction (applied at the weekly tick).
    // -----------------------------------------------------------------------

    /** Local truth of a death: this agent has stopped. Nobody has heard about it yet. */
    private boolean applyNpcDeathLocal(WorldSimState state, InboundWorldEvent event) {
        SimAgent dead = findAgentByNpcId(state, event.getNpcId());
        if (dead == null || dead.getStatus() == AgentStatus.DEAD) return false;

        dead.setStatus(AgentStatus.DEAD);
        dead.getGoals().clear();
        dead.getContinuity().setCurrentActionState(AgentContinuity.ActionState.Idle);
        dead.getContinuity().setCurrentActionLabel("Dead");
        return true;
    }

    /** The world's answer to a death: grief, vacancy, rumor, aftershock. */
    private void reactToNpcDeath(WorldSimState state, InboundWorldEvent event) {
        int week = state.getWeek();
        double severity = event.getSeverity();

        // Find agent by sourceNpcId, fallback to synthetic id.
        SimAgent dead = findAgentByNpcId(state, event.getNpcId());
        if (dead == null) return;

        // Relationship tombstoning — grief for every active agent that trusted the deceased.
        for (String observerId : state.sortedAgentIds()) {
            if (observerId.equals(dead.getId())) continue;
            SimAgent observer = state.getAgents().get(observerId);
            if (!observer.isActive()) continue;
            RelationshipVector rv = state.relationship(observerId, dead.getId());
            if (rv != null && rv.getTrust() >= 0.5) {
                double stress = observer.getNeeds().getOrDefault("stress", 0.0);
                observer.getNeeds().put("stress", SimMath.clamp01(stress + 0.1));
                state.getRelationshipProvenance().add(RelationshipProvenance.builder()
                        .fromAgentId(observerId)
                        .toAgentId(dead.getId())
                        .reason(RelationshipProvenance.Reason.WorldEventEffect)
                        .detail("grief_npc_death")
                        .week(week)
                        .build());
            }
        }

        // Faction head vacancy.
        for (String factionId : state.sortedFactionIds()) {
            SimFaction faction = state.getFactions().get(factionId);
            if (dead.getId().equals(faction.getHeadAgentId())) {
                faction.setHeadAgentId(null);
                faction.setDesperation(SimMath.clamp01(faction.getDesperation() + 0.15));
                // Succession pressure packet.
                addPressurePacket(state, PressurePacket.Source.succession, 0.6, 0.7, 0.5,
                        List.of("succession", "leadership_vacuum", "faction:" + factionId));
                // Matching succession situation.
                addSituation(state, CharacterSituation.Source.succession, 0.6, 0.5,
                        "Leadership vacuum after death of " + deadName(dead)
                                + " in " + factionId,
                        event.getDescription(), List.of("succession", "faction:" + factionId));
            }
        }

        // House head vacancy.
        for (String houseId : state.sortedHouseIds()) {
            SimHouse house = state.getHouses().get(houseId);
            if (dead.getId().equals(house.getHeadAgentId())) {
                house.setHeadAgentId(null);
                house.setScandalExposure(SimMath.clamp01(house.getScandalExposure() + 0.1));
                addPressurePacket(state, PressurePacket.Source.scheme, 0.5, 0.4, 0.4,
                        List.of("house_crisis", "house:" + houseId));
            }
        }

        // Death rumor.
        Rumor.ClaimType claimType = severity > 0.7
                ? Rumor.ClaimType.treason : Rumor.ClaimType.family_disgrace;
        String rumorId = "rumor.death." + (event.getId() != null ? event.getId() : week)
                + "." + state.getRumors().size();
        Rumor deathRumor = Rumor.builder()
                .id(rumorId)
                .claimType(claimType)
                .subject(dead.getId())
                .summary(event.getDescription() != null
                        ? event.getDescription()
                        : deadName(dead) + " has died.")
                .truthValue(0.9)
                .virality(0.6)
                .scandalValue(SimMath.clamp01(severity))
                .createdWeek(week)
                .build();
        state.getRumors().put(rumorId, deathRumor);

        // Delayed consequence. Scope follows the deceased's own allegiance — headAgentId
        // has already been cleared above, so it can no longer tell us anything.
        DelayedConsequence.Scope dcScope = dead.getFactionId() != null
                ? DelayedConsequence.Scope.Faction : DelayedConsequence.Scope.House;
        addDelayedConsequence(state, DelayedConsequence.Kind.DeathAftershock,
                dcScope, PressurePacket.Source.scheme,
                dead.getFactionId() != null ? dead.getFactionId() : dead.getHouseId(),
                "death:" + dead.getId(), severity, week + 2, week + 8,
                List.of("death_aftershock", dead.getId()));

        state.appendEvent(SimEvent.builder()
                .type(SimEvent.Type.AGENT_DEATH_APPLIED)
                .actorId(dead.getId())
                .severity(severity)
                .visibility(0.6)
                .tags(List.of("npc_death", dead.getId()))
                .build());
    }

    /** Local truth of a status change: what the NPC now is, to anyone standing there. */
    private boolean applyNpcStatusLocal(WorldSimState state, InboundWorldEvent event) {
        SimAgent agent = findAgentByNpcId(state, event.getNpcId());
        if (agent == null) return false;
        String npcStatus = event.getNpcStatus() != null
                ? event.getNpcStatus().toLowerCase(java.util.Locale.ROOT) : "";

        switch (npcStatus) {
            case "missing" -> agent.setStatus(AgentStatus.MISSING);
            case "hostile" -> {
                agent.getContinuity().setPartyPredisposition(
                        AgentContinuity.PartyPredisposition.Hostile);
                agent.getContinuity().setPartyPredispositionScore(-0.6);
            }
            case "allied" -> {
                agent.getContinuity().setPartyPredisposition(
                        AgentContinuity.PartyPredisposition.Friendly);
                agent.getContinuity().setPartyPredispositionScore(0.5);
            }
            case "alive" -> agent.setStatus(AgentStatus.ACTIVE);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** The world's answer to a status change: so far, only a disappearance is talked about. */
    private void reactToNpcStatusChange(WorldSimState state, InboundWorldEvent event) {
        SimAgent agent = findAgentByNpcId(state, event.getNpcId());
        if (agent == null) return;
        String npcStatus = event.getNpcStatus() != null
                ? event.getNpcStatus().toLowerCase(java.util.Locale.ROOT) : "";
        if (!"missing".equals(npcStatus)) return;

        int week = state.getWeek();
        // Seed a partial-truth rumor about the disappearance.
        String rumorId = "rumor.missing." + week + "." + state.getRumors().size();
        Rumor missingRumor = Rumor.builder()
                .id(rumorId)
                .claimType(Rumor.ClaimType.partial_truth)
                .subject(agent.getId())
                .summary(agent.getName() != null ? agent.getName() + " has gone missing."
                        : "An agent has gone missing.")
                .truthValue(0.7)
                .virality(0.4)
                .scandalValue(0.3)
                .createdWeek(week)
                .build();
        state.getRumors().put(rumorId, missingRumor);
    }

    /** Local truth of a location change: the stones themselves — walls, fields, fear. */
    private boolean applyLocationStatusLocal(WorldSimState state, InboundWorldEvent event) {
        double severity = event.getSeverity();
        String status = event.getLocationStatus() == null ? ""
                : event.getLocationStatus().toLowerCase(java.util.Locale.ROOT);

        // 1. Named location: match a settlement by name (sorted for determinism).
        String settlementId = findSettlementIdByName(state, event.getLocationRef());
        if (settlementId != null) {
            var settlement = state.getSettlements().get(settlementId);
            switch (status) {
                case "destroyed" -> {
                    settlement.setDevelopmentLevel(
                            SimMath.clamp01(settlement.getDevelopmentLevel() * 0.3));
                    settlement.setUnrestRisk(
                            SimMath.clamp01(settlement.getUnrestRisk() + severity * 0.4));
                }
                case "damaged" -> settlement.setDevelopmentLevel(
                        SimMath.clamp01(settlement.getDevelopmentLevel() * 0.7));
                case "intact", "discovered" -> settlement.setUnrestRisk(
                        SimMath.clamp01(settlement.getUnrestRisk() - 0.1));
                default -> {
                }
            }
            SimRegion region = settlement.getRegionId() != null
                    ? state.getRegions().get(settlement.getRegionId()) : null;
            if (region != null && ("destroyed".equals(status) || "damaged".equals(status))) {
                region.setDevastation(SimMath.clamp01(
                        region.getDevastation() + severity * 0.2));
                region.setLocalFear(SimMath.clamp01(
                        region.getLocalFear() + severity * 0.15));
            }
            return true;
        }

        // 2. Hex-coordinate fallback: strike the region containing the hex.
        String hex = event.getHexCoordinate();
        if (hex == null || hex.isBlank()) return false;
        for (String regionId : state.sortedRegionIds()) {
            SimRegion region = state.getRegions().get(regionId);
            if (region.getHexCoordinates() != null
                    && region.getHexCoordinates().contains(hex)) {
                region.setDevastation(SimMath.clamp01(region.getDevastation() + severity * 0.2));
                region.setLocalUnrest(SimMath.clamp01(region.getLocalUnrest() + severity * 0.1));
                return true; // one region per coordinate
            }
        }
        return false;
    }

    /** The world's answer to a ruined place: pressure that outlives the smoke. */
    private void reactToLocationStatusChange(WorldSimState state, InboundWorldEvent event) {
        String status = event.getLocationStatus() == null ? ""
                : event.getLocationStatus().toLowerCase(java.util.Locale.ROOT);
        if (!"destroyed".equals(status) && !"damaged".equals(status)) return;

        String settlementId = findSettlementIdByName(state, event.getLocationRef());
        if (settlementId == null) return;
        var settlement = state.getSettlements().get(settlementId);
        if (settlement.getRegionId() == null
                || state.getRegions().get(settlement.getRegionId()) == null) {
            return;
        }
        addPressurePacket(state, PressurePacket.Source.collapse,
                event.getSeverity(), 0.6, 0.7,
                List.of("location_" + status, "settlement:" + settlementId));
    }

    /** Settlement id whose name equals {@code name}, case-insensitively; null when unmatched. */
    private String findSettlementIdByName(WorldSimState state, String name) {
        if (name == null || name.isBlank()) return null;
        String needle = name.toLowerCase(java.util.Locale.ROOT);
        for (String settlementId : state.sortedSettlementIds()) {
            var settlement = state.getSettlements().get(settlementId);
            if (settlement.getName() != null
                    && settlement.getName().toLowerCase(java.util.Locale.ROOT).equals(needle)) {
                return settlementId;
            }
        }
        return null;
    }

    /** Local truth of a faction event: the faction's own footing shifts. */
    private boolean applyFactionEventLocal(WorldSimState state, InboundWorldEvent event) {
        SimFaction faction = resolveFactionRef(state, event.getFactionRef());
        if (faction == null) return false;
        faction.setDesperation(SimMath.clamp01(faction.getDesperation() + event.getSeverity() * 0.1));
        return true;
    }

    /** The world's answer to a faction event: pressure other factions will feel. */
    private void reactToFactionEvent(WorldSimState state, InboundWorldEvent event) {
        SimFaction faction = resolveFactionRef(state, event.getFactionRef());
        if (faction == null) return;
        addPressurePacket(state, PressurePacket.Source.scheme,
                event.getSeverity(), 0.4, 0.5, List.of("gm_event", "faction:" + faction.getId()));
    }

    /**
     * Local truth of a party-member event: this hero is dead, dying, missing, retired.
     * Recorded against the campaign character id so the sim and the character sheet agree.
     */
    private boolean applyPartyMemberStatusLocal(WorldSimState state, InboundWorldEvent event) {
        PartyState party = state.getParty();
        if (party == null) return false;

        String status = resolveMemberStatus(event);
        Long characterId = event.getCharacterId();
        String name = resolveMemberName(state, event);

        boolean changed = false;
        if (characterId != null) {
            String prior = party.getMemberStatuses().put(characterId, status);
            changed = !status.equals(prior);
        }
        if ("dead".equals(status) && name != null && !name.isBlank()
                && !party.getFallenMemberNames().contains(name)) {
            party.getFallenMemberNames().add(name);
            changed = true;
        }
        if (!changed) return false;

        state.appendEvent(SimEvent.builder()
                .type("dead".equals(status)
                        ? SimEvent.Type.PARTY_MEMBER_DEATH_APPLIED
                        : SimEvent.Type.PARTY_MEMBER_STATUS_APPLIED)
                .severity(event.getSeverity())
                .visibility(0.7)
                .payload(Map.of(
                        "characterId", characterId != null ? String.valueOf(characterId) : "",
                        "name", name != null ? name : "",
                        "status", status))
                .tags(List.of("party_member", status))
                .build());
        return true;
    }

    /**
     * The world's answer to a fallen hero: the tale spreads, those who liked the party
     * grieve, and the loss leaves a mark on how the party is spoken of.
     */
    private void reactToPartyMemberStatus(WorldSimState state, InboundWorldEvent event) {
        PartyState party = state.getParty();
        if (party == null) return;
        String status = resolveMemberStatus(event);
        if (!"dead".equals(status) && !"missing".equals(status)) return;

        int week = state.getWeek();
        double severity = event.getSeverity();
        String name = resolveMemberName(state, event);
        String who = name != null && !name.isBlank() ? name : "a companion of the party";
        boolean died = "dead".equals(status);

        // The party is watched; word of a fallen member travels fast and mostly true.
        String rumorId = "rumor.party." + status + "." + week + "." + state.getRumors().size();
        state.getRumors().put(rumorId, Rumor.builder()
                .id(rumorId)
                .claimType(died ? Rumor.ClaimType.virtue : Rumor.ClaimType.partial_truth)
                .subject(party.getPartyAgentId())
                .summary(event.getDescription() != null && !event.getDescription().isBlank()
                        ? event.getDescription()
                        : who + (died ? " has fallen." : " has gone missing."))
                .truthValue(died ? 0.9 : 0.6)
                .virality(SimMath.clamp01(0.5 + severity * 0.3))
                .scandalValue(SimMath.clamp01(severity * 0.4))
                .createdWeek(week)
                .build());

        // Notoriety rises either way — the party is now the subject of a story.
        party.setNotoriety(SimMath.clamp01(party.getNotoriety() + severity * 0.08));

        if (!died) return;

        // Grief among those who held the party close.
        String partyAgentId = party.getPartyAgentId();
        if (partyAgentId != null) {
            for (String observerId : state.sortedAgentIds()) {
                if (observerId.equals(partyAgentId)) continue;
                SimAgent observer = state.getAgents().get(observerId);
                if (observer == null || !observer.isActive()) continue;
                RelationshipVector rv = state.relationship(observerId, partyAgentId);
                if (rv != null && rv.getTrust() >= 0.5) {
                    double stress = observer.getNeeds().getOrDefault("stress", 0.0);
                    observer.getNeeds().put("stress", SimMath.clamp01(stress + 0.08));
                    state.getRelationshipProvenance().add(RelationshipProvenance.builder()
                            .fromAgentId(observerId)
                            .toAgentId(partyAgentId)
                            .reason(RelationshipProvenance.Reason.WorldEventEffect)
                            .detail("grief_party_member_death")
                            .week(week)
                            .build());
                }
            }
        }

        addPressurePacket(state, PressurePacket.Source.relationship, severity, 0.5, 0.6,
                List.of("party_member_death", "party"));
        // Same source the sim already uses for a death-made vacancy: someone must
        // carry what the fallen carried.
        addSituation(state, CharacterSituation.Source.succession, severity, 0.6,
                who + " has fallen",
                event.getDescription(), List.of("party_member_death", "party"));
        addDelayedConsequence(state, DelayedConsequence.Kind.DeathAftershock,
                DelayedConsequence.Scope.Party, PressurePacket.Source.relationship,
                party.getPartyHouseId(), "party_death:" + who, severity, week + 1, week + 6,
                List.of("death_aftershock", "party"));
    }

    /** PARTY_MEMBER_DEATH means dead even when the caller left memberStatus blank. */
    private String resolveMemberStatus(InboundWorldEvent event) {
        String raw = event.getMemberStatus() != null
                ? event.getMemberStatus().trim().toLowerCase(java.util.Locale.ROOT) : "";
        if (!raw.isEmpty()) return raw;
        return event.getType() == InboundWorldEvent.Type.PARTY_MEMBER_DEATH ? "dead" : "alive";
    }

    /** Prefer the name carried on the event; fall back to the seeded roster by character id. */
    private String resolveMemberName(WorldSimState state, InboundWorldEvent event) {
        if (event.getMemberName() != null && !event.getMemberName().isBlank()) {
            return event.getMemberName();
        }
        PartyState party = state.getParty();
        if (party == null || event.getCharacterId() == null) return null;
        int idx = party.getMemberCharacterIds().indexOf(event.getCharacterId());
        if (idx >= 0 && idx < party.getMemberNames().size()) {
            return party.getMemberNames().get(idx);
        }
        return null;
    }

    private void handleCustomGmEvent(WorldSimState state, InboundWorldEvent event) {
        double severity = event.getSeverity();
        addPressurePacket(state, PressurePacket.Source.scheme,
                severity, 0.4, 0.5, List.of("gm_event"));
        addSituation(state, CharacterSituation.Source.court_scandal, severity, 0.5,
                "GM Event: " + (event.getDescription() != null ? event.getDescription() : "Custom"),
                event.getDescription(),
                List.of("gm_event"));
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private SimAgent findAgentByNpcId(WorldSimState state, Long npcId) {
        if (npcId == null) return null;
        // Primary: match by sourceNpcId.
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (npcId.equals(agent.getSourceNpcId())) return agent;
        }
        // Fallback: synthetic id pattern.
        return state.getAgents().get("agent.npc." + npcId);
    }

    /** Find a faction by exact id first, then case-insensitive name match (sorted). */
    private SimFaction resolveFactionRef(WorldSimState state, String factionRef) {
        if (factionRef == null) return null;
        if (state.getFactions().containsKey(factionRef)) {
            return state.getFactions().get(factionRef);
        }
        String lower = factionRef.toLowerCase();
        return state.sortedFactionIds().stream()
                .map(state.getFactions()::get)
                .filter(f -> f.getName() != null && f.getName().toLowerCase().equals(lower))
                .findFirst().orElse(null);
    }

    private void addPressurePacket(WorldSimState state, PressurePacket.Source source,
                                    double magnitude, double urgency, double visibility,
                                    List<String> tags) {
        int week = state.getWeek();
        double emotionalCharge = SimMath.clamp01(magnitude * 0.7 + urgency * 0.3);
        double volatility = SimMath.clamp01(magnitude * 0.5 + 0.2);
        String id = "pp." + week + "." + state.getPressurePackets().size();
        PressurePacket pp = PressurePacket.builder()
                .id(id)
                .source(source)
                .magnitude(magnitude)
                .urgency(urgency)
                .visibility(visibility)
                .emotionalCharge(emotionalCharge)
                .volatility(volatility)
                .createdWeek(week)
                .tags(new ArrayList<>(tags))
                .affectedAgents(new ArrayList<>())
                .affectedLocations(new ArrayList<>())
                .affectedFactions(new ArrayList<>())
                .build();
        state.getPressurePackets().add(pp);
    }

    private void addSituation(WorldSimState state, CharacterSituation.Source source,
                               double intensity, double visibility,
                               String title, String summary, List<String> tags) {
        int week = state.getWeek();
        String id = "sit." + week + "." + state.getActiveSituations().size();
        if (summary == null) summary = title;
        CharacterSituation sit = CharacterSituation.builder()
                .id(id)
                .source(source)
                .title(title)
                .summary(summary)
                .intensity(intensity)
                .urgency(0.5)
                .visibility(visibility)
                .volatility(0.3)
                .moralWeight(0.3)
                .politicalWeight(0.4)
                .sourcePressureTags(new ArrayList<>(tags))
                .affectedCharacterIds(new ArrayList<>())
                .affectedFactionIds(new ArrayList<>())
                .affectedRegions(new ArrayList<>())
                .createdWeek(week)
                .build();
        state.getActiveSituations().add(sit);
        state.appendEvent(SimEvent.builder()
                .type(SimEvent.Type.SITUATION_CREATED)
                .severity(intensity)
                .visibility(visibility)
                .tags(new ArrayList<>(tags))
                .build());
    }

    private void addDelayedConsequence(WorldSimState state,
                                        DelayedConsequence.Kind kind,
                                        DelayedConsequence.Scope scope,
                                        PressurePacket.Source pressureSource,
                                        String targetId,
                                        String correlationKey,
                                        double magnitude,
                                        int maturesWeek,
                                        int expiresWeek,
                                        List<String> tags) {
        int week = state.getWeek();
        String id = "dc." + week + "." + state.getDelayedConsequences().size();
        DelayedConsequence dc = DelayedConsequence.builder()
                .id(id)
                .kind(kind)
                .scope(scope)
                .status(DelayedConsequence.Status.Pending)
                .sourcePressureSource(pressureSource)
                .targetId(targetId)
                .correlationKey(correlationKey)
                .magnitude(magnitude)
                .urgency(0.5)
                .visibility(0.4)
                .volatility(0.3)
                .createdWeek(week)
                .maturesWeek(maturesWeek)
                .expiresWeek(expiresWeek)
                .tags(new ArrayList<>(tags))
                .affectedAgentIds(new ArrayList<>())
                .affectedFactionIds(new ArrayList<>())
                .affectedHouseIds(new ArrayList<>())
                .affectedRegionIds(new ArrayList<>())
                .build();
        state.getDelayedConsequences().add(dc);
    }

    private String deadName(SimAgent agent) {
        return agent.getName() != null ? agent.getName() : agent.getId();
    }
}
