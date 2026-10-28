package ai.elthoria.models;

import lombok.*;
import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Reusable prompt template for AI agent interactions.
 * Templates are composable and can be combined for different scenarios.
 *
 * Categories:
 * - SYSTEM: Core system prompts (Game Master context, rules)
 * - COMBAT: Combat-specific prompts (tactics, initiative, damage)
 * - DIALOG: NPC conversation and roleplay prompts
 * - FORMAT: Output format instructions (ANTLR, JSON actions)
 * - CONTEXT: Dynamic context injection templates
 * - CUSTOM: User-created templates
 */
@Entity
@Table(name = "prompt_templates")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromptTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "template_key", unique = true, nullable = false)
    private String key;  // "GAME_MASTER_CONTEXT", "COMBAT_TACTICS"

    @Column(nullable = false)
    private String name;  // "Game Master System Prompt"

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private TemplateCategory category;

    @Lob
    @Column(nullable = false)
    private String content;  // The actual template text

    @Lob
    private String description;  // Help text explaining the template

    @Builder.Default
    private int orderIndex = 0;  // For composition ordering

    @Builder.Default
    private boolean active = true;

    @Builder.Default
    private boolean builtIn = false;  // System templates vs user-created

    @Builder.Default
    private boolean includeByDefault = false;  // Auto-include in new sessions

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt;

    public enum TemplateCategory {
        SYSTEM,   // Core system prompts
        COMBAT,   // Combat-specific
        DIALOG,   // NPC conversation
        FORMAT,   // Output format instructions
        CONTEXT,  // Context injection
        CUSTOM    // User-created
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
