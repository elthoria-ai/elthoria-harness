package ai.elthoria.authoring.api;

/**
 * Outcome of the host persistence preflight for a validated import plan.
 *
 * <p>A failed preflight prevents every item mutation, including for an empty
 * replace plan, so hosts can reject unsafe destructive preparation explicitly.</p>
 */
public record AuthoringImportPreparationResult(boolean prepared, String error) {

    public AuthoringImportPreparationResult {
        if (prepared && error != null) {
            throw new IllegalArgumentException(
                    "A prepared import cannot contain an error");
        }
        if (!prepared && (error == null || error.isBlank())) {
            throw new IllegalArgumentException(
                    "A failed import preparation must describe its error");
        }
    }

    public static AuthoringImportPreparationResult ready() {
        return new AuthoringImportPreparationResult(true, null);
    }

    public static AuthoringImportPreparationResult failed(String error) {
        return new AuthoringImportPreparationResult(false, error);
    }
}
