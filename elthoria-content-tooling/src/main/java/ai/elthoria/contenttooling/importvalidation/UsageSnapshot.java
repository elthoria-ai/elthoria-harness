package ai.elthoria.contenttooling.importvalidation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable, deterministic usage index keyed by persisted content identity.
 */
public record UsageSnapshot(Map<ContentKey, List<UsageReference>> references) {

    public UsageSnapshot {
        Objects.requireNonNull(references, "references");
        List<Map.Entry<ContentKey, List<UsageReference>>> entries =
                new ArrayList<>(references.entrySet());
        entries.sort(Map.Entry.comparingByKey(
                Comparator.comparing(ContentKey::type).thenComparing(ContentKey::id)));

        Map<ContentKey, List<UsageReference>> copy = new LinkedHashMap<>();
        for (Map.Entry<ContentKey, List<UsageReference>> entry : entries) {
            Objects.requireNonNull(entry.getKey(), "content key");
            Objects.requireNonNull(entry.getValue(), "references for " + entry.getKey());
            copy.put(entry.getKey(), Collections.unmodifiableList(new ArrayList<>(entry.getValue())));
        }
        references = Collections.unmodifiableMap(copy);
    }

    public List<UsageReference> referencesFor(String type, Long id) {
        if (type == null || id == null || id <= 0) {
            return List.of();
        }
        List<UsageReference> result = references.get(new ContentKey(type, id));
        return result == null ? List.of() : result;
    }

    public List<UsageReference> referencesFor(ContentKey key) {
        return key == null ? List.of() : referencesFor(key.type(), key.id());
    }

    public boolean isInUse(String type, Long id) {
        return !referencesFor(type, id).isEmpty();
    }

    public Map<ContentKey, List<UsageReference>> getReferences() {
        return references;
    }
}
