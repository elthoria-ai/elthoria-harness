package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Immutable registry of host payload identity bindings used by bundle diff operations.
 */
public final class ContentDiffSchema {

    private final Map<ContentType, ContentDiffBinding<?>> bindings;

    public ContentDiffSchema(List<ContentDiffBinding<?>> bindings) {
        Objects.requireNonNull(bindings, "bindings");
        Map<ContentType, ContentDiffBinding<?>> indexed = new EnumMap<>(ContentType.class);
        for (ContentDiffBinding<?> binding : bindings) {
            Objects.requireNonNull(binding, "binding");
            ContentDiffBinding<?> previous = indexed.putIfAbsent(binding.type(), binding);
            if (previous != null) {
                throw new IllegalArgumentException(
                        "Duplicate content diff binding for " + binding.type().wireType());
            }
        }
        this.bindings = Collections.unmodifiableMap(indexed);
    }

    public static <T> ContentDiffSchema of(ContentDiffBinding<T> binding) {
        return new ContentDiffSchema(List.of(binding));
    }

    public Map<ContentType, ContentDiffBinding<?>> bindings() {
        return bindings;
    }

    public Optional<ContentDiffBinding<?>> binding(ContentType type) {
        return Optional.ofNullable(bindings.get(Objects.requireNonNull(type, "type")));
    }

    public ContentDiffBinding<?> require(ContentType type) {
        return binding(type).orElseThrow(() -> new IllegalArgumentException(
                "No content diff binding for " + type.wireType()));
    }
}
