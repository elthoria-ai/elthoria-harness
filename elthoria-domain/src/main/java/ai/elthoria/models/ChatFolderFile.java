package ai.elthoria.models;

import lombok.*;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Represents a file uploaded to a chat folder that can be referenced by AI agents.
 * Files are stored on the filesystem and their paths are injected into agent prompts
 * so the agent knows what reference materials are available.
 */
@Entity
@Table(name = "chat_folder_files")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class ChatFolderFile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Display name of the file
     */
    @Column(nullable = false)
    private String name;

    /**
     * Original filename as uploaded
     */
    private String originalFilename;

    /**
     * Absolute path to the file on the filesystem.
     * Agents can read this file using their file reading tools.
     */
    @Column(nullable = false)
    private String filePath;

    /**
     * MIME type of the file (e.g., "text/plain", "application/pdf", "image/png")
     */
    private String contentType;

    /**
     * File size in bytes
     */
    private Long fileSize;

    /**
     * Brief description of what this file contains
     */
    @Lob
    private String description;

    /**
     * Tags for categorizing the file (comma-separated)
     * Examples: "rules,combat", "npc,backstory", "map,dungeon"
     */
    private String tags;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "folder_id", nullable = false)
    private ChatFolder folder;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt;

    /**
     * Whether to automatically inject this file path into agent prompts
     * when its parent folder is associated with a chat session.
     */
    @Builder.Default
    private boolean autoInject = true;

    /**
     * Priority for injection order (higher = injected first in the prompt)
     */
    @Builder.Default
    private int priority = 0;

    /**
     * Category of file for agent context:
     * - REFERENCE: General reference material
     * - RULES: Game rules and mechanics
     * - CHARACTER: Character information
     * - WORLD: World-building and lore
     * - PLOT: Story and plot information
     * - MAP: Maps and location info
     * - NPC: NPC information
     * - ENCOUNTER: Encounter designs
     * - OTHER: Uncategorized
     */
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private FileCategory category = FileCategory.REFERENCE;

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    /**
     * Get a formatted string for prompt injection describing this file.
     * Example: "[RULES] Combat Guide (combat-rules.pdf) - Path: /data/files/abc123.pdf"
     */
    public String getPromptInjectionString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(category.name()).append("] ");
        sb.append(name);
        if (originalFilename != null && !originalFilename.equals(name)) {
            sb.append(" (").append(originalFilename).append(")");
        }
        if (description != null && !description.isEmpty()) {
            sb.append(" - ").append(description);
        }
        sb.append("\n   Path: ").append(filePath);
        return sb.toString();
    }

    public enum FileCategory {
        REFERENCE("General reference material"),
        RULES("Game rules and mechanics"),
        CHARACTER("Character information and backstories"),
        WORLD("World-building and lore"),
        PLOT("Story and plot information"),
        MAP("Maps and location descriptions"),
        NPC("NPC information and stat blocks"),
        ENCOUNTER("Encounter designs and notes"),
        OTHER("Uncategorized files");

        private final String description;

        FileCategory(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
