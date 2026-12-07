package ai.elthoria.repositories;

import ai.elthoria.models.SavedGrid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SavedGridRepository extends JpaRepository<SavedGrid, Long> {

    Optional<SavedGrid> findByGridId(String gridId);

    @org.springframework.data.jpa.repository.Lock(javax.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT g FROM SavedGrid g WHERE g.id = :id")
    Optional<SavedGrid> findByIdForBoardUpdate(@Param("id") Long id);

    @org.springframework.data.jpa.repository.Lock(javax.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT g FROM SavedGrid g WHERE g.gridId = :gridId")
    Optional<SavedGrid> findByGridIdForBoardUpdate(@Param("gridId") String gridId);

    List<SavedGrid> findByNameContainingIgnoreCase(String name);

    List<SavedGrid> findByCampaignIgnoreCase(String campaign);

    List<SavedGrid> findByGridType(String gridType);

    Page<SavedGrid> findAllByOrderByUpdatedAtDesc(Pageable pageable);

    @Query("SELECT g FROM SavedGrid g WHERE " +
           "LOWER(g.name) LIKE LOWER(CONCAT('%', :term, '%')) OR " +
           "LOWER(g.description) LIKE LOWER(CONCAT('%', :term, '%')) OR " +
           "LOWER(g.campaign) LIKE LOWER(CONCAT('%', :term, '%')) OR " +
           "LOWER(g.tags) LIKE LOWER(CONCAT('%', :term, '%'))")
    List<SavedGrid> searchByTerm(@Param("term") String term);

    @Query("SELECT g FROM SavedGrid g WHERE g.tags LIKE %:tag%")
    List<SavedGrid> findByTag(@Param("tag") String tag);

    List<SavedGrid> findTop10ByOrderByUpdatedAtDesc();

    // ========== Game-scoped queries ==========

    /**
     * Find all saved grids for a specific game
     */
    @Query("SELECT g FROM SavedGrid g WHERE g.game.id = :gameId ORDER BY g.updatedAt DESC")
    List<SavedGrid> findAllByGameId(@Param("gameId") Long gameId);

    /**
     * Find saved grids by game with pagination
     */
    @Query("SELECT g FROM SavedGrid g WHERE g.game.id = :gameId ORDER BY g.updatedAt DESC")
    Page<SavedGrid> findAllByGameIdPaginated(@Param("gameId") Long gameId, Pageable pageable);

    /**
     * Find saved grid by gridId within a specific game
     */
    @Query("SELECT g FROM SavedGrid g WHERE g.game.id = :gameId AND g.gridId = :gridId")
    Optional<SavedGrid> findByGridIdAndGameId(@Param("gridId") String gridId, @Param("gameId") Long gameId);

    /**
     * Search saved grids by term within a specific game
     */
    @Query("SELECT g FROM SavedGrid g WHERE g.game.id = :gameId AND (" +
           "LOWER(g.name) LIKE LOWER(CONCAT('%', :term, '%')) OR " +
           "LOWER(g.description) LIKE LOWER(CONCAT('%', :term, '%')) OR " +
           "LOWER(g.campaign) LIKE LOWER(CONCAT('%', :term, '%')) OR " +
           "LOWER(g.tags) LIKE LOWER(CONCAT('%', :term, '%')))")
    List<SavedGrid> searchByTermAndGameId(@Param("term") String term, @Param("gameId") Long gameId);

    /**
     * Find recent saved grids within a specific game
     */
    @Query("SELECT g FROM SavedGrid g WHERE g.game.id = :gameId ORDER BY g.updatedAt DESC")
    List<SavedGrid> findTop10ByGameIdOrderByUpdatedAtDesc(@Param("gameId") Long gameId, Pageable pageable);

    /**
     * Count saved grids in a game
     */
    @Query("SELECT COUNT(g) FROM SavedGrid g WHERE g.game.id = :gameId")
    long countByGameId(@Param("gameId") Long gameId);
}
