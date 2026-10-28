package ai.elthoria.contracts.chat;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Provider-neutral chat message projection for Play and Studio history views.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChatMessageSummary(
        Long id,
        Long sessionId,
        String role,
        String content,
        String rawResponse,
        LocalDateTime timestamp,
        Long agentId,
        String agentName,
        Set<ChatActionState> actions,
        Integer tokenCount,
        Long latencyMs,
        String contextSnapshot,
        boolean streaming
) {
    public ChatMessageSummary {
        actions = actions == null
                ? Set.of()
                : Set.copyOf(new LinkedHashSet<>(actions));
    }
}
