package ai.elthoria.contracts.prompt;

/**
 * Provider-neutral create/update input for reusable prompt templates.
 */
public record PromptTemplateDraft(
        Long id,
        String key,
        String name,
        String category,
        String content,
        String description,
        Integer orderIndex,
        Boolean active,
        Boolean builtIn,
        Boolean includeByDefault
) {
}
