package ai.elthoria.contentio;

import java.util.Objects;

/**
 * A validated manifest and its typed, transport-neutral content bundle.
 */
public record ContentBundleDocument(
        ContentBundleManifest manifest,
        ContentBundle bundle) {

    public ContentBundleDocument {
        Objects.requireNonNull(manifest, "manifest");
        Objects.requireNonNull(bundle, "bundle");
    }
}
