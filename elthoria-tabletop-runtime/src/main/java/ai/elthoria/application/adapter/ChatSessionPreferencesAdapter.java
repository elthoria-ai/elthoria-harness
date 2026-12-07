package ai.elthoria.application.adapter;

import ai.elthoria.application.port.ChatSessionPreferencesPort;
import ai.elthoria.services.agent.ChatSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Compatibility adapter for chat session template and agent preferences.
 */
@Service
@RequiredArgsConstructor
public class ChatSessionPreferencesAdapter implements ChatSessionPreferencesPort {

    private final ChatSessionService sessionService;

    @Override
    public void updateTemplates(Long sessionId, List<String> templateKeys) {
        sessionService.updateSessionTemplates(sessionId, templateKeys);
    }

    @Override
    public void updateAgent(Long sessionId, String agentName) {
        sessionService.updateSessionAgent(sessionId, agentName);
    }
}
