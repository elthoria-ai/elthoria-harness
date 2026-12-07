package ai.elthoria.services;

import ai.elthoria.config.CacheConfig;
import org.springframework.cache.CacheManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/** Keep cached combat projections behind the transaction that changes their inputs. */
public final class CombatSheetCacheInvalidation {
    private CombatSheetCacheInvalidation() {}

    public static void afterCommit(CacheManager manager, Collection<Long> characterIds) {
        if (manager == null) return;
        Set<Long> ids = characterIds.stream().filter(id -> id != null && id > 0).collect(Collectors.toSet());
        if (ids.isEmpty()) return;
        Runnable invalidate = () -> {
            var cache = manager.getCache(CacheConfig.COMBAT_SHEET_CACHE);
            if (cache != null) ids.forEach(cache::evict);
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { invalidate.run(); }
            });
        } else {
            invalidate.run(); // Also support direct, non-Spring hosts/tests without pretending a commit occurred.
        }
    }
}
