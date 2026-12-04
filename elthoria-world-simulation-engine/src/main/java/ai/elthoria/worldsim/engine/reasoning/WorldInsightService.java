package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.engine.systems.TerminalStateSystem;
import ai.elthoria.worldsim.model.AgentGoal;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.bayesian.BayesianNetwork;
import ai.kompile.graph.reasoning.subgraph.SubgraphView;
import ai.kompile.graph.reasoning.uncertainty.InformationGainEstimator;
import ai.kompile.graph.reasoning.uncertainty.PslInformationGainApproximator;
import ai.kompile.graph.reasoning.uncertainty.SensitivityAnalyzer;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Uncertainty-aware information economy: value-of-information targeting for espionage
 * goals using exact Bayesian {@link InformationGainEstimator} and {@link SensitivityAnalyzer}
 * over each actor's epistemic network (with PSL covariance-proxy EIG fallback for secrets),
 * plus Bayesian sensitivity analysis for the GM's weekly "the world hinges on…" insight.
 */
@Component
public class WorldInsightService {

    private final BeliefWorldService beliefWorldService = new BeliefWorldService();
    private final TerminalStateSystem terminalStateSystem = new TerminalStateSystem();

    /** Point GatherInformation-style goals at the highest-VoI unknown. */
    public void targetInformationGoals(WorldSimState state) {
        if (!state.getGameSettings().getGraphReasoning().isVoiEnabled()) {
            return;
        }
        int radius = Math.max(1, state.getGameSettings().getGraphReasoning().getSsbnRadius());
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (!agent.isActive()) {
                continue;
            }
            AgentGoal infoGoal = agent.getGoals().stream()
                    .filter(g -> g.getGoalId() != null && g.getGoalId().contains("uncover"))
                    .findFirst().orElse(null);
            if (infoGoal == null) {
                continue;
            }
            String bestTarget = null;
            double bestVoi = 0.0;
            SubgraphView ego = beliefWorldService.materializeEpistemicSubgraph(state, agentId, radius);
            for (Map.Entry<String, Double> posterior : new TreeMap<>(agent.getLastPosteriors()).entrySet()) {
                String candidateTarget = extractArg(posterior.getKey());
                double stakes = posterior.getKey().startsWith("WillBetray(") ? 0.8 : 0.5;
                double voi = informationGain(posterior.getValue(), stakes);
                if (candidateTarget != null && state.getAgents().containsKey(candidateTarget)) {
                    String hypVar = posterior.getKey().startsWith("WillBetray(") ? "WillBetray" : "IsLoyal";
                    BayesianNetwork net = beliefWorldService.buildEpistemicNetwork(
                            state, agentId, candidateTarget, ego);
                    List<Map.Entry<String, Double>> rankedEig = InformationGainEstimator.rankCandidatesByEIG(
                            net, Map.of(), hypVar);
                    List<Map.Entry<String, Double>> rankedSens = SensitivityAnalyzer.rankBySensitivity(
                            net, Map.of(), hypVar);
                    double topEig = rankedEig.isEmpty() ? 0.0 : clamp01(rankedEig.get(0).getValue());
                    double topSens = rankedSens.isEmpty() ? 0.0 : clamp01(rankedSens.get(0).getValue());
                    // Combine exact Bayesian EIG + sensitivity with stakes-weighted proxy
                    voi = Math.max(voi, clamp01((topEig * 0.65 + topSens * 0.35) * (0.6 + stakes * 0.4)));
                }
                if (voi > bestVoi) {
                    bestVoi = voi;
                    bestTarget = candidateTarget;
                }
            }
            for (String secretId : state.sortedSecretIds()) {
                var secret = state.getIntrigueSecrets().get(secretId);
                var knowledge = secret.getKnownBy().get(agentId);
                double awareness = knowledge != null ? knowledge.getOpinion().expectation() : 0.0;
                if (awareness > 0.1 && awareness < 0.7) {
                    double voi = informationGain(awareness, secret.getStakes());
                    if (voi > bestVoi) {
                        bestVoi = voi;
                        bestTarget = secretId;
                    }
                }
            }
            if (bestTarget != null && bestVoi > 0.2) {
                infoGoal.setTargetId(bestTarget);
                infoGoal.setPriority(clamp01(infoGoal.getPriority() + bestVoi * 0.1));
            }
        }
    }

    /**
     * What single quantity the world currently hinges on, computed via exact Bayesian
     * {@link SensitivityAnalyzer#rankBySensitivity} over the realm's terminal-crisis network.
     */
    public WeekResult.WorldSensitivity computeSensitivity(WorldSimState state) {
        Map<String, Double> drivers = new LinkedHashMap<>();
        Map<String, String> labels = new LinkedHashMap<>();
        var polity = state.primaryPolity();
        if (polity != null) {
            drivers.put("crown_legitimacy", clamp01(1.0 - polity.getLegitimacy()));
            labels.put("crown_legitimacy", "Crown legitimacy");
            drivers.put("crown_debt", clamp01(polity.getDebt()));
            labels.put("crown_debt", "Crown debt");
            drivers.put("succession_pressure", clamp01(polity.getSuccessionPressure()));
            labels.put("succession_pressure", "Succession pressure");
        }
        drivers.put("war_prevalence", clamp01(state.getMacro().getWarPrevalence()));
        labels.put("war_prevalence", "War prevalence");
        drivers.put("famine_pressure", clamp01(state.getMacro().getFaminePressure()));
        labels.put("famine_pressure", "Famine pressure");
        state.getFactionRelations().entrySet().stream()
                .max(Comparator.comparingDouble((Map.Entry<String, ai.elthoria.worldsim.model.FactionRelation> e) ->
                        e.getValue().getTension()).thenComparing(Map.Entry::getKey))
                .ifPresent(entry -> {
                    String key = "faction_tension";
                    drivers.put(key, clamp01(entry.getValue().getTension()));
                    labels.put(key, "Tension " + entry.getKey());
                });

        if (drivers.isEmpty()) {
            return null;
        }
        BayesianNetwork crisisNet = terminalStateSystem.buildTerminalNetwork("realm_crisis", drivers);
        List<Map.Entry<String, Double>> ranked = SensitivityAnalyzer.rankBySensitivity(
                crisisNet, Map.of(), "realm_crisis");
        Map.Entry<String, Double> top = ranked.stream()
                .max(Comparator.comparingDouble(Map.Entry<String, Double>::getValue)
                        .thenComparing(e -> labels.getOrDefault(e.getKey(), e.getKey())))
                .orElse(null);
        if (top == null) {
            return null;
        }
        String label = labels.getOrDefault(top.getKey(), top.getKey());
        return WeekResult.WorldSensitivity.builder()
                .hingesOn(label)
                .detail("Highest Bayesian sensitivity on realm crisis (E[|ΔP(crisis)|]) this week")
                .sensitivity(Math.round(top.getValue() * 1000.0) / 1000.0)
                .build();
    }

    private double informationGain(double probability, double stakes) {
        double p = clamp01(probability);
        double s = clamp01(stakes);
        double variableVariance = Math.max(1.0e-6, p * (1.0 - p));
        double outcomeVariance = Math.max(1.0e-6, s * (1.0 - s));
        double maxCovariance = Math.sqrt(variableVariance * outcomeVariance) * 0.999;
        double covariance = Math.min(maxCovariance, variableVariance * Math.max(0.05, s));
        return clamp01(PslInformationGainApproximator.covarianceProxyEIG(
                p, variableVariance, s, outcomeVariance, covariance));
    }

    private String extractArg(String atomKey) {
        int open = atomKey.indexOf('(');
        return open > 0 && atomKey.endsWith(")")
                ? atomKey.substring(open + 1, atomKey.length() - 1).split(",")[0].trim()
                : null;
    }
}
