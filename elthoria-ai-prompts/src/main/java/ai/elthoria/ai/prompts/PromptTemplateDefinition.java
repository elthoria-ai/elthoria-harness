package ai.elthoria.ai.prompts;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Repository-neutral prompt template definition.
 *
 * <p>The application may persist this definition as its JPA PromptTemplate
 * entity, while non-Spring hosts can consume the catalog directly.</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromptTemplateDefinition {
    private String key;
    private String name;
    private TemplateCategory category;
    private String content;
    private String description;
    @Builder.Default
    private int orderIndex = 0;
    @Builder.Default
    private boolean active = true;
    @Builder.Default
    private boolean builtIn = true;
    @Builder.Default
    private boolean includeByDefault = false;

    public enum TemplateCategory {
        SYSTEM,
        COMBAT,
        DIALOG,
        FORMAT,
        CONTEXT,
        CUSTOM
    }
}
