package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.RelationshipProvenance;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;
import static ai.elthoria.worldsim.engine.SimMath.moveUnitToward;

/**
 * Stateless relationship system: applies incident-driven relationship deltas, decays
 * dimensions over time, drifts trust/affinity/respect toward baseline, recomputes party
 * reputation, and emits RELATIONSHIP_DELTA / REPUTATION_DELTA events.
 *
 * Module id for SimRng: "sim.relationship"
 */
@Component
public class RelationshipSystem {

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    /**
     * Apply incident-derived relationship deltas for this week's incidents, decay all
     * relationship rows, drift affinity/trust/respect toward 0.5, recompute party reputation.
     * RELATIONSHIP_DELTA events are emitted only for deltas >= 0.05 (cap 10).
     * REPUTATION_DELTA is emitted when party reputation changed >= 0.03.
     */
    public void updateRelationshipsAndReputation(WorldSimState state) {
        int week = state.getWeek();
        double oldReputation = state.getParty() != null ? state.getParty().getReputation() : 0.5;
        int deltaEventCount = 0;

        // --- Incident-driven deltas ---
        List<ObservableIncident> thisWeek = state.getActiveIncidents().stream()
                .filter(inc -> inc.getWeek() == week)
                .sorted(Comparator.comparing(ObservableIncident::getId))
                .toList();

        for (ObservableIncident incident : thisWeek) {
            List<String> parts = new ArrayList<>(incident.getParticipants());

            // Apply deltas for every ordered pair (a, b) where a != b
            for (int i = 0; i < parts.size(); i++) {
                for (int j = 0; j < parts.size(); j++) {
                    if (i == j) continue;
                    String fromId = parts.get(i);
                    String toId = parts.get(j);

                    RelationshipVector rel = state.relationshipOrCreate(fromId, toId);
                    double oldSuspicion = rel.getSuspicion();
                    double oldTrust = rel.getTrust();
                    double oldFear = rel.getFear();
                    double oldScandal = -1.0; // tracked via publicVector separately

                    String type = incident.getType() != null ? incident.getType() : "";
                    double sev = incident.getSeverity();

                    boolean isProtective = type.contains("Rescue") || type.contains("Escort");
                    boolean isViolent = type.contains("Riot") || type.contains("Arrest")
                            || type.contains("Duel");
                    boolean isScandal = type.contains("Salon") || type.contains("Argument");

                    if (isProtective) {
                        rel.setTrust(clamp01(rel.getTrust() + sev * 0.03));
                        rel.setObligation(clamp01(rel.getObligation() + sev * 0.02));
                    } else if (isViolent) {
                        rel.setFear(clamp01(rel.getFear() + sev * 0.015));
                    } else {
                        // Default
                        rel.setSuspicion(clamp01(rel.getSuspicion() + sev * 0.025));
                        rel.setTrust(clamp01(rel.getTrust() - sev * 0.02));
                    }

                    // Scandal public vector
                    if (isScandal) {
                        SimAgent toAgent = state.getAgents().get(toId);
                        if (toAgent != null) {
                            toAgent.getPublicVector().setScandal(
                                    clamp01(toAgent.getPublicVector().getScandal() + sev * 0.03));
                        }
                    }

                    // Record provenance once per pair per incident
                    boolean alreadyRecorded = state.getRelationshipProvenance().stream()
                            .anyMatch(p -> fromId.equals(p.getFromAgentId())
                                    && toId.equals(p.getToAgentId())
                                    && p.getWeek() == week
                                    && RelationshipProvenance.Reason.IncidentEffect == p.getReason());
                    if (!alreadyRecorded) {
                        state.getRelationshipProvenance().add(RelationshipProvenance.builder()
                                .fromAgentId(fromId)
                                .toAgentId(toId)
                                .reason(RelationshipProvenance.Reason.IncidentEffect)
                                .detail(incident.getId())
                                .week(week)
                                .build());
                    }

                    // Emit delta event if any dimension changed >= 0.05
                    if (deltaEventCount < 10) {
                        double maxDelta = Math.max(
                                Math.abs(rel.getSuspicion() - oldSuspicion),
                                Math.max(
                                        Math.abs(rel.getTrust() - oldTrust),
                                        Math.abs(rel.getFear() - oldFear)));
                        if (maxDelta >= 0.05) {
                            state.appendEvent(SimEvent.builder()
                                    .type(SimEvent.Type.RELATIONSHIP_DELTA)
                                    .actorId(fromId)
                                    .targetId(toId)
                                    .severity(maxDelta)
                                    .visibility(0.15)
                                    .build());
                            deltaEventCount++;
                        }
                    }
                }
            }
        }

        // --- Decay ALL relationship rows (sorted from/to for determinism) ---
        for (String fromId : new TreeSet<>(state.getRelationships().keySet())) {
            Map<String, RelationshipVector> row = state.getRelationships().get(fromId);
            for (String toId : new TreeSet<>(row.keySet())) {
                RelationshipVector rel = row.get(toId);
                if (rel == null) continue;

                rel.setSuspicion(clamp01(rel.getSuspicion() * 0.985));
                rel.setFear(clamp01(rel.getFear() * 0.985));
                rel.setEnvy(clamp01(rel.getEnvy() * 0.99));

                // Drift affinity, trust, respect toward 0.5
                rel.setAffinity(rel.getAffinity() + (0.5 - rel.getAffinity()) * 0.002);
                rel.setTrust(rel.getTrust() + (0.5 - rel.getTrust()) * 0.002);
                rel.setRespect(rel.getRespect() + (0.5 - rel.getRespect()) * 0.002);
            }
        }

        // --- Party reputation recompute ---
        SimAgent partyAgent = state.partyAgent();
        if (partyAgent != null && state.getParty() != null) {
            // Virtue drifts toward 1 - scandal*0.6
            double scandal = partyAgent.getPublicVector().getScandal();
            double virtue = partyAgent.getPublicVector().getVirtue();
            double virtueTarget = 1.0 - scandal * 0.6;
            partyAgent.getPublicVector().setVirtue(
                    moveUnitToward(virtue, virtueTarget, 0.01, 0.01));

            // Average faction party perception standing
            double avgFactionStanding = state.sortedFactionIds().isEmpty() ? 0.5
                    : state.sortedFactionIds().stream()
                    .map(fid -> state.getFactions().get(fid))
                    .filter(f -> f != null)
                    .mapToDouble(f -> f.getPartyPerception().getStanding())
                    .average().orElse(0.5);

            double updatedVirtue = partyAgent.getPublicVector().getVirtue();
            double updatedScandal = partyAgent.getPublicVector().getScandal();
            double newRep = clamp01(0.5 + (updatedVirtue - 0.5) * 0.6
                    - updatedScandal * 0.3
                    + avgFactionStanding * 0.2);

            double prevRep = state.getParty().getReputation();
            state.getParty().setReputation(newRep);

            if (Math.abs(newRep - prevRep) >= 0.03) {
                state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.REPUTATION_DELTA)
                        .actorId(partyAgent.getId())
                        .severity(Math.abs(newRep - prevRep))
                        .visibility(0.2)
                        .build());
            }
        }
    }
}
