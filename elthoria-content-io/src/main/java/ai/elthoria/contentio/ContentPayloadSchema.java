package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Host-supplied mapping from canonical content families to payload classes.
 *
 * <p>The reusable content-I/O artifact deliberately does not depend on an
 * application's DTO model. Hosts and integrations register only the payload
 * families they intend to decode.</p>
 */
public final class ContentPayloadSchema {

    private final Map<ContentType, Class<?>> payloadTypes;

    public ContentPayloadSchema(Map<ContentType, Class<?>> payloadTypes) {
        Objects.requireNonNull(payloadTypes, "payloadTypes");
        Map<ContentType, Class<?>> copy = new EnumMap<>(ContentType.class);
        payloadTypes.forEach((type, payloadType) -> copy.put(
                Objects.requireNonNull(type, "content type"),
                Objects.requireNonNull(payloadType, "payload type")));
        this.payloadTypes = Collections.unmodifiableMap(copy);
    }

    public static ContentPayloadSchema of(
            ContentType type,
            Class<?> payloadType) {
        return new ContentPayloadSchema(Map.of(type, payloadType));
    }

    public Map<ContentType, Class<?>> payloadTypes() {
        return payloadTypes;
    }

    public Optional<Class<?>> payloadType(ContentType type) {
        Objects.requireNonNull(type, "type");
        return Optional.ofNullable(payloadTypes.get(type));
    }

    public Class<?> require(ContentType type) {
        return payloadType(type).orElseThrow(() -> new IllegalArgumentException(
                "No payload type registered for " + type.wireType()));
    }
}
