package ai.elthoria.controllers.dto;

import lombok.Data;
import java.util.List;

/**
 * Response containing exactly what fits in the viewport.
 * Messages are returned in display order (oldest to newest within viewport).
 */
@Data
public class ViewportMessageResponse {

    /**
     * Message chunks that fit in the viewport.
     * Each chunk belongs to a specific message and maintains message boundaries.
     */
    private List<MessageChunk> chunks;

    /**
     * Total characters available before current viewport (for scroll up).
     */
    private int charsBeforeViewport;

    /**
     * Total characters available after current viewport (for scroll down).
     * Usually 0 unless user scrolled up.
     */
    private int charsAfterViewport;

    /**
     * Total message count in session.
     */
    private int totalMessages;

    /**
     * Whether there's more content above (user can scroll up).
     */
    private boolean hasMoreAbove;

    /**
     * Whether there's more content below (user can scroll down).
     */
    private boolean hasMoreBelow;

    /**
     * A chunk of content from a single message.
     * Multiple chunks can belong to the same message if it's large.
     */
    @Data
    public static class MessageChunk {
        /**
         * Message ID this chunk belongs to.
         */
        private Long messageId;

        /**
         * Role of the message (USER, ASSISTANT, SYSTEM).
         */
        private String role;

        /**
         * The actual text content for this chunk.
         */
        private String content;

        /**
         * Character offset within the original message.
         * 0 = start of message.
         */
        private int offsetInMessage;

        /**
         * Total length of the full message.
         */
        private int messageFullLength;

        /**
         * Whether this is the first chunk of the message.
         */
        private boolean isMessageStart;

        /**
         * Whether this is the last chunk of the message.
         */
        private boolean isMessageEnd;

        /**
         * Timestamp of the message.
         */
        private String timestamp;

        /**
         * Sequence number for ordering (0 = newest message's last chunk).
         */
        private int sequenceNumber;
    }
}
