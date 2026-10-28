package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Version and section inventory for a serialized content bundle.
 *
 * <p>A null section count represents a deliberately present null section. This
 * preserves malformed source input so the authoring validation layer can report
 * it without the codec inventing an empty list.</p>
 */
public record ContentBundleManifest(
        String format,
        int schemaVersion,
        Map<String, Integer> sectionCounts) {

    public static final String FORMAT = "elthoria.content-bundle";
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public ContentBundleManifest {
        if (format == null || format.isBlank()) {
            throw new IllegalArgumentException("format must not be blank");
        }
        if (schemaVersion < 1) {
            throw new IllegalArgumentException("schemaVersion must be positive");
        }
        Objects.requireNonNull(sectionCounts, "sectionCounts");

        Map<String, Integer> ordered = new LinkedHashMap<>();
        for (String wireType : sectionCounts.keySet()) {
            if (!ContentType.isSupported(wireType)) {
                throw new IllegalArgumentException("Unknown content type: " + wireType);
            }
            Integer count = sectionCounts.get(wireType);
            if (count != null && count < 0) {
                throw new IllegalArgumentException(
                        "Section count must not be negative for " + wireType);
            }
        }
        for (ContentType type : ContentType.values()) {
            if (sectionCounts.containsKey(type.wireType())) {
                ordered.put(type.wireType(), sectionCounts.get(type.wireType()));
            }
        }
        sectionCounts = Collections.unmodifiableMap(ordered);
    }

    public static ContentBundleManifest current(ContentBundle bundle) {
        Objects.requireNonNull(bundle, "bundle");
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (ContentType type : ContentType.values()) {
            if (!bundle.contains(type)) {
                continue;
            }
            counts.put(
                    type.wireType(),
                    bundle.items(type) == null ? null : bundle.items(type).size());
        }
        return new ContentBundleManifest(FORMAT, CURRENT_SCHEMA_VERSION, counts);
    }

    public boolean contains(ContentType type) {
        Objects.requireNonNull(type, "type");
        return sectionCounts.containsKey(type.wireType());
    }

    public Integer sectionCount(ContentType type) {
        Objects.requireNonNull(type, "type");
        return sectionCounts.get(type.wireType());
    }
}
