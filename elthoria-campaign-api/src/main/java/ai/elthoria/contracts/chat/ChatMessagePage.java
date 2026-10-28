package ai.elthoria.contracts.chat;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Provider-neutral page of chat history entries.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChatMessagePage(
        List<ChatMessagePageEntry> messages,
        long totalMessages,
        int totalPages,
        int currentPage,
        int pageSize,
        boolean hasMore
) {
    public ChatMessagePage {
        messages = messages == null ? List.of() : List.copyOf(messages);
    }
}
