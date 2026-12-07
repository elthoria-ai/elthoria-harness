package ai.elthoria.application.adapter;

import ai.elthoria.application.port.ChatMessageWritePort;
import ai.elthoria.contracts.chat.ChatActionDefinition;
import ai.elthoria.contracts.chat.ChatMessageSummary;
import ai.elthoria.models.AgentProvider;
import ai.elthoria.models.ChatAction;
import ai.elthoria.models.ChatMessage;
import ai.elthoria.repositories.AgentProviderRepository;
import ai.elthoria.services.agent.ChatSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Compatibility adapter that translates provider-neutral message writes into
 * the legacy persistence service.
 */
@Service
@RequiredArgsConstructor
public class ChatMessageWriteAdapter implements ChatMessageWritePort {

    private final ChatSessionService sessionService;
    private final AgentProviderRepository agentProviderRepository;

    @Override
    public ChatMessageSummary user(Long sessionId, String content) {
        return ChatMessageHistoryAdapter.toContract(
                sessionService.addUserMessage(sessionId, content));
    }

    @Override
    public ChatMessageSummary assistant(
            Long sessionId,
            String content,
            String rawResponse,
            String agentName,
            Integer tokenCount,
            Long latencyMs,
            List<ChatActionDefinition> actions) {
        AgentProvider agent = agentName == null
                ? null
                : agentProviderRepository.findByName(agentName)
                        .orElseThrow(() -> new IllegalArgumentException("Agent not found: " + agentName));
        List<ChatAction> persistedActions = actions == null
                ? List.of()
                : actions.stream()
                        .map(ChatMessageWriteAdapter::toEntity)
                        .toList();
        return ChatMessageHistoryAdapter.toContract(sessionService.addAssistantMessage(
                sessionId,
                content,
                rawResponse,
                agent,
                tokenCount,
                latencyMs,
                persistedActions));
    }

    @Override
    public ChatMessageSummary system(Long sessionId, String content) {
        return ChatMessageHistoryAdapter.toContract(
                sessionService.addSystemMessage(sessionId, content));
    }

    private static ChatAction toEntity(ChatActionDefinition definition) {
        return ChatAction.builder()
                .actionType(ChatAction.ActionType.valueOf(definition.actionType()))
                .actionPayload(definition.actionPayload())
                .status(definition.status() == null
                        ? ChatAction.ActionStatus.PENDING
                        : ChatAction.ActionStatus.valueOf(definition.status()))
                .orderIndex(definition.orderIndex())
                .requiresApproval(definition.requiresApproval())
                .build();
    }
}
