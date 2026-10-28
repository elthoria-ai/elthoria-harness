package ai.elthoria.contentio;

import ai.elthoria.authoring.api.AuthoringImportPersistence;
import ai.elthoria.contenttooling.importvalidation.ContentType;

import java.util.Objects;
import java.util.function.Function;

/**
 * Type-safe host binding for one content bundle section.
 */
public record ContentImportBinding<T>(
        ContentType type,
        Class<T> payloadType,
        Function<T, String> name,
        AuthoringImportPersistence<T> persistence) {

    public ContentImportBinding {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(payloadType, "payloadType");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(persistence, "persistence");
    }
}
