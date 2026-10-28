package ai.elthoria.application.port;

import ai.elthoria.contracts.chat.ActionExecutionResult;
import ai.elthoria.contracts.chat.ChatActionDefinition;

import java.util.Optional;

/**
 * Application boundary for executing structured chat actions.
 */
public interface ActionExecutionPort {

    ActionExecutionResult execute(ChatActionDefinition action, Long gridId, Long campaignId);

    Optional<ActionExecutionResult> executePersisted(Long actionId, Long gridId, Long campaignId);
}
