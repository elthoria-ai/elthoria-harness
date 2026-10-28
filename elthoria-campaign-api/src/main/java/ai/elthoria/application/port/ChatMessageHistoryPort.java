package ai.elthoria.application.port;

import ai.elthoria.contracts.chat.ChatMessageSummary;
import ai.elthoria.contracts.chat.ChatMessagePage;

import java.util.List;
import java.util.Optional;

/**
 * Application boundary for chat history reads.
 */
public interface ChatMessageHistoryPort {

    List<ChatMessageSummary> messages(Long sessionId);

    ChatMessagePage paginated(Long sessionId, int page, int size);

    Optional<ChatMessageSummary> message(Long messageId);

    List<ChatMessageSummary> until(Long sessionId, Long messageId);

    long count(Long sessionId);

    Optional<ChatMessageSummary> latest(Long sessionId);

    Optional<ChatMessageSummary> latestAssistant(Long sessionId);
}
