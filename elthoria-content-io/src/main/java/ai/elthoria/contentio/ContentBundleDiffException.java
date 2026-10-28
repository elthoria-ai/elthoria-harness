package ai.elthoria.contentio;

import java.util.Objects;

/**
 * Stable, source-addressable bundle diff failure.
 */
public final class ContentBundleDiffException extends IllegalArgumentException {

    private final ContentBundleDiffError error;
    private final String path;

    public ContentBundleDiffException(
            ContentBundleDiffError error,
            String path,
            String message) {
        super(message);
        this.error = Objects.requireNonNull(error, "error");
        this.path = Objects.requireNonNull(path, "path");
    }

    public ContentBundleDiffException(
            ContentBundleDiffError error,
            String path,
            String message,
            Throwable cause) {
        super(message, cause);
        this.error = Objects.requireNonNull(error, "error");
        this.path = Objects.requireNonNull(path, "path");
    }

    public ContentBundleDiffError error() {
        return error;
    }

    public String path() {
        return path;
    }
}
