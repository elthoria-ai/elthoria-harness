package ai.elthoria.contentio;

/**
 * Plans a deterministic, non-mutating activation of an immutable content archive.
 */
public interface ContentArchiveActivationPlanner {

    /**
     * Loads and decodes the archive, projects only its content families from the
     * current host, and calculates the exact current-to-target diff.
     *
     * <p>A null or blank mode defaults to {@code replace}. The legacy
     * {@code create} alias is normalized to {@code add}.</p>
     */
    ContentArchiveActivationPlan plan(
            String archiveId,
            String mode,
            ContentPayloadSchema payloadSchema,
            ContentSource currentSource,
            ContentDiffSchema diffSchema);
}
