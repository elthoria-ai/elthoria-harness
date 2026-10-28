package ai.elthoria.contracts.generation;

import java.time.LocalDateTime;

/**
 * A provider-neutral conversation entry emitted while a generation job runs.
 */
public record GenerationJobChatMessage(
        String role,
        String content,
        LocalDateTime timestamp,
        boolean streaming
) {
}
