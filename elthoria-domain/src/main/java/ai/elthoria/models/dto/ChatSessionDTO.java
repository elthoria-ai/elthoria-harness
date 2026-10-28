package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * DTO for ChatSession to avoid circular references during JSON serialization.
 * Chat session DTO for AI interactions.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChatSessionDTO {
    private Long id;
    private String sessionName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Long activeAgentId;
    private String activeAgentName;

    private Long folderId;
    private String folderName;
    private String folderPath;

    @Builder.Default
    private Set<ChatMessageDTO> messages = new LinkedHashSet<>();

    @Builder.Default
    private Set<String> activeTemplateKeys = new LinkedHashSet<>();

    private String sessionContext;
    private String systemPrompt;
    private boolean archived;
    private int totalTokens;
    private int messageCount;
}
