package ai.elthoria.contracts.generation;

/**
 * Provider-neutral lifecycle state for a generation job.
 */
public enum GenerationJobStatus {
    QUEUED,
    RUNNING,
    COMPLETED,
    FAILED,
    CANCELLED
}
