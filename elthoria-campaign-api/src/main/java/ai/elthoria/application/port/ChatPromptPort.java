package ai.elthoria.application.port;

import java.util.List;

/**
 * Application boundary for assembling a chat session's system prompt, context,
 * history, and current user message.
 */
public interface ChatPromptPort {

    String build(
            Long sessionId,
            String userMessage,
            String gameContext);

    String build(
            Long sessionId,
            String userMessage,
            String gameContext,
            List<String> overrideTemplateKeys);
}
