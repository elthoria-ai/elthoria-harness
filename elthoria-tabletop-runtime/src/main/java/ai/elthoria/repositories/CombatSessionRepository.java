package ai.elthoria.repositories;

import ai.elthoria.models.CombatSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for CombatSession entity operations.
 */
@Repository
public interface CombatSessionRepository extends JpaRepository<CombatSession, Long> {

    /**
     * Find all sessions ordered by last updated date (most recent first)
     */
    List<CombatSession> findAllByOrderByUpdatedAtDesc();

    /**
     * Find all active sessions
     */
    List<CombatSession> findByIsActiveTrueOrderByUpdatedAtDesc();

    /**
     * Find sessions by game ID
     */
    List<CombatSession> findByGameIdOrderByUpdatedAtDesc(Long gameId);

    /**
     * Find active sessions by game ID
     */
    List<CombatSession> findByGameIdAndIsActiveTrueOrderByUpdatedAtDesc(Long gameId);

    /**
     * Find session by name
     */
    Optional<CombatSession> findByName(String name);

    /**
     * Search sessions by name containing (case insensitive)
     */
    List<CombatSession> findByNameContainingIgnoreCaseOrderByUpdatedAtDesc(String name);

    /**
     * Find the most recently updated active session
     */
    Optional<CombatSession> findFirstByIsActiveTrueOrderByUpdatedAtDesc();

    /**
     * Find the most recently updated active session for a game
     */
    Optional<CombatSession> findFirstByGameIdAndIsActiveTrueOrderByUpdatedAtDesc(Long gameId);

    /**
     * Count entities in a session
     */
    @Query("SELECT COUNT(e) FROM CombatSessionEntity e WHERE e.combatSession.id = :sessionId")
    long countEntitiesBySessionId(@Param("sessionId") Long sessionId);

    /**
     * Fetch session with entities eagerly loaded
     */
    @Query("SELECT s FROM CombatSession s LEFT JOIN FETCH s.entities WHERE s.id = :id")
    Optional<CombatSession> findByIdWithEntities(@Param("id") Long id);
}
