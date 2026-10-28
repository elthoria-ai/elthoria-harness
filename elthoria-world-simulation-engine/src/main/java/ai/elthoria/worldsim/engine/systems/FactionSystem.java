package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimMath;
import ai.elthoria.worldsim.model.AgentGoal;
import ai.elthoria.worldsim.model.CollapseState;
import ai.elthoria.worldsim.model.FactionRelation;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Updates faction environment (resources, desperation, opportunity, legitimacy,
 * public support, information network), faction morale, faction relations,
 * and upserts head-agent goals.
 *
 * Port of simulationEngine.ts updateFactionEnvironment (lines 393–576)
 * and updateFactionMorale (lines 578–673).
 */
@Component
public class FactionSystem {

    /**
     * Advance faction ecological state for one week.
     * Factions are iterated in sorted-id order for determinism.
     */
    public void updateFactionEnvironment(WorldSimState state) {
        PolityState polity = state.primaryPolity();
        double polityCollapseRisk = polity != null ? polity.getCollapseRisk() : 0.0;
        double polityLegitimacy = polity != null ? polity.getLegitimacy() : 0.5;
        double warPrev = state.getMacro().getWarPrevalence();

        for (String fid : state.sortedFactionIds()) {
            SimFaction f = state.getFactions().get(fid);

            // Resource strain proxy
            double strain = SimMath.clamp01(
                    (1 - f.getWealth()) * 0.5
                    + (1 - f.getPower()) * 0.3
                    + f.getDesperation() * 0.2);

            // Desperation
            double collapseRisk = f.getCollapseState() != null ? f.getCollapseState().getRisk() : 0.0;
            double desperationBonus = (f.getCollapseState() != null && collapseRisk > 0.5) ? 0.05 : 0.0;
            f.setDesperation(SimMath.clamp01(
                    f.getDesperation() * 0.85 + strain * 0.1 + desperationBonus));

            // Opportunity
            f.setOpportunity(SimMath.clamp01(
                    f.getOpportunity() * 0.9 + polityCollapseRisk * 0.06 + warPrev * 0.04));

            // Legitimacy drift toward polity legitimacy*0.8+0.1
            double legitTarget = SimMath.clamp01(polityLegitimacy * 0.8 + 0.1);
            f.setLegitimacy(SimMath.moveUnitToward(f.getLegitimacy(), legitTarget, 0.01, 0.01));

            // Public support
            f.setPublicSupport(SimMath.clamp01(
                    f.getPublicSupport() * 0.95
                    + f.getPolicyDrift().getReliefBias() * 0.03
                    - f.getCorruption().getBriberyExposure() * 0.02));

            // Information network
            f.setInformationNetwork(SimMath.clamp01(
                    f.getInformationNetwork() * 0.98
                    + f.getPolicyDrift().getSpycraftBias() * 0.01));

            // Morale
            updateFactionMorale(state, f, polityCollapseRisk, warPrev);

            // Head-agent goal upsert
            if (f.getHeadAgentId() != null) {
                SimAgent agent = state.getAgents().get(f.getHeadAgentId());
                if (agent != null) {
                    String goalId = "goal.advance_faction." + fid;
                    double priority = SimMath.clamp01(0.4 + f.getDesperation() * 0.3 + f.getOpportunity() * 0.2);
                    double secrecy = f.getPolicyDrift().getSecrecyBias();
                    upsertAgentGoal(agent, goalId, priority, secrecy, fid);
                }
            }
        }

        // ---- Faction relations (sorted by key) ----
        List<String> sortedRelKeys = new ArrayList<>(state.getFactionRelations().keySet());
        sortedRelKeys.sort(String::compareTo);

        for (String relKey : sortedRelKeys) {
            FactionRelation rel = state.getFactionRelations().get(relKey);
            FactionRelation.Kind kind = rel.getKind();

            // Tension drift by relationship kind
            double tensionDelta;
            switch (kind) {
                case OpenHostility -> tensionDelta = 0.01;
                case CovertHostility -> tensionDelta = 0.008;
                case Rivalry, ResourceCompetition, JurisdictionDispute -> tensionDelta = 0.004;
                case Alliance, Patronage -> tensionDelta = -0.006;
                default -> tensionDelta = -0.002; // drift toward 0.2 baseline
            }

            double oldTension = rel.getTension();
            double newTension = SimMath.clamp01(oldTension + tensionDelta);

            // Neutral relations drift toward 0.2 baseline
            if (kind == FactionRelation.Kind.Neutral) {
                newTension = SimMath.moveUnitToward(newTension, 0.2, 0.003, 0.003);
            }
            rel.setTension(newTension);
            rel.setCooperation(SimMath.clamp01(1.0 - newTension));

            // Stance escalation / de-escalation
            if (SimMath.crossed(oldTension, newTension, 0.65)
                    && rel.getStance() != FactionRelation.Stance.Hostile) {
                rel.setStance(FactionRelation.Stance.Hostile);
                state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.FACTION_RELATION_UPDATED)
                        .severity(newTension)
                        .visibility(rel.getVisibility())
                        .targetId(relKey)
                        .tags(List.of("faction_relation", "escalation", "hostile"))
                        .build());
            } else if (newTension < 0.25
                    && rel.getStance() != FactionRelation.Stance.Neutral
                    && rel.getStance() == FactionRelation.Stance.Hostile) {
                rel.setStance(FactionRelation.Stance.Neutral);
            }
        }
    }

    // -----------------------------------------------------------------------

    /**
     * Simplified faction morale update (port of updateFactionMorale).
     * Emits FACTION_MORALE_UPDATED when |trend| > 0.08.
     */
    private void updateFactionMorale(WorldSimState state, SimFaction f,
                                     double polityCollapseRisk, double warPrev) {
        SimFaction.MoraleProfile mp = f.getMorale();
        double oldCurrent = mp.getCurrent();
        double orderComplianceBias = f.getPolicyDrift().getOrderComplianceBias();

        // Fatigue
        mp.setFatigue(SimMath.clamp01(mp.getFatigue() + warPrev * 0.02 + f.getDesperation() * 0.015 - 0.01));

        // Fear
        mp.setFear(SimMath.moveUnitToward(mp.getFear(), polityCollapseRisk * 0.6, 0.02, 0.02));

        // Grievance
        mp.setGrievance(SimMath.clamp01(mp.getGrievance() + (1 - f.getPublicSupport()) * 0.01 - 0.008));

        // Loyalty
        mp.setLoyalty(SimMath.clamp01(
                mp.getLoyalty() + (f.getPublicSupport() - 0.5) * 0.01 - mp.getGrievance() * 0.01));

        // Cohesion (toward loyalty*0.7 + orderComplianceBias*0.3)
        double cohesionTarget = SimMath.clamp01(mp.getLoyalty() * 0.7 + orderComplianceBias * 0.3);
        mp.setCohesion(SimMath.moveUnitToward(mp.getCohesion(), cohesionTarget, 0.01, 0.015));

        // Current morale
        double newCurrent = SimMath.clamp01(
                0.5 + (mp.getLoyalty() + mp.getCohesion()) / 2.0 * 0.4
                - mp.getFatigue() * 0.25
                - mp.getFear() * 0.15);
        mp.setCurrent(newCurrent);
        mp.setTrend(newCurrent - oldCurrent);

        if (Math.abs(mp.getTrend()) > 0.08) {
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.FACTION_MORALE_UPDATED)
                    .severity(SimMath.clamp01(Math.abs(mp.getTrend())))
                    .visibility(0.3)
                    .targetId(f.getId())
                    .tags(List.of("faction_morale",
                            mp.getTrend() >= 0 ? "morale_rising" : "morale_falling"))
                    .build());
        }
    }

    /**
     * Upsert or update an agent goal by goalId.
     * If a goal with that goalId already exists, update its priority/secrecy/targetId.
     */
    private void upsertAgentGoal(SimAgent agent, String goalId,
                                  double priority, double secrecy, String targetId) {
        for (AgentGoal g : agent.getGoals()) {
            if (goalId.equals(g.getGoalId())) {
                g.setPriority(priority);
                g.setSecrecy(secrecy);
                g.setTargetId(targetId);
                return;
            }
        }
        agent.getGoals().add(AgentGoal.builder()
                .goalId(goalId)
                .priority(priority)
                .secrecy(secrecy)
                .targetId(targetId)
                .build());
    }
}
