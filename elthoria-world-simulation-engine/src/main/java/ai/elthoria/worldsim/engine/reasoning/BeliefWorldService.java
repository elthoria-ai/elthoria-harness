package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.SecretKnowledge;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimOpinion;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import ai.kompile.graph.reasoning.confidence.Opinion;
import ai.kompile.graph.reasoning.tms.ProbabilisticContradictionDetector;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Subjective belief worlds + NPC theory of mind.
 *
 * Beliefs: every RumorBelief / SecretKnowledge carries a subjective-logic opinion; this
 * service reconciles them each tick through the kompile Opinion algebra (fusion residue,
 * conflict detection) and turns high-conflict opinions into visible NPC doubt.
 *
 * Theory of mind: tier-A planners get per-target posteriors ("would they betray me?",
 * "do they know the secret?") inferred ONLY from what the NPC itself knows — its own
 * relationship row, its heard rumors, its secret knowledge — never from omniscient state.
 * Posterior mutual-exclusion conflicts (via ProbabilisticContradictionDetector) push the
 * NPC's certainty need up, which the policy layer already converts into information-seeking.
 */
@Component
public class BeliefWorldService {

    public void reconcileBeliefs(WorldSimState state) {
        GameSettings.GraphReasoning settings = state.getGameSettings().getGraphReasoning();
        for (String agentId : sortedKeys(state.getRumorBeliefs())) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null || !agent.isActive()) {
                continue;
            }
            Map<String, RumorBelief> beliefs = state.getRumorBeliefs().get(agentId);
            int conflicted = 0;
            for (String rumorId : sortedKeys(beliefs)) {
                RumorBelief belief = beliefs.get(rumorId);
                if (!belief.isHeard()) {
                    continue;
                }
                Opinion opinion = toLibrary(belief.getOpinion());
                // Age uncertainty back in slowly: unrefreshed beliefs soften.
                Opinion aged = new Opinion(
                        clamp01(opinion.belief() * 0.99),
                        clamp01(opinion.disbelief() * 0.99),
                        clamp01(1.0 - opinion.belief() * 0.99 - opinion.disbelief() * 0.99),
                        opinion.baseRate());
                belief.setOpinion(fromLibrary(aged));
                belief.syncDerivedScalars();
                if (aged.isConflicted(settings.getOpinionConflictThreshold())) {
                    conflicted++;
                }
                // Belief states follow the opinion.
                double expectation = aged.expectation();
                if (belief.getState() != RumorBelief.State.Ignorant) {
                    if (expectation < 0.3) {
                        belief.setState(RumorBelief.State.Skeptic);
                        belief.setWillingnessToSpread(clamp01(belief.getWillingnessToSpread() * 0.6));
                    } else if (belief.getWillingnessToSpread() > 0.45) {
                        belief.setState(RumorBelief.State.Spreader);
                    }
                }
            }
            if (conflicted > 0) {
                // Doubt: conflicting testimony raises the need to know for sure.
                agent.getNeeds().merge("certainty", conflicted * 0.04, (a, b) -> clamp01(a + b));
                agent.getNeeds().merge("stress", conflicted * 0.02, (a, b) -> clamp01(a + b));
            }
        }
    }

    /** Trust-discounted fusion of a told opinion into the listener's current opinion. */
    public SimOpinion hearFrom(SimOpinion current, SimOpinion told, double trust) {
        Opinion fused = toLibrary(current).cumulativeFuse(toLibrary(told).discount(clamp01(trust)));
        return fromLibrary(fused);
    }

    public SimOpinion fromEvidence(double quality, double evidenceBase) {
        return fromLibrary(Opinion.fromSoftTruth(clamp01(quality), Math.max(1L, (long) evidenceBase)));
    }

    /**
     * Theory-of-mind pass: per capped tier-A planner, infer per-target posteriors from the
     * agent's own knowledge; store on the agent and convert posterior contradictions into doubt.
     */
    public void inferTheoriesOfMind(WorldSimState state) {
        GameSettings.GraphReasoning settings = state.getGameSettings().getGraphReasoning();
        if (!settings.isMebnEnabled()) {
            return;
        }
        int budget = settings.getMaxSsbnPerWeek();
        for (String agentId : state.sortedAgentIds()) {
            if (budget <= 0) {
                break;
            }
            SimAgent agent = state.getAgents().get(agentId);
            if (!agent.isActive() || agent.getTier() != ActorTier.A
                    || agent.getRole() == ai.elthoria.worldsim.model.AgentRole.PARTY) {
                continue;
            }
            budget--;
            Map<String, Double> posteriors = new TreeMap<>();
            Map<String, Map<String, String>> meta = new LinkedHashMap<>();

            var row = state.getRelationships().getOrDefault(agentId, Map.of());
            List<String> targets = row.keySet().stream().sorted().limit(settings.getSsbnRadius() * 3).toList();
            for (String targetId : targets) {
                SimAgent target = state.getAgents().get(targetId);
                if (target == null) {
                    continue;
                }
                var vector = row.get(targetId);
                // What the agent has HEARD about the target (its own rumor beliefs only).
                double heardTreason = 0.0;
                double heardVirtue = 0.0;
                Map<String, RumorBelief> myBeliefs = state.getRumorBeliefs().getOrDefault(agentId, Map.of());
                for (String rumorId : myBeliefs.keySet().stream().sorted().toList()) {
                    Rumor rumor = state.getRumors().get(rumorId);
                    RumorBelief belief = myBeliefs.get(rumorId);
                    if (rumor == null || !belief.isHeard() || !targetId.equals(rumor.getSubject())) {
                        continue;
                    }
                    double expectation = belief.getOpinion().expectation();
                    if (rumor.getClaimType() == Rumor.ClaimType.treason
                            || rumor.getClaimType() == Rumor.ClaimType.double_agent
                            || rumor.getClaimType() == Rumor.ClaimType.spy_leak) {
                        heardTreason = Math.max(heardTreason, expectation);
                    } else if (rumor.getClaimType() == Rumor.ClaimType.virtue) {
                        heardVirtue = Math.max(heardVirtue, expectation);
                    }
                }
                // Noisy-OR belief that the target would betray them, from the agent's knowledge only.
                double betray = noisyOr(new double[]{
                        vector.getSuspicion() * 0.7,
                        heardTreason * 0.8,
                        clamp01((0.5 - vector.getTrust()) * 0.6)
                });
                double loyal = noisyOr(new double[]{
                        vector.getTrust() * 0.7,
                        heardVirtue * 0.5,
                        vector.getObligation() * 0.4
                });
                String betrayKey = "WillBetray(" + targetId + ")";
                String loyalKey = "IsLoyal(" + targetId + ")";
                posteriors.put(betrayKey, betray);
                posteriors.put(loyalKey, loyal);
                meta.put(betrayKey, Map.of("entityId", targetId, "exclusiveGroup",
                        "loyalty." + targetId, "rvName", "Loyalty"));
                meta.put(loyalKey, Map.of("entityId", targetId, "exclusiveGroup",
                        "loyalty." + targetId, "rvName", "Loyalty"));
            }
            agent.setLastPosteriors(posteriors);

            var contradictions = ProbabilisticContradictionDetector.detect(posteriors, meta);
            if (!contradictions.isEmpty()) {
                agent.getNeeds().merge("certainty", contradictions.size() * 0.05,
                        (a, b) -> clamp01(a + b));
                state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.CONTRADICTION_DETECTED)
                        .actorId(agentId)
                        .targetId(contradictions.get(0).entityId())
                        .severity(clamp01(contradictions.get(0).jointConflict()))
                        .visibility(0.05)
                        .payload(Map.of(
                                "factA", contradictions.get(0).variableA(),
                                "factB", contradictions.get(0).variableB(),
                                "reason", contradictions.get(0).reason()))
                        .build());
            }
        }
    }

    // ------------------------------------------------------------------

    private double noisyOr(double[] strengths) {
        double residual = 1.0;
        for (double strength : strengths) {
            residual *= (1.0 - clamp01(strength));
        }
        return clamp01(1.0 - residual * (1.0 - 0.05));
    }

    static Opinion toLibrary(SimOpinion opinion) {
        double belief = clamp01(opinion.getBelief());
        double disbelief = clamp01(opinion.getDisbelief());
        double uncertainty = clamp01(1.0 - belief - disbelief);
        return new Opinion(belief, disbelief, uncertainty, clamp01(opinion.getBaseRate()));
    }

    static SimOpinion fromLibrary(Opinion opinion) {
        return SimOpinion.of(opinion.belief(), opinion.disbelief(),
                opinion.uncertainty(), opinion.baseRate());
    }

    private static <T> List<String> sortedKeys(Map<String, T> map) {
        return map == null ? List.of() : map.keySet().stream().sorted().toList();
    }
}
