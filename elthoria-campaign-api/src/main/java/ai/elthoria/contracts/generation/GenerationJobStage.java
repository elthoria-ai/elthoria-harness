package ai.elthoria.contracts.generation;

/**
 * A visible stage in a generation job's progress timeline.
 */
public record GenerationJobStage(
        String id,
        String label,
        String description,
        String icon,
        GenerationStageStatus status
) {
}
