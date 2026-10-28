package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;

import java.util.Objects;
import java.util.function.Function;

/**
 * Host-supplied payload type and identity accessors for one content family.
 *
 * <p>An id of zero is treated as an unpersisted item and falls back to normalized name
 * matching. Negative ids are rejected.</p>
 */
public final class ContentDiffBinding<T> {

    private final ContentType type;
    private final Class<T> payloadType;
    private final Function<T, Long> id;
    private final Function<T, String> name;

    public ContentDiffBinding(
            ContentType type,
            Class<T> payloadType,
            Function<T, Long> id,
            Function<T, String> name) {
        this.type = Objects.requireNonNull(type, "type");
        this.payloadType = Objects.requireNonNull(payloadType, "payloadType");
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
    }

    public ContentType type() {
        return type;
    }

    public Class<T> payloadType() {
        return payloadType;
    }

    public Function<T, Long> id() {
        return id;
    }

    public Function<T, String> name() {
        return name;
    }
}
