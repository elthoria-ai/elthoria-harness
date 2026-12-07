package ai.elthoria.application.adapter;

import ai.elthoria.application.port.ChatMessageHistoryPort;
import ai.elthoria.contracts.chat.ChatActionState;
import ai.elthoria.contracts.chat.ChatMessageSummary;
import ai.elthoria.contracts.chat.ChatMessagePage;
import ai.elthoria.contracts.chat.ChatMessagePageEntry;
import ai.elthoria.models.ChatAction;
import ai.elthoria.models.ChatMessage;
import ai.elthoria.services.agent.ChatSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;

/**
 * Compatibility adapter that maps legacy chat message entities into the
 * reusable message history port.
 */
@Service
@RequiredArgsConstructor
public class ChatMessageHistoryAdapter implements ChatMessageHistoryPort {

    private final ChatSessionService sessionService;

    @Override
    public List<ChatMessageSummary> messages(Long sessionId) {
        return sessionService.getMessages(sessionId).stream()
                .map(ChatMessageHistoryAdapter::toContract)
                .toList();
    }

    @Override
    public ChatMessagePage paginated(Long sessionId, int page, int size) {
        Page<ChatMessage> messagePage = sessionService.getMessagesPaginated(sessionId, page, size);
        List<ChatMessagePageEntry> entries = messagePage.getContent().stream()
                .map(ChatMessageHistoryAdapter::toPageEntry)
                .toList();
        return new ChatMessagePage(
                entries,
                messagePage.getTotalElements(),
                messagePage.getTotalPages(),
                page,
                size,
                messagePage.hasNext());
    }

    @Override
    public Optional<ChatMessageSummary> message(Long messageId) {
        return sessionService.getMessageById(messageId)
                .map(ChatMessageHistoryAdapter::toContract);
    }

    @Override
    public List<ChatMessageSummary> until(Long sessionId, Long messageId) {
        return sessionService.getMessagesUntil(sessionId, messageId).stream()
                .map(ChatMessageHistoryAdapter::toContract)
                .toList();
    }

    @Override
    public long count(Long sessionId) {
        return sessionService.getMessageCount(sessionId);
    }

    @Override
    public Optional<ChatMessageSummary> latest(Long sessionId) {
        return sessionService.getLatestMessage(sessionId)
                .map(ChatMessageHistoryAdapter::toContract);
    }

    @Override
    public Optional<ChatMessageSummary> latestAssistant(Long sessionId) {
        return sessionService.getLatestAssistantMessage(sessionId)
                .map(ChatMessageHistoryAdapter::toContract);
    }

    static ChatMessageSummary toContract(ChatMessage message) {
        Set<ChatActionState> actions = message.getActions() == null
                ? new LinkedHashSet<>()
                : message.getActions().stream()
                        .map(ChatMessageHistoryAdapter::toActionState)
                        .collect(Collectors.toCollection(LinkedHashSet::new));
        return new ChatMessageSummary(
                message.getId(),
                message.getSession() == null ? null : message.getSession().getId(),
                message.getRole() == null ? null : message.getRole().name(),
                message.getContent(),
                message.getRawResponse(),
                message.getTimestamp(),
                message.getAgent() == null ? null : message.getAgent().getId(),
                message.getAgent() == null ? null : message.getAgent().getName(),
                actions,
                message.getTokenCount(),
                message.getLatencyMs(),
                message.getContextSnapshot(),
                message.isStreaming());
    }

    private static ChatMessagePageEntry toPageEntry(ChatMessage message) {
        return new ChatMessagePageEntry(
                message.getId(),
                message.getRole() == null ? null : message.getRole().name(),
                message.getContent(),
                message.getTimestamp(),
                message.getTokenCount(),
                message.getPromptTokenCount(),
                message.getCompletionTokenCount(),
                message.getTotalTokenCount(),
                message.getMcpToolOverheadTokenCount(),
                message.getToolUseOverheadTokenCount(),
                message.getToolResultOverheadTokenCount(),
                message.getToolOverheadTokenCount(),
                message.getMcpToolOverheadCharCount(),
                message.getToolUseOverheadCharCount(),
                message.getToolResultOverheadCharCount(),
                message.getToolOverheadCharCount(),
                message.getToolCallCount(),
                message.getToolResultCount(),
                message.getTokenCountsEstimated(),
                message.getProviderDurationMs(),
                message.getCostUsd(),
                message.getNumTurns(),
                message.getLatencyMs());
    }

    private static ChatActionState toActionState(ChatAction action) {
        return new ChatActionState(
                action.getId(),
                action.getMessage() == null ? null : action.getMessage().getId(),
                action.getActionType() == null ? null : action.getActionType().name(),
                action.getActionPayload(),
                action.getStatus() == null ? null : action.getStatus().name(),
                action.getResult(),
                action.getExecutedAt(),
                action.getOrderIndex(),
                action.isRequiresApproval());
    }
}
