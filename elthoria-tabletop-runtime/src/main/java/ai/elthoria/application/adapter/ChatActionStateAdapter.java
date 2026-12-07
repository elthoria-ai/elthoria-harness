package ai.elthoria.application.adapter;

import ai.elthoria.application.port.ChatActionStatePort;
import ai.elthoria.contracts.chat.ChatActionState;
import ai.elthoria.models.ChatAction;
import ai.elthoria.services.agent.ChatSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Compatibility adapter that maps persisted chat actions into the reusable
 * action state port.
 */
@Service
@RequiredArgsConstructor
public class ChatActionStateAdapter implements ChatActionStatePort {

    private final ChatSessionService sessionService;

    @Override
    public List<ChatActionState> pending(Long sessionId) {
        return sessionService.getPendingActions(sessionId).stream()
                .map(ChatActionStateAdapter::toContract)
                .toList();
    }

    @Override
    public List<ChatActionState> forMessage(Long messageId) {
        return sessionService.getActionsForMessage(messageId).stream()
                .map(ChatActionStateAdapter::toContract)
                .toList();
    }

    @Override
    public ChatActionState skip(Long actionId) {
        return toContract(sessionService.updateActionStatus(
                actionId,
                ChatAction.ActionStatus.SKIPPED,
                "Skipped by user"));
    }

    static ChatActionState toContract(ChatAction action) {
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
