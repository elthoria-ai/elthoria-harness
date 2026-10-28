package ai.elthoria.memory;

/**
 * Bounded retrieval request for campaign memory.
 */
public record CampaignMemoryQuery(
        long factSheetId,
        String query,
        int maxResults,
        String searchType,
        String contextMode,
        String conversationId,
        String entityType,
        int hopDepth,
        int maxTraversalNodes,
        double vectorWeight) {

    public CampaignMemoryQuery {
        if (factSheetId < 0) {
            throw new IllegalArgumentException("factSheetId must be non-negative");
        }
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("query must not be blank");
        }
        query = query.trim();
        maxResults = maxResults > 0 ? Math.min(maxResults, 50) : 5;
        searchType = normalizeOrDefault(searchType, "HYBRID");
        contextMode = normalizeOrDefault(contextMode, "COMPACT_GRAPH");
        conversationId = normalizeOrDefault(conversationId, "elthoria");
        entityType = normalize(entityType);
        hopDepth = hopDepth > 0 ? Math.min(hopDepth, 6) : 2;
        maxTraversalNodes = maxTraversalNodes > 0 ? Math.min(maxTraversalNodes, 250) : 50;
        if (vectorWeight < 0.0 || vectorWeight > 1.0) {
            throw new IllegalArgumentException("vectorWeight must be in [0,1]");
        }
    }

    public static CampaignMemoryQuery hybrid(long factSheetId, String query, int maxResults) {
        return new CampaignMemoryQuery(
                factSheetId, query, maxResults, "HYBRID", "COMPACT_GRAPH",
                "elthoria", null, 2, 50, 0.5);
    }

    private static String normalizeOrDefault(String value, String fallback) {
        String normalized = normalize(value);
        return normalized == null ? fallback : normalized;
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }
}
