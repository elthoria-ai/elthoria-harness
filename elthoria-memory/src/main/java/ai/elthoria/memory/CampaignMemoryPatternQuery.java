package ai.elthoria.memory;

import java.util.List;

/**
 * Bounded conjunctive query against campaign-scoped grounded facts.
 *
 * <p>Variables use Kompile's explicit {@code ?name} convention. Constants are passed
 * verbatim and the fact-sheet id is always explicit, so callers never depend on a
 * process-global active knowledge base.</p>
 */
public record CampaignMemoryPatternQuery(
        long factSheetId,
        List<Conjunct> conjuncts,
        int maxResults,
        double minConfidence,
        String sessionId) {

    public CampaignMemoryPatternQuery {
        if (factSheetId < 0) {
            throw new IllegalArgumentException("factSheetId must be non-negative");
        }
        if (conjuncts == null || conjuncts.isEmpty()) {
            throw new IllegalArgumentException("conjuncts must not be empty");
        }
        conjuncts = List.copyOf(conjuncts);
        maxResults = maxResults > 0 ? Math.min(maxResults, 1000) : 50;
        if (minConfidence < 0.0 || minConfidence > 1.0) {
            throw new IllegalArgumentException("minConfidence must be in [0,1]");
        }
        sessionId = normalize(sessionId);
    }

    /** One predicate pattern in a conjunctive memory query. */
    public record Conjunct(String predicate, List<String> args) {
        public Conjunct {
            predicate = requireText(predicate, "predicate");
            args = args == null ? List.of() : List.copyOf(args);
        }
    }

    private static String requireText(String value, String name) {
        String normalized = normalize(value);
        if (normalized == null) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return normalized;
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }
}
