package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable, transport-neutral bundle of authoring payloads keyed by canonical
 * content wire type.
 *
 * <p>Sections are exposed in {@link ContentType} declaration order. Present
 * sections retain null payloads and null section values so validation can report
 * malformed input without losing its source location.</p>
 */
public final class ContentBundle {

    private final Map<String, List<?>> sections;

    public ContentBundle(Map<String, ? extends List<?>> sections) {
        Objects.requireNonNull(sections, "sections");
        for (String wireType : sections.keySet()) {
            if (!ContentType.isSupported(wireType)) {
                throw new IllegalArgumentException("Unknown content type: " + wireType);
            }
        }

        Map<String, List<?>> ordered = new LinkedHashMap<>();
        for (ContentType type : ContentType.values()) {
            String wireType = type.wireType();
            if (!sections.containsKey(wireType)) {
                continue;
            }
            List<?> payloads = sections.get(wireType);
            ordered.put(
                    wireType,
                    payloads == null
                            ? null
                            : Collections.unmodifiableList(new ArrayList<>(payloads)));
        }
        this.sections = Collections.unmodifiableMap(ordered);
    }

    public static ContentBundle single(ContentType type, List<?> payloads) {
        Objects.requireNonNull(type, "type");
        Map<String, List<?>> section = new LinkedHashMap<>();
        section.put(type.wireType(), payloads);
        return new ContentBundle(section);
    }

    public Map<String, List<?>> sections() {
        return sections;
    }

    public boolean contains(ContentType type) {
        Objects.requireNonNull(type, "type");
        return sections.containsKey(type.wireType());
    }

    public List<?> items(ContentType type) {
        Objects.requireNonNull(type, "type");
        return sections.get(type.wireType());
    }

    public <T> List<T> items(ContentType type, Class<T> payloadType) {
        Objects.requireNonNull(payloadType, "payloadType");
        List<?> payloads = items(type);
        if (payloads == null) {
            return null;
        }
        List<T> typed = new ArrayList<>(payloads.size());
        for (Object payload : payloads) {
            typed.add(payload == null ? null : payloadType.cast(payload));
        }
        return Collections.unmodifiableList(typed);
    }

    public boolean isEmpty() {
        return sections.isEmpty();
    }
}
