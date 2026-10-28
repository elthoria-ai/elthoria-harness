package ai.elthoria.authoring.api;

import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.contenttooling.importvalidation.ImportAction;
import ai.elthoria.contenttooling.importvalidation.ImportBatch;
import ai.elthoria.contenttooling.importvalidation.ImportItemSnapshot;
import ai.elthoria.contenttooling.importvalidation.ImportMode;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthoringImportContractsTest {

    @Test
    void planCopiesPayloadsAndRequiresPositionalAlignment() {
        List<String> payloads = new ArrayList<>(List.of("first"));
        ImportBatch batch = new ImportBatch(
                ImportMode.ADD,
                List.of(new ImportItemSnapshot(ContentType.FEATS, null, "First", 0)));

        AuthoringImportPlan<String> plan = new AuthoringImportPlan<>(batch, payloads);
        payloads.add("later");

        assertEquals(List.of("first"), plan.payloads());
        assertThrows(
                UnsupportedOperationException.class,
                () -> plan.payloads().add("mutated"));
        assertThrows(
                IllegalArgumentException.class,
                () -> new AuthoringImportPlan<>(batch, List.of()));
    }

    @Test
    void preparationResultRejectsAmbiguousOutcomes() {
        assertEquals(true, AuthoringImportPreparationResult.ready().prepared());
        assertEquals(
                "unsafe replace",
                AuthoringImportPreparationResult.failed("unsafe replace").error());

        assertThrows(
                IllegalArgumentException.class,
                () -> new AuthoringImportPreparationResult(true, "error"));
        assertThrows(
                IllegalArgumentException.class,
                () -> new AuthoringImportPreparationResult(false, " "));
    }

    @Test
    void mutationResultRejectsAmbiguousOutcomes() {
        assertEquals(
                ImportAction.ADD,
                AuthoringImportMutationResult.applied(ImportAction.ADD).appliedAction());
        assertEquals(
                "write failed",
                AuthoringImportMutationResult.failed("write failed").error());

        assertThrows(
                IllegalArgumentException.class,
                () -> new AuthoringImportMutationResult(true, ImportAction.ADD, "error"));
        assertThrows(
                IllegalArgumentException.class,
                () -> new AuthoringImportMutationResult(false, null, " "));
    }
}
