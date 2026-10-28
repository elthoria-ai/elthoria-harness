package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ImportMode;

import java.util.Objects;

/**
 * Immutable, host-neutral plan for restoring one archived content bundle.
 *
 * <p>The target bundle is decoded and integrity-checked before the plan is
 * created. The preview compares the host's current projection to that target;
 * executing persistence remains an explicit host responsibility.</p>
 */
public record ContentArchiveActivationPlan(
        ContentArchiveMetadata archive,
        ImportMode mode,
        ContentBundle target,
        ContentBundleDiff preview) {

    public ContentArchiveActivationPlan {
        Objects.requireNonNull(archive, "archive");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(preview, "preview");
        if (!archive.sectionCounts().keySet().equals(target.sections().keySet())) {
            throw new IllegalArgumentException(
                    "archive section inventory must match activation target");
        }
    }
}
