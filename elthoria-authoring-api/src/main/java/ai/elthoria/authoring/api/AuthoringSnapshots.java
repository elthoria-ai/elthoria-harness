package ai.elthoria.authoring.api;

import ai.elthoria.contenttooling.importvalidation.ContentSnapshot;
import ai.elthoria.contenttooling.importvalidation.UsageSnapshot;

import java.util.Map;
import java.util.Objects;

/**
 * Immutable authoring input assembled by a host persistence adapter.
 */
public record AuthoringSnapshots(ContentSnapshot content, UsageSnapshot usage) {

    public AuthoringSnapshots {
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(usage, "usage");
    }

    public static AuthoringSnapshots empty() {
        return new AuthoringSnapshots(
                new ContentSnapshot(Map.of()),
                new UsageSnapshot(Map.of()));
    }
}
