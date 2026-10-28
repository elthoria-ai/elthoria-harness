package ai.elthoria.contracts.chat;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Provider-neutral session projection used by Play and other chat clients.
 *
 * <p>Message history is intentionally excluded so session lists stay light and
 * callers do not couple to persistence entities.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChatSessionSummary(
        Long id,
        String sessionName,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Long activeAgentId,
        String activeAgentName,
        Long folderId,
        String folderName,
        String folderPath,
        Set<String> activeTemplateKeys,
        String sessionContext,
        String systemPrompt,
        boolean archived,
        int totalTokens,
        int messageCount
) {
    public ChatSessionSummary {
        activeTemplateKeys = activeTemplateKeys == null
                ? Set.of()
                : Set.copyOf(new LinkedHashSet<>(activeTemplateKeys));
    }
}
