package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Canonically ordered aggregate content-bundle diff.
 */
public record ContentBundleDiff(
        Map<String, ContentSectionDiff> sections,
        int added,
        int removed,
        int changed,
        int unchanged,
        boolean hasChanges) {

    public ContentBundleDiff(Map<String, ContentSectionDiff> sections) {
        this(
                canonicalSections(sections),
                count(sections, CountKind.ADDED),
                count(sections, CountKind.REMOVED),
                count(sections, CountKind.CHANGED),
                count(sections, CountKind.UNCHANGED),
                hasChanges(sections));
    }

    public ContentBundleDiff {
        sections = canonicalSections(sections);
        if (added < 0 || removed < 0 || changed < 0 || unchanged < 0) {
            throw new IllegalArgumentException("diff counts must not be negative");
        }
        if (added != count(sections, CountKind.ADDED)
                || removed != count(sections, CountKind.REMOVED)
                || changed != count(sections, CountKind.CHANGED)
                || unchanged != count(sections, CountKind.UNCHANGED)
                || hasChanges != hasChanges(sections)) {
            throw new IllegalArgumentException("aggregate counts do not match section diffs");
        }
    }

    private static Map<String, ContentSectionDiff> canonicalSections(
            Map<String, ContentSectionDiff> sections) {
        Objects.requireNonNull(sections, "sections");
        for (Map.Entry<String, ContentSectionDiff> entry : sections.entrySet()) {
            String wireType = entry.getKey();
            if (!ContentType.isSupported(wireType)) {
                throw new IllegalArgumentException("Unknown content type: " + wireType);
            }
            Objects.requireNonNull(
                    entry.getValue(),
                    "section diff for " + wireType);
        }
        Map<String, ContentSectionDiff> ordered = new LinkedHashMap<>();
        for (ContentType type : ContentType.values()) {
            ContentSectionDiff section = sections.get(type.wireType());
            if (section != null) {
                if (!type.wireType().equals(section.type())) {
                    throw new IllegalArgumentException(
                            "Section key does not match section type: " + type.wireType());
                }
                ordered.put(type.wireType(), section);
            }
        }
        return Collections.unmodifiableMap(ordered);
    }

    private static int count(
            Map<String, ContentSectionDiff> sections,
            CountKind kind) {
        Objects.requireNonNull(sections, "sections");
        return sections.values().stream()
                .filter(Objects::nonNull)
                .mapToInt(section -> switch (kind) {
                    case ADDED -> section.added().size();
                    case REMOVED -> section.removed().size();
                    case CHANGED -> section.changed().size();
                    case UNCHANGED -> section.unchanged();
                })
                .sum();
    }

    private static boolean hasChanges(Map<String, ContentSectionDiff> sections) {
        Objects.requireNonNull(sections, "sections");
        return sections.values().stream()
                .filter(Objects::nonNull)
                .anyMatch(ContentSectionDiff::hasChanges);
    }

    private enum CountKind {
        ADDED,
        REMOVED,
        CHANGED,
        UNCHANGED
    }
}
