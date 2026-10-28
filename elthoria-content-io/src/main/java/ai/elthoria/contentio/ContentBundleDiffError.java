package ai.elthoria.contentio;

/**
 * Machine-readable bundle diff failures.
 */
public enum ContentBundleDiffError {
    MISSING_BINDING,
    NULL_SECTION,
    NULL_PAYLOAD,
    INVALID_PAYLOAD_TYPE,
    INVALID_IDENTITY,
    DUPLICATE_ID,
    DUPLICATE_NAME,
    CANONICALIZATION_FAILED
}
