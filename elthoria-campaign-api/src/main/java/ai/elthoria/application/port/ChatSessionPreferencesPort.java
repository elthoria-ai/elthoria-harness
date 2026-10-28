package ai.elthoria.application.port;

import java.util.List;

/**
 * Application boundary for mutable chat session preferences.
 */
public interface ChatSessionPreferencesPort {

    void updateTemplates(Long sessionId, List<String> templateKeys);

    void updateAgent(Long sessionId, String agentName);
}
