package ai.elthoria.contentio;

import java.util.Objects;

/**
 * One added, removed, or changed payload pair.
 *
 * <p>Payloads remain opaque host objects. The reusable runtime owns pairing, ordering,
 * canonical comparison, and source indices but not application DTO definitions.</p>
 */
public record ContentItemDiff(
        ContentItemIdentity identity,
        Integer beforeIndex,
        Integer afterIndex,
        Object beforePayload,
        Object afterPayload) {

    public ContentItemDiff {
        Objects.requireNonNull(identity, "identity");
        if (beforeIndex == null && afterIndex == null) {
            throw new IllegalArgumentException(
                    "At least one source index must be present");
        }
        if ((beforeIndex == null) != (beforePayload == null)) {
            throw new IllegalArgumentException(
                    "beforeIndex and beforePayload must be present together");
        }
        if ((afterIndex == null) != (afterPayload == null)) {
            throw new IllegalArgumentException(
                    "afterIndex and afterPayload must be present together");
        }
        if (beforeIndex != null && beforeIndex < 0) {
            throw new IllegalArgumentException("beforeIndex must not be negative");
        }
        if (afterIndex != null && afterIndex < 0) {
            throw new IllegalArgumentException("afterIndex must not be negative");
        }
    }
}
