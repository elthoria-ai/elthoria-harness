package ai.elthoria.services.agent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.controllers.dto.ViewportMessageRequest;
import ai.elthoria.controllers.dto.ViewportMessageResponse;
import ai.elthoria.controllers.dto.ViewportMessageResponse.MessageChunk;
import ai.elthoria.models.ChatMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Service for viewport-aware message loading.
 * Only loads exactly what fits in the user's visible area.
 *
 * Uses ChatSessionCacheService to avoid database hits on subsequent requests.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ViewportMessageService {

    private final ChatSessionCacheService cacheService;

    /**
     * Load messages that fit within the viewport, starting from the bottom (newest).
     *
     * @param request Viewport parameters
     * @return Response with chunks that fit in viewport
     */
    @Transactional(readOnly = true)
    public ViewportMessageResponse getViewportMessages(ViewportMessageRequest request) {
        Long sessionId = request.getSessionId();
        int viewportCapacity = request.getViewportCapacity();
        int charOffset = request.getCharOffset();

        // Get all messages for session from cache (or database on cache miss)
        // Messages are ordered by timestamp ASC (oldest first)
        List<ChatMessage> allMessages = cacheService.getMessagesForSession(sessionId);

        if (allMessages.isEmpty()) {
            return createEmptyResponse();
        }

        // Reverse to process from newest to oldest
        Collections.reverse(allMessages);

        // Calculate total character count and build message metadata
        List<MessageMeta> messageMetas = new ArrayList<>();
        int totalChars = 0;
        for (ChatMessage msg : allMessages) {
            int len = msg.getContent() != null ? msg.getContent().length() : 0;
            messageMetas.add(new MessageMeta(msg, totalChars, len));
            totalChars += len;
        }

        // Determine which portion of content to return based on offset
        int startChar = charOffset;
        int endChar = Math.min(charOffset + viewportCapacity, totalChars);

        // Build chunks that fall within the viewport
        List<MessageChunk> chunks = new ArrayList<>();
        int currentCharPos = 0;
        int sequenceNumber = 0;

        // Process from newest to oldest
        for (int i = 0; i < messageMetas.size(); i++) {
            MessageMeta meta = messageMetas.get(i);
            ChatMessage msg = meta.message;
            int msgStart = currentCharPos;
            int msgEnd = currentCharPos + meta.length;

            // Check if this message overlaps with viewport
            if (msgEnd > startChar && msgStart < endChar) {
                // Calculate which portion of this message is visible
                int visibleStart = Math.max(0, startChar - msgStart);
                int visibleEnd = Math.min(meta.length, endChar - msgStart);

                if (visibleEnd > visibleStart && msg.getContent() != null) {
                    String content = msg.getContent();
                    String visibleContent = content.substring(visibleStart, visibleEnd);

                    MessageChunk chunk = new MessageChunk();
                    chunk.setMessageId(msg.getId());
                    chunk.setRole(msg.getRole().name());
                    chunk.setContent(visibleContent);
                    chunk.setOffsetInMessage(visibleStart);
                    chunk.setMessageFullLength(meta.length);
                    chunk.setMessageStart(visibleStart == 0);
                    chunk.setMessageEnd(visibleEnd == meta.length);
                    chunk.setTimestamp(msg.getTimestamp() != null ? msg.getTimestamp().toString() : null);
                    chunk.setSequenceNumber(sequenceNumber++);

                    chunks.add(chunk);
                }
            }

            currentCharPos = msgEnd;

            // Stop if we've passed the viewport
            if (msgStart >= endChar) {
                break;
            }
        }

        // Reverse chunks so they're in display order (oldest visible first)
        Collections.reverse(chunks);

        // Build response
        // NOTE: In chat UI, "above" means older messages (scroll up), "below" means newer (scroll down)
        // Since we process newest-first with offset from newest:
        // - startChar > 0 means we skipped some newest messages → hasMoreBelow (newer content below)
        // - endChar < totalChars means there's older content we haven't shown → hasMoreAbove (older content above)
        ViewportMessageResponse response = new ViewportMessageResponse();
        response.setChunks(chunks);
        response.setCharsBeforeViewport(startChar);
        response.setCharsAfterViewport(Math.max(0, totalChars - endChar));
        response.setTotalMessages(allMessages.size());
        response.setHasMoreAbove(endChar < totalChars);  // Older messages above (scroll up to see)
        response.setHasMoreBelow(startChar > 0);         // Newer messages below (scroll down to see)

        log.debug("Viewport load: sessionId={}, capacity={}, offset={}, chunks={}, totalChars={}",
                sessionId, viewportCapacity, charOffset, chunks.size(), totalChars);

        return response;
    }

    /**
     * Get total character count for a session (for scroll calculations).
     * Uses cached messages to avoid database hit.
     */
    @Transactional(readOnly = true)
    public int getTotalCharacterCount(Long sessionId) {
        return cacheService.getTotalCharacterCount(sessionId);
    }

    private ViewportMessageResponse createEmptyResponse() {
        ViewportMessageResponse response = new ViewportMessageResponse();
        response.setChunks(new ArrayList<>());
        response.setCharsBeforeViewport(0);
        response.setCharsAfterViewport(0);
        response.setTotalMessages(0);
        response.setHasMoreAbove(false);
        response.setHasMoreBelow(false);
        return response;
    }

    /**
     * Helper class to track message metadata during processing.
     */
    private static class MessageMeta {
        final ChatMessage message;
        final int startOffset;
        final int length;

        MessageMeta(ChatMessage message, int startOffset, int length) {
            this.message = message;
            this.startOffset = startOffset;
            this.length = length;
        }
    }
}
