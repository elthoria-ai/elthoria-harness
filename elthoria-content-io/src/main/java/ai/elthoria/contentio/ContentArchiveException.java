package ai.elthoria.contentio;

import java.util.Objects;

/**
 * Stable archive failure with an optional path-independent archive identifier.
 */
public final class ContentArchiveException extends RuntimeException {

    private final ContentArchiveError error;
    private final String archiveId;

    public ContentArchiveException(
            ContentArchiveError error,
            String archiveId,
            String message) {
        super(message);
        this.error = Objects.requireNonNull(error, "error");
        this.archiveId = archiveId;
    }

    public ContentArchiveException(
            ContentArchiveError error,
            String archiveId,
            String message,
            Throwable cause) {
        super(message, cause);
        this.error = Objects.requireNonNull(error, "error");
        this.archiveId = archiveId;
    }

    public ContentArchiveError error() {
        return error;
    }

    public String archiveId() {
        return archiveId;
    }
}
