package ai.elthoria.models;

import ai.elthoria.models.dto.ChatSessionDTO;
import lombok.*;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Represents a chat session with an AI agent.
 * Sessions maintain conversation history and can be resumed.
 */
@Entity
@Table(name = "chat_sessions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")  // Use only id for equals/hashCode to prevent circular reference with ChatMessage
public class ChatSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "folder_id")
    private ChatFolder folder;

    private String sessionName;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "active_agent_id")
    private AgentProvider activeAgent;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("timestamp ASC")
    @Builder.Default
    private Set<ChatMessage> messages = new LinkedHashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "session_active_templates", joinColumns = @JoinColumn(name = "session_id"))
    @Column(name = "template_key")
    @Builder.Default
    private Set<String> activeTemplateKeys = new LinkedHashSet<>();

    @Lob
    private String sessionContext;  // Serialized game state snapshot

    @Lob
    private String systemPrompt;  // Composed system prompt for this session

    @Builder.Default
    private boolean archived = false;

    @Builder.Default
    private int totalTokens = 0;

    @Builder.Default
    private int messageCount = 0;

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        this.messageCount = this.messages.size();
    }

    public void addMessage(ChatMessage message) {
        messages.add(message);
        message.setSession(this);
        this.messageCount++;
        if (message.getTokenCount() != null) {
            this.totalTokens += message.getTokenCount();
        }
    }

    public ChatSessionDTO mapToDTO() {
        return mapToDTO(true, false);
    }

    public ChatSessionDTO mapToDTO(boolean includeIds) {
        return mapToDTO(includeIds, false);
    }

    /**
     * Map to DTO with control over whether to include messages.
     * For session lists, set includeMessages=false to avoid loading 1MB+ of message content.
     *
     * @param includeIds      Whether to include entity IDs
     * @param includeMessages Whether to include messages (expensive - lazy loads all messages)
     */
    public ChatSessionDTO mapToDTO(boolean includeIds, boolean includeMessages) {
        ChatSessionDTO.ChatSessionDTOBuilder builder = ChatSessionDTO.builder()
                .id(includeIds ? this.id : null)
                .sessionName(this.sessionName)
                .createdAt(this.createdAt)
                .updatedAt(this.updatedAt)
                .activeAgentId(this.activeAgent != null ? this.activeAgent.getId() : null)
                .activeAgentName(this.activeAgent != null ? this.activeAgent.getName() : null)
                .folderId(this.folder != null ? this.folder.getId() : null)
                .folderName(this.folder != null ? this.folder.getName() : null)
                .folderPath(this.folder != null ? this.folder.getFullPath() : null)
                .activeTemplateKeys(this.activeTemplateKeys != null ?
                        new LinkedHashSet<>(this.activeTemplateKeys) : new LinkedHashSet<>())
                .sessionContext(this.sessionContext)
                .systemPrompt(this.systemPrompt)
                .archived(this.archived)
                .totalTokens(this.totalTokens)
                .messageCount(this.messageCount);

        // Only include messages if explicitly requested (expensive operation)
        if (includeMessages && this.messages != null) {
            builder.messages(this.messages.stream()
                    .map(m -> m.mapToDTO(includeIds))
                    .collect(Collectors.toCollection(LinkedHashSet::new)));
        } else {
            builder.messages(new LinkedHashSet<>());
        }

        return builder.build();
    }
}
