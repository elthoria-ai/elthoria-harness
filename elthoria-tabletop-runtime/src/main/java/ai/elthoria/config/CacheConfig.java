package ai.elthoria.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * Configuration for Caffeine-based caching.
 *
 * Provides high-performance in-memory caching for:
 * - Chat session messages (reduces database load when loading archives)
 * - Session metadata
 * - Frequently accessed game data
 */
@Configuration
@EnableCaching
public class CacheConfig {

    /**
     * Cache names used throughout the application.
     */
    public static final String CHAT_MESSAGES_CACHE = "chatMessages";
    public static final String CHAT_SESSION_CACHE = "chatSessions";
    public static final String CHAT_VIEWPORT_CACHE = "chatViewport";
    public static final String COMBAT_SHEET_CACHE = "combatSheets";

    /**
     * Configure Caffeine cache with optimal settings for chat sessions.
     */
    @Bean
    public Caffeine<Object, Object> caffeineConfig() {
        return Caffeine.newBuilder()
                // Maximum number of cached entries (sessions/message sets)
                .maximumSize(500)
                // Expire entries 2 hours after last access (idle timeout)
                .expireAfterAccess(2, TimeUnit.HOURS)
                // Expire entries 24 hours after creation regardless of access
                .expireAfterWrite(24, TimeUnit.HOURS)
                // Record statistics for monitoring
                .recordStats();
    }

    /**
     * Create the cache manager with multiple caches for different purposes.
     */
    @Bean
    @Primary
    public CacheManager cacheManager(Caffeine<Object, Object> caffeine) {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager();
        cacheManager.setCaffeine(caffeine);

        // Register cache names
        cacheManager.setCacheNames(Arrays.asList(
                CHAT_MESSAGES_CACHE,
                CHAT_SESSION_CACHE,
                CHAT_VIEWPORT_CACHE
        ));

        return cacheManager;
    }

    /**
     * Short-TTL cache for combat sheets.
     * 10-second TTL ensures rapid repeated reads (pre-fetch + panel open)
     * hit the cache, while mutations are reflected quickly without explicit eviction.
     */
    @Bean("combatSheetCacheManager")
    public CacheManager combatSheetCacheManager() {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager();
        cacheManager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(200)
                .expireAfterWrite(30, TimeUnit.SECONDS)
                .recordStats());
        cacheManager.setCacheNames(Arrays.asList(COMBAT_SHEET_CACHE));
        return cacheManager;
    }
}
