package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.model.GraphEntity;
import ai.kompile.graph.reasoning.model.GraphRelation;
import ai.kompile.graph.reasoning.query.GraphQueryEngine;
import ai.kompile.graph.reasoning.quantitative.QuantitativeQuery;
import ai.kompile.graph.reasoning.unified.UnifiedGraph;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Explicit, opt-in quantitative sidecar supporting {@code CALCULATE}, counterfactual
 * {@code SCENARIO} interventions, and bounded {@code SOLVE_TARGET} goal-seeking over
 * validated world-state formulas via Kompile's {@link GraphQueryEngine}.
 *
 * <p>This is intentionally not a second world simulator. Only metrics with a declared
 * observation and validated formula are evaluated; all other metrics remain unavailable.</p>
 */
@Component
public final class WorldQuantitativeScenarioService {

    private static final String PARTY_REPUTATION = "metric.party.reputation";
    private static final String PARTY_RISK = "metric.party.risk";
    private static final String PARTY_RISK_RULE = "rule.party.risk";

    private static final String CROWN_LEGITIMACY = "metric.crown.legitimacy";
    private static final String CROWN_DEBT = "metric.crown.debt";
    private static final String FAMINE_PRESSURE = "metric.macro.famine";
    private static final String WAR_PREVALENCE = "metric.macro.war";
    private static final String TRADE_CONNECTIVITY = "metric.macro.trade";
    private static final String REALM_STABILITY_INDEX = "metric.realm.stability_index";
    private static final String REALM_STABILITY_RULE = "rule.realm.stability_index";
    private static final String CRISIS_PRESSURE = "metric.realm.crisis_pressure";
    private static final String CRISIS_PRESSURE_RULE = "rule.realm.crisis_pressure";

    private final GraphQueryEngine queryEngine;

    @Autowired
    public WorldQuantitativeScenarioService() {
        this(new GraphQueryEngine());
    }

    public WorldQuantitativeScenarioService(GraphQueryEngine queryEngine) {
        this.queryEngine = queryEngine;
    }

    /** Evaluate declared sidecar metrics without mutating the supplied state. */
    public Map<String, Object> evaluate(WorldSimState state) {
        return evaluateMetric(state, "Party risk", PARTY_RISK);
    }

    /** Evaluate any declared quantitative metric by display label. */
    public Map<String, Object> evaluateMetric(WorldSimState state, String metricLabel, String metricId) {
        UnifiedGraph graph = sidecar(state);
        GraphQueryEngine.Result result = queryEngine.query(
                graph,
                GraphQueryEngine.Query.calculate(QuantitativeQuery.calculate(metricLabel)));
        Map<String, Object> output = new LinkedHashMap<>();
        output.put("status", result.status().name());
        output.put("summary", result.summary());
        output.put("metric", metricId);
        output.put("data", result.data());
        return output;
    }

    /**
     * Run a counterfactual {@code SCENARIO} query applying one or more interventions
     * without mutating the live {@link WorldSimState}.
     */
    public Map<String, Object> scenario(WorldSimState state,
                                        String targetMetricLabel,
                                        List<QuantitativeQuery.Intervention> interventions) {
        UnifiedGraph graph = sidecar(state);
        QuantitativeQuery query = QuantitativeQuery.scenario(
                QuantitativeQuery.MeasureSelector.text(targetMetricLabel),
                interventions == null ? List.of() : interventions,
                Map.of());
        GraphQueryEngine.Result result = queryEngine.query(
                graph, GraphQueryEngine.Query.scenario(query));
        Map<String, Object> output = new LinkedHashMap<>();
        output.put("status", result.status().name());
        output.put("summary", result.summary());
        output.put("target", targetMetricLabel);
        output.put("mutatedLiveState", false);
        output.put("data", result.data());
        return output;
    }

    /**
     * Run a bounded {@code SOLVE_TARGET} goal-seeking query: finds the value of
     * {@code controlMetricLabel} within {@code [minControl, maxControl]} required to drive
     * {@code targetMetricLabel} to {@code targetValue}.
     */
    public Map<String, Object> solveTarget(WorldSimState state,
                                           String targetMetricLabel,
                                           String controlMetricLabel,
                                           double targetValue,
                                           double minControl,
                                           double maxControl) {
        UnifiedGraph graph = sidecar(state);
        QuantitativeQuery.Goal goal = new QuantitativeQuery.Goal(
                QuantitativeQuery.MeasureSelector.text(controlMetricLabel),
                targetValue,
                minControl,
                maxControl,
                1.0e-4,
                64);
        QuantitativeQuery query = QuantitativeQuery.solveTarget(
                QuantitativeQuery.MeasureSelector.text(targetMetricLabel),
                List.of(),
                Map.of(),
                goal);
        GraphQueryEngine.Result result = queryEngine.query(
                graph, GraphQueryEngine.Query.solveTarget(query));
        Map<String, Object> output = new LinkedHashMap<>();
        output.put("status", result.status().name());
        output.put("summary", result.summary());
        output.put("target", targetMetricLabel);
        output.put("control", controlMetricLabel);
        output.put("targetValue", targetValue);
        output.put("mutatedLiveState", false);
        output.put("data", result.data());
        return output;
    }

    /** Compare two detached states; missing/unmodeled metrics are reported, never guessed. */
    public Map<String, Object> compare(WorldSimState baseline, WorldSimState scenario) {
        Map<String, Object> before = evaluate(baseline);
        Map<String, Object> after = evaluate(scenario);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("metric", PARTY_RISK);
        result.put("baseline", before);
        result.put("scenario", after);
        result.put("mutatedLiveState", false);
        return result;
    }

    private UnifiedGraph sidecar(WorldSimState state) {
        UnifiedGraph graph = new UnifiedGraph();
        if (state == null) {
            return graph;
        }
        double reputation = state.getParty() == null ? Double.NaN : state.getParty().getReputation();
        if (Double.isFinite(reputation)) {
            addObservation(graph, PARTY_REPUTATION, "Party reputation", reputation);
            addDerivedMeasure(graph, PARTY_RISK, "Party risk");
            addFormula(graph, PARTY_RISK_RULE, "Party risk from reputation", "1 - REPUTATION",
                    PARTY_RISK, Map.of("REPUTATION", PARTY_REPUTATION));
        }

        PolityState polity = state.primaryPolity();
        if (polity != null && state.getMacro() != null) {
            double legitimacy = polity.getLegitimacy();
            double debt = polity.getDebt();
            double famine = state.getMacro().getFaminePressure();
            double war = state.getMacro().getWarPrevalence();
            double trade = state.getMacro().getTradeConnectivity();
            if (Double.isFinite(legitimacy) && Double.isFinite(debt)
                    && Double.isFinite(famine) && Double.isFinite(war) && Double.isFinite(trade)) {
                addObservation(graph, CROWN_LEGITIMACY, "Crown legitimacy", legitimacy);
                addObservation(graph, CROWN_DEBT, "Crown debt", debt);
                addObservation(graph, FAMINE_PRESSURE, "Famine pressure", famine);
                addObservation(graph, WAR_PREVALENCE, "War prevalence", war);
                addObservation(graph, TRADE_CONNECTIVITY, "Trade connectivity", trade);

                addDerivedMeasure(graph, REALM_STABILITY_INDEX, "Realm stability index");
                addFormula(graph, REALM_STABILITY_RULE, "Realm stability index",
                        "(LEGITIMACY + TRADE - DEBT - FAMINE + 2) / 4",
                        REALM_STABILITY_INDEX,
                        Map.of("LEGITIMACY", CROWN_LEGITIMACY,
                                "TRADE", TRADE_CONNECTIVITY,
                                "DEBT", CROWN_DEBT,
                                "FAMINE", FAMINE_PRESSURE));

                addDerivedMeasure(graph, CRISIS_PRESSURE, "Crisis pressure");
                addFormula(graph, CRISIS_PRESSURE_RULE, "Crisis pressure",
                        "(DEBT + FAMINE + WAR) / 3",
                        CRISIS_PRESSURE,
                        Map.of("DEBT", CROWN_DEBT,
                                "FAMINE", FAMINE_PRESSURE,
                                "WAR", WAR_PREVALENCE));
            }
        }
        return graph;
    }

    private static void addObservation(UnifiedGraph graph, String id, String label, double value) {
        graph.addEntity(GraphEntity.builder(id)
                .type("MEASURE_OBSERVATION")
                .label(label)
                .attribute("value", value)
                .attribute("unit", "ratio")
                .attribute("validated", true)
                .build());
    }

    private static void addDerivedMeasure(UnifiedGraph graph, String id, String label) {
        graph.addEntity(GraphEntity.builder(id)
                .type("MEASURE_OBSERVATION")
                .label(label)
                .attribute("unit", "ratio")
                .attribute("validated", true)
                .build());
    }

    private static void addFormula(UnifiedGraph graph, String ruleId, String label, String expression,
                                   String outputId, Map<String, String> inputs) {
        graph.addEntity(GraphEntity.builder(ruleId)
                .type("CALCULATION_RULE")
                .label(label)
                .attribute("expression", expression)
                .attribute("validated", true)
                .build());
        graph.addRelation(GraphRelation.builder(ruleId + ":out", ruleId, outputId)
                .type("PRODUCES")
                .build());
        inputs.forEach((alias, inputId) ->
                graph.addRelation(GraphRelation.builder(ruleId + ":in:" + alias, ruleId, inputId)
                        .type("REQUIRES")
                        .attribute("alias", alias)
                        .build()));
    }
}
