package ai.elthoria.contenttooling.usage;

import java.util.Objects;

/**
 * Stable identity of a content item.
 */
public record ContentUsageKey(ContentUsageKind kind, Long id) {

    public ContentUsageKey {
        kind = Objects.requireNonNull(kind, "kind").canonical();
        Objects.requireNonNull(id, "id");
    }

    public static ContentUsageKey of(ContentUsageKind kind, Long id) {
        return new ContentUsageKey(kind, id);
    }

    public ContentUsageKind canonicalKind() {
        return kind;
    }

    public ContentUsageKey canonical() {
        return this;
    }

    public ContentUsageKind getKind() {
        return kind();
    }

    public Long getId() {
        return id();
    }
}
