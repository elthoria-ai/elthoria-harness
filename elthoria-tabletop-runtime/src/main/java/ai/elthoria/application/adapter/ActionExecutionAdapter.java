package ai.elthoria.application.adapter;

import ai.elthoria.application.port.ActionExecutionPort;
import ai.elthoria.contracts.chat.ActionExecutionResult;
import ai.elthoria.contracts.chat.ChatActionDefinition;
import ai.elthoria.models.ChatAction;
import ai.elthoria.services.agent.ActionExecutorService;
import ai.elthoria.repositories.ChatActionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Compatibility adapter that maps legacy action execution results into the
 * provider-neutral chat action contract.
 */
@Service
@RequiredArgsConstructor
public class ActionExecutionAdapter implements ActionExecutionPort {

    private final ActionExecutorService actionExecutor;
    private final ChatActionRepository actionRepository;

    @Override
    public ActionExecutionResult execute(ChatActionDefinition action, Long gridId, Long campaignId) {
        return executeLegacy(toEntity(action), gridId, campaignId);
    }

    /**
     * Compatibility overload for callers that still hold a persisted action entity.
     */
    public ActionExecutionResult execute(ChatAction action, Long gridId, Long campaignId) {
        return executeLegacy(action, gridId, campaignId);
    }

    @Override
    public Optional<ActionExecutionResult> executePersisted(Long actionId, Long gridId, Long campaignId) {
        return actionRepository.findById(actionId)
                .map(action -> executeLegacy(action, gridId, campaignId));
    }

    private ActionExecutionResult executeLegacy(ChatAction action, Long gridId, Long campaignId) {
        return toContract(actionExecutor.execute(action, gridId, campaignId));
    }

    static ChatAction toEntity(ChatActionDefinition action) {
        return ChatAction.builder()
                .actionType(ChatAction.ActionType.valueOf(action.actionType()))
                .actionPayload(action.actionPayload())
                .status(action.status() == null
                        ? ChatAction.ActionStatus.PENDING
                        : ChatAction.ActionStatus.valueOf(action.status()))
                .orderIndex(action.orderIndex())
                .requiresApproval(action.requiresApproval())
                .build();
    }

    static ActionExecutionResult toContract(ActionExecutorService.ActionResult result) {
        if (result == null) {
            return ActionExecutionResult.failure("Action execution returned no result");
        }
        return new ActionExecutionResult(result.isSuccess(), result.getMessage(), result.getData());
    }
}
