package ai.elthoria.contenttooling.usage;

import java.util.Objects;

/**
 * A request to inspect one content target.
 */
public record ContentUsageQuery(ContentUsageKey target, String name) {

    public ContentUsageQuery {
        target = Objects.requireNonNull(target, "target").canonical();
    }

    public static ContentUsageQuery of(ContentUsageKind kind, Long id, String name) {
        return new ContentUsageQuery(new ContentUsageKey(kind, id), name);
    }

    public ContentUsageKey getTarget() {
        return target();
    }

    public String getName() {
        return name();
    }
}
