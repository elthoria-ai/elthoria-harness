package ai.elthoria.contentio;

import java.util.Objects;

/**
 * Stable codec failure carrying a machine-readable category and JSON path.
 */
public final class ContentBundleCodecException extends IllegalArgumentException {

    private final ContentBundleCodecError error;
    private final String path;

    public ContentBundleCodecException(
            ContentBundleCodecError error,
            String path,
            String message) {
        super(message);
        this.error = Objects.requireNonNull(error, "error");
        this.path = Objects.requireNonNull(path, "path");
    }

    public ContentBundleCodecException(
            ContentBundleCodecError error,
            String path,
            String message,
            Throwable cause) {
        super(message, cause);
        this.error = Objects.requireNonNull(error, "error");
        this.path = Objects.requireNonNull(path, "path");
    }

    public ContentBundleCodecError error() {
        return error;
    }

    public String path() {
        return path;
    }
}
