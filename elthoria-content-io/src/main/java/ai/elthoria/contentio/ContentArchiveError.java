package ai.elthoria.contentio;

/**
 * Machine-readable archive runtime and storage failures.
 */
public enum ContentArchiveError {
    INVALID_LABEL,
    INVALID_ARCHIVE_ID,
    INVALID_ACTIVATION_MODE,
    NOT_FOUND,
    ALREADY_EXISTS,
    CORRUPT_ARCHIVE,
    STORE_FAILURE
}
