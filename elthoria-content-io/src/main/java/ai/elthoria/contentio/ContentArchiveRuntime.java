package ai.elthoria.contentio;

import java.util.List;

/**
 * Host-neutral archive workflow over canonical content bundle bytes.
 */
public interface ContentArchiveRuntime {

    /**
     * Creates or idempotently resolves an immutable archive for the label and bundle.
     */
    ContentArchiveMetadata create(String label, ContentBundle bundle);

    /**
     * Lists metadata newest-first with archive id as the deterministic tie-breaker.
     */
    List<ContentArchiveMetadata> list();

    /**
     * Loads and verifies canonical bytes without requiring host payload classes.
     */
    ContentArchive load(String archiveId);

    /**
     * Loads, verifies, and decodes an archive through a host payload schema.
     */
    ContentBundleDocument decode(
            String archiveId,
            ContentPayloadSchema payloadSchema);

    /**
     * Verifies and decodes an archive that has already been loaded, allowing
     * composite workflows to avoid a second storage read.
     */
    ContentBundleDocument decode(
            ContentArchive archive,
            ContentPayloadSchema payloadSchema);

    /**
     * Deletes an archive if present.
     */
    boolean delete(String archiveId);
}
