package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.contenttooling.importvalidation.ImportMode;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Default archive activation planner. It performs no persistence mutation.
 */
public final class DefaultContentArchiveActivationPlanner
        implements ContentArchiveActivationPlanner {

    private final ContentArchiveRuntime archives;
    private final ContentIoRuntime contentIo;
    private final ContentBundleDiffer differ;

    public DefaultContentArchiveActivationPlanner(
            ContentArchiveRuntime archives,
            ContentIoRuntime contentIo,
            ContentBundleDiffer differ) {
        this.archives = Objects.requireNonNull(archives, "archives");
        this.contentIo = Objects.requireNonNull(contentIo, "contentIo");
        this.differ = Objects.requireNonNull(differ, "differ");
    }

    @Override
    public ContentArchiveActivationPlan plan(
            String archiveId,
            String mode,
            ContentPayloadSchema payloadSchema,
            ContentSource currentSource,
            ContentDiffSchema diffSchema) {
        Objects.requireNonNull(payloadSchema, "payloadSchema");
        Objects.requireNonNull(currentSource, "currentSource");
        Objects.requireNonNull(diffSchema, "diffSchema");

        ContentArchive archive = archives.load(archiveId);
        ContentBundleDocument archived = archives.decode(archive, payloadSchema);
        ContentBundle target = archived.bundle();
        Set<ContentType> selectedTypes = selectedTypes(target);
        ContentBundle current = selectedTypes.isEmpty()
                ? new ContentBundle(Map.of())
                : contentIo.export(selectedTypes, currentSource);
        return new ContentArchiveActivationPlan(
                archive.metadata(),
                parseMode(archiveId, mode),
                target,
                differ.diff(current, target, diffSchema));
    }

    private static Set<ContentType> selectedTypes(ContentBundle target) {
        Set<ContentType> selected = new LinkedHashSet<>();
        for (String wireType : target.sections().keySet()) {
            selected.add(ContentType.require(wireType));
        }
        return selected;
    }

    private static ImportMode parseMode(String archiveId, String mode) {
        if (mode == null || mode.isBlank()) {
            return ImportMode.REPLACE;
        }
        if ("create".equalsIgnoreCase(mode.trim())) {
            return ImportMode.ADD;
        }
        return ImportMode.fromWireValue(mode)
                .orElseThrow(() -> new ContentArchiveException(
                        ContentArchiveError.INVALID_ACTIVATION_MODE,
                        archiveId,
                        "Unknown archive activation mode: " + mode));
    }
}
