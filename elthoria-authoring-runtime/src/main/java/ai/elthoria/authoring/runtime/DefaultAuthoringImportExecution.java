package ai.elthoria.authoring.runtime;

import ai.elthoria.authoring.api.AuthoringImportExecution;
import ai.elthoria.authoring.api.AuthoringImportExecutionResult;
import ai.elthoria.authoring.api.AuthoringImportMutationResult;
import ai.elthoria.authoring.api.AuthoringImportOperation;
import ai.elthoria.authoring.api.AuthoringImportPersistence;
import ai.elthoria.authoring.api.AuthoringImportPlan;
import ai.elthoria.authoring.api.AuthoringImportPreparationResult;
import ai.elthoria.authoring.api.AuthoringImportStep;
import ai.elthoria.authoring.api.AuthoringImportValidation;
import ai.elthoria.contenttooling.importvalidation.ImportAction;
import ai.elthoria.contenttooling.importvalidation.ImportDecision;
import ai.elthoria.contenttooling.importvalidation.ImportValidationResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Framework-neutral validate-then-apply orchestration.
 */
public final class DefaultAuthoringImportExecution implements AuthoringImportExecution {

    private final AuthoringImportValidation validation;

    public DefaultAuthoringImportExecution(AuthoringImportValidation validation) {
        this.validation = Objects.requireNonNull(validation, "validation");
    }

    @Override
    public <T> AuthoringImportExecutionResult execute(
            AuthoringImportPlan<T> plan,
            AuthoringImportPersistence<T> persistence) {
        Objects.requireNonNull(persistence, "persistence");

        ImportValidationResult validated = validation.validate(
                plan == null ? null : plan.batch());
        if (plan == null) {
            return new AuthoringImportExecutionResult(validated, List.of());
        }

        List<ImportDecision> decisions = validated.items();
        if (decisions.size() != plan.payloads().size()) {
            throw new IllegalStateException(
                    "Validation decision count must match import payload count");
        }

        if (!validated.canProceed()) {
            List<AuthoringImportStep> rejected = decisions.stream()
                    .map(decision -> AuthoringImportStep.skipped(
                            decision.sourceIndex(),
                            decision.type(),
                            decision.action(),
                            "Validation rejected import plan"))
                    .toList();
            return new AuthoringImportExecutionResult(validated, rejected);
        }

        AuthoringImportPreparationResult preparation = Objects.requireNonNull(
                persistence.prepare(plan, validated),
                "persistence preparation result");
        if (!preparation.prepared()) {
            return new AuthoringImportExecutionResult(
                    validated,
                    List.of(AuthoringImportStep.failed(
                            -1,
                            null,
                            ImportAction.SKIP,
                            preparation.error())));
        }

        List<AuthoringImportStep> steps = new ArrayList<>(decisions.size());
        for (int index = 0; index < decisions.size(); index++) {
            ImportDecision decision = decisions.get(index);
            if (decision.action() == ImportAction.SKIP) {
                steps.add(AuthoringImportStep.skipped(
                        decision.sourceIndex(),
                        decision.type(),
                        decision.action(),
                        decision.warningMessage()));
                continue;
            }

            AuthoringImportMutationResult mutation = Objects.requireNonNull(
                    persistence.apply(new AuthoringImportOperation<>(
                            decision,
                            plan.payloads().get(index))),
                    "persistence result");
            if (mutation.applied() && actionMatches(
                    plan,
                    decision.action(),
                    mutation.appliedAction())) {
                steps.add(AuthoringImportStep.applied(
                        decision.sourceIndex(),
                        decision.type(),
                        decision.action(),
                        mutation.appliedAction()));
            } else if (mutation.applied()) {
                steps.add(AuthoringImportStep.failed(
                        decision.sourceIndex(),
                        decision.type(),
                        decision.action(),
                        "Persistence applied action "
                                + mutation.appliedAction().wireValue()
                                + " does not match validated action "
                                + decision.action().wireValue()));
            } else {
                steps.add(AuthoringImportStep.failed(
                        decision.sourceIndex(),
                        decision.type(),
                        decision.action(),
                        mutation.error()));
            }
        }
        return new AuthoringImportExecutionResult(validated, steps);
    }

    private static boolean actionMatches(
            AuthoringImportPlan<?> plan,
            ImportAction planned,
            ImportAction applied) {
        if (planned == applied) {
            return true;
        }
        return plan.batch().mode()
                == ai.elthoria.contenttooling.importvalidation.ImportMode.REPLACE
                && applied == ImportAction.ADD
                && (planned == ImportAction.ADD || planned == ImportAction.UPDATE);
    }
}
