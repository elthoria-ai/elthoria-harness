package ai.elthoria.contentio;

/**
 * Machine-readable failure categories for bundle integrations.
 */
public enum ContentBundleCodecError {
    INVALID_JSON,
    INVALID_DOCUMENT,
    UNSUPPORTED_FORMAT,
    UNSUPPORTED_SCHEMA_VERSION,
    UNKNOWN_CONTENT_TYPE,
    MISSING_PAYLOAD_TYPE,
    INVALID_PAYLOAD,
    SERIALIZATION_FAILED
}
