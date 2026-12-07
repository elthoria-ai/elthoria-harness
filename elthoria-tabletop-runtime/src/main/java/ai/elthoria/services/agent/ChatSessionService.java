package ai.elthoria.services.agent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.*;
import ai.elthoria.repositories.*;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Service for managing chat sessions and messages.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatSessionService {

    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;
    private final ChatActionRepository actionRepository;
    private final AgentProviderRepository agentProviderRepository;
    private final PromptTemplateService templateService;
    private final ChatSessionCacheService cacheService;

    // ===== Session Management =====

    @Transactional
    public ChatSession createSession(String sessionName) {
        AgentProvider defaultAgent = agentProviderRepository.findByIsDefaultTrue()
                .orElse(null);

        List<String> defaultTemplateKeys = templateService.getDefaultTemplateKeys();

        ChatSession session = ChatSession.builder()
                .sessionName(sessionName != null ? sessionName : "New Chat " + LocalDateTime.now())
                .activeAgent(defaultAgent)
                .activeTemplateKeys(new LinkedHashSet<>(defaultTemplateKeys))
                .build();

        session = sessionRepository.save(session);
        log.info("Created new chat session: {} (id={})", session.getSessionName(), session.getId());

        return session;
    }

    public Optional<ChatSession> getSession(Long sessionId) {
        return sessionRepository.findById(sessionId);
    }

    public List<ChatSession> getRecentSessions() {
        return sessionRepository.findByArchivedFalseOrderByUpdatedAtDesc();
    }

    @Transactional
    public ChatSession updateSession(ChatSession session) {
        session.setUpdatedAt(LocalDateTime.now());
        return sessionRepository.save(session);
    }

    @Transactional
    public ChatSession renameSession(Long sessionId, String newName) {
        return sessionRepository.findById(sessionId)
            .map(session -> {
                session.setSessionName(newName);
                session.setUpdatedAt(LocalDateTime.now());
                return sessionRepository.save(session);
            })
            .orElseThrow(() -> new RuntimeException("Session not found: " + sessionId));
    }

    @Transactional
    public void archiveSession(Long sessionId) {
        sessionRepository.findById(sessionId).ifPresent(session -> {
            session.setArchived(true);
            sessionRepository.save(session);
            log.info("Archived session: {}", sessionId);
        });
    }

    @Transactional
    public void deleteSession(Long sessionId) {
        sessionRepository.deleteById(sessionId);
        log.info("Deleted session: {}", sessionId);
    }

    // ===== Message Management =====

    @Transactional
    public ChatMessage addUserMessage(Long sessionId, String content) {
        ChatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

        ChatMessage message = ChatMessage.builder()
                .session(session)
                .role(ChatMessage.MessageRole.USER)
                .content(content)
                .timestamp(LocalDateTime.now())
                .build();

        message = messageRepository.save(message);
        session.addMessage(message);
        sessionRepository.save(session);

        // Evict cache so next read gets fresh data
        cacheService.evictSessionCache(sessionId);

        log.debug("Added user message to session {}: {} chars", sessionId, content.length());
        return message;
    }

    @Transactional
    public ChatMessage addAssistantMessage(Long sessionId, String content, String rawResponse,
                                           AgentProvider agent, Integer tokenCount, Long latencyMs,
                                           List<ChatAction> actions) {
        ChatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

        ChatMessage message = ChatMessage.builder()
                .session(session)
                .role(ChatMessage.MessageRole.ASSISTANT)
                .content(content)
                .rawResponse(rawResponse)
                .agent(agent)
                .tokenCount(tokenCount)
                .latencyMs(latencyMs)
                .timestamp(LocalDateTime.now())
                .build();

        // Add actions if present
        if (actions != null) {
            for (ChatAction action : actions) {
                message.addAction(action);
            }
        }

        message = messageRepository.save(message);
        session.addMessage(message);
        sessionRepository.save(session);

        // Evict cache so next read gets fresh data
        cacheService.evictSessionCache(sessionId);

        log.debug("Added assistant message to session {}: {} chars, {} tokens, {} actions",
                sessionId, content.length(), tokenCount, actions != null ? actions.size() : 0);

        return message;
    }

    @Transactional
    public ChatMessage addSystemMessage(Long sessionId, String content) {
        ChatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

        ChatMessage message = ChatMessage.builder()
                .session(session)
                .role(ChatMessage.MessageRole.SYSTEM)
                .content(content)
                .timestamp(LocalDateTime.now())
                .build();

        message = messageRepository.save(message);
        session.addMessage(message);
        sessionRepository.save(session);

        // Evict cache so next read gets fresh data
        cacheService.evictSessionCache(sessionId);

        return message;
    }

    public List<ChatMessage> getMessages(Long sessionId) {
        // Use cache for retrieving messages
        return cacheService.getMessagesForSession(sessionId);
    }

    /**
     * Get a single message by its ID.
     * Used when frontend needs full content of a message (e.g., for actions on truncated messages).
     */
    public Optional<ChatMessage> getMessageById(Long messageId) {
        return messageRepository.findById(messageId);
    }

    /**
     * Get the most recent message from a session (any role).
     */
    public Optional<ChatMessage> getLatestMessage(Long sessionId) {
        List<ChatMessage> messages = messageRepository.findBySessionIdOrderByTimestampAsc(sessionId);
        if (messages.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(messages.get(messages.size() - 1));
    }

    /**
     * Get the most recent assistant message from a session.
     */
    public Optional<ChatMessage> getLatestAssistantMessage(Long sessionId) {
        List<ChatMessage> messages = messageRepository.findBySessionIdOrderByTimestampAsc(sessionId);
        // Iterate backwards to find most recent assistant message
        for (int i = messages.size() - 1; i >= 0; i--) {
            ChatMessage msg = messages.get(i);
            if (msg.getRole() == ChatMessage.MessageRole.ASSISTANT) {
                return Optional.of(msg);
            }
        }
        return Optional.empty();
    }

    /**
     * Get all messages in a session up to and including a specific message.
     * Used for fork operations where we need history up to a certain point.
     */
    public List<ChatMessage> getMessagesUntil(Long sessionId, Long messageId) {
        List<ChatMessage> allMessages = messageRepository.findBySessionIdOrderByTimestampAsc(sessionId);

        // Find the index of the target message and return all messages up to and including it
        List<ChatMessage> result = new java.util.ArrayList<>();
        for (ChatMessage msg : allMessages) {
            result.add(msg);
            if (msg.getId().equals(messageId)) {
                break;
            }
        }
        return result;
    }

    /**
     * Get paginated messages for a session.
     * Returns messages in descending order (newest first) for efficient pagination.
     * Frontend should reverse the order for display.
     *
     * @param sessionId Session ID
     * @param page Page number (0-indexed)
     * @param size Page size
     * @return Page of messages (newest first)
     */
    public org.springframework.data.domain.Page<ChatMessage> getMessagesPaginated(Long sessionId, int page, int size) {
        org.springframework.data.domain.Pageable pageable =
            org.springframework.data.domain.PageRequest.of(page, size, org.springframework.data.domain.Sort.by("timestamp").descending());
        return messageRepository.findBySessionId(sessionId, pageable);
    }

    /**
     * Get total message count for a session.
     */
    public long getMessageCount(Long sessionId) {
        return messageRepository.countBySessionId(sessionId);
    }

    @Transactional
    public void clearMessages(Long sessionId) {
        ChatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

        // Delete all messages (cascades to actions)
        messageRepository.deleteBySessionId(sessionId);
        session.getMessages().clear();
        sessionRepository.save(session);

        // Evict cache
        cacheService.evictSessionCache(sessionId);

        log.info("Cleared all messages from session: {}", sessionId);
    }

    // ===== Action Management =====

    @Transactional
    public ChatAction updateActionStatus(Long actionId, ChatAction.ActionStatus status, String result) {
        ChatAction action = actionRepository.findById(actionId)
                .orElseThrow(() -> new IllegalArgumentException("Action not found: " + actionId));

        action.setStatus(status);
        action.setResult(result);
        if (status == ChatAction.ActionStatus.EXECUTED || status == ChatAction.ActionStatus.FAILED) {
            action.setExecutedAt(LocalDateTime.now());
        }

        return actionRepository.save(action);
    }

    public List<ChatAction> getPendingActions(Long sessionId) {
        return actionRepository.findBySessionIdAndStatus(sessionId, ChatAction.ActionStatus.PENDING);
    }

    public List<ChatAction> getActionsForMessage(Long messageId) {
        return actionRepository.findByMessageId(messageId);
    }

    // ===== Template Management for Session =====

    @Transactional
    public void updateSessionTemplates(Long sessionId, List<String> templateKeys) {
        sessionRepository.findById(sessionId).ifPresent(session -> {
            session.setActiveTemplateKeys(new LinkedHashSet<>(templateKeys));
            sessionRepository.save(session);
        });
    }

    @Transactional
    public void updateSessionAgent(Long sessionId, String agentName) {
        sessionRepository.findById(sessionId).ifPresent(session -> {
            agentProviderRepository.findByName(agentName).ifPresent(agent -> {
                session.setActiveAgent(agent);
                sessionRepository.save(session);
            });
        });
    }

    // ===== Prompt Building =====

    /**
     * Build the full prompt for a session including:
     * - System prompt from templates
     * - Conversation history
     * - Current context
     * - User's new message
     */
    @Transactional(readOnly = true)
    public String buildFullPrompt(Long sessionId, String userMessage, String gameContext) {
        return buildFullPrompt(sessionId, userMessage, gameContext, null);
    }

    /**
     * Build the full prompt for a session with explicit template keys override.
     * This allows passing template keys directly without relying on database state,
     * which avoids transaction timing issues.
     *
     * @param sessionId The chat session ID
     * @param userMessage The current user message
     * @param gameContext Optional game context to inject
     * @param overrideTemplateKeys If provided, use these instead of session's stored templates
     */
    @Transactional(readOnly = true)
    public String buildFullPrompt(Long sessionId, String userMessage, String gameContext, List<String> overrideTemplateKeys) {
        ChatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

        // Eagerly initialize lazy collections to avoid LazyInitializationException
        Hibernate.initialize(session.getActiveTemplateKeys());

        StringBuilder prompt = new StringBuilder();

        // 1. System prompt from templates - use override if provided, otherwise use session's templates
        List<String> templateKeys;
        if (overrideTemplateKeys != null && !overrideTemplateKeys.isEmpty()) {
            templateKeys = new ArrayList<>(overrideTemplateKeys);
            log.debug("Using override template keys for prompt: {}", templateKeys);
        } else {
            templateKeys = new ArrayList<>(session.getActiveTemplateKeys());
            log.debug("Using session template keys for prompt: {}", templateKeys);
        }
        String systemPrompt = templateService.composePrompt(templateKeys);
        prompt.append(systemPrompt);

        // 2. Inject game context if provided
        if (gameContext != null && !gameContext.isEmpty()) {
            prompt.append("\n\n## CURRENT GAME STATE\n\n");
            prompt.append(gameContext);
        }

        // 3. Conversation history (last N messages)
        List<ChatMessage> history = messageRepository.findBySessionIdOrderByTimestampAsc(sessionId);
        if (!history.isEmpty()) {
            prompt.append("\n\n## CONVERSATION HISTORY\n\n");
            for (ChatMessage msg : history) {
                String role = msg.getRole().name().toLowerCase();
                prompt.append(role).append(": ").append(msg.getContent()).append("\n\n");
            }
        }

        // 4. Current user message
        prompt.append("\n\nuser: ").append(userMessage);

        return prompt.toString();
    }
}
