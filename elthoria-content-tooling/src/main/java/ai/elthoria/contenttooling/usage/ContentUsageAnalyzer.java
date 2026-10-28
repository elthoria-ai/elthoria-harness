package ai.elthoria.contenttooling.usage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Stateless usage analyzer.
 *
 * <p>The snapshot-taking overloads are the primary API. A host can reuse one
 * analyzer instance safely because no snapshot is retained between calls.</p>
 */
public final class ContentUsageAnalyzer {

    private static final Comparator<UsageSubject> SUBJECT_ORDER =
            Comparator.comparing(UsageSubject::id)
                    .thenComparing(UsageSubject::name)
                    .thenComparing(
                            UsageSubject::level,
                            Comparator.nullsFirst(Comparator.naturalOrder()))
                    .thenComparing(
                            UsageSubject::characterClass,
                            Comparator.nullsFirst(Comparator.naturalOrder()));

    public ContentUsageAnalysis analyze(
            ContentUsageSnapshot snapshot,
            ContentUsageQuery query) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(query, "query");

        Map<Long, UsageSubject> uniqueSubjects = new LinkedHashMap<>();
        for (ContentUsageReference reference : snapshot.references()) {
            if (reference.target().equals(query.target())) {
                uniqueSubjects.merge(
                        reference.dependent().id(),
                        reference.dependent(),
                        ContentUsageAnalyzer::preferSubject);
            }
        }

        List<UsageSubject> dependents = uniqueSubjects.values().stream()
                .sorted(SUBJECT_ORDER)
                .toList();
        ContentUsageAction action = dependents.isEmpty()
                ? ContentUsageAction.SAFE_DELETE
                : ContentUsageAction.ARCHIVE;
        return new ContentUsageAnalysis(query, dependents, action);
    }

    public List<ContentUsageAnalysis> analyzeAll(
            ContentUsageSnapshot snapshot,
            Collection<ContentUsageQuery> queries) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(queries, "queries");
        List<ContentUsageAnalysis> analyses = new ArrayList<>(queries.size());
        for (ContentUsageQuery query : queries) {
            analyses.add(analyze(snapshot, query));
        }
        return List.copyOf(analyses);
    }

    private static UsageSubject preferSubject(
            UsageSubject first,
            UsageSubject second) {
        return SUBJECT_ORDER.compare(first, second) <= 0 ? first : second;
    }
}
