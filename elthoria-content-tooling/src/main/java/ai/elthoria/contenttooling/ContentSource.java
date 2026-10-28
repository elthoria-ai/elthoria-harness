package ai.elthoria.contenttooling;

import java.io.IOException;
import java.io.Reader;
import java.util.Objects;

/**
 * Repository-neutral source of character data.
 *
 * <p>Implementations should return a fresh reader for each call when callers may
 * load, count, or probe the same source more than once. Loaders close readers
 * returned by this interface.</p>
 */
@FunctionalInterface
public interface ContentSource {
    Reader openReader() throws IOException;

    /**
     * Human-readable source label used in diagnostics and logs.
     */
    default String description() {
        return "content source";
    }

    /**
     * Adapt an already-created reader for one-shot in-memory use.
     */
    static ContentSource fromReader(Reader reader) {
        Objects.requireNonNull(reader, "reader");
        return () -> reader;
    }
}
