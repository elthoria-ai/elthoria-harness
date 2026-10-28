package ai.elthoria.contentio;

import ai.elthoria.authoring.api.AuthoringImportExecution;
import ai.elthoria.authoring.api.AuthoringImportExecutionResult;
import ai.elthoria.authoring.api.AuthoringImportPlan;
import ai.elthoria.authoring.api.AuthoringImportValidation;
import ai.elthoria.authoring.runtime.DefaultAuthoringImportExecution;
import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.contenttooling.importvalidation.ImportBatch;
import ai.elthoria.contenttooling.importvalidation.ImportItemSnapshot;
import ai.elthoria.contenttooling.importvalidation.ImportMode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Framework-neutral deterministic content bundle runtime.
 *
 * <p>The runtime owns canonical export/import ordering, legacy mode
 * normalization, payload/descriptor alignment, source-index assignment, and
 * aggregate outcome accounting. Hosts retain persistence and transaction policy.</p>
 */
public final class DefaultContentIoRuntime implements ContentIoRuntime {

    private final AuthoringImportExecution execution;

    public DefaultContentIoRuntime(AuthoringImportExecution execution) {
        this.execution = Objects.requireNonNull(execution, "execution");
    }

    public DefaultContentIoRuntime(AuthoringImportValidation validation) {
        this(new DefaultAuthoringImportExecution(validation));
    }

    @Override
    public ContentBundle export(
            Set<ContentType> selectedTypes,
            ContentSource source) {
        Objects.requireNonNull(source, "source");
        boolean all = selectedTypes == null || selectedTypes.isEmpty();
        Map<String, List<?>> sections = new LinkedHashMap<>();
        for (ContentType type : ContentType.values()) {
            if (!all && !selectedTypes.contains(type)) {
                continue;
            }
            List<?> payloads = Objects.requireNonNull(
                    source.load(type),
                    "content source returned null for " + type.wireType());
            sections.put(type.wireType(), payloads);
        }
        return new ContentBundle(sections);
    }

    @Override
    public ContentImportResult importBundle(
            ContentBundle bundle,
            String mode,
            List<ContentImportBinding<?>> bindings) {
        Objects.requireNonNull(bundle, "bundle");
        Objects.requireNonNull(bindings, "bindings");

        Map<ContentType, ContentImportBinding<?>> byType = indexBindings(bindings);
        Map<String, AuthoringImportExecutionResult> results = new LinkedHashMap<>();
        ImportMode parsedMode = parseMode(mode);

        for (ContentType type : ContentType.values()) {
            if (!bundle.contains(type)) {
                continue;
            }
            ContentImportBinding<?> binding = byType.get(type);
            if (binding == null) {
                throw new IllegalArgumentException(
                        "No content import binding for " + type.wireType());
            }
            results.put(
                    type.wireType(),
                    executeSection(bundle.items(type), parsedMode, binding));
        }
        return new ContentImportResult(results);
    }

    private static Map<ContentType, ContentImportBinding<?>> indexBindings(
            List<ContentImportBinding<?>> bindings) {
        Map<ContentType, ContentImportBinding<?>> byType = new LinkedHashMap<>();
        for (ContentImportBinding<?> binding : bindings) {
            Objects.requireNonNull(binding, "binding");
            ContentImportBinding<?> previous =
                    byType.putIfAbsent(binding.type(), binding);
            if (previous != null) {
                throw new IllegalArgumentException(
                        "Duplicate content import binding for "
                                + binding.type().wireType());
            }
        }
        return byType;
    }

    private <T> AuthoringImportExecutionResult executeSection(
            List<?> rawPayloads,
            ImportMode mode,
            ContentImportBinding<T> binding) {
        if (rawPayloads == null) {
            return execution.execute(null, binding.persistence());
        }

        List<T> payloads = new ArrayList<>(rawPayloads.size());
        List<ImportItemSnapshot> descriptors =
                new ArrayList<>(rawPayloads.size());
        for (int index = 0; index < rawPayloads.size(); index++) {
            Object rawPayload = rawPayloads.get(index);
            if (rawPayload == null) {
                payloads.add(null);
                descriptors.add(null);
                continue;
            }

            T payload;
            try {
                payload = binding.payloadType().cast(rawPayload);
            } catch (ClassCastException exception) {
                throw new IllegalArgumentException(
                        "Payload at index " + index + " for "
                                + binding.type().wireType() + " must be "
                                + binding.payloadType().getName(),
                        exception);
            }
            payloads.add(payload);
            descriptors.add(new ImportItemSnapshot(
                    binding.type(),
                    null,
                    binding.name().apply(payload),
                    index));
        }

        return execution.execute(
                new AuthoringImportPlan<>(
                        new ImportBatch(mode, descriptors),
                        payloads),
                binding.persistence());
    }

    private static ImportMode parseMode(String mode) {
        if (mode != null && "create".equalsIgnoreCase(mode.trim())) {
            return ImportMode.ADD;
        }
        return ImportMode.fromWireValue(mode).orElse(null);
    }
}
