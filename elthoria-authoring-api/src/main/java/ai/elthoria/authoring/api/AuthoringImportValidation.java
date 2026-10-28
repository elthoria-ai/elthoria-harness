package ai.elthoria.authoring.api;

import ai.elthoria.contenttooling.importvalidation.ImportBatch;
import ai.elthoria.contenttooling.importvalidation.ImportValidationResult;

/**
 * Host-neutral authoring boundary for dry-run content import validation.
 */
@FunctionalInterface
public interface AuthoringImportValidation {

    ImportValidationResult validate(ImportBatch batch);
}
