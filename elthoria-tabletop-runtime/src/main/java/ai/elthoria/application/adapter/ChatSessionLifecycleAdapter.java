package ai.elthoria.application.adapter;

import ai.elthoria.application.port.ChatSessionLifecyclePort;
import ai.elthoria.contracts.chat.ChatSessionSummary;
import ai.elthoria.models.ChatFolder;
import ai.elthoria.models.ChatSession;
import ai.elthoria.services.agent.ChatSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;

/**
 * Compatibility adapter that maps chat session persistence into the reusable
 * session lifecycle port.
 */
@Service
@RequiredArgsConstructor
public class ChatSessionLifecycleAdapter implements ChatSessionLifecyclePort {

    private final ChatSessionService sessionService;

    @Override
    public ChatSessionSummary create(String sessionName) {
        return toContract(sessionService.createSession(sessionName));
    }

    @Override
    public Optional<ChatSessionSummary> get(Long sessionId) {
        return sessionService.getSession(sessionId).map(ChatSessionLifecycleAdapter::toContract);
    }

    @Override
    public List<ChatSessionSummary> recent() {
        return sessionService.getRecentSessions().stream()
                .map(ChatSessionLifecycleAdapter::toContract)
                .toList();
    }

    @Override
    public void delete(Long sessionId) {
        sessionService.deleteSession(sessionId);
    }

    @Override
    public void archive(Long sessionId) {
        sessionService.archiveSession(sessionId);
    }

    @Override
    public ChatSessionSummary rename(Long sessionId, String newName) {
        return toContract(sessionService.renameSession(sessionId, newName));
    }

    static ChatSessionSummary toContract(ChatSession session) {
        ChatFolder folder = session.getFolder();
        return new ChatSessionSummary(
                session.getId(),
                session.getSessionName(),
                session.getCreatedAt(),
                session.getUpdatedAt(),
                session.getActiveAgent() == null ? null : session.getActiveAgent().getId(),
                session.getActiveAgent() == null ? null : session.getActiveAgent().getName(),
                folder == null ? null : folder.getId(),
                folder == null ? null : folder.getName(),
                folder == null ? null : folder.getFullPath(),
                session.getActiveTemplateKeys() == null
                        ? new LinkedHashSet<>()
                        : new LinkedHashSet<>(session.getActiveTemplateKeys()),
                session.getSessionContext(),
                session.getSystemPrompt(),
                session.isArchived(),
                session.getTotalTokens(),
                session.getMessageCount());
    }
}
