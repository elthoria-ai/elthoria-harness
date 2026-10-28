package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.model.GraphEntity;
import ai.kompile.graph.reasoning.model.GraphRelation;
import ai.kompile.graph.reasoning.query.GraphQueryEngine;
import ai.kompile.graph.reasoning.quantitative.QuantitativeQuery;
import ai.kompile.graph.reasoning.unified.UnifiedGraph;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Explicit, opt-in quantitative sidecar for preview diagnostics.
 *
 * <p>This is intentionally not a second world simulator. Only metrics with a declared
 * observation and validated formula are evaluated; all other metrics remain unavailable.</p>
 */
@Component
public final class WorldQuantitativeScenarioService {

    private static final String PARTY_REPUTATION = "metric.party.reputation";
    private static final String PARTY_RISK = "metric.party.risk";
    private static final String PARTY_RISK_RULE = "rule.party.risk";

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
        UnifiedGraph graph = sidecar(state);
        GraphQueryEngine.Result result = queryEngine.query(
                graph,
                GraphQueryEngine.Query.calculate(QuantitativeQuery.calculate("Party risk")));
        Map<String, Object> output = new LinkedHashMap<>();
        output.put("status", result.status().name());
        output.put("summary", result.summary());
        output.put("metric", PARTY_RISK);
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
        double reputation = state == null || state.getParty() == null
                ? Double.NaN : state.getParty().getReputation();
        if (!Double.isFinite(reputation)) {
            return graph;
        }
        graph.addEntity(GraphEntity.builder(PARTY_REPUTATION)
                .type("MEASURE_OBSERVATION")
                .label("Party reputation")
                .attribute("value", reputation)
                .attribute("unit", "ratio")
                .attribute("validated", true)
                .build());
        graph.addEntity(GraphEntity.builder(PARTY_RISK)
                .type("MEASURE_OBSERVATION")
                .label("Party risk")
                .attribute("unit", "ratio")
                .attribute("validated", true)
                .build());
        graph.addEntity(GraphEntity.builder(PARTY_RISK_RULE)
                .type("CALCULATION_RULE")
                .label("Party risk from reputation")
                .attribute("expression", "1 - REPUTATION")
                .attribute("validated", true)
                .build());
        graph.addRelation(GraphRelation.builder("party-risk-output", PARTY_RISK_RULE, PARTY_RISK)
                .type("PRODUCES")
                .build());
        graph.addRelation(GraphRelation.builder("party-risk-input", PARTY_RISK_RULE, PARTY_REPUTATION)
                .type("REQUIRES")
                .attribute("alias", "REPUTATION")
                .build());
        return graph;
    }
}
