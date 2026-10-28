package ai.elthoria.application.port;

import ai.elthoria.contracts.chat.ChatActionDefinition;
import ai.elthoria.contracts.chat.ChatMessageSummary;

import java.util.List;

/**
 * Application boundary for persisting chat messages.
 */
public interface ChatMessageWritePort {

    ChatMessageSummary user(Long sessionId, String content);

    ChatMessageSummary assistant(
            Long sessionId,
            String content,
            String rawResponse,
            String agentName,
            Integer tokenCount,
            Long latencyMs,
            List<ChatActionDefinition> actions);

    ChatMessageSummary system(Long sessionId, String content);
}
