package ai.elthoria.repositories;

import ai.elthoria.models.CombatSessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for CombatSessionEntity operations.
 */
@Repository
public interface CombatSessionEntityRepository extends JpaRepository<CombatSessionEntity, Long> {

    /**
     * Find all entities for a session ordered by their position
     */
    List<CombatSessionEntity> findByCombatSessionIdOrderByOrderIndexAsc(Long sessionId);

    /**
     * Find entities for a session by player status
     */
    List<CombatSessionEntity> findByCombatSessionIdAndIsPlayerOrderByOrderIndexAsc(Long sessionId, Boolean isPlayer);

    /**
     * Delete all entities for a session
     */
    @Modifying
    @Query("DELETE FROM CombatSessionEntity e WHERE e.combatSession.id = :sessionId")
    void deleteBySessionId(@Param("sessionId") Long sessionId);

    /**
     * Find entities by character ID (for player tracking across sessions)
     */
    List<CombatSessionEntity> findByCharacterId(Long characterId);

    /**
     * Find entity by grid entity ID within a session
     */
    List<CombatSessionEntity> findByCombatSessionIdAndGridEntityId(Long sessionId, String gridEntityId);

    /**
     * Get max order index for a session (for adding new entities)
     */
    @Query("SELECT COALESCE(MAX(e.orderIndex), -1) FROM CombatSessionEntity e WHERE e.combatSession.id = :sessionId")
    Integer findMaxOrderIndexBySessionId(@Param("sessionId") Long sessionId);

    /**
     * Update order indices after removal
     */
    @Modifying
    @Query("UPDATE CombatSessionEntity e SET e.orderIndex = e.orderIndex - 1 WHERE e.combatSession.id = :sessionId AND e.orderIndex > :removedIndex")
    void decrementOrderIndicesAfter(@Param("sessionId") Long sessionId, @Param("removedIndex") Integer removedIndex);
}
