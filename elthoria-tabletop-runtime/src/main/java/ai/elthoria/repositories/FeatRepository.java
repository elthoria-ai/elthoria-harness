package ai.elthoria.repositories;

import ai.elthoria.models.Feat;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FeatRepository extends JpaRepository<Feat, Long> {
    /**
     * Find first feat by name (handles duplicates)
     */
    Optional<Feat> findFirstByName(String name);

    /**
     * Find first feat whose name contains the given string (case-insensitive)
     */
    Optional<Feat> findFirstByNameContainingIgnoreCase(String name);

    /**
     * Check if feat with name exists
     */
    boolean existsByName(String name);

    List<Feat> findByPrerequisiteFeatId(Long prerequisiteFeatId);
    List<Feat> findByPrerequisiteFeat(Feat prerequisiteFeat);

    // ========== Game-scoped queries ==========

    /**
     * Find all feats for a specific game
     */
    @Query("SELECT f FROM Feat f WHERE f.game.id = :gameId ORDER BY f.name")
    List<Feat> findAllByGameId(@Param("gameId") Long gameId);

    /**
     * Find feats by game with pagination and search
     */
    @Query(value = "SELECT f FROM Feat f WHERE f.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(f.name) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(f) FROM Feat f WHERE f.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(f.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Feat> findAllByGameIdPaginated(@Param("gameId") Long gameId, @Param("search") String search, Pageable pageable);

    /**
     * Find prerequisite feats within a specific game
     */
    @Query("SELECT f FROM Feat f WHERE f.game.id = :gameId AND f.prerequisiteFeat.id = :prerequisiteFeatId")
    List<Feat> findByPrerequisiteFeatIdAndGameId(@Param("prerequisiteFeatId") Long prerequisiteFeatId, @Param("gameId") Long gameId);

    /**
     * Find feat by name within a specific game
     */
    @Query("SELECT f FROM Feat f WHERE f.game.id = :gameId AND f.name = :name")
    Optional<Feat> findByNameAndGameId(@Param("name") String name, @Param("gameId") Long gameId);

    /**
     * Count feats in a game
     */
    @Query("SELECT COUNT(f) FROM Feat f WHERE f.game.id = :gameId")
    long countByGameId(@Param("gameId") Long gameId);

    // ========== Optimized queries with JOIN FETCH for performance ==========

    /**
     * Find all feats with bonuses eagerly loaded (avoids N+1 queries)
     */
    @Query("SELECT DISTINCT f FROM Feat f LEFT JOIN FETCH f.bonuses ORDER BY f.name")
    List<Feat> findAllWithBonuses();

    /**
     * Find feats by game with bonuses eagerly loaded
     */
    @Query("SELECT DISTINCT f FROM Feat f LEFT JOIN FETCH f.bonuses WHERE f.game.id = :gameId ORDER BY f.name")
    List<Feat> findAllByGameIdWithBonuses(@Param("gameId") Long gameId);

    /**
     * Find a single feat by ID with all relationships loaded
     */
    @Query("SELECT f FROM Feat f LEFT JOIN FETCH f.bonuses LEFT JOIN FETCH f.enablements WHERE f.id = :id")
    Optional<Feat> findByIdWithBonuses(@Param("id") Long id);

    // ========== Global vs Game-scoped count queries ==========

    /**
     * Count feats that are still game-scoped (have a game reference)
     */
    @Query("SELECT COUNT(f) FROM Feat f WHERE f.game IS NOT NULL")
    long countByGameIsNotNull();

    /**
     * Count feats that are global (no game reference)
     */
    @Query("SELECT COUNT(f) FROM Feat f WHERE f.game IS NULL")
    long countByGameIsNull();

    /**
     * Find all global feats (no game reference)
     */
    @Query("SELECT f FROM Feat f WHERE f.game IS NULL ORDER BY f.name")
    List<Feat> findAllGlobal();

    /**
     * Find global feat by name
     */
    @Query("SELECT f FROM Feat f WHERE f.game IS NULL AND f.name = :name")
    Optional<Feat> findGlobalByName(@Param("name") String name);

    // ========== Combined Global + Game-specific queries ==========

    /**
     * Find all feats available to a game: global (game IS NULL) + game-specific.
     * This is the main query for fetching mechanics that should be available across games.
     */
    @Query("SELECT DISTINCT f FROM Feat f LEFT JOIN FETCH f.bonuses " +
           "WHERE f.game IS NULL OR f.game.id = :gameId " +
           "ORDER BY f.name")
    List<Feat> findAllAvailableForGame(@Param("gameId") Long gameId);

    /**
     * Find all feats available to a game with pagination
     */
    @Query(value = "SELECT f FROM Feat f WHERE f.game IS NULL OR f.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(f.name) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(f) FROM Feat f WHERE f.game IS NULL OR f.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(f.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Feat> findAllAvailableForGamePaginated(@Param("gameId") Long gameId, @Param("search") String search, Pageable pageable);
}