package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;

import java.util.List;
import java.util.Objects;

/**
 * Deterministic changes for one canonical content family.
 */
public record ContentSectionDiff(
        String type,
        List<ContentItemDiff> added,
        List<ContentItemDiff> removed,
        List<ContentItemDiff> changed,
        int unchanged,
        int beforeCount,
        int afterCount) {

    public ContentSectionDiff(
            ContentType type,
            List<ContentItemDiff> added,
            List<ContentItemDiff> removed,
            List<ContentItemDiff> changed,
            int unchanged) {
        this(
                Objects.requireNonNull(type, "type").wireType(),
                added,
                removed,
                changed,
                unchanged,
                Objects.requireNonNull(removed, "removed").size()
                        + Objects.requireNonNull(changed, "changed").size()
                        + unchanged,
                Objects.requireNonNull(added, "added").size()
                        + changed.size()
                        + unchanged);
    }

    public ContentSectionDiff {
        Objects.requireNonNull(type, "type");
        added = List.copyOf(Objects.requireNonNull(added, "added"));
        removed = List.copyOf(Objects.requireNonNull(removed, "removed"));
        changed = List.copyOf(Objects.requireNonNull(changed, "changed"));
        if (type.isBlank()) {
            throw new IllegalArgumentException("type must not be blank");
        }
        if (unchanged < 0 || beforeCount < 0 || afterCount < 0) {
            throw new IllegalArgumentException("diff counts must not be negative");
        }
        if (beforeCount != removed.size() + changed.size() + unchanged) {
            throw new IllegalArgumentException("beforeCount does not match section entries");
        }
        if (afterCount != added.size() + changed.size() + unchanged) {
            throw new IllegalArgumentException("afterCount does not match section entries");
        }
    }

    public boolean hasChanges() {
        return !added.isEmpty() || !removed.isEmpty() || !changed.isEmpty();
    }
}
