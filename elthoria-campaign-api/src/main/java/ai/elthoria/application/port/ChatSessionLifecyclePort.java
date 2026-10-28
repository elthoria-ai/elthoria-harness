package ai.elthoria.application.port;

import ai.elthoria.contracts.chat.ChatSessionSummary;

import java.util.List;
import java.util.Optional;

/**
 * Application boundary for chat session lifecycle operations.
 */
public interface ChatSessionLifecyclePort {

    ChatSessionSummary create(String sessionName);

    Optional<ChatSessionSummary> get(Long sessionId);

    List<ChatSessionSummary> recent();

    void delete(Long sessionId);

    void archive(Long sessionId);

    ChatSessionSummary rename(Long sessionId, String newName);
}
