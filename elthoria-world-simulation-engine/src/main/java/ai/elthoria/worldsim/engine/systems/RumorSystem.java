package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.IntrigueSecret;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.SecretKnowledge;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimOpinion;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Stateless rumor system: creates rumors from incidents, propagates beliefs between agents,
 * and leaks secrets along strong-trust edges.
 *
 * Module id for SimRng: "sim.rumor"
 */
@Component
public class RumorSystem {

    private static final String MODULE = "sim.rumor";
    /** Maximum active rumors; lowest-virality ones are trimmed first. */
    private static final int MAX_RUMORS = 24;

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    /**
     * For each incident generated this week with visibility >= 0.25, roll to create a rumor.
     * The subject of the rumor is derived from the incident's first participant or the region's
     * controlling faction. Up to 3 nearby agents (including participants) receive seed beliefs.
     * Total active rumors are capped at 24 (drop lowest virality first).
     * IDs: "rum.{week}.{n}".
     */
    public void generateRumorsFromIncidents(WorldSimState state, SimRng rng) {
        int week = state.getWeek();
        int n = state.getRumors().size(); // start count after existing rumors

        List<ObservableIncident> thisWeek = state.getActiveIncidents().stream()
                .filter(inc -> inc.getWeek() == week && inc.getVisibility() >= 0.25)
                .sorted(Comparator.comparing(ObservableIncident::getId))
                .toList();

        for (ObservableIncident incident : thisWeek) {
            double rollThreshold = 0.35 + incident.getEmotionalHeat() * 0.4;
            double roll = rng.rollFloat(MODULE, incident.getId(), "create");
            if (roll >= rollThreshold) continue;

            String rumorId = "rum." + week + "." + n++;

            Rumor.ClaimType claimType = claimTypeFromIncidentType(incident.getType(), rng, incident.getId());
            String subject = incident.getParticipants().isEmpty()
                    ? regionControllingFaction(state, incident.getLocationId())
                    : incident.getParticipants().get(0);

            double evidenceQuality = incident.getVisibility() * 0.5;
            double gossipDensity = regionGossipHeat(state, incident.getLocationId());
            double virality = incident.getEmotionalHeat() * 0.5 + gossipDensity * 0.4;

            double beliefBase = 0.55 + rng.rollFloat(MODULE, rumorId, "truth") * 0.35;

            double rawBelief = 0.5 + evidenceQuality * 0.3;
            double rawDisbelief = 0.1;
            double rawUncertainty = clamp01(1.0 - rawBelief - rawDisbelief);

            Rumor rumor = Rumor.builder()
                    .id(rumorId)
                    .claimType(claimType)
                    .subject(subject)
                    .summary(buildRumorSummary(subject, claimType))
                    .sourceEventId(incident.getId())
                    .truthValue(beliefBase)
                    .virality(clamp01(virality))
                    .decayRate(0.05)
                    .distortion(clamp01(0.2 + (1.0 - beliefBase) * 0.3))
                    .emotionality(incident.getEmotionalHeat())
                    .evidenceQuality(evidenceQuality)
                    .politicalUtility(incident.getPoliticalWeight())
                    .scandalValue(incident.getSeverity() * 0.7)
                    .createdWeek(week)
                    .build();

            state.getRumors().put(rumorId, rumor);

            // Seed beliefs: participants + up to 3 agents in the region (sorted)
            List<String> seeds = new ArrayList<>(
                    incident.getParticipants().stream().sorted().toList());
            if (incident.getLocationId() != null) {
                long needed = 3L - seeds.size();
                if (needed > 0) {
                    state.sortedAgentIds().stream()
                            .filter(aid -> !seeds.contains(aid)
                                    && incident.getLocationId().equals(
                                    getAgentLocationId(state, aid)))
                            .limit(needed)
                            .forEach(seeds::add);
                }
            }

            for (String seedId : seeds) {
                SimAgent seedAgent = state.getAgents().get(seedId);
                if (seedAgent == null || !seedAgent.isActive()) continue;

                RumorBelief belief = state.rumorBeliefOrCreate(seedId, rumorId);
                belief.setHeard(true);
                belief.setHeardWeek(week);
                belief.setLastUpdatedWeek(week);
                belief.setOpinion(SimOpinion.of(rawBelief, rawDisbelief, rawUncertainty, 0.5));
                belief.syncDerivedScalars();

                double willingToSpread = virality * 0.6 + rumor.getEmotionality() * 0.3;
                belief.setWillingnessToSpread(willingToSpread);
                belief.setState(willingToSpread > 0.4
                        ? RumorBelief.State.Spreader
                        : RumorBelief.State.BelieverSilent);
            }

            // Cap total rumors
            trimRumorsToCapacity(state, MAX_RUMORS);

            // Only emit if the rumor is still present after trim
            if (state.getRumors().containsKey(rumorId)) {
                state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.RUMOR_CREATED)
                        .severity(rumor.getScandalValue())
                        .visibility(0.4)
                        .sourceId(incident.getId())
                        .build());
            }
        }
    }

    /**
     * Propagate existing rumors along trust edges, fuse opinions, update reputations from
     * believers, and leak secrets along trust edges.
     */
    public void propagateRumorsAndBeliefs(WorldSimState state, SimRng rng) {
        int week = state.getWeek();

        // --- Rumor propagation ---
        for (String rumorId : state.sortedRumorIds()) {
            Rumor rumor = state.getRumors().get(rumorId);
            if (rumor == null) continue;

            // Decay virality
            rumor.setVirality(clamp01(rumor.getVirality() * (1.0 - rumor.getDecayRate())));

            // Silently expire low-virality rumors (no event)
            if (rumor.getVirality() < 0.05) {
                state.getRumors().remove(rumorId);
                continue;
            }

            // Spread: per spreader agent (sorted)
            boolean anyNewHearer = false;
            String regionIdForRumor = null; // Determine from subject agent if possible
            SimAgent subjectAgent = state.getAgents().get(rumor.getSubject());
            if (subjectAgent != null) regionIdForRumor = subjectAgent.getLocationId();

            for (String spreaderId : state.sortedAgentIds()) {
                SimAgent spreader = state.getAgents().get(spreaderId);
                if (spreader == null || !spreader.isActive()) continue;

                Map<String, RumorBelief> spreadBeliefs =
                        state.getRumorBeliefs().get(spreaderId);
                if (spreadBeliefs == null) continue;

                RumorBelief spreaderBelief = spreadBeliefs.get(rumorId);
                if (spreaderBelief == null
                        || spreaderBelief.getState() != RumorBelief.State.Spreader) {
                    continue;
                }

                SimOpinion spreaderOpinion = spreaderBelief.getOpinion();

                // Top 3 neighbors by trust + affinity, sorted tie-break by id
                List<String> neighbors = topNeighbors(state, spreaderId, 3);

                String spreaderRegionId = spreader.getLocationId();

                for (String listenerId : neighbors) {
                    // Check if listener has already heard
                    Map<String, RumorBelief> listenerBeliefs =
                            state.getRumorBeliefs().get(listenerId);
                    if (listenerBeliefs != null) {
                        RumorBelief lb = listenerBeliefs.get(rumorId);
                        if (lb != null && lb.isHeard()) continue;
                    }

                    // Determine hear probability
                    double spreaderRegionGossip = spreaderRegionId != null
                            ? regionGossipHeat(state, spreaderRegionId) : 0.0;
                    double hearProb = rumor.getVirality()
                            * (0.4 + spreaderRegionGossip * 0.4);
                    double hearRoll = rng.rollFloat(MODULE,
                            rumorId + "." + listenerId, "hear");
                    if (hearRoll >= hearProb) continue;

                    // Listener hears: discount spreader's opinion by trust
                    RelationshipVector listenerToSpreader =
                            state.relationship(listenerId, spreaderId);
                    double trust = listenerToSpreader != null
                            ? listenerToSpreader.getTrust() : 0.5;

                    double discountedBelief = spreaderOpinion.getBelief() * trust;
                    double discountedDisbelief = spreaderOpinion.getDisbelief() * trust;
                    double discountedUncertainty =
                            clamp01(1.0 - discountedBelief - discountedDisbelief);

                    // Fuse with listener's existing opinion
                    RumorBelief listenerBelief =
                            state.rumorBeliefOrCreate(listenerId, rumorId);
                    SimOpinion oldOpinion = listenerBelief.getOpinion() != null
                            ? listenerBelief.getOpinion() : SimOpinion.vacuous();

                    double fusedBelief = clamp01(oldOpinion.getBelief()
                            + discountedBelief * (1.0 - oldOpinion.getBelief()));
                    double fusedDisbelief = clamp01(oldOpinion.getDisbelief()
                            + discountedDisbelief * (1.0 - oldOpinion.getDisbelief()));
                    double fusedUncertainty = clamp01(1.0 - fusedBelief - fusedDisbelief);
                    if (fusedUncertainty < 0.02) fusedUncertainty = 0.02;

                    // Renormalize if belief + disbelief > 1
                    double sum = fusedBelief + fusedDisbelief;
                    if (sum > 1.0) {
                        fusedBelief = fusedBelief / sum;
                        fusedDisbelief = fusedDisbelief / sum;
                        fusedUncertainty = 0.02;
                    }

                    listenerBelief.setOpinion(SimOpinion.of(
                            fusedBelief, fusedDisbelief, fusedUncertainty, 0.5));
                    listenerBelief.setHeard(true);
                    listenerBelief.setHeardWeek(week);
                    listenerBelief.setLastUpdatedWeek(week);
                    listenerBelief.syncDerivedScalars();

                    // Determine listener state
                    SimAgent listenerAgent = state.getAgents().get(listenerId);
                    if (listenerAgent != null) {
                        boolean skeptic = listenerAgent.trait("discipline") > 0.7
                                && listenerBelief.getOpinion().expectation() < 0.5;
                        if (skeptic) {
                            listenerBelief.setState(RumorBelief.State.Skeptic);
                        } else {
                            double willingnessToSpread =
                                    rumor.getVirality() * 0.5
                                            + listenerAgent.trait("curiosity") * 0.3
                                            + rumor.getEmotionality() * 0.4;
                            listenerBelief.setWillingnessToSpread(willingnessToSpread);
                            listenerBelief.setState(willingnessToSpread > 0.45
                                    ? RumorBelief.State.Spreader
                                    : RumorBelief.State.BelieverSilent);
                        }
                    }

                    anyNewHearer = true;
                }
            }

            if (anyNewHearer) {
                state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.RUMOR_PROPAGATED)
                        .visibility(0.1)
                        .sourceId(rumorId)
                        .build());
            }
        }

        // --- Belief-driven reputation effects ---
        for (String rumorId : state.sortedRumorIds()) {
            Rumor rumor = state.getRumors().get(rumorId);
            if (rumor == null) continue;

            String subjectId = rumor.getSubject();
            SimAgent subjectAgent = state.getAgents().get(subjectId);

            for (String agentId : state.sortedAgentIds()) {
                SimAgent agent = state.getAgents().get(agentId);
                if (agent == null || !agent.isActive()) continue;

                Map<String, RumorBelief> beliefMap = state.getRumorBeliefs().get(agentId);
                if (beliefMap == null) continue;

                RumorBelief belief = beliefMap.get(rumorId);
                if (belief == null || !belief.isHeard()) continue;

                double expectation = belief.getOpinion() != null
                        ? belief.getOpinion().expectation() : 0.0;

                if (expectation > 0.6 && subjectAgent != null) {
                    // Scandal reputation penalty (verbatim constant: 0.012)
                    subjectAgent.getPublicVector().setScandal(
                            clamp01(subjectAgent.getPublicVector().getScandal()
                                    + belief.getBelief() * rumor.getScandalValue() * 0.012));
                }

                // Virtue claims boost respect (verbatim constant: 0.01)
                if (rumor.getClaimType() == Rumor.ClaimType.virtue && subjectAgent != null) {
                    RelationshipVector rel =
                            state.relationshipOrCreate(agentId, subjectId);
                    rel.setRespect(clamp01(rel.getRespect() + belief.getBelief() * 0.01));
                }
            }
        }

        // --- Secret propagation ---
        for (String secretId : state.sortedSecretIds()) {
            IntrigueSecret secret = state.getIntrigueSecrets().get(secretId);
            if (secret == null || secret.getHolderIds().isEmpty()) continue;

            double leakRoll = rng.rollFloat(MODULE, secretId, "leak");
            if (leakRoll >= secret.getLeakiness() * 0.3) continue;

            // Pick holder that has knowledge (first in sorted order)
            String holderId = null;
            for (String hid : new TreeSet<>(secret.getHolderIds())) {
                if (secret.getKnownBy().containsKey(hid)) {
                    holderId = hid;
                    break;
                }
            }
            if (holderId == null) continue;

            // Find holder's strongest neighbor not already knowing the secret
            List<String> holderNeighbors = topNeighbors(state, holderId, 5);
            String listenerId = null;
            for (String neighbor : holderNeighbors) {
                if (!secret.getKnownBy().containsKey(neighbor)) {
                    listenerId = neighbor;
                    break;
                }
            }
            if (listenerId == null) continue;

            SecretKnowledge holderKnowledge = secret.getKnownBy().get(holderId);
            int holderDistance = holderKnowledge != null ? holderKnowledge.getSourceDistance() : 0;

            SecretKnowledge listenerKnowledge = secret.getKnownBy()
                    .computeIfAbsent(listenerId, k -> new SecretKnowledge());
            SimOpinion existing = listenerKnowledge.getOpinion() != null
                    ? listenerKnowledge.getOpinion() : SimOpinion.vacuous();
            double newBelief = clamp01(existing.getBelief() + 0.3);
            double newUncertainty = clamp01(existing.getUncertainty() - 0.3);
            if (newUncertainty < 0.02) newUncertainty = 0.02;
            double newDisbelief = clamp01(1.0 - newBelief - newUncertainty);
            listenerKnowledge.setOpinion(SimOpinion.of(newBelief, newDisbelief, newUncertainty, 0.5));
            listenerKnowledge.setPath(List.of(holderId, listenerId));
            listenerKnowledge.setSourceDistance(holderDistance + 1);
            listenerKnowledge.setLastUpdatedWeek(week);
            listenerKnowledge.syncDerivedScalars();

            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.SECRET_KNOWLEDGE_UPDATED)
                    .sourceId(secretId)
                    .actorId(holderId)
                    .targetId(listenerId)
                    .visibility(0.05)
                    .build());
        }
    }

    // -----------------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------------

    private Rumor.ClaimType claimTypeFromIncidentType(String type, SimRng rng, String incidentId) {
        if (type == null) return Rumor.ClaimType.partial_truth;
        if (type.contains("Debt")) return Rumor.ClaimType.financial_disgrace;
        if (type.contains("Salon") || type.contains("Argument")) {
            double roll = rng.rollFloat(MODULE, incidentId, "claim_split");
            return roll < 0.5 ? Rumor.ClaimType.romantic : Rumor.ClaimType.family_disgrace;
        }
        if (type.contains("Riot")) return Rumor.ClaimType.uprising;
        if (type.contains("WarMob")) return Rumor.ClaimType.war_profiteering;
        if (type.contains("Temple")) return Rumor.ClaimType.cover_up;
        if (type.contains("Forged")) return Rumor.ClaimType.false_evidence;
        if (type.contains("Arrest")) return Rumor.ClaimType.official_corruption;
        if (type.contains("Proclamation")) return Rumor.ClaimType.inheritance_dispute;
        if (type.contains("Courier")) return Rumor.ClaimType.spy_leak;
        return Rumor.ClaimType.partial_truth;
    }

    private String regionControllingFaction(WorldSimState state, String regionId) {
        if (regionId == null) return null;
        SimRegion region = state.getRegions().get(regionId);
        return region != null ? region.getControllingFactionId() : null;
    }

    private double regionGossipHeat(WorldSimState state, String regionId) {
        if (regionId == null) return 0.0;
        SimRegion region = state.getRegions().get(regionId);
        return region != null ? region.getLocalGossipHeat() : 0.0;
    }

    private String getAgentLocationId(WorldSimState state, String agentId) {
        SimAgent a = state.getAgents().get(agentId);
        return a != null ? a.getLocationId() : null;
    }

    /** Top N neighbors of fromId by (trust + affinity), tie-break by id ascending. */
    private List<String> topNeighbors(WorldSimState state, String fromId, int limit) {
        Map<String, RelationshipVector> outgoing =
                state.getRelationships().get(fromId);
        if (outgoing == null || outgoing.isEmpty()) return List.of();

        return new TreeSet<>(outgoing.keySet()).stream()
                .filter(toId -> {
                    RelationshipVector rv = outgoing.get(toId);
                    return rv != null;
                })
                .sorted(Comparator.comparingDouble((String toId) -> {
                    RelationshipVector rv = outgoing.get(toId);
                    return -(rv.getTrust() + rv.getAffinity());
                }).thenComparing(toId -> toId))
                .limit(limit)
                .toList();
    }

    private String buildRumorSummary(String subject, Rumor.ClaimType claimType) {
        String subjectLabel = subject != null ? subject : "someone";
        return switch (claimType) {
            case financial_disgrace -> "Word spreads that " + subjectLabel + " faces ruin.";
            case romantic -> "Whispers circulate about " + subjectLabel + "'s private affairs.";
            case family_disgrace -> "Rumours taint " + subjectLabel + "'s family name.";
            case uprising -> "Talk of unrest surrounds events near " + subjectLabel + ".";
            case war_profiteering -> "Some say " + subjectLabel + " profits from the conflict.";
            case cover_up -> "There are whispers of a cover-up involving " + subjectLabel + ".";
            case false_evidence -> "Doubts arise about evidence tied to " + subjectLabel + ".";
            case official_corruption -> "Rumours of corruption implicate " + subjectLabel + ".";
            case inheritance_dispute -> "Claims to an inheritance involve " + subjectLabel + ".";
            case spy_leak -> "Hushed talk suggests " + subjectLabel + " leaked secrets.";
            default -> "Murmurs in the streets concern " + subjectLabel + ".";
        };
    }

    private void trimRumorsToCapacity(WorldSimState state, int cap) {
        if (state.getRumors().size() <= cap) return;

        List<String> sorted = new ArrayList<>(state.getRumors().entrySet().stream()
                .sorted(Comparator.comparingDouble((Map.Entry<String, Rumor> e) ->
                        e.getValue().getVirality())
                        .thenComparing(Map.Entry::getKey))
                .map(Map.Entry::getKey)
                .toList());

        while (state.getRumors().size() > cap && !sorted.isEmpty()) {
            state.getRumors().remove(sorted.remove(0));
        }
    }
}
