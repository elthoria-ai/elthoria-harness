package ai.elthoria.models;

import ai.elthoria.models.dto.ChatMessageDTO;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Individual message in a chat session.
 * Tracks role, content, and any actions parsed from the response.
 */
@Entity
@Table(name = "chat_messages")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")  // Use only id for equals/hashCode to prevent circular reference with ChatSession
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    @JsonIgnore
    private ChatSession session;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private MessageRole role;

    @Lob
    @Column(nullable = false)
    private String content;

    @Lob
    private String rawResponse;  // Full AI response before action parsing

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "agent_id")
    private AgentProvider agent;  // Which agent generated this

    @OneToMany(mappedBy = "message", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private Set<ChatAction> actions = new LinkedHashSet<>();

    private Integer tokenCount;

    private Integer promptTokenCount;
    private Integer completionTokenCount;
    private Integer totalTokenCount;
    private Integer mcpToolOverheadTokenCount;
    private Integer toolUseOverheadTokenCount;
    private Integer toolResultOverheadTokenCount;
    private Integer toolOverheadTokenCount;
    private Integer mcpToolOverheadCharCount;
    private Integer toolUseOverheadCharCount;
    private Integer toolResultOverheadCharCount;
    private Integer toolOverheadCharCount;
    private Integer toolCallCount;
    private Integer toolResultCount;
    private Boolean tokenCountsEstimated;
    private Integer providerDurationMs;
    private Double costUsd;
    private Integer numTurns;

    private Long latencyMs;  // Response time in milliseconds

    @Lob
    private String contextSnapshot;  // Game state at time of message (for replay)

    @Builder.Default
    private boolean streaming = false;

    public enum MessageRole {
        USER,
        ASSISTANT,
        SYSTEM
    }

    public void addAction(ChatAction action) {
        actions.add(action);
        action.setMessage(this);
    }

    public ChatMessageDTO mapToDTO() {
        return mapToDTO(true);
    }

    public ChatMessageDTO mapToDTO(boolean includeIds) {
        return ChatMessageDTO.builder()
                .id(includeIds ? this.id : null)
                .sessionId(this.session != null ? this.session.getId() : null)
                .role(this.role != null ? this.role.name() : null)
                .content(this.content)
                .rawResponse(this.rawResponse)
                .timestamp(this.timestamp)
                .agentId(this.agent != null ? this.agent.getId() : null)
                .agentName(this.agent != null ? this.agent.getName() : null)
                .actions(this.actions != null ? this.actions.stream()
                        .map(a -> a.mapToDTO(includeIds))
                        .collect(Collectors.toCollection(LinkedHashSet::new)) : new LinkedHashSet<>())
                .tokenCount(this.tokenCount)
                .latencyMs(this.latencyMs)
                .contextSnapshot(this.contextSnapshot)
                .streaming(this.streaming)
                .build();
    }
}
