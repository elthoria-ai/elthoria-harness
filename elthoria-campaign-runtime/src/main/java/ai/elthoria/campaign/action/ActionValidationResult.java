package ai.elthoria.campaign.action;

/**
 * Provider-neutral validation result for a structured campaign action.
 */
public record ActionValidationResult(boolean valid, String error) {

    public static ActionValidationResult accepted() {
        return new ActionValidationResult(true, null);
    }

    public static ActionValidationResult rejected(String error) {
        return new ActionValidationResult(false, error);
    }

    public boolean isValid() {
        return valid;
    }
}
