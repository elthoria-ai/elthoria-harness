package ai.elthoria.contentio;

import java.nio.charset.StandardCharsets;

/**
 * Stable JSON transport boundary for versioned content bundles.
 */
public interface ContentBundleCodec {

    String MEDIA_TYPE =
            "application/vnd.elthoria.content-bundle+json;version=1";

    /**
     * Encodes a bundle using the current schema version.
     */
    String encode(ContentBundle bundle);

    /**
     * UTF-8 file and transport representation for non-HTTP integrations.
     */
    default byte[] encodeBytes(ContentBundle bundle) {
        return encode(bundle).getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Decodes and validates a versioned document using host-supplied payload types.
     */
    ContentBundleDocument decode(String document, ContentPayloadSchema payloadSchema);

    /**
     * Decodes the canonical UTF-8 file representation.
     */
    default ContentBundleDocument decode(
            byte[] document,
            ContentPayloadSchema payloadSchema) {
        return decode(
                document == null
                        ? null
                        : new String(document, StandardCharsets.UTF_8),
                payloadSchema);
    }
}
