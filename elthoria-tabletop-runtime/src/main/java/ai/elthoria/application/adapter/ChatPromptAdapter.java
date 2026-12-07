package ai.elthoria.application.adapter;

import ai.elthoria.application.port.ChatPromptPort;
import ai.elthoria.services.agent.ChatSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Compatibility adapter that keeps persistence-backed prompt assembly behind
 * the reusable chat prompt port.
 */
@Service
@RequiredArgsConstructor
public class ChatPromptAdapter implements ChatPromptPort {

    private final ChatSessionService sessionService;

    @Override
    public String build(Long sessionId, String userMessage, String gameContext) {
        return sessionService.buildFullPrompt(sessionId, userMessage, gameContext);
    }

    @Override
    public String build(
            Long sessionId,
            String userMessage,
            String gameContext,
            List<String> overrideTemplateKeys) {
        return sessionService.buildFullPrompt(
                sessionId, userMessage, gameContext, overrideTemplateKeys);
    }
}
