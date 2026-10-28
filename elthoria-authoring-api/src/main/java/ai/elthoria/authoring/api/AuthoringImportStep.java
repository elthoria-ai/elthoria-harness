package ai.elthoria.authoring.api;

import ai.elthoria.contenttooling.importvalidation.ImportAction;

import java.util.Objects;

/**
 * Stable per-item execution outcome in source order.
 */
public record AuthoringImportStep(
        int sourceIndex,
        String type,
        ImportAction plannedAction,
        ImportAction appliedAction,
        AuthoringImportStepStatus status,
        String message) {

    public AuthoringImportStep {
        Objects.requireNonNull(plannedAction, "plannedAction");
        Objects.requireNonNull(status, "status");
        if (status == AuthoringImportStepStatus.APPLIED && appliedAction == null) {
            throw new IllegalArgumentException(
                    "An applied step must identify its applied action");
        }
        if (status != AuthoringImportStepStatus.APPLIED && appliedAction != null) {
            throw new IllegalArgumentException(
                    "A non-applied step cannot identify an applied action");
        }
        if (status == AuthoringImportStepStatus.FAILED
                && (message == null || message.isBlank())) {
            throw new IllegalArgumentException(
                    "A failed step must describe its error");
        }
    }

    public static AuthoringImportStep applied(
            int sourceIndex,
            String type,
            ImportAction plannedAction,
            ImportAction appliedAction) {
        return new AuthoringImportStep(
                sourceIndex,
                type,
                plannedAction,
                appliedAction,
                AuthoringImportStepStatus.APPLIED,
                null);
    }

    public static AuthoringImportStep skipped(
            int sourceIndex,
            String type,
            ImportAction plannedAction,
            String message) {
        return new AuthoringImportStep(
                sourceIndex,
                type,
                plannedAction,
                null,
                AuthoringImportStepStatus.SKIPPED,
                message);
    }

    public static AuthoringImportStep failed(
            int sourceIndex,
            String type,
            ImportAction plannedAction,
            String error) {
        return new AuthoringImportStep(
                sourceIndex,
                type,
                plannedAction,
                null,
                AuthoringImportStepStatus.FAILED,
                error);
    }
}
