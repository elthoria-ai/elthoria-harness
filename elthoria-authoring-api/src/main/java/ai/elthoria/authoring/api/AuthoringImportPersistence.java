package ai.elthoria.authoring.api;

import ai.elthoria.contenttooling.importvalidation.ImportValidationResult;

/**
 * Host persistence boundary for one validated import plan.
 *
 * <p>The host owns transactions, entity mapping, repository calls, and any
 * replace-mode preparation. The reusable runtime owns ordering and accounting.</p>
 */
@FunctionalInterface
public interface AuthoringImportPersistence<T> {

    default AuthoringImportPreparationResult prepare(
            AuthoringImportPlan<T> plan,
            ImportValidationResult validation) {
        return AuthoringImportPreparationResult.ready();
    }

    AuthoringImportMutationResult apply(AuthoringImportOperation<T> operation);
}
