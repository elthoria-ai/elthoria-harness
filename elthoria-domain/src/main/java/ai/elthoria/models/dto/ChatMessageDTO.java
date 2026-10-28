package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * DTO for ChatMessage to avoid circular references during JSON serialization.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChatMessageDTO {
    private Long id;
    private Long sessionId;
    private String role;
    private String content;
    private String rawResponse;
    private LocalDateTime timestamp;

    private Long agentId;
    private String agentName;

    @Builder.Default
    private Set<ChatActionDTO> actions = new LinkedHashSet<>();

    private Integer tokenCount;
    private Long latencyMs;
    private String contextSnapshot;
    private boolean streaming;
}
