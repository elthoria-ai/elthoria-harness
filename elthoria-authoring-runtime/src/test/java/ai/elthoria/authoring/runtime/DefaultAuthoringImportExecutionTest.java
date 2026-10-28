package ai.elthoria.authoring.runtime;

import ai.elthoria.authoring.api.AuthoringImportExecutionResult;
import ai.elthoria.authoring.api.AuthoringImportMutationResult;
import ai.elthoria.authoring.api.AuthoringImportOperation;
import ai.elthoria.authoring.api.AuthoringImportPersistence;
import ai.elthoria.authoring.api.AuthoringImportPlan;
import ai.elthoria.authoring.api.AuthoringImportPreparationResult;
import ai.elthoria.authoring.api.AuthoringImportStepStatus;
import ai.elthoria.authoring.api.AuthoringSnapshots;
import ai.elthoria.contenttooling.importvalidation.ContentItemSnapshot;
import ai.elthoria.contenttooling.importvalidation.ContentSnapshot;
import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.contenttooling.importvalidation.ImportAction;
import ai.elthoria.contenttooling.importvalidation.ImportBatch;
import ai.elthoria.contenttooling.importvalidation.ImportItemSnapshot;
import ai.elthoria.contenttooling.importvalidation.ImportMode;
import ai.elthoria.contenttooling.importvalidation.ImportValidator;
import ai.elthoria.contenttooling.importvalidation.UsageSnapshot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultAuthoringImportExecutionTest {

    @Test
    void validatesOnceAndAppliesNonSkippedPayloadsInSourceOrder() {
        AtomicInteger snapshotLoads = new AtomicInteger();
        DefaultAuthoringImportValidation validation = new DefaultAuthoringImportValidation(
                new ImportValidator(),
                () -> {
                    snapshotLoads.incrementAndGet();
                    return new AuthoringSnapshots(
                            new ContentSnapshot(Map.of(
                                    ContentType.FEATS.wireType(),
                                    List.of(new ContentItemSnapshot(
                                            ContentType.FEATS,
                                            7L,
                                            "Power Attack")))),
                            new UsageSnapshot(Map.of()));
                });
        DefaultAuthoringImportExecution execution =
                new DefaultAuthoringImportExecution(validation);
        AuthoringImportPlan<String> plan = new AuthoringImportPlan<>(
                new ImportBatch(
                        ImportMode.ADD,
                        List.of(
                                new ImportItemSnapshot(
                                        ContentType.FEATS,
                                        null,
                                        "power attack",
                                        9),
                                new ImportItemSnapshot(
                                        ContentType.FEATS,
                                        null,
                                        "New Feat",
                                        3))),
                List.of("existing-payload", "new-payload"));

        AtomicInteger preparations = new AtomicInteger();
        List<String> appliedPayloads = new ArrayList<>();
        AuthoringImportExecutionResult result = execution.execute(
                plan,
                new AuthoringImportPersistence<>() {
                    @Override
                    public AuthoringImportPreparationResult prepare(
                            AuthoringImportPlan<String> preparedPlan,
                            ai.elthoria.contenttooling.importvalidation.ImportValidationResult report) {
                        preparations.incrementAndGet();
                        assertEquals(plan, preparedPlan);
                        assertTrue(report.canProceed());
                        return AuthoringImportPreparationResult.ready();
                    }

                    @Override
                    public AuthoringImportMutationResult apply(
                            AuthoringImportOperation<String> operation) {
                        appliedPayloads.add(operation.payload());
                        return AuthoringImportMutationResult.applied(
                                operation.decision().action());
                    }
                });

        assertEquals(1, snapshotLoads.get());
        assertEquals(1, preparations.get());
        assertEquals(List.of("new-payload"), appliedPayloads);
        assertEquals(2, result.steps().size());
        assertEquals(AuthoringImportStepStatus.SKIPPED, result.steps().get(0).status());
        assertEquals(AuthoringImportStepStatus.APPLIED, result.steps().get(1).status());
        assertEquals(1, result.added());
        assertEquals(1, result.skipped());
        assertTrue(result.successful());
    }

    @Test
    void rejectsTheWholePlanBeforePreparationWhenValidationFails() {
        DefaultAuthoringImportExecution execution = new DefaultAuthoringImportExecution(
                new DefaultAuthoringImportValidation(
                        new ImportValidator(),
                        AuthoringSnapshots::empty));
        AuthoringImportPlan<String> plan = new AuthoringImportPlan<>(
                new ImportBatch(
                        null,
                        List.of(new ImportItemSnapshot(
                                ContentType.FEATS,
                                null,
                                "Feat",
                                0))),
                List.of("payload"));
        AtomicInteger persistenceCalls = new AtomicInteger();

        AuthoringImportExecutionResult result = execution.execute(
                plan,
                new AuthoringImportPersistence<>() {
                    @Override
                    public AuthoringImportPreparationResult prepare(
                            AuthoringImportPlan<String> preparedPlan,
                            ai.elthoria.contenttooling.importvalidation.ImportValidationResult report) {
                        persistenceCalls.incrementAndGet();
                        return AuthoringImportPreparationResult.ready();
                    }

                    @Override
                    public AuthoringImportMutationResult apply(
                            AuthoringImportOperation<String> operation) {
                        persistenceCalls.incrementAndGet();
                        return AuthoringImportMutationResult.applied(ImportAction.ADD);
                    }
                });

        assertEquals(0, persistenceCalls.get());
        assertFalse(result.validation().canProceed());
        assertEquals(1, result.skipped());
        assertFalse(result.errors().isEmpty());
        assertFalse(result.successful());
    }

    @Test
    void accountsForExplicitPersistenceFailuresWithoutLosingPlanOrder() {
        DefaultAuthoringImportExecution execution = new DefaultAuthoringImportExecution(
                new DefaultAuthoringImportValidation(
                        new ImportValidator(),
                        AuthoringSnapshots::empty));
        AuthoringImportPlan<String> plan = new AuthoringImportPlan<>(
                new ImportBatch(
                        ImportMode.ADD,
                        List.of(
                                new ImportItemSnapshot(ContentType.FEATS, null, "One", 0),
                                new ImportItemSnapshot(ContentType.FEATS, null, "Two", 1))),
                List.of("one", "two"));

        AuthoringImportExecutionResult result = execution.execute(
                plan,
                operation -> operation.payload().equals("one")
                        ? AuthoringImportMutationResult.failed("first write failed")
                        : AuthoringImportMutationResult.applied(ImportAction.ADD));

        assertEquals(AuthoringImportStepStatus.FAILED, result.steps().get(0).status());
        assertEquals(AuthoringImportStepStatus.APPLIED, result.steps().get(1).status());
        assertEquals(1, result.failed());
        assertEquals(1, result.added());
        assertEquals(List.of("first write failed"), result.errors());
        assertFalse(result.successful());
    }

    @Test
    void rejectsAnEmptyPlanWhenPersistencePreflightFails() {
        DefaultAuthoringImportExecution execution = new DefaultAuthoringImportExecution(
                new DefaultAuthoringImportValidation(
                        new ImportValidator(),
                        AuthoringSnapshots::empty));
        AuthoringImportPlan<String> plan = new AuthoringImportPlan<>(
                new ImportBatch(ImportMode.REPLACE, List.of()),
                List.of());
        AtomicInteger applyCalls = new AtomicInteger();

        AuthoringImportExecutionResult result = execution.execute(
                plan,
                new AuthoringImportPersistence<>() {
                    @Override
                    public AuthoringImportPreparationResult prepare(
                            AuthoringImportPlan<String> preparedPlan,
                            ai.elthoria.contenttooling.importvalidation.ImportValidationResult report) {
                        return AuthoringImportPreparationResult.failed(
                                "replace preflight rejected");
                    }

                    @Override
                    public AuthoringImportMutationResult apply(
                            AuthoringImportOperation<String> operation) {
                        applyCalls.incrementAndGet();
                        return AuthoringImportMutationResult.applied(ImportAction.ADD);
                    }
                });

        assertEquals(0, applyCalls.get());
        assertEquals(1, result.failed());
        assertEquals(List.of("replace preflight rejected"), result.errors());
        assertFalse(result.successful());
    }

    @Test
    void rejectsAppliedActionsThatDoNotMatchTheValidatedDecision() {
        DefaultAuthoringImportExecution execution = new DefaultAuthoringImportExecution(
                new DefaultAuthoringImportValidation(
                        new ImportValidator(),
                        AuthoringSnapshots::empty));
        AuthoringImportPlan<String> plan = new AuthoringImportPlan<>(
                new ImportBatch(
                        ImportMode.ADD,
                        List.of(new ImportItemSnapshot(
                                ContentType.FEATS,
                                null,
                                "Feat",
                                0))),
                List.of("payload"));

        AuthoringImportExecutionResult result = execution.execute(
                plan,
                operation -> AuthoringImportMutationResult.applied(ImportAction.UPDATE));

        assertEquals(1, result.failed());
        assertTrue(result.errors().get(0).contains(
                "does not match validated action add"));
        assertFalse(result.successful());
    }
}
