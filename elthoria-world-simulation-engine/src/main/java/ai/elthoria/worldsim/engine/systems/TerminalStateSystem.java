package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import ai.kompile.graph.reasoning.bayesian.BayesianNetwork;
import ai.kompile.graph.reasoning.bayesian.BayesianNode;
import ai.kompile.graph.reasoning.bayesian.Factor;
import ai.kompile.graph.reasoning.bayesian.NoisyOrCpt;
import ai.kompile.graph.reasoning.bayesian.VariableElimination;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Terminal-state forecasting: pressure toward world-ending arcs (kingdom collapse, party ruin,
 * war engulfment, economic ruin, regional uprising). Pressure is the ported deterministic model;
 * when bayesForecastEnabled, a small noisy-OR Bayesian network over the drivers yields a
 * probability via exact variable elimination (deterministic).
 */
@Component
public class TerminalStateSystem {

    public List<WeekResult.TerminalForecast> forecast(WorldSimState state) {
        GameSettings.Terminal terminal = state.getGameSettings().getTerminal();
        boolean bayes = state.getGameSettings().getGraphReasoning().isBayesForecastEnabled();
        PolityState polity = state.primaryPolity();
        List<WeekResult.TerminalForecast> forecasts = new ArrayList<>();

        double collapseRisk = polity != null ? polity.getCollapseRisk() : 0.1;
        double warPrev = state.getMacro().getWarPrevalence();
        double famine = state.getMacro().getFaminePressure();
        double succession = polity != null ? polity.getSuccessionPressure() : 0.15;
        double debt = polity != null ? polity.getDebt() : 0.25;

        // kingdom_collapse
        Map<String, Double> collapseDrivers = new LinkedHashMap<>();
        collapseDrivers.put("collapseRisk", collapseRisk);
        collapseDrivers.put("warPrevalence", warPrev);
        collapseDrivers.put("succession", succession);
        collapseDrivers.put("famine", famine);
        forecasts.add(build(state, "kingdom_collapse", "Kingdom Collapse",
                clamp01(terminal.getTerminalWeightBaseline()
                        + collapseRisk * terminal.getTerminalGoalPressureScale() * 0.4
                        + succession * 0.2 + famine * 0.15),
                collapseDrivers, bayes));

        // party_house_ruin
        SimHouse partyHouse = state.getParty().getPartyHouseId() != null
                ? state.getHouses().get(state.getParty().getPartyHouseId()) : null;
        if (partyHouse != null) {
            Map<String, Double> ruinDrivers = new LinkedHashMap<>();
            ruinDrivers.put("houseDebt", partyHouse.getDebt());
            ruinDrivers.put("scandal", partyHouse.getScandalExposure());
            ruinDrivers.put("lowWealth", 1.0 - partyHouse.getWealth());
            forecasts.add(build(state, "party_house_ruin", "Party Base Ruin",
                    clamp01(terminal.getTerminalWeightBaseline() * terminal.getPartyCriticalBonus() * 2
                            + partyHouse.getDebt() * terminal.getDebtGoalBonus() * 2
                            + partyHouse.getScandalExposure() * 0.3),
                    ruinDrivers, bayes));
        }

        // war_engulfment
        Map<String, Double> warDrivers = new LinkedHashMap<>();
        warDrivers.put("warPrevalence", warPrev);
        warDrivers.put("warExhaustion", polity != null ? polity.getWarExhaustion() : 0.1);
        warDrivers.put("factionTension", maxFactionTension(state));
        forecasts.add(build(state, "war_engulfment", "War Engulfs the Realm",
                clamp01(terminal.getTerminalWeightBaseline() + warPrev * 0.6
                        + maxFactionTension(state) * terminal.getFactionGoalBonus()),
                warDrivers, bayes));

        // economic_ruin
        Map<String, Double> econDrivers = new LinkedHashMap<>();
        econDrivers.put("polityDebt", debt);
        econDrivers.put("lowTrade", 1.0 - state.getMacro().getTradeConnectivity());
        econDrivers.put("famine", famine);
        forecasts.add(build(state, "economic_ruin", "Economic Ruin",
                clamp01(terminal.getTerminalWeightBaseline() + debt * 0.4
                        + (1.0 - state.getMacro().getTradeConnectivity()) * 0.3),
                econDrivers, bayes));

        // regional_uprising
        double maxUnrest = state.getRegions().values().stream()
                .mapToDouble(r -> r.getLocalUnrest()).max().orElse(0.1);
        Map<String, Double> uprisingDrivers = new LinkedHashMap<>();
        uprisingDrivers.put("unrest", maxUnrest);
        uprisingDrivers.put("famine", famine);
        uprisingDrivers.put("lowCommonerSupport", polity != null ? 1.0 - polity.getCommonerSupport() : 0.4);
        forecasts.add(build(state, "regional_uprising", "Regional Uprising",
                clamp01(terminal.getTerminalWeightBaseline() + maxUnrest * 0.5 + famine * 0.2),
                uprisingDrivers, bayes));

        return forecasts;
    }

    private WeekResult.TerminalForecast build(WorldSimState state, String id, String label,
                                              double pressure, Map<String, Double> drivers,
                                              boolean bayes) {
        double probability = bayes ? bayesianProbability(id, drivers) : clamp01(pressure * 0.8);
        List<String> driverNotes = new ArrayList<>();
        drivers.forEach((name, value) ->
                driverNotes.add(name + "=" + Math.round(value * 100) + "%"));
        return WeekResult.TerminalForecast.builder()
                .terminalId(id)
                .label(label)
                .pressure(clamp01(pressure))
                .probability(clamp01(probability))
                .horizonWeeks(12)
                .drivers(driverNotes)
                .build();
    }

    /**
     * Noisy-OR network: each driver is a root with prior = its current value; the terminal node's
     * causal strengths scale with driver magnitude. Exact inference — no sampling, deterministic.
     */
    private double bayesianProbability(String terminalId, Map<String, Double> drivers) {
        BayesianNetwork network = new BayesianNetwork();
        List<String> parents = new ArrayList<>();
        double[] strengths = new double[drivers.size()];
        int index = 0;
        for (Map.Entry<String, Double> driver : drivers.entrySet()) {
            String variable = driver.getKey();
            BayesianNode node = new BayesianNode(variable, variable, variable);
            node.setCpt(NoisyOrCpt.buildPrior(variable, clamp01(driver.getValue())));
            network.addNode(node);
            parents.add(variable);
            strengths[index++] = clamp01(0.25 + driver.getValue() * 0.55);
        }
        BayesianNode terminal = new BayesianNode(terminalId, terminalId, terminalId);
        network.addNode(terminal);
        for (String parent : parents) {
            network.addEdge(parent, terminalId);
        }
        terminal.setCpt(NoisyOrCpt.buildCpt(terminalId, parents, strengths, NoisyOrCpt.DEFAULT_LEAK));
        Factor posterior = VariableElimination.query(network, terminalId, Map.of());
        return posterior.getValue(1);
    }

    private double maxFactionTension(WorldSimState state) {
        return state.getFactionRelations().values().stream()
                .mapToDouble(r -> r.getTension()).max().orElse(0.2);
    }
}
