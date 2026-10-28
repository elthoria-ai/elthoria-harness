package ai.elthoria.authoring.runtime;

import ai.elthoria.authoring.api.AuthoringSnapshots;
import ai.elthoria.contenttooling.importvalidation.ContentItemSnapshot;
import ai.elthoria.contenttooling.importvalidation.ContentKey;
import ai.elthoria.contenttooling.importvalidation.ContentSnapshot;
import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.contenttooling.importvalidation.ImportAction;
import ai.elthoria.contenttooling.importvalidation.ImportBatch;
import ai.elthoria.contenttooling.importvalidation.ImportItemSnapshot;
import ai.elthoria.contenttooling.importvalidation.ImportMode;
import ai.elthoria.contenttooling.importvalidation.ImportValidationResult;
import ai.elthoria.contenttooling.importvalidation.ImportValidator;
import ai.elthoria.contenttooling.importvalidation.UsageReference;
import ai.elthoria.contenttooling.importvalidation.UsageSnapshot;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultAuthoringImportValidationTest {

    @Test
    void loadsOneConsistentSnapshotForTheEntireBatch() {
        AtomicInteger loads = new AtomicInteger();
        AuthoringSnapshots snapshots = new AuthoringSnapshots(
                new ContentSnapshot(Map.of(
                        ContentType.FEATS.wireType(),
                        List.of(new ContentItemSnapshot(ContentType.FEATS, 7L, "Power Attack")))),
                new UsageSnapshot(Map.of(
                        new ContentKey(ContentType.FEATS, 7L),
                        List.of(new UsageReference("character", 3L, "Aria", 4, "Fighter")))));
        DefaultAuthoringImportValidation validation = new DefaultAuthoringImportValidation(
                new ImportValidator(),
                () -> {
                    loads.incrementAndGet();
                    return snapshots;
                });

        ImportValidationResult result = validation.validate(new ImportBatch(
                ImportMode.REPLACE,
                List.of(
                        new ImportItemSnapshot(ContentType.FEATS, 7L, "Power Attack", 0),
                        new ImportItemSnapshot(ContentType.SPELLS, null, "Shield", 1))));

        assertEquals(1, loads.get());
        assertTrue(result.canProceed());
        assertEquals(2, result.items().size());
        assertEquals(ImportAction.ARCHIVE, result.items().get(0).action());
        assertEquals(ImportAction.ADD, result.items().get(1).action());
    }

    @Test
    void nullBatchReturnsAValidationErrorWithoutLoadingHostState() {
        AtomicInteger loads = new AtomicInteger();
        DefaultAuthoringImportValidation validation = new DefaultAuthoringImportValidation(
                new ImportValidator(),
                () -> {
                    loads.incrementAndGet();
                    return AuthoringSnapshots.empty();
                });

        ImportValidationResult result = validation.validate(null);

        assertEquals(0, loads.get());
        assertFalse(result.canProceed());
        assertEquals(List.of("Import batch must not be null"), result.errors());
    }
}
