package ai.elthoria.contracts.notes;

import java.time.LocalDateTime;

/**
 * Provider-neutral note payload shared by Play, Studio, and integrations.
 */
public record NoteEntry(
        long id,
        String content,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Long entityId,
        String entityType
) {
}