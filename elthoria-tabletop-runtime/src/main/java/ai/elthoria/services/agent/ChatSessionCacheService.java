package ai.elthoria.services.agent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.config.CacheConfig;
import ai.elthoria.models.ChatMessage;
import ai.elthoria.repositories.ChatMessageRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Caching layer for chat session messages.
 *
 * Uses Caffeine cache to reduce database load when loading chat archives.
 * Messages are cached per session and automatically evicted after 2 hours of inactivity
 * or 24 hours after creation.
 *
 * Cache behavior:
 * - First request for a session loads all messages from database
 * - Subsequent requests serve from cache (no database hit)
 * - Cache is evicted when:
 *   - A new message is added to the session
 *   - Messages are cleared from the session
 *   - Cache TTL expires (2 hours idle or 24 hours max)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatSessionCacheService {

    private final ChatMessageRepository messageRepository;

    /**
     * Get all messages for a session, using cache if available.
     * Messages are returned in ascending timestamp order (oldest first).
     *
     * @param sessionId The session ID
     * @return List of chat messages for the session
     */
    @Cacheable(value = CacheConfig.CHAT_MESSAGES_CACHE, key = "#sessionId")
    @Transactional(readOnly = true)
    public List<ChatMessage> getMessagesForSession(Long sessionId) {
        log.debug("Cache miss - loading messages from database for session: {}", sessionId);
        List<ChatMessage> messages = messageRepository.findBySessionIdOrderByTimestampAsc(sessionId);
        log.debug("Loaded {} messages for session {} from database", messages.size(), sessionId);
        return messages;
    }

    /**
     * Get message count for a session.
     * This does NOT use cache since it's a lightweight query.
     *
     * @param sessionId The session ID
     * @return Count of messages in the session
     */
    @Transactional(readOnly = true)
    public long getMessageCount(Long sessionId) {
        return messageRepository.countBySessionId(sessionId);
    }

    /**
     * Get total character count for a session.
     * Uses cached messages if available.
     *
     * @param sessionId The session ID
     * @return Total character count across all messages
     */
    public int getTotalCharacterCount(Long sessionId) {
        List<ChatMessage> messages = getMessagesForSession(sessionId);
        return messages.stream()
                .mapToInt(m -> m.getContent() != null ? m.getContent().length() : 0)
                .sum();
    }

    /**
     * Evict the cache for a session.
     * Call this when messages are added, deleted, or modified.
     *
     * @param sessionId The session ID to evict from cache
     */
    @CacheEvict(value = CacheConfig.CHAT_MESSAGES_CACHE, key = "#sessionId")
    public void evictSessionCache(Long sessionId) {
        log.debug("Evicting cache for session: {}", sessionId);
    }

    /**
     * Evict all cached sessions.
     * Use sparingly - only for administrative purposes.
     */
    @CacheEvict(value = CacheConfig.CHAT_MESSAGES_CACHE, allEntries = true)
    public void evictAllSessionCaches() {
        log.info("Evicting all session caches");
    }

    /**
     * Get a subset of messages for viewport display.
     * Uses cached messages to avoid database hit.
     *
     * @param sessionId The session ID
     * @param limit Maximum number of messages to return
     * @return Most recent N messages (in ascending timestamp order)
     */
    public List<ChatMessage> getRecentMessages(Long sessionId, int limit) {
        List<ChatMessage> allMessages = getMessagesForSession(sessionId);
        if (allMessages.size() <= limit) {
            return allMessages;
        }
        // Return the last N messages (most recent)
        return allMessages.subList(allMessages.size() - limit, allMessages.size());
    }

    /**
     * Get messages with pagination using cached data.
     * More efficient than database pagination for subsequent requests.
     *
     * @param sessionId The session ID
     * @param page Page number (0-indexed)
     * @param pageSize Number of messages per page
     * @return Page of messages (newest first within page, pages ordered newest first)
     */
    public List<ChatMessage> getMessagesPaginated(Long sessionId, int page, int pageSize) {
        List<ChatMessage> allMessages = getMessagesForSession(sessionId);

        // Calculate indices for pagination (from end of list for newest-first)
        int totalMessages = allMessages.size();
        int startFromEnd = page * pageSize;
        int endFromEnd = Math.min(startFromEnd + pageSize, totalMessages);

        if (startFromEnd >= totalMessages) {
            return List.of();
        }

        // Convert to actual indices (newest messages are at end of list)
        int startIdx = Math.max(0, totalMessages - endFromEnd);
        int endIdx = totalMessages - startFromEnd;

        return allMessages.subList(startIdx, endIdx);
    }
}
