package ai.elthoria.contentio;

/**
 * Framework-neutral comparison boundary for typed content bundles.
 */
@FunctionalInterface
public interface ContentBundleDiffer {

    /**
     * Compares a baseline bundle with a desired bundle using host-supplied payload identities.
     *
     * <p>Missing sections are treated as empty. Present null sections and null payloads are
     * rejected with stable, source-addressable failures.</p>
     */
    ContentBundleDiff diff(
            ContentBundle before,
            ContentBundle after,
            ContentDiffSchema schema);
}
