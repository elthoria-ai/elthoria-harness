// FILE: java/org/campaignbuilder/repositories/NoteRepository.java
package ai.elthoria.repositories;

import ai.elthoria.models.Note;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NoteRepository extends JpaRepository<Note, Long> {

    /**
     * Finds all notes associated with a specific entity type and ID.
     *
     * @param entityType The type of the entity (e.g., "RPGCharacter", "Location").
     * @param entityId   The ID of the entity.
     * @return A list of notes for the specified entity.
     */
    List<Note> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, Long entityId);

    /**
     * Deletes all notes associated with a specific entity type and ID.
     * Useful when deleting the parent entity.
     *
     * @param entityType The type of the entity.
     * @param entityId   The ID of the entity.
     */
    void deleteByEntityTypeAndEntityId(String entityType, Long entityId);

    // ========== Game-scoped queries ==========

    /**
     * Find all notes for a specific game
     */
    @Query("SELECT n FROM Note n WHERE n.game.id = :gameId ORDER BY n.createdAt DESC")
    List<Note> findAllByGameId(@Param("gameId") Long gameId);

    /**
     * Find notes by entity type and ID within a specific game
     */
    @Query("SELECT n FROM Note n WHERE n.game.id = :gameId AND n.entityType = :entityType AND n.entityId = :entityId ORDER BY n.createdAt DESC")
    List<Note> findByEntityTypeAndEntityIdAndGameId(@Param("entityType") String entityType, @Param("entityId") Long entityId, @Param("gameId") Long gameId);

    /**
     * Find notes by game with pagination and search
     */
    @Query(value = "SELECT n FROM Note n WHERE n.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(n.content) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(n) FROM Note n WHERE n.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(n.content) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Note> findAllByGameIdPaginated(@Param("gameId") Long gameId, @Param("search") String search, Pageable pageable);

    /**
     * Delete all notes for an entity within a specific game
     */
    @Query("DELETE FROM Note n WHERE n.game.id = :gameId AND n.entityType = :entityType AND n.entityId = :entityId")
    void deleteByEntityTypeAndEntityIdAndGameId(@Param("entityType") String entityType, @Param("entityId") Long entityId, @Param("gameId") Long gameId);

    /**
     * Count notes in a game
     */
    @Query("SELECT COUNT(n) FROM Note n WHERE n.game.id = :gameId")
    long countByGameId(@Param("gameId") Long gameId);
}