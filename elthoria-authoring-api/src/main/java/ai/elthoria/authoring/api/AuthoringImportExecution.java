package ai.elthoria.authoring.api;

/**
 * Executes a validated authoring import plan through a host-owned persistence port.
 */
@FunctionalInterface
public interface AuthoringImportExecution {

    <T> AuthoringImportExecutionResult execute(
            AuthoringImportPlan<T> plan,
            AuthoringImportPersistence<T> persistence);
}
