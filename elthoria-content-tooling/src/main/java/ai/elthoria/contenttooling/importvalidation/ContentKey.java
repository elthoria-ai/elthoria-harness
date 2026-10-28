package ai.elthoria.contenttooling.importvalidation;

import java.util.Objects;

/**
 * Stable identity used to associate a persisted content item with usage.
 */
public record ContentKey(String type, Long id) {

    public ContentKey {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(id, "id");
        if (id <= 0) {
            throw new IllegalArgumentException("id must be positive");
        }
    }

    public ContentKey(ContentType type, long id) {
        this(type.wireType(), id);
    }

    public static ContentKey of(String type, long id) {
        return new ContentKey(type, id);
    }
}
