package ai.elthoria.contenttooling.usage;

import java.util.Objects;

/**
 * A flattened dependency from a subject to a content target.
 */
public record ContentUsageReference(ContentUsageKey target, UsageSubject dependent) {

    public ContentUsageReference {
        target = Objects.requireNonNull(target, "target").canonical();
        Objects.requireNonNull(dependent, "dependent");
    }

    public static ContentUsageReference of(
            ContentUsageKind kind,
            Long targetId,
            UsageSubject dependent) {
        return new ContentUsageReference(new ContentUsageKey(kind, targetId), dependent);
    }

    public ContentUsageKey getTarget() {
        return target();
    }

    public UsageSubject getDependent() {
        return dependent();
    }
}
