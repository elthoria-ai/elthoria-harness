package ai.elthoria.authoring.runtime;

import ai.elthoria.authoring.api.AuthoringImportValidation;
import ai.elthoria.authoring.api.AuthoringSnapshotSource;
import ai.elthoria.authoring.api.AuthoringSnapshots;
import ai.elthoria.contenttooling.importvalidation.ImportBatch;
import ai.elthoria.contenttooling.importvalidation.ImportValidationResult;
import ai.elthoria.contenttooling.importvalidation.ImportValidator;

import java.util.Objects;

/**
 * Reusable import-validation orchestration over a host-provided snapshot source.
 */
public final class DefaultAuthoringImportValidation implements AuthoringImportValidation {

    private final ImportValidator validator;
    private final AuthoringSnapshotSource snapshots;

    public DefaultAuthoringImportValidation(
            ImportValidator validator,
            AuthoringSnapshotSource snapshots) {
        this.validator = Objects.requireNonNull(validator, "validator");
        this.snapshots = Objects.requireNonNull(snapshots, "snapshots");
    }

    @Override
    public ImportValidationResult validate(ImportBatch batch) {
        if (batch == null) {
            AuthoringSnapshots empty = AuthoringSnapshots.empty();
            return validator.validate(null, empty.content(), empty.usage());
        }

        AuthoringSnapshots current = Objects.requireNonNull(
                snapshots.load(),
                "snapshot source result");
        return validator.validate(batch, current.content(), current.usage());
    }
}
