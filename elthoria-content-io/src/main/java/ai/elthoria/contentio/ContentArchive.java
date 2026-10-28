package ai.elthoria.contentio;

import java.util.Objects;

/**
 * Immutable archive metadata and canonical content-bundle bytes.
 */
public record ContentArchive(
        ContentArchiveMetadata metadata,
        byte[] content) {

    public ContentArchive {
        Objects.requireNonNull(metadata, "metadata");
        Objects.requireNonNull(content, "content");
        content = content.clone();
        if (content.length != metadata.byteLength()) {
            throw new IllegalArgumentException(
                    "content length does not match archive metadata");
        }
    }

    @Override
    public byte[] content() {
        return content.clone();
    }
}
