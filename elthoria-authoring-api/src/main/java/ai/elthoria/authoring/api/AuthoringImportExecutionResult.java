package ai.elthoria.authoring.api;

import ai.elthoria.contenttooling.importvalidation.ImportAction;
import ai.elthoria.contenttooling.importvalidation.ImportValidationResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Validation plus deterministic per-item execution outcomes.
 */
public record AuthoringImportExecutionResult(
        ImportValidationResult validation,
        List<AuthoringImportStep> steps) {

    public AuthoringImportExecutionResult {
        Objects.requireNonNull(validation, "validation");
        Objects.requireNonNull(steps, "steps");
        steps = Collections.unmodifiableList(new ArrayList<>(steps));
    }

    public int added() {
        return applied(ImportAction.ADD);
    }

    public int updated() {
        return applied(ImportAction.UPDATE);
    }

    public int archived() {
        return applied(ImportAction.ARCHIVE);
    }

    public int deleted() {
        return applied(ImportAction.DELETE) + applied(ImportAction.FORCE_DELETE);
    }

    public int skipped() {
        return (int) steps.stream()
                .filter(step -> step.status() == AuthoringImportStepStatus.SKIPPED)
                .count();
    }

    public int failed() {
        return (int) steps.stream()
                .filter(step -> step.status() == AuthoringImportStepStatus.FAILED)
                .count();
    }

    public List<String> errors() {
        List<String> errors = new ArrayList<>(validation.errors());
        steps.stream()
                .filter(step -> step.status() == AuthoringImportStepStatus.FAILED)
                .map(AuthoringImportStep::message)
                .forEach(errors::add);
        return Collections.unmodifiableList(errors);
    }

    public boolean successful() {
        return validation.canProceed() && failed() == 0;
    }

    private int applied(ImportAction action) {
        return (int) steps.stream()
                .filter(step -> step.status() == AuthoringImportStepStatus.APPLIED)
                .filter(step -> step.appliedAction() == action)
                .count();
    }
}
