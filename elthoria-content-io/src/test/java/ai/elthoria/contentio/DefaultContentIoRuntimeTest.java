package ai.elthoria.contentio;

import ai.elthoria.authoring.api.AuthoringImportExecution;
import ai.elthoria.authoring.api.AuthoringImportExecutionResult;
import ai.elthoria.authoring.api.AuthoringImportMutationResult;
import ai.elthoria.authoring.api.AuthoringImportPersistence;
import ai.elthoria.authoring.api.AuthoringImportPlan;
import ai.elthoria.authoring.api.AuthoringImportStep;
import ai.elthoria.authoring.api.AuthoringImportStepStatus;
import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.contenttooling.importvalidation.ImportAction;
import ai.elthoria.contenttooling.importvalidation.ImportBatch;
import ai.elthoria.contenttooling.importvalidation.ImportDecision;
import ai.elthoria.contenttooling.importvalidation.ImportItemSnapshot;
import ai.elthoria.contenttooling.importvalidation.ImportMode;
import ai.elthoria.contenttooling.importvalidation.ImportSummary;
import ai.elthoria.contenttooling.importvalidation.ImportValidationResult;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultContentIoRuntimeTest {

    @Test
    void exportUsesCanonicalOrderForUnorderedSelectionAndSource() {
        Map<ContentType, List<?>> unorderedSource = new HashMap<>();
        unorderedSource.put(ContentType.CLASS_FEATURES, List.of("class feature"));
        unorderedSource.put(ContentType.RPG_CLASSES, List.of("wizard"));
        unorderedSource.put(ContentType.FEATS, List.of("power attack"));

        ContentBundle bundle = new DefaultContentIoRuntime(new RecordingExecution()).export(
                new HashSet<>(Set.of(
                        ContentType.CLASS_FEATURES,
                        ContentType.FEATS,
                        ContentType.RPG_CLASSES)),
                unorderedSource::get);

        assertEquals(
                List.of("rpgClasses", "feats", "classFeatures"),
                new ArrayList<>(bundle.sections().keySet()));
        assertEquals(List.of("wizard"), bundle.items(ContentType.RPG_CLASSES));
        assertEquals(List.of("power attack"), bundle.items(ContentType.FEATS));
    }

    @Test
    void bundleAndAggregateViewsAreDefensivelyImmutable() {
        List<String> payloads = new ArrayList<>(List.of("before"));
        Map<String, List<?>> sourceSections = new LinkedHashMap<>();
        sourceSections.put(ContentType.FEATS.wireType(), payloads);

        ContentBundle bundle = new ContentBundle(sourceSections);
        payloads.add("after");
        sourceSections.put(ContentType.SPELLS.wireType(), List.of("spell"));

        assertEquals(List.of("before"), bundle.items(ContentType.FEATS));
        assertFalse(bundle.contains(ContentType.SPELLS));
        assertThrows(
                UnsupportedOperationException.class,
                () -> bundle.sections().clear());
        assertThrows(
                UnsupportedOperationException.class,
                () -> bundle.items(ContentType.FEATS).clear());

        Map<String, AuthoringImportExecutionResult> sectionResults = new LinkedHashMap<>();
        sectionResults.put("feats", executionResult(List.of(), List.of()));
        ContentImportResult result = new ContentImportResult(sectionResults);

        assertThrows(
                UnsupportedOperationException.class,
                () -> result.results().clear());
        assertThrows(
                UnsupportedOperationException.class,
                () -> result.errors().clear());
    }

    @Test
    void importProcessesSectionsInCanonicalOrderAndPreservesAggregateResultOrder() {
        Map<String, List<?>> unorderedSections = new LinkedHashMap<>();
        unorderedSections.put(ContentType.CLASS_FEATURES.wireType(), List.of("feature"));
        unorderedSections.put(ContentType.FEATS.wireType(), List.of("feat"));
        unorderedSections.put(ContentType.RPG_CLASSES.wireType(), List.of("class"));

        RecordingExecution execution = new RecordingExecution();
        execution.responses.put(
                ContentType.RPG_CLASSES.wireType(),
                executionResult(List.of(), List.of()));
        execution.responses.put(
                ContentType.FEATS.wireType(),
                executionResult(List.of(), List.of()));
        execution.responses.put(
                ContentType.CLASS_FEATURES.wireType(),
                executionResult(List.of(), List.of()));

        ContentImportResult result = new DefaultContentIoRuntime(execution).importBundle(
                new ContentBundle(unorderedSections),
                "update",
                List.of(
                        binding(ContentType.CLASS_FEATURES, String.class),
                        binding(ContentType.FEATS, String.class),
                        binding(ContentType.RPG_CLASSES, String.class)));

        assertEquals(
                List.of("rpgClasses", "feats", "classFeatures"),
                execution.batchTypes());
        assertEquals(
                List.of("rpgClasses", "feats", "classFeatures"),
                new ArrayList<>(result.results().keySet()));
    }

    @Test
    void importPreservesNullPayloadSlotsAndOriginalSourceIndexes() {
        RecordingExecution execution = new RecordingExecution();
        ContentBundle bundle = ContentBundle.single(
                ContentType.FEATS,
                java.util.Arrays.asList((String) null, "second"));

        new DefaultContentIoRuntime(execution).importBundle(
                bundle,
                "add",
                List.of(binding(ContentType.FEATS, String.class)));

        AuthoringImportPlan<?> plan = execution.plans.get(0);
        assertNull(plan.payloads().get(0));
        assertEquals("second", plan.payloads().get(1));
        assertNull(plan.batch().items().get(0));
        assertEquals("feats", plan.batch().items().get(1).type());
        assertEquals("second", plan.batch().items().get(1).name());
        assertEquals(1, plan.batch().items().get(1).sourceIndex());
    }

    @Test
    void nullSectionIsPassedToExecutionWithoutInventingPayloads() {
        RecordingExecution execution = new RecordingExecution();
        Map<String, List<?>> sections = new LinkedHashMap<>();
        sections.put(ContentType.FEATS.wireType(), null);

        new DefaultContentIoRuntime(execution).importBundle(
                new ContentBundle(sections),
                "add",
                List.of(binding(ContentType.FEATS, String.class)));

        assertNull(execution.plans.get(0));
    }

    @Test
    void mistypedPayloadReportsItsSectionAndSourceIndex() {
        ContentBundle bundle = ContentBundle.single(
                ContentType.FEATS,
                List.of("valid", 42));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new DefaultContentIoRuntime(new RecordingExecution()).importBundle(
                        bundle,
                        "add",
                        List.of(binding(ContentType.FEATS, String.class))));

        assertTrue(exception.getMessage().contains("index 1"));
        assertTrue(exception.getMessage().contains("feats"));
        assertTrue(exception.getMessage().contains(String.class.getName()));
    }

    @Test
    void legacyCreateModeNormalizesToAdd() {
        RecordingExecution execution = new RecordingExecution();

        new DefaultContentIoRuntime(execution).importBundle(
                ContentBundle.single(ContentType.FEATS, List.of("feat")),
                "  CREATE ",
                List.of(binding(ContentType.FEATS, String.class)));

        assertEquals(ImportMode.ADD, execution.plans.get(0).batch().mode());
    }

    @Test
    void duplicateAndMissingBindingsAreRejected() {
        DefaultContentIoRuntime runtime = new DefaultContentIoRuntime(new RecordingExecution());

        IllegalArgumentException duplicate = assertThrows(
                IllegalArgumentException.class,
                () -> runtime.importBundle(
                        ContentBundle.single(ContentType.FEATS, List.of("feat")),
                        "add",
                        List.of(
                                binding(ContentType.FEATS, String.class),
                                binding(ContentType.FEATS, String.class))));
        assertTrue(duplicate.getMessage().contains("Duplicate"));
        assertTrue(duplicate.getMessage().contains("feats"));

        Map<String, List<?>> sections = new LinkedHashMap<>();
        sections.put(ContentType.RPG_CLASSES.wireType(), List.of("class"));
        sections.put(ContentType.FEATS.wireType(), List.of("feat"));

        IllegalArgumentException missing = assertThrows(
                IllegalArgumentException.class,
                () -> runtime.importBundle(
                        new ContentBundle(sections),
                        "add",
                        List.of(binding(ContentType.FEATS, String.class))));
        assertTrue(missing.getMessage().contains("No content import binding"));
        assertTrue(missing.getMessage().contains("rpgClasses"));
    }

    @Test
    void aggregateCountsErrorsAndSuccessReflectEverySection() {
        RecordingExecution execution = new RecordingExecution();
        execution.responses.put(
                ContentType.FEATS.wireType(),
                executionResult(
                        List.of(
                                AuthoringImportStep.applied(
                                        0, "feats", ImportAction.ADD, ImportAction.ADD),
                                AuthoringImportStep.skipped(
                                        1, "feats", ImportAction.SKIP, "warning")),
                        List.of("validation error")));
        execution.responses.put(
                ContentType.SPELLS.wireType(),
                executionResult(
                        List.of(
                                AuthoringImportStep.applied(
                                        0, "spells", ImportAction.UPDATE, ImportAction.UPDATE),
                                AuthoringImportStep.applied(
                                        1, "spells", ImportAction.ARCHIVE, ImportAction.ARCHIVE),
                                AuthoringImportStep.applied(
                                        2, "spells", ImportAction.DELETE, ImportAction.DELETE),
                                AuthoringImportStep.failed(
                                        3, "spells", ImportAction.ADD, "mutation error")),
                        List.of()));

        Map<String, List<?>> sections = new LinkedHashMap<>();
        sections.put(ContentType.SPELLS.wireType(), List.of("spell 1", "spell 2", "spell 3", "spell 4"));
        sections.put(ContentType.FEATS.wireType(), List.of("feat 1", "feat 2"));

        ContentImportResult result = new DefaultContentIoRuntime(execution).importBundle(
                new ContentBundle(sections),
                "add",
                List.of(
                        binding(ContentType.SPELLS, String.class),
                        binding(ContentType.FEATS, String.class)));

        assertEquals(1, result.added());
        assertEquals(1, result.updated());
        assertEquals(1, result.archived());
        assertEquals(1, result.deleted());
        assertEquals(1, result.skipped());
        assertEquals(1, result.failed());
        assertEquals(
                List.of("[feats] validation error", "[spells] mutation error"),
                result.errors());
        assertFalse(result.successful());
    }

    private static <T> ContentImportBinding<T> binding(
            ContentType type,
            Class<T> payloadType) {
        return new ContentImportBinding<>(
                type,
                payloadType,
                value -> String.valueOf(value),
                operation -> AuthoringImportMutationResult.applied(ImportAction.ADD));
    }

    private static AuthoringImportExecutionResult executionResult(
            List<AuthoringImportStep> steps,
            List<String> errors) {
        ImportValidationResult validation = new ImportValidationResult(
                new ImportSummary(steps.size(), 0, 0, 0, 0, 0),
                List.<ImportDecision>of(),
                List.of(),
                errors,
                false);
        return new AuthoringImportExecutionResult(validation, steps);
    }

    private static final class RecordingExecution implements AuthoringImportExecution {
        private final List<AuthoringImportPlan<?>> plans = new ArrayList<>();
        private final Map<String, AuthoringImportExecutionResult> responses = new HashMap<>();

        @Override
        public <T> AuthoringImportExecutionResult execute(
                AuthoringImportPlan<T> plan,
                AuthoringImportPersistence<T> persistence) {
            plans.add(plan);
            String type = "";
            if (plan != null) {
                for (ImportItemSnapshot item : plan.batch().items()) {
                    if (item != null) {
                        type = item.type();
                        break;
                    }
                }
            }
            return responses.getOrDefault(type, executionResult(List.of(), List.of()));
        }

        private List<String> batchTypes() {
            return plans.stream()
                    .filter(plan -> plan != null)
                    .map(plan -> plan.batch().items().stream()
                            .filter(item -> item != null)
                            .findFirst()
                            .orElseThrow()
                            .type())
                    .toList();
        }
    }
}
