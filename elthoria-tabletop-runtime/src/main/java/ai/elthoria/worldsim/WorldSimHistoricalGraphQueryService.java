package ai.elthoria.worldsim;

import ai.kompile.graph.reasoning.query.GraphQueryEngine;
import ai.kompile.graph.reasoning.unified.UnifiedGraph;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Read-only historical query boundary over persisted weekly UnifiedGraph archives.
 *
 * <p>The loaded graph is never imported into the live knowledge graph and is never mutated,
 * learned, or saved. Historical results are evidence from the archived week, not current truth.</p>
 */
@Service
public class WorldSimHistoricalGraphQueryService {

    private static final int MAX_DEPTH = 6;
    private static final int MAX_TOP_K = 50;

    private final WorldSimArtifactService artifactService;
    private final GraphQueryEngine queryEngine;

    public WorldSimHistoricalGraphQueryService(WorldSimArtifactService artifactService) {
        this.artifactService = artifactService;
        this.queryEngine = new GraphQueryEngine();
    }

    public Map<String, Object> query(
            Long simulationId,
            int week,
            String intent,
            String entityId,
            String targetId,
            String relationType,
            String queryText,
            Integer maxDepth,
            Integer topK) {
        if (simulationId == null || simulationId <= 0) {
            throw new IllegalArgumentException("simulationId must be positive");
        }
        if (week < 0) {
            throw new IllegalArgumentException("week must not be negative");
        }
        UnifiedGraph graph = load(simulationId, week);
        GraphQueryEngine.Query request = buildQuery(
                intent, entityId, targetId, relationType, queryText, maxDepth, topK);
        GraphQueryEngine.Result result = queryEngine.query(graph, request);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("schemaVersion", "elthoria.world-simulation-historical-graph-query.v1");
        response.put("simulationId", simulationId);
        response.put("week", week);
        response.put("historical", true);
        response.put("liveStateMutated", false);
        response.put("graphMeta", graph.meta());
        response.put("result", result);
        return response;
    }

    private UnifiedGraph load(Long simulationId, int week) {
        byte[] archive = artifactService.readGraphArchive(simulationId, week);
        if (archive == null || archive.length == 0) {
            throw new IllegalArgumentException(
                    "No unified graph archive exists for simulation " + simulationId + " week " + week);
        }
        try {
            return UnifiedGraph.load(new ByteArrayInputStream(archive));
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Historical graph archive could not be loaded for simulation "
                            + simulationId + " week " + week, e);
        }
    }

    private GraphQueryEngine.Query buildQuery(
            String intent,
            String entityId,
            String targetId,
            String relationType,
            String queryText,
            Integer maxDepth,
            Integer topK) {
        GraphQueryEngine.Intent selected = parseIntent(intent);
        int depth = maxDepth == null ? 4 : Math.max(1, Math.min(MAX_DEPTH, maxDepth));
        int limit = topK == null ? 20 : Math.max(1, Math.min(MAX_TOP_K, topK));
        return switch (selected) {
            case OVERVIEW -> GraphQueryEngine.Query.overview();
            case SCHEMA -> GraphQueryEngine.Query.schema();
            case SEARCH -> GraphQueryEngine.Query.search(required(queryText, "queryText"));
            case DESCRIBE -> GraphQueryEngine.Query.describe(required(entityId, "entityId"));
            case NEIGHBORS -> new GraphQueryEngine.Query(
                    GraphQueryEngine.Intent.NEIGHBORS, required(entityId, "entityId"), null,
                    GraphQueryEngine.Direction.BOTH, List.of(), null, limit, null, null, null);
            case PATH -> new GraphQueryEngine.Query(
                    GraphQueryEngine.Intent.PATH, required(entityId, "entityId"),
                    required(targetId, "targetId"), GraphQueryEngine.Direction.BOTH,
                    List.of(), depth, limit, null, null, null);
            case FACTS -> GraphQueryEngine.Query.facts(queryText);
            case RANK -> GraphQueryEngine.Query.rank(limit);
            case VERIFY, WHY, WHY_NOT -> GraphQueryEngine.Query.claim(
                    selected,
                    required(entityId, "entityId"),
                    required(relationType, "relationType"),
                    required(targetId, "targetId"));
            default -> throw new IllegalArgumentException(
                    "Historical query intent is not read-only or unsupported: " + selected);
        };
    }

    private GraphQueryEngine.Intent parseIntent(String value) {
        String normalized = value == null || value.isBlank()
                ? "OVERVIEW" : value.trim().toUpperCase(Locale.ROOT);
        try {
            return GraphQueryEngine.Intent.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unsupported historical graph query intent: " + value, e);
        }
    }

    private static String required(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required for this historical query");
        }
        return value.trim();
    }
}
