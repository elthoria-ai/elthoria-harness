package ai.elthoria.contracts.generation;

/**
 * Provider-neutral state for one generation stage.
 */
public enum GenerationStageStatus {
    PENDING,
    ACTIVE,
    COMPLETE,
    ERROR
}
