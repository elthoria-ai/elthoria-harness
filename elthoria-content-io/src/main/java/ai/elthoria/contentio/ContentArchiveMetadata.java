package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Portable metadata for one immutable content bundle archive.
 */
public record ContentArchiveMetadata(
        String id,
        String label,
        Instant createdAt,
        String sha256,
        long byteLength,
        int schemaVersion,
        Map<String, Integer> sectionCounts) {

    private static final Pattern ARCHIVE_ID =
            Pattern.compile("archive-[0-9a-f]{64}");
    private static final Pattern SHA_256 =
            Pattern.compile("[0-9a-f]{64}");
    public static final int MAX_LABEL_LENGTH = 120;

    public ContentArchiveMetadata {
        id = requireArchiveId(id);
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(sha256, "sha256");
        if (label.isBlank()
                || label.codePointCount(0, label.length()) > MAX_LABEL_LENGTH) {
            throw new IllegalArgumentException(
                    "label must contain 1 to " + MAX_LABEL_LENGTH + " characters");
        }
        if (label.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("label must not contain control characters");
        }
        if (!SHA_256.matcher(sha256).matches()) {
            throw new IllegalArgumentException("sha256 must be lowercase hexadecimal");
        }
        if (byteLength < 0) {
            throw new IllegalArgumentException("byteLength must not be negative");
        }
        if (schemaVersion <= 0) {
            throw new IllegalArgumentException("schemaVersion must be positive");
        }
        sectionCounts = canonicalCounts(sectionCounts);
    }

    public static boolean isValidArchiveId(String id) {
        return id != null && ARCHIVE_ID.matcher(id).matches();
    }

    public static String requireArchiveId(String id) {
        if (!isValidArchiveId(id)) {
            throw new ContentArchiveException(
                    ContentArchiveError.INVALID_ARCHIVE_ID,
                    id,
                    "Archive id must match " + ARCHIVE_ID.pattern());
        }
        return id;
    }

    private static Map<String, Integer> canonicalCounts(
            Map<String, Integer> sectionCounts) {
        Objects.requireNonNull(sectionCounts, "sectionCounts");
        for (Map.Entry<String, Integer> entry : sectionCounts.entrySet()) {
            if (!ContentType.isSupported(entry.getKey())) {
                throw new IllegalArgumentException(
                        "Unknown content type: " + entry.getKey());
            }
            if (entry.getValue() != null && entry.getValue() < 0) {
                throw new IllegalArgumentException(
                        "Section count must not be negative for " + entry.getKey());
            }
        }
        Map<String, Integer> ordered = new LinkedHashMap<>();
        for (ContentType type : ContentType.values()) {
            if (sectionCounts.containsKey(type.wireType())) {
                ordered.put(type.wireType(), sectionCounts.get(type.wireType()));
            }
        }
        return Collections.unmodifiableMap(ordered);
    }
}
