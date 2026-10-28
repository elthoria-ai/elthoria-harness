package ai.elthoria.contenttooling.usage;

import java.util.List;
import java.util.Objects;

/**
 * Immutable, repository-neutral materialized usage relationships.
 *
 * <p>Host adapters should build one snapshot inside their transaction and pass
 * it to the stateless analyzer. The analyzer never retains this snapshot.</p>
 */
public record ContentUsageSnapshot(List<ContentUsageReference> references) {

    public ContentUsageSnapshot {
        references = List.copyOf(Objects.requireNonNull(references, "references"));
    }

    public static ContentUsageSnapshot empty() {
        return new ContentUsageSnapshot(List.of());
    }

    public static ContentUsageSnapshot of(List<ContentUsageReference> references) {
        return new ContentUsageSnapshot(references);
    }

    public List<ContentUsageReference> getReferences() {
        return references();
    }
}
