package ai.elthoria.repositories;

import ai.elthoria.models.Race;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RaceRepository extends JpaRepository<Race, Long> {
    /**
     * Find first race by name (handles duplicates)
     */
    Optional<Race> findFirstByName(String name);

    /**
     * Check if race with name exists
     */
    boolean existsByName(String name);

    /**
     * @deprecated Use findFirstByName to handle duplicates safely
     */
    @Deprecated
    Optional<Race> findByName(String name);

    @Query("SELECT r FROM Race r LEFT JOIN FETCH r.bonuses WHERE r.id = :id")
    Optional<Race> findByIdWithBonuses(@Param("id") Long id);

    // ========== Game-scoped queries ==========

    /**
     * Find all races for a specific game
     */
    @Query("SELECT r FROM Race r WHERE r.game.id = :gameId ORDER BY r.name")
    List<Race> findAllByGameId(@Param("gameId") Long gameId);

    /**
     * Find all races for a specific game with bonuses eagerly loaded
     */
    @Query("SELECT DISTINCT r FROM Race r LEFT JOIN FETCH r.bonuses WHERE r.game.id = :gameId ORDER BY r.name")
    List<Race> findAllByGameIdWithBonuses(@Param("gameId") Long gameId);

    /**
     * Find races by game with pagination and search
     */
    @Query(value = "SELECT r FROM Race r WHERE r.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(r.name) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(r) FROM Race r WHERE r.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(r.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Race> findAllByGameIdPaginated(@Param("gameId") Long gameId, @Param("search") String search, Pageable pageable);

    /**
     * Find race by name within a specific game
     */
    @Query("SELECT r FROM Race r WHERE r.game.id = :gameId AND r.name = :name")
    Optional<Race> findByNameAndGameId(@Param("name") String name, @Param("gameId") Long gameId);

    /**
     * Count races in a game
     */
    @Query("SELECT COUNT(r) FROM Race r WHERE r.game.id = :gameId")
    long countByGameId(@Param("gameId") Long gameId);

    // ========== Global vs Game-scoped count queries ==========

    /**
     * Count races that are still game-scoped (have a game reference)
     */
    @Query("SELECT COUNT(r) FROM Race r WHERE r.game IS NOT NULL")
    long countByGameIsNotNull();

    /**
     * Count races that are global (no game reference)
     */
    @Query("SELECT COUNT(r) FROM Race r WHERE r.game IS NULL")
    long countByGameIsNull();

    /**
     * Find all global races (no game reference)
     */
    @Query("SELECT r FROM Race r WHERE r.game IS NULL ORDER BY r.name")
    List<Race> findAllGlobal();

    /**
     * Find global race by name
     */
    @Query("SELECT r FROM Race r WHERE r.game IS NULL AND r.name = :name")
    Optional<Race> findGlobalByName(@Param("name") String name);

    // ========== Combined Global + Game-specific queries ==========

    /**
     * Find all races available to a game: global (game IS NULL) + game-specific.
     * This is the main query for fetching mechanics that should be available across games.
     */
    @Query("SELECT DISTINCT r FROM Race r LEFT JOIN FETCH r.bonuses " +
           "WHERE r.game IS NULL OR r.game.id = :gameId " +
           "ORDER BY r.name")
    List<Race> findAllAvailableForGame(@Param("gameId") Long gameId);

    /**
     * Find all races available to a game with pagination
     */
    @Query(value = "SELECT r FROM Race r WHERE r.game IS NULL OR r.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(r.name) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(r) FROM Race r WHERE r.game IS NULL OR r.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(r.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Race> findAllAvailableForGamePaginated(@Param("gameId") Long gameId, @Param("search") String search, Pageable pageable);
}
