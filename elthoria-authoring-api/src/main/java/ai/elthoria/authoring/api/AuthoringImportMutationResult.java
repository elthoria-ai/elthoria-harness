package ai.elthoria.authoring.api;

import ai.elthoria.contenttooling.importvalidation.ImportAction;

import java.util.Objects;

/**
 * Explicit outcome returned by a host persistence adapter.
 */
public record AuthoringImportMutationResult(
        boolean applied,
        ImportAction appliedAction,
        String error) {

    public AuthoringImportMutationResult {
        if (applied) {
            Objects.requireNonNull(appliedAction, "appliedAction");
            if (error != null) {
                throw new IllegalArgumentException(
                        "An applied mutation cannot contain an error");
            }
        } else {
            if (appliedAction != null) {
                throw new IllegalArgumentException(
                        "A failed mutation cannot contain an applied action");
            }
            if (error == null || error.isBlank()) {
                throw new IllegalArgumentException(
                        "A failed mutation must describe its error");
            }
        }
    }

    public static AuthoringImportMutationResult applied(ImportAction action) {
        return new AuthoringImportMutationResult(true, action, null);
    }

    public static AuthoringImportMutationResult failed(String error) {
        return new AuthoringImportMutationResult(false, null, error);
    }
}
