package ai.elthoria.repositories;

import ai.elthoria.models.ChatSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ChatSessionRepository extends JpaRepository<ChatSession, Long> {

    List<ChatSession> findByArchivedFalseOrderByUpdatedAtDesc();

    @Query("SELECT s FROM ChatSession s WHERE s.createdAt > :since ORDER BY s.createdAt DESC")
    List<ChatSession> findRecentSessions(@Param("since") LocalDateTime since);

    // ========== Game-scoped queries ==========

    /**
     * Find all chat sessions for a specific game
     */
    @Query("SELECT s FROM ChatSession s WHERE s.game.id = :gameId ORDER BY s.updatedAt DESC")
    List<ChatSession> findAllByGameId(@Param("gameId") Long gameId);

    /**
     * Find non-archived chat sessions for a specific game
     */
    @Query("SELECT s FROM ChatSession s WHERE s.game.id = :gameId AND s.archived = false ORDER BY s.updatedAt DESC")
    List<ChatSession> findByArchivedFalseAndGameIdOrderByUpdatedAtDesc(@Param("gameId") Long gameId);

    /**
     * Find chat sessions by game with pagination
     */
    @Query("SELECT s FROM ChatSession s WHERE s.game.id = :gameId ORDER BY s.updatedAt DESC")
    Page<ChatSession> findAllByGameIdPaginated(@Param("gameId") Long gameId, Pageable pageable);

    /**
     * Find recent chat sessions for a specific game
     */
    @Query("SELECT s FROM ChatSession s WHERE s.game.id = :gameId AND s.createdAt > :since ORDER BY s.createdAt DESC")
    List<ChatSession> findRecentSessionsByGameId(@Param("since") LocalDateTime since, @Param("gameId") Long gameId);

    /**
     * Count chat sessions in a game
     */
    @Query("SELECT COUNT(s) FROM ChatSession s WHERE s.game.id = :gameId")
    long countByGameId(@Param("gameId") Long gameId);
}
