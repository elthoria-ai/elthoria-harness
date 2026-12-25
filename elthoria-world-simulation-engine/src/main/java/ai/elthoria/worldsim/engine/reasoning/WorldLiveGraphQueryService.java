package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.engine.systems.GraphReasoningSystem;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.model.ReasoningGraph;
import ai.kompile.graph.reasoning.quantitative.QuantitativeQuery;
import ai.kompile.graph.reasoning.query.GraphQueryEngine;
import ai.kompile.graph.reasoning.subgraph.SubgraphView;
import ai.kompile.graph.reasoning.unified.UnifiedGraph;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Live, read-only {@link GraphQueryEngine} facade over the active {@link WorldSimState}.
 *
 * <p>Unlike {@code WorldSimHistoricalGraphQueryService} (which only queries archived past weeks),
 * this service queries the current live simulation graph and supports:</p>
 * <ul>
 *   <li>All read-only graph intents: {@code OVERVIEW}, {@code SCHEMA}, {@code SEARCH},
 *       {@code RELATIONS}, {@code DESCRIBE}, {@code NEIGHBORS}, {@code PATH}, {@code TIMELINE},
 *       {@code FACTS}, {@code RANK}, {@code SUBGRAPH}, {@code COMMUNITIES}, {@code VERIFY},
 *       {@code WHY}, {@code WHY_NOT}.</li>
 *   <li>Quantitative counterfactual intents via {@link WorldQuantitativeScenarioService}:
 *       {@code CALCULATE}, {@code SCENARIO}, {@code SOLVE_TARGET}.</li>
 *   <li>Optional non-omniscient {@code observerEntityId} scoping via
 *       {@link BeliefWorldService#materializeEpistemicSubgraph} so external bots only inspect
 *       the subgraph their entity actually knows.</li>
 * </ul>
 */
@Component
public class WorldLiveGraphQueryService {

    private static final int MAX_DEPTH = 6;
    private static final int MAX_TOP_K = 50;

    private final GraphReasoningSystem graphReasoningSystem;
    private final BeliefWorldService beliefWorldService;
    private final WorldQuantitativeScenarioService quantitativeScenarioService;
    private final GraphQueryEngine queryEngine;

    @Autowired
    public WorldLiveGraphQueryService(
            GraphReasoningSystem graphReasoningSystem,
            BeliefWorldService beliefWorldService,
            WorldQuantitativeScenarioService quantitativeScenarioService) {
        this.graphReasoningSystem = graphReasoningSystem;
        this.beliefWorldService = beliefWorldService;
        this.quantitativeScenarioService = quantitativeScenarioService;
        this.queryEngine = new GraphQueryEngine();
    }

    public WorldLiveGraphQueryService() {
        this(new GraphReasoningSystem(), new BeliefWorldService(), new WorldQuantitativeScenarioService());
    }

    public record LiveQueryRequest(
            String intent,
            String entityId,
            String targetId,
            String relationType,
            String queryText,
            String direction,
            Integer maxDepth,
            Integer topK,
            String observerEntityId,
            Integer epistemicRadius,
            String targetMetricLabel,
            String controlMetricLabel,
            Double targetValue,
            Double minControl,
            Double maxControl,
            Map<String, Double> interventions) {
    }

    public Map<String, Object> query(WorldSimState state, LiveQueryRequest req) {
        if (state == null) {
            throw new IllegalArgumentException("WorldSimState is required");
        }
        LiveQueryRequest effective = req == null
                ? new LiveQueryRequest("OVERVIEW", null, null, null, null, null, null, null,
                        null, null, null, null, null, null, null, null)
                : req;
        GraphQueryEngine.Intent intent = parseIntent(effective.intent());

        // Quantitative sidecar intents route cleanly through WorldQuantitativeScenarioService
        if (intent == GraphQueryEngine.Intent.CALCULATE
                || intent == GraphQueryEngine.Intent.SCENARIO
                || intent == GraphQueryEngine.Intent.SOLVE_TARGET) {
            return runQuantitative(state, intent, effective);
        }

        boolean epistemicScoped = effective.observerEntityId() != null
                && !effective.observerEntityId().isBlank();
        ReasoningGraph targetGraph;
        Map<String, Object> graphMeta = new LinkedHashMap<>();
        if (epistemicScoped) {
            int radius = effective.epistemicRadius() == null
                    ? 2 : Math.max(1, Math.min(4, effective.epistemicRadius()));
            SubgraphView ego = beliefWorldService.materializeEpistemicSubgraph(
                    state, effective.observerEntityId().trim(), radius);
            targetGraph = ego.graph();
            graphMeta.put("epistemicScoped", true);
            graphMeta.put("observerEntityId", effective.observerEntityId().trim());
            graphMeta.put("epistemicRadius", radius);
            graphMeta.put("entityCount", targetGraph.entityCount());
            graphMeta.put("relationCount", targetGraph.relationCount());
        } else {
            UnifiedGraph live = graphReasoningSystem.buildUnifiedGraph(state);
            targetGraph = live;
            graphMeta.putAll(live.meta());
            graphMeta.put("epistemicScoped", false);
            graphMeta.put("entityCount", live.entityCount());
            graphMeta.put("relationCount", live.relationCount());
        }

        GraphQueryEngine.Query query = buildQuery(intent, effective);
        GraphQueryEngine.Result result = queryEngine.query(targetGraph, query);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("schemaVersion", "elthoria.world-simulation-live-graph-query.v1");
        response.put("week", state.getWeek());
        response.put("live", true);
        response.put("liveStateMutated", false);
        response.put("epistemicScoped", epistemicScoped);
        response.put("intent", intent.name());
        response.put("graphMeta", graphMeta);
        response.put("result", result);
        return response;
    }

    private Map<String, Object> runQuantitative(WorldSimState state,
                                                GraphQueryEngine.Intent intent,
                                                LiveQueryRequest req) {
        Map<String, Object> quantResult = switch (intent) {
            case CALCULATE -> {
                String label = req.targetMetricLabel() != null && !req.targetMetricLabel().isBlank()
                        ? req.targetMetricLabel().trim()
                        : (req.queryText() != null && !req.queryText().isBlank()
                                ? req.queryText().trim() : "Realm stability index");
                yield quantitativeScenarioService.evaluateMetric(state, label, label);
            }
            case SCENARIO -> {
                String label = req.targetMetricLabel() != null && !req.targetMetricLabel().isBlank()
                        ? req.targetMetricLabel().trim() : "Realm stability index";
                List<QuantitativeQuery.Intervention> list = new ArrayList<>();
                if (req.interventions() != null) {
                    req.interventions().entrySet().stream()
                            .sorted(Map.Entry.comparingByKey())
                            .forEach(entry -> {
                                if (entry.getKey() != null && entry.getValue() != null
                                        && Double.isFinite(entry.getValue())) {
                                    list.add(new QuantitativeQuery.Intervention(
                                            QuantitativeQuery.MeasureSelector.text(entry.getKey()),
                                            QuantitativeQuery.Operation.SET,
                                            entry.getValue()));
                                }
                            });
                }
                yield quantitativeScenarioService.scenario(state, label, list);
            }
            case SOLVE_TARGET -> {
                String targetLabel = required(req.targetMetricLabel(), "targetMetricLabel");
                String controlLabel = required(req.controlMetricLabel(), "controlMetricLabel");
                double goalValue = req.targetValue() != null ? req.targetValue() : 0.7;
                double minVal = req.minControl() != null ? req.minControl() : 0.0;
                double maxVal = req.maxControl() != null ? req.maxControl() : 1.0;
                yield quantitativeScenarioService.solveTarget(
                        state, targetLabel, controlLabel, goalValue, minVal, maxVal);
            }
            default -> throw new IllegalArgumentException("Unsupported quantitative intent: " + intent);
        };

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("schemaVersion", "elthoria.world-simulation-live-graph-query.v1");
        response.put("week", state.getWeek());
        response.put("live", true);
        response.put("liveStateMutated", false);
        response.put("intent", intent.name());
        response.put("result", quantResult);
        return response;
    }

    private GraphQueryEngine.Query buildQuery(GraphQueryEngine.Intent intent, LiveQueryRequest req) {
        int depth = req.maxDepth() == null ? 3 : Math.max(1, Math.min(MAX_DEPTH, req.maxDepth()));
        int limit = req.topK() == null ? 20 : Math.max(1, Math.min(MAX_TOP_K, req.topK()));
        GraphQueryEngine.Direction dir = parseDirection(req.direction());
        List<String> relTypes = (req.relationType() == null || req.relationType().isBlank())
                ? List.of() : List.of(req.relationType().trim());

        return switch (intent) {
            case CAPABILITIES -> GraphQueryEngine.Query.capabilities();
            case OVERVIEW -> GraphQueryEngine.Query.overview();
            case SCHEMA -> GraphQueryEngine.Query.schema();
            case SEARCH -> GraphQueryEngine.Query.search(required(req.queryText(), "queryText"));
            case RELATIONS -> new GraphQueryEngine.Query(
                    GraphQueryEngine.Intent.RELATIONS, req.entityId(), req.targetId(),
                    dir, relTypes, depth, limit, null, null, req.queryText());
            case DESCRIBE -> GraphQueryEngine.Query.describe(required(req.entityId(), "entityId"));
            case NEIGHBORS -> new GraphQueryEngine.Query(
                    GraphQueryEngine.Intent.NEIGHBORS, required(req.entityId(), "entityId"), null,
                    dir, relTypes, null, limit, null, null, null);
            case PATH -> new GraphQueryEngine.Query(
                    GraphQueryEngine.Intent.PATH, required(req.entityId(), "entityId"),
                    required(req.targetId(), "targetId"), dir,
                    relTypes, depth, limit, null, null, null);
            case TIMELINE -> new GraphQueryEngine.Query(
                    GraphQueryEngine.Intent.TIMELINE, req.entityId(), null,
                    dir, relTypes, null, limit, null, null, req.queryText());
            case FACTS -> GraphQueryEngine.Query.facts(req.queryText());
            case RANK -> GraphQueryEngine.Query.rank(limit);
            case SUBGRAPH -> new GraphQueryEngine.Query(
                    GraphQueryEngine.Intent.SUBGRAPH, required(req.entityId(), "entityId"), null,
                    dir, relTypes, depth, limit, null, null, null);
            case COMMUNITIES -> new GraphQueryEngine.Query(
                    GraphQueryEngine.Intent.COMMUNITIES, null, null,
                    null, List.of(), null, limit, null, null, null);
            case VERIFY, WHY, WHY_NOT -> GraphQueryEngine.Query.claim(
                    intent,
                    required(req.entityId(), "entityId"),
                    required(req.relationType(), "relationType"),
                    required(req.targetId(), "targetId"));
            default -> throw new IllegalArgumentException(
                    "Live graph query intent is not supported: " + intent);
        };
    }

    private static GraphQueryEngine.Intent parseIntent(String value) {
        String normalized = (value == null || value.isBlank())
                ? "OVERVIEW" : value.trim().toUpperCase(Locale.ROOT);
        try {
            return GraphQueryEngine.Intent.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unsupported live graph query intent: " + value, e);
        }
    }

    private static GraphQueryEngine.Direction parseDirection(String value) {
        if (value == null || value.isBlank()) {
            return GraphQueryEngine.Direction.BOTH;
        }
        return switch (value.trim().toUpperCase(Locale.ROOT)) {
            case "OUTGOING", "OUT" -> GraphQueryEngine.Direction.OUTGOING;
            case "INCOMING", "IN" -> GraphQueryEngine.Direction.INCOMING;
            default -> GraphQueryEngine.Direction.BOTH;
        };
    }

    private static String required(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required for this live graph query");
        }
        return value.trim();
    }
}
