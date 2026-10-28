package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimMath;
import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.AgentContinuity;
import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.RelationshipProvenance;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimKeys;
import ai.elthoria.worldsim.model.SimOpinion;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Stateless system that resolves the weekly party action and propagates its
 * social / relationship effects across nearby NPCs. All iteration consuming
 * the RNG is performed over sorted id views. The RNG module names used are:
 * "sim.party" for party-action rolls, "sim.pressure" for pressure effects.
 */
@Component
public class PartyActionSystem {

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    /**
     * Apply the mechanical effects of the party's weekly action. A null action
     * is treated as WaitAndObserve. Records the action on PartyState and appends
     * a PARTY_ACTION event for every branch.
     */
    public void resolvePartyAction(WorldSimState state, PartyAction action) {
        if (action == null) {
            action = new PartyAction(); // defaults to WaitAndObserve
        }
        state.getParty().setLastAction(action);

        SimAgent partyAgent = state.partyAgent();
        double i = action.getIntensity();
        PartyAction.ActionId actionId = action.getActionId() != null
                ? action.getActionId() : PartyAction.ActionId.WaitAndObserve;

        // RNG built from state for determinism without a passed parameter.
        SimRng rng = new SimRng(state.getSeed(), state.getSimConfigVersion(), state.getWeek());
        String partyId = partyAgent != null ? partyAgent.getId() : "party";

        // Base PARTY_ACTION event appended for every branch.
        state.appendEvent(SimEvent.builder()
                .type(SimEvent.Type.PARTY_ACTION)
                .actorId(partyId)
                .targetId(action.getTargetId())
                .severity(i)
                .visibility(0.4)
                .tags(new ArrayList<>(action.getTags()))
                .build());

        switch (actionId) {
            case GatherInformation -> {
                if (partyAgent != null) {
                    putResource(partyAgent, "information",
                            partyAgent.resource("information") + 0.08 * i);
                }
                applyRegionGossipHeat(state, 0.02);
            }
            case StudyOrTrain -> {
                if (partyAgent != null) {
                    List<String> skills = new ArrayList<>(SimKeys.SKILLS);
                    Collections.sort(skills);  // sorted for determinism before RNG
                    String skill = rng.pickOne("sim.party", partyId, "train", skills);
                    putSkill(partyAgent, skill, partyAgent.skill(skill) + 0.02 * i);
                }
            }
            case RestAndRecover -> {
                if (partyAgent != null) {
                    putNeed(partyAgent, "stress",
                            partyAgent.need("stress") - 0.15 * i);
                }
            }
            case SocialVisit, SpendTimeWithNpc -> {
                String targetId = action.getTargetId();
                if (targetId != null && partyAgent != null) {
                    adjustRelationship(state, partyId, targetId, "affinity", 0.06 * i);
                    adjustRelationship(state, partyId, targetId, "trust", 0.04 * i);
                    adjustRelationship(state, targetId, partyId, "affinity", 0.06 * i * 0.7);
                    adjustRelationship(state, targetId, partyId, "trust", 0.04 * i * 0.7);
                    addProvenance(state, partyId, targetId);
                }
            }
            case HostGathering -> {
                if (partyAgent != null) {
                    partyAgent.getPublicVector().setAttention(
                            SimMath.clamp01(partyAgent.getPublicVector().getAttention() + 0.08));
                }
                applyRegionGossipHeat(state, 0.04);
                state.getParty().setReputation(
                        SimMath.clamp01(state.getParty().getReputation() + 0.03 * i));
            }
            case CourtAudience -> {
                if (partyAgent != null) {
                    PolityState polity = state.primaryPolity();
                    if (polity != null && polity.getLegitimacy() > 0.4) {
                        putResource(partyAgent, "influence",
                                partyAgent.resource("influence") + 0.05 * i);
                    } else {
                        partyAgent.getPublicVector().setScandal(
                                SimMath.clamp01(partyAgent.getPublicVector().getScandal() + 0.02));
                    }
                }
            }
            case AidCommoners, FundRelief -> {
                state.getParty().setReputation(
                        SimMath.clamp01(state.getParty().getReputation() + 0.06 * i));
                state.getFeedback().add("commonerUnrestPressure", -0.05 * i);
                SimHouse ph = partyHouse(state);
                if (ph != null) {
                    ph.setWealth(SimMath.clamp01(ph.getWealth() - 0.03 * i));
                }
            }
            case InvestigateRumor -> {
                if (partyAgent != null) {
                    // Best rumor by highest scandalValue, sorted by id for tie-breaking.
                    Rumor best = state.sortedRumorIds().stream()
                            .map(state.getRumors()::get)
                            .max(Comparator.comparingDouble(Rumor::getScandalValue))
                            .orElse(null);
                    if (best != null) {
                        RumorBelief belief = state.rumorBeliefOrCreate(partyId, best.getId());
                        belief.setHeard(true);
                        double currentBelief = belief.getOpinion().getBelief();
                        double delta = (best.getTruthValue() - 0.5) * 0.3 * i;
                        double newBelief = SimMath.clamp01(currentBelief + delta);
                        double disbelief = belief.getOpinion().getDisbelief();
                        double uncertainty = Math.max(0.0, 1.0 - newBelief - disbelief);
                        belief.setOpinion(SimOpinion.of(newBelief, disbelief, uncertainty, 0.5));
                        belief.syncDerivedScalars();
                    }
                }
            }
            case SpreadRumor -> {
                String targetRumorId = action.getTargetId();
                if (targetRumorId != null) {
                    Rumor rumor = state.getRumors().get(targetRumorId);
                    if (rumor != null) {
                        rumor.setVirality(SimMath.clamp01(rumor.getVirality() + 0.1 * i));
                    }
                }
                if (partyAgent != null) {
                    partyAgent.getPublicVector().setScandal(
                            SimMath.clamp01(partyAgent.getPublicVector().getScandal() + 0.03));
                }
            }
            case SuppressRumor -> {
                String targetRumorId = action.getTargetId();
                if (targetRumorId != null) {
                    Rumor rumor = state.getRumors().get(targetRumorId);
                    if (rumor != null) {
                        rumor.setVirality(SimMath.clamp01(rumor.getVirality() - 0.12 * i));
                    }
                } else {
                    // Suppress all rumors slightly.
                    for (String rid : state.sortedRumorIds()) {
                        Rumor rumor = state.getRumors().get(rid);
                        rumor.setVirality(SimMath.clamp01(rumor.getVirality() - 0.12 * i));
                    }
                }
                if (partyAgent != null) {
                    putResource(partyAgent, "money",
                            partyAgent.resource("money") - 0.02);
                }
            }
            case ProtectTarget -> {
                String targetId = action.getTargetId();
                if (targetId != null) {
                    SimAgent target = state.getAgents().get(targetId);
                    if (target != null) {
                        putNeed(target, "security", target.need("security") + 0.1 * i);
                        adjustRelationship(state, targetId, partyId, "trust", 0.05 * i);
                        addProvenance(state, partyId, targetId);
                    }
                }
            }
            case ConfrontRival -> {
                String targetId = action.getTargetId();
                if (targetId != null) {
                    adjustRelationship(state, targetId, partyId, "fear", 0.08 * i);
                    adjustRelationship(state, targetId, partyId, "suspicion", 0.05 * i);
                }
                if (partyAgent != null) {
                    partyAgent.getPublicVector().setAttention(
                            SimMath.clamp01(partyAgent.getPublicVector().getAttention() + 0.05));
                }
            }
            case NegotiateAlliance -> {
                String targetId = action.getTargetId();
                if (targetId != null) {
                    SimFaction faction = state.getFactions().get(targetId);
                    if (faction != null) {
                        faction.getPartyPerception().setStanding(
                                SimMath.clamp01(faction.getPartyPerception().getStanding() + 0.06 * i));
                        faction.getPartyPerception().setLastPartyActWeek(state.getWeek());
                    }
                }
            }
            case TradeVenture -> {
                SimHouse ph = partyHouse(state);
                if (ph != null) {
                    double tradeRoll = rng.rollFloat("sim.party", partyId, "trade");
                    ph.setWealth(SimMath.clamp01(ph.getWealth() + (tradeRoll - 0.35) * 0.1 * i));
                }
                // Bump grain and luxury demand in kingdom market.
                bumpGoodDemand(state, "grain", 0.01);
                bumpGoodDemand(state, "luxuryGoods", 0.01);
            }
            case ManageAssets -> {
                SimHouse ph = partyHouse(state);
                if (ph != null) {
                    ph.setWealth(SimMath.clamp01(ph.getWealth() + 0.02 * i));
                    ph.setDebt(SimMath.clamp01(ph.getDebt() - 0.015 * i));
                }
            }
            case PayDownDebt -> {
                SimHouse ph = partyHouse(state);
                if (ph != null) {
                    ph.setDebt(SimMath.clamp01(ph.getDebt() - 0.06 * i));
                    ph.setWealth(SimMath.clamp01(ph.getWealth() - 0.04 * i));
                }
            }
            case RecruitAlly -> {
                String targetId = action.getTargetId();
                if (targetId != null) {
                    SimAgent target = state.getAgents().get(targetId);
                    if (target != null) {
                        AgentContinuity cont = target.getContinuity();
                        double score = SimMath.clamp01(cont.getPartyPredispositionScore() + 0.1 * i);
                        cont.setPartyPredispositionScore(score);
                        cont.setPartyPredisposition(predispositionForScore(score));
                    }
                }
            }
            case TravelToRegion -> {
                String targetId = action.getTargetId();
                if (targetId != null && state.getRegions().containsKey(targetId)) {
                    state.getParty().setCurrentRegionId(targetId);
                    if (partyAgent != null) {
                        partyAgent.setLocationId(targetId);
                    }
                }
            }
            case FortifyBase -> {
                SimHouse ph = partyHouse(state);
                if (ph != null) {
                    ph.setEstateSecurity(SimMath.clamp01(ph.getEstateSecurity() + 0.08 * i));
                }
            }
            case PetitionTemple -> {
                // First sorted temple faction.
                String templeFactionId = state.sortedFactionIds().stream()
                        .filter(id -> "temple".equals(state.getFactions().get(id).getType()))
                        .findFirst().orElse(null);
                if (templeFactionId != null) {
                    SimFaction temple = state.getFactions().get(templeFactionId);
                    temple.getPartyPerception().setStanding(
                            SimMath.clamp01(temple.getPartyPerception().getStanding() + 0.05 * i));
                    temple.getPartyPerception().setLastPartyActWeek(state.getWeek());
                }
                PolityState polity = state.primaryPolity();
                if (polity != null) {
                    polity.setTempleSupport(SimMath.clamp01(polity.getTempleSupport() + 0.01));
                }
            }
            case BribeOfficial -> {
                if (partyAgent != null) {
                    putResource(partyAgent, "money", partyAgent.resource("money") - 0.05);
                }
                // Increase corruption exposure on government faction (first sorted).
                String govFactionId = state.sortedFactionIds().stream()
                        .filter(id -> "government".equals(state.getFactions().get(id).getType())
                                || "royal_court".equals(state.getFactions().get(id).getType()))
                        .findFirst().orElse(null);
                if (govFactionId != null) {
                    SimFaction gov = state.getFactions().get(govFactionId);
                    gov.getCorruption().setBriberyExposure(
                            SimMath.clamp01(gov.getCorruption().getBriberyExposure() + 0.03));
                }
                // Risk of detection.
                if (partyAgent != null
                        && rng.rollFloat("sim.party", partyId, "bribe.risk") < 0.25 * i) {
                    partyAgent.getPublicVector().setScandal(
                            SimMath.clamp01(partyAgent.getPublicVector().getScandal() + 0.08));
                    state.appendEvent(SimEvent.builder()
                            .type(SimEvent.Type.COVERT_INFO_LEAK)
                            .actorId(partyId)
                            .severity(0.4)
                            .visibility(0.5)
                            .tags(List.of("bribe_detected", "party_action"))
                            .build());
                }
            }
            case HuntQuestClue -> {
                state.getParty().setQuestProgress(
                        SimMath.clamp01(state.getParty().getQuestProgress() + 0.05 * i));
                if (partyAgent != null) {
                    putResource(partyAgent, "information",
                            partyAgent.resource("information") + 0.04 * i);
                }
            }
            default -> { // WaitAndObserve and any future additions
                if (partyAgent != null) {
                    putNeed(partyAgent, "stress",
                            partyAgent.need("stress") - 0.03);
                }
            }
        }

        applyPartyLocationContinuity(state, action, actionId, partyAgent);

        // Update adaptive difficulty pressure rolling average.
        updatePartyPressureAverage(state);
    }

    /**
     * Propagate the social side-effects of the party action to up to 8 agents in
     * the party's current region plus any directly targeted agent (sorted ids, cap 8).
     * Aggressive actions increase fear/suspicion; benevolent actions increase
     * affinity/respect. Writes both directed relationship rows (recipient at ×0.7
     * reciprocal) and adds a RelationshipProvenance entry for each affected agent.
     */
    public void applyPartyActionRelationshipEffects(WorldSimState state, PartyAction action) {
        if (action == null) return;

        SimAgent partyAgent = state.partyAgent();
        if (partyAgent == null) return;
        String partyId = partyAgent.getId();
        PartyAction.ActionId actionId = action.getActionId() != null
                ? action.getActionId() : PartyAction.ActionId.WaitAndObserve;

        boolean isAggressive = isAggressive(actionId);
        boolean isBenevolent = isBenevolent(actionId);
        if (!isAggressive && !isBenevolent) return;

        double i = action.getIntensity();

        // Collect relevant agents: party's region + targeted agent, sorted, capped at 8.
        Set<String> candidateIds = new HashSet<>();
        String currentRegion = state.getParty().getCurrentRegionId();
        if (currentRegion != null) {
            state.sortedAgentIds().stream()
                    .filter(id -> !id.equals(partyId))
                    .filter(id -> currentRegion.equals(state.getAgents().get(id).getLocationId()))
                    .forEach(candidateIds::add);
        }
        if (action.getTargetId() != null && state.getAgents().containsKey(action.getTargetId())) {
            candidateIds.add(action.getTargetId());
        }
        List<String> relevantIds = candidateIds.stream().sorted()
                .limit(8).collect(Collectors.toList());

        boolean anyDelta = false;
        for (String agentId : relevantIds) {
            SimAgent npc = state.getAgents().get(agentId);
            if (!npc.isActive()) continue;

            AgentContinuity.PartyPredisposition pred = npc.getContinuity().getPartyPredisposition();
            boolean hostile = pred == AgentContinuity.PartyPredisposition.Hostile
                    || pred == AgentContinuity.PartyPredisposition.Wary
                    || pred == AgentContinuity.PartyPredisposition.Rivalrous;
            boolean friendly = pred == AgentContinuity.PartyPredisposition.Friendly
                    || pred == AgentContinuity.PartyPredisposition.Devoted;

            if (isAggressive) {
                if (hostile) {
                    adjustRelationship(state, agentId, partyId, "suspicion", 0.03 * i);
                    adjustRelationship(state, agentId, partyId, "fear", 0.02 * i);
                    adjustRelationship(state, partyId, agentId, "suspicion", 0.03 * i * 0.7);
                    adjustRelationship(state, partyId, agentId, "fear", 0.02 * i * 0.7);
                } else if (friendly) {
                    adjustRelationship(state, agentId, partyId, "trust", -0.01 * i);
                    adjustRelationship(state, partyId, agentId, "trust", -0.01 * i * 0.7);
                }
            } else { // benevolent
                adjustRelationship(state, agentId, partyId, "affinity", 0.03 * i);
                adjustRelationship(state, agentId, partyId, "respect", 0.02 * i);
                adjustRelationship(state, partyId, agentId, "affinity", 0.03 * i * 0.7);
                adjustRelationship(state, partyId, agentId, "respect", 0.02 * i * 0.7);
            }

            // Provenance (once per affected agent per call).
            state.getRelationshipProvenance().add(RelationshipProvenance.builder()
                    .fromAgentId(partyId)
                    .toAgentId(agentId)
                    .reason(RelationshipProvenance.Reason.PartyActionEffect)
                    .detail(actionId.name())
                    .week(state.getWeek())
                    .build());
            anyDelta = true;
        }

        if (anyDelta) {
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.PARTY_ACTION_SOCIAL_EFFECT)
                    .actorId(partyId)
                    .severity(i)
                    .visibility(0.4)
                    .tags(List.of(actionId.name(), isAggressive ? "aggressive" : "benevolent"))
                    .build());
        }

        // Adjust party reputation.
        if (isBenevolent) {
            state.getParty().setReputation(SimMath.clamp01(state.getParty().getReputation() + 0.01));
        } else if (isAggressive) {
            state.getParty().setReputation(SimMath.clamp01(state.getParty().getReputation() - 0.01));
        }
    }

    private void applyPartyLocationContinuity(WorldSimState state, PartyAction action,
                                              PartyAction.ActionId actionId, SimAgent partyAgent) {
        if (state.getParty() == null || partyAgent == null || !isLocationContinuityAction(actionId)) {
            return;
        }
        LocationTransition transition = resolveLocationTransition(state, action, actionId, partyAgent);
        if (transition == null || Objects.equals(transition.regionId, state.getParty().getCurrentRegionId())) {
            return;
        }
        String fromRegionId = state.getParty().getCurrentRegionId();
        state.getParty().setCurrentRegionId(transition.regionId);
        if (transition.settlementId != null) {
            state.getParty().setCurrentSettlementId(transition.settlementId);
        }
        partyAgent.setLocationId(transition.regionId);
        List<String> tags = new ArrayList<>(transition.tags);
        tags.add("party_location_transition");
        tags.add(actionId.name());
        state.appendEvent(SimEvent.builder()
                .type(SimEvent.Type.PARTY_LOCATION_CHANGED)
                .actorId(partyAgent.getId())
                .targetId(transition.regionId)
                .sourceId(transition.sourceIds.isEmpty() ? null : transition.sourceIds.get(0))
                .severity(Math.max(0.25, action.getIntensity()))
                .visibility(0.5)
                .tags(tags)
                .payload(Map.of(
                        "fromRegionId", fromRegionId == null ? "" : fromRegionId,
                        "toRegionId", transition.regionId,
                        "sourceIds", transition.sourceIds))
                .build());
    }

    private LocationTransition resolveLocationTransition(WorldSimState state, PartyAction action,
                                                         PartyAction.ActionId actionId, SimAgent partyAgent) {
        LinkedHashSet<String> sourceIds = new LinkedHashSet<>();
        LinkedHashSet<LocationCandidate> candidates = new LinkedHashSet<>();

        addSourceIds(sourceIds, action.getSourceEventIds());
        addSourceIds(sourceIds, action.getSourceSituationIds());
        addSourceIds(sourceIds, action.getSourcePressurePacketIds());
        addCandidate(candidates, state, action.getTargetId());
        addCandidatesFromIncidents(candidates, state, action.getSourceEventIds());
        addCandidatesFromSituations(candidates, state, action.getSourceSituationIds());
        addCandidatesFromPressures(candidates, state, action.getSourcePressurePacketIds());
        addFallbackCandidates(candidates, state, actionId);

        for (LocationCandidate candidate : candidates) {
            if (candidate.regionId != null && !Objects.equals(candidate.regionId, partyAgent.getLocationId())) {
                List<String> tags = new ArrayList<>();
                tags.add("player_location." + actionId.name());
                if (candidate.source != null) tags.add(candidate.source);
                return new LocationTransition(candidate.regionId, candidate.settlementId,
                        new ArrayList<>(sourceIds), tags);
            }
        }
        return null;
    }

    private void addSourceIds(Set<String> target, List<String> values) {
        if (values != null) {
            values.stream().filter(Objects::nonNull).forEach(target::add);
        }
    }

    private void addCandidatesFromIncidents(Set<LocationCandidate> candidates, WorldSimState state,
                                            List<String> incidentIds) {
        if (incidentIds == null) return;
        Set<String> ids = new HashSet<>(incidentIds);
        state.getActiveIncidents().stream()
                .filter(incident -> ids.contains(incident.getId()))
                .forEach(incident -> addCandidate(candidates, state, incident.getLocationId(), "source_incident"));
    }

    private void addCandidatesFromSituations(Set<LocationCandidate> candidates, WorldSimState state,
                                             List<String> situationIds) {
        if (situationIds == null) return;
        Set<String> ids = new HashSet<>(situationIds);
        state.getActiveSituations().stream()
                .filter(situation -> ids.contains(situation.getId()))
                .forEach(situation -> situation.getAffectedRegions()
                        .forEach(locationId -> addCandidate(candidates, state, locationId, "source_situation")));
    }

    private void addCandidatesFromPressures(Set<LocationCandidate> candidates, WorldSimState state,
                                            List<String> pressureIds) {
        if (pressureIds == null) return;
        Set<String> ids = new HashSet<>(pressureIds);
        state.getPressurePackets().stream()
                .filter(packet -> ids.contains(packet.getId()))
                .forEach(packet -> packet.getAffectedLocations()
                        .forEach(locationId -> addCandidate(candidates, state, locationId, "source_pressure")));
    }

    private void addFallbackCandidates(Set<LocationCandidate> candidates, WorldSimState state,
                                       PartyAction.ActionId actionId) {
        if (actionId == PartyAction.ActionId.PetitionTemple) {
            state.getSettlements().values().stream()
                    .filter(settlement -> settlement.getTemplePresence() >= 0.45)
                    .sorted(Comparator.comparingDouble(ai.elthoria.worldsim.model.SimSettlement::getTemplePresence).reversed()
                            .thenComparing(settlement -> settlement.getId() == null ? "" : settlement.getId()))
                    .findFirst()
                    .ifPresent(settlement -> addCandidate(candidates, state, settlement.getId(), "fallback_temple"));
        } else if (actionId == PartyAction.ActionId.CourtAudience) {
            state.getRegions().values().stream()
                    .sorted(Comparator.comparingDouble(ai.elthoria.worldsim.model.SimRegion::getNoblePresence).reversed()
                            .thenComparing(region -> region.getId() == null ? "" : region.getId()))
                    .findFirst()
                    .ifPresent(region -> addCandidate(candidates, state, region.getId(), "fallback_court"));
        }
    }

    private void addCandidate(Set<LocationCandidate> candidates, WorldSimState state, String locationOrEntityId) {
        addCandidate(candidates, state, locationOrEntityId, "target_location");
    }

    private void addCandidate(Set<LocationCandidate> candidates, WorldSimState state,
                              String locationOrEntityId, String source) {
        LocationCandidate candidate = locationCandidate(state, locationOrEntityId, source);
        if (candidate != null) {
            candidates.add(candidate);
        }
    }

    private LocationCandidate locationCandidate(WorldSimState state, String value, String source) {
        if (value == null || value.isBlank()) return null;
        if (state.getRegions().containsKey(value)) {
            return new LocationCandidate(value, null, source);
        }
        var settlement = state.getSettlements().get(value);
        if (settlement != null && settlement.getRegionId() != null) {
            return new LocationCandidate(settlement.getRegionId(), settlement.getId(), source);
        }
        SimAgent targetAgent = state.getAgents().get(value);
        if (targetAgent != null && targetAgent.getLocationId() != null) {
            return locationCandidate(state, targetAgent.getLocationId(), source);
        }
        if (value.startsWith("region.") || value.startsWith("location.")) {
            return new LocationCandidate(value, null, source);
        }
        return null;
    }

    private boolean isLocationContinuityAction(PartyAction.ActionId actionId) {
        return actionId == PartyAction.ActionId.TravelToRegion
                || actionId == PartyAction.ActionId.GatherInformation
                || actionId == PartyAction.ActionId.InvestigateRumor
                || actionId == PartyAction.ActionId.HuntQuestClue
                || actionId == PartyAction.ActionId.ProtectTarget
                || actionId == PartyAction.ActionId.SocialVisit
                || actionId == PartyAction.ActionId.SpendTimeWithNpc
                || actionId == PartyAction.ActionId.CourtAudience
                || actionId == PartyAction.ActionId.PetitionTemple;
    }

    private record LocationCandidate(String regionId, String settlementId, String source) {
    }

    private record LocationTransition(String regionId, String settlementId, List<String> sourceIds, List<String> tags) {
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private void adjustRelationship(WorldSimState state, String fromId, String toId,
                                     String dimension, double delta) {
        if (fromId == null || toId == null || delta == 0.0) return;
        RelationshipVector rv = state.relationshipOrCreate(fromId, toId);
        switch (dimension) {
            case "affinity"   -> rv.setAffinity(SimMath.clamp01(rv.getAffinity() + delta));
            case "trust"      -> rv.setTrust(SimMath.clamp01(rv.getTrust() + delta));
            case "fear"       -> rv.setFear(SimMath.clamp01(rv.getFear() + delta));
            case "suspicion"  -> rv.setSuspicion(SimMath.clamp01(rv.getSuspicion() + delta));
            case "respect"    -> rv.setRespect(SimMath.clamp01(rv.getRespect() + delta));
            case "obligation" -> rv.setObligation(SimMath.clamp01(rv.getObligation() + delta));
            case "attraction" -> rv.setAttraction(SimMath.clamp01(rv.getAttraction() + delta));
            case "envy"       -> rv.setEnvy(SimMath.clamp01(rv.getEnvy() + delta));
            default -> { /* unknown dimension — ignore */ }
        }
    }

    private void addProvenance(WorldSimState state, String fromId, String toId) {
        state.getRelationshipProvenance().add(RelationshipProvenance.builder()
                .fromAgentId(fromId)
                .toAgentId(toId)
                .reason(RelationshipProvenance.Reason.PartyActionEffect)
                .week(state.getWeek())
                .build());
    }

    private void putNeed(SimAgent agent, String key, double value) {
        agent.getNeeds().put(key, SimMath.clamp01(value));
    }

    private void putResource(SimAgent agent, String key, double value) {
        agent.getResources().put(key, SimMath.clamp01(value));
    }

    private void putSkill(SimAgent agent, String key, double value) {
        agent.getSkills().put(key, SimMath.clamp01(value));
    }

    private void applyRegionGossipHeat(WorldSimState state, double delta) {
        String regionId = state.getParty().getCurrentRegionId();
        if (regionId != null) {
            SimRegion region = state.getRegions().get(regionId);
            if (region != null) {
                region.setLocalGossipHeat(SimMath.clamp01(region.getLocalGossipHeat() + delta));
            }
        }
    }

    private void bumpGoodDemand(WorldSimState state, String goodKey, double delta) {
        state.getMacro().getKingdomEconomy().getGoods()
                .computeIfAbsent(goodKey, k -> new ai.elthoria.worldsim.model.GoodsMarket())
                .setDemand(SimMath.clamp01(
                        state.getMacro().getKingdomEconomy().getGoods()
                                .getOrDefault(goodKey, new ai.elthoria.worldsim.model.GoodsMarket())
                                .getDemand() + delta));
    }

    private SimHouse partyHouse(WorldSimState state) {
        String houseId = state.getParty() != null ? state.getParty().getPartyHouseId() : null;
        return houseId != null ? state.getHouses().get(houseId) : null;
    }

    private AgentContinuity.PartyPredisposition predispositionForScore(double score) {
        if (score > 0.5)  return AgentContinuity.PartyPredisposition.Devoted;
        if (score > 0.2)  return AgentContinuity.PartyPredisposition.Friendly;
        if (score > -0.2) return AgentContinuity.PartyPredisposition.Neutral;
        if (score > -0.5) return AgentContinuity.PartyPredisposition.Wary;
        return AgentContinuity.PartyPredisposition.Hostile;
    }

    private void updatePartyPressureAverage(WorldSimState state) {
        List<PressurePacket> packets = state.getPressurePackets();
        String partyId = state.partyAgent() != null ? state.partyAgent().getId() : null;
        double avgMag = packets.stream()
                .filter(p -> partyId == null || p.getAffectedAgents().contains(partyId))
                .mapToDouble(ai.elthoria.worldsim.model.PressurePacket::getMagnitude)
                .average()
                .orElse(0.0);
        double old = state.getDifficultyTuning().getRecentPartyPressure();
        state.getDifficultyTuning().setRecentPartyPressure(
                SimMath.clamp01(0.8 * old + 0.2 * avgMag));
    }

    private boolean isAggressive(PartyAction.ActionId actionId) {
        return actionId == PartyAction.ActionId.ConfrontRival
                || actionId == PartyAction.ActionId.SpreadRumor
                || actionId == PartyAction.ActionId.BribeOfficial;
    }

    private boolean isBenevolent(PartyAction.ActionId actionId) {
        return actionId == PartyAction.ActionId.AidCommoners
                || actionId == PartyAction.ActionId.FundRelief
                || actionId == PartyAction.ActionId.ProtectTarget;
    }
}
