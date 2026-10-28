package ai.elthoria.contracts.chat;

import java.util.List;

/**
 * Provider-neutral projection of the message content needed by a visible chat viewport.
 */
public record ViewportMessageResponse(
        List<MessageChunk> chunks,
        int charsBeforeViewport,
        int charsAfterViewport,
        int totalMessages,
        boolean hasMoreAbove,
        boolean hasMoreBelow
) {
    public ViewportMessageResponse {
        chunks = chunks == null ? List.of() : List.copyOf(chunks);
    }

    public record MessageChunk(
            Long messageId,
            String role,
            String content,
            int offsetInMessage,
            int messageFullLength,
            boolean messageStart,
            boolean messageEnd,
            String timestamp,
            int sequenceNumber
    ) {
    }
}
