package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimMath;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Propagates state changes downward (polity → regions → settlements, factions)
 * and upward (notable events → faction desperation/opportunity → polity).
 *
 * Port of simulationEngine.ts applyDownwardPropagation (lines 1477–1518 structural
 * polity/region/faction path) and applyUpwardEventPropagation.
 */
@Component
public class PropagationSystem {

    /**
     * Apply downward propagation: polity pressures trickle into regions,
     * regions trickle into settlements, polity collapse risk raises faction fear.
     * All regions and settlements iterated in sorted order.
     */
    public void applyDownwardPropagation(WorldSimState state) {
        PolityState polity = state.primaryPolity();
        double polityCollapseRisk = polity != null ? polity.getCollapseRisk() : 0.0;
        double polityCorruption = polity != null ? polity.getCorruption() : 0.0;
        double warPrev = state.getMacro().getWarPrevalence();

        // ---- Polity → Regions ----
        for (String rid : state.sortedRegionIds()) {
            SimRegion r = state.getRegions().get(rid);
            r.setLocalUnrest(SimMath.clamp01(
                    r.getLocalUnrest() + polityCollapseRisk * 0.015 + warPrev * 0.01));
            r.setSafety(SimMath.clamp01(
                    r.getSafety() - warPrev * 0.015 - polityCollapseRisk * 0.01));
            r.setLawOrder(SimMath.clamp01(
                    r.getLawOrder() - polityCorruption * 0.008));
            r.setMilitaryPresence(SimMath.clamp01(
                    r.getMilitaryPresence() + warPrev * 0.02));
        }

        // ---- Regions → Settlements ----
        for (String sid : state.sortedSettlementIds()) {
            SimSettlement s = state.getSettlements().get(sid);
            SimRegion r = state.getRegions().get(s.getRegionId());
            if (r == null) {
                continue;
            }
            s.setSecurity(SimMath.moveUnitToward(s.getSecurity(), r.getSafety(), 0.02, 0.02));
            s.setLawOrder(SimMath.moveUnitToward(s.getLawOrder(), r.getLawOrder(), 0.02, 0.02));
            s.setUnrestRisk(SimMath.clamp01(s.getUnrestRisk() + r.getLocalUnrest() * 0.02));
        }

        // ---- Polity collapse risk raises faction morale fear ----
        for (String fid : state.sortedFactionIds()) {
            SimFaction f = state.getFactions().get(fid);
            f.getMorale().setFear(SimMath.clamp01(
                    f.getMorale().getFear() + polityCollapseRisk * 0.01));
        }
    }

    /**
     * Scan this week's event ledger for high-severity events and propagate them
     * upward: actor's faction gains desperation or opportunity, every faction above
     * it in the hierarchy gains a share that decays once per hop until it is not
     * worth applying, government faction modifies polity legitimacy or succession
     * pressure.
     */
    public void applyUpwardEventPropagation(WorldSimState state) {
        GameSettings.World ws = state.getGameSettings().getWorld();
        double cutoff = ws.getUpwardResonanceCutoff();
        double directScale = ws.getUpwardDirectFactionScale();
        double hopDecay = ws.getUpwardHopDecay();
        double hopFloor = ws.getUpwardHopFloor();
        double govScale = ws.getUpwardGovernmentScale();
        double softCap = ws.getFactionReactionPressureSoftCap();
        int hopBudget = SimMath.hopBudget(hopDecay, hopFloor, state.getFactions().size());

        PolityState polity = state.primaryPolity();
        int currentWeek = state.getWeek();

        // Find first sorted government/royal_court faction for polity-level propagation
        SimFaction governmentFaction = null;
        for (String fid : state.sortedFactionIds()) {
            SimFaction f = state.getFactions().get(fid);
            if ("government".equals(f.getType()) || "royal_court".equals(f.getType())) {
                governmentFaction = f;
                break;
            }
        }

        for (SimEvent event : state.getEventLedger()) {
            if (event.getWeek() != currentWeek) {
                continue;
            }
            if (event.getSeverity() < cutoff) {
                continue;
            }
            if (event.getActorId() == null) {
                continue;
            }

            SimAgent actor = state.getAgents().get(event.getActorId());
            if (actor == null) {
                continue;
            }

            String factionId = actor.getFactionId();
            if (factionId == null) {
                continue;
            }
            SimFaction faction = state.getFactions().get(factionId);
            if (faction == null) {
                continue;
            }

            List<String> tags = event.getTags();
            boolean isDesperation = tags != null && tags.stream().anyMatch(
                    t -> t.contains("scheme") || t.contains("collapse") || t.contains("uprising"));

            double baseDelta = event.getSeverity() * 0.02 * directScale;

            // Direct faction bump
            if (isDesperation) {
                faction.setDesperation(SimMath.clamp01(
                        Math.min(softCap, faction.getDesperation() + baseDelta)));
            } else {
                faction.setOpportunity(SimMath.clamp01(faction.getOpportunity() + baseDelta));
            }

            // Climb the whole hierarchy above the actor's faction, losing hopDecay of the
            // delta at every level. Nothing here says "one parent": the climb ends when
            // what is left is under hopFloor, so a scandal loud enough to shake a guild
            // still reaches the order that charters it and the crown above that, while a
            // small one dies with the guild. The parent chain is walked in one direction
            // and never revisits a faction, so a mis-seeded parent cycle cannot loop.
            double hopDelta = baseDelta;
            SimFaction below = faction;
            Set<String> climbed = new LinkedHashSet<>();
            climbed.add(faction.getId());
            for (int hop = 0; hop < hopBudget; hop++) {
                String parentId = below.getParentFactionId();
                if (parentId == null || !climbed.add(parentId)) {
                    break;
                }
                SimFaction parent = state.getFactions().get(parentId);
                if (parent == null) {
                    break;
                }
                hopDelta *= hopDecay;
                if (hopDelta < hopFloor) {
                    break;
                }
                if (isDesperation) {
                    parent.setDesperation(SimMath.clamp01(
                            Math.min(softCap, parent.getDesperation() + hopDelta)));
                } else {
                    parent.setOpportunity(SimMath.clamp01(
                            parent.getOpportunity() + hopDelta));
                }
                below = parent;
            }

            // Government faction / polity propagation
            if (governmentFaction != null && polity != null) {
                double govDelta = event.getSeverity() * 0.005 * govScale;
                boolean isSuccession = tags != null && tags.stream().anyMatch(
                        t -> t.contains("succession"));
                if (isSuccession) {
                    polity.setSuccessionPressure(SimMath.clamp01(
                            polity.getSuccessionPressure() + govDelta));
                } else {
                    polity.setLegitimacy(SimMath.clamp01(polity.getLegitimacy() - govDelta));
                }
            }
        }
    }
}
