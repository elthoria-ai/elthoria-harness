package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.model.AgentGoal;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.uncertainty.PslInformationGainApproximator;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Uncertainty-aware information economy: value-of-information targeting for espionage
 * goals (spies investigate the belief with the highest stakes-weighted uncertainty),
 * and a weekly "the world hinges on…" sensitivity insight for the GM.
 */
@Component
public class WorldInsightService {

    /** Point GatherInformation-style goals at the highest-VoI unknown. */
    public void targetInformationGoals(WorldSimState state) {
        if (!state.getGameSettings().getGraphReasoning().isVoiEnabled()) {
            return;
        }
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
            // VoI is a PSL-style expected information gain proxy over the agent's own uncertainty.
            String bestTarget = null;
            double bestVoi = 0.0;
            for (Map.Entry<String, Double> posterior : new TreeMap<>(agent.getLastPosteriors()).entrySet()) {
                double stakes = posterior.getKey().startsWith("WillBetray(") ? 0.8 : 0.5;
                double voi = informationGain(posterior.getValue(), stakes);
                if (voi > bestVoi) {
                    bestVoi = voi;
                    bestTarget = extractArg(posterior.getKey());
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

    /** What single quantity the world currently hinges on, for the GM dashboard. */
    public WeekResult.WorldSensitivity computeSensitivity(WorldSimState state) {
        Map<String, Double> levers = new LinkedHashMap<>();
        var polity = state.primaryPolity();
        if (polity != null) {
            levers.put("Crown legitimacy", sensitivityOf(1.0 - polity.getLegitimacy(),
                    polity.getCollapseRisk()));
            levers.put("Crown debt", sensitivityOf(polity.getDebt(), polity.getCollapseRisk()));
            levers.put("Succession pressure", sensitivityOf(polity.getSuccessionPressure(),
                    polity.getCollapseRisk()));
        }
        levers.put("War prevalence", sensitivityOf(state.getMacro().getWarPrevalence(),
                state.getMacro().getWarPrevalence()));
        levers.put("Famine pressure", sensitivityOf(state.getMacro().getFaminePressure(),
                state.getMacro().getFaminePressure()));
        state.getFactionRelations().entrySet().stream()
                .max(Comparator.comparingDouble(e -> e.getValue().getTension()))
                .ifPresent(entry -> levers.put(
                        "Tension " + entry.getKey(),
                        sensitivityOf(entry.getValue().getTension(), entry.getValue().getTension())));

        Map.Entry<String, Double> top = levers.entrySet().stream()
                .max(Map.Entry.<String, Double>comparingByValue().thenComparing(Map.Entry::getKey))
                .orElse(null);
        if (top == null) {
            return null;
        }
        return WeekResult.WorldSensitivity.builder()
                .hingesOn(top.getKey())
                .detail("Small changes here move the realm the most this week")
                .sensitivity(Math.round(top.getValue() * 1000.0) / 1000.0)
                .build();
    }

    private double sensitivityOf(double lever, double exposure) {
        // Sensitivity peaks when a lever is mid-range (movable) and exposure is high.
        double mobility = 1.0 - Math.abs(lever - 0.5) * 2.0;
        return clamp01(mobility * 0.5 + exposure * 0.5);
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
