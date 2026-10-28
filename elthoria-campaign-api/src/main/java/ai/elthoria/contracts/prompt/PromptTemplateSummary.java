package ai.elthoria.contracts.prompt;

import java.time.LocalDateTime;

/**
 * Provider-neutral prompt template exposed to Play, Studio, and agent integrations.
 */
public record PromptTemplateSummary(
        Long id,
        String key,
        String name,
        String category,
        String content,
        String description,
        int orderIndex,
        boolean active,
        boolean builtIn,
        boolean includeByDefault,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
