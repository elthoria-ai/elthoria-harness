package ai.elthoria.contracts.chat;

/**
 * Provider-neutral result of executing a player or agent action.
 */
public record ActionExecutionResult(
        boolean success,
        String message,
        Object data
) {
    public static ActionExecutionResult failure(String message) {
        return new ActionExecutionResult(false, message, null);
    }
}
