package ai.elthoria.repositories;

import ai.elthoria.models.Spell;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SpellRepository extends JpaRepository<Spell, Long> {
    /**
     * Find first spell by name (handles duplicates)
     */
    Optional<Spell> findFirstByName(String name);

    /**
     * Check if spell with name exists
     */
    boolean existsByName(String name);

    /**
     * Fetches all spells with their lazy-loaded relationships eagerly loaded.
     * This is critical for export operations where the Hibernate session may close
     * before serialization, causing LazyInitializationException or empty collections.
     *
     * Uses LEFT JOIN FETCH to ensure spells without related entities are still returned.
     * Multiple queries are used because Hibernate cannot do multiple bag fetches in one query.
     */
    @Query("SELECT DISTINCT s FROM Spell s " +
           "LEFT JOIN FETCH s.components " +
           "LEFT JOIN FETCH s.spellLevels sl " +
           "LEFT JOIN FETCH sl.rpgClass")
    List<Spell> findAllWithComponentsAndLevels();

    /**
     * Fetches all spells with effects and save requirements eagerly loaded.
     */
    @Query("SELECT DISTINCT s FROM Spell s " +
           "LEFT JOIN FETCH s.effects " +
           "LEFT JOIN FETCH s.saveRequirements")
    List<Spell> findAllWithEffectsAndSaveRequirements();

    /**
     * Fetches all spells with bonuses eagerly loaded.
     */
    @Query("SELECT DISTINCT s FROM Spell s " +
           "LEFT JOIN FETCH s.bonuses")
    List<Spell> findAllWithBonuses();

    // ========== Game-scoped queries ==========

    /**
     * Find all spells for a specific game
     */
    @Query("SELECT s FROM Spell s WHERE s.game.id = :gameId ORDER BY s.name")
    List<Spell> findAllByGameId(@Param("gameId") Long gameId);

    /**
     * Find spells by game with pagination and search
     */
    @Query(value = "SELECT s FROM Spell s WHERE s.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(s) FROM Spell s WHERE s.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Spell> findAllByGameIdPaginated(@Param("gameId") Long gameId, @Param("search") String search, Pageable pageable);

    /**
     * Find all spells for a game with components and levels eagerly loaded
     */
    @Query("SELECT DISTINCT s FROM Spell s " +
           "LEFT JOIN FETCH s.components " +
           "LEFT JOIN FETCH s.spellLevels sl " +
           "LEFT JOIN FETCH sl.rpgClass " +
           "WHERE s.game.id = :gameId")
    List<Spell> findAllByGameIdWithComponentsAndLevels(@Param("gameId") Long gameId);

    /**
     * Find spell by name within a specific game
     */
    @Query("SELECT s FROM Spell s WHERE s.game.id = :gameId AND s.name = :name")
    Optional<Spell> findByNameAndGameId(@Param("name") String name, @Param("gameId") Long gameId);

    /**
     * Count spells in a game
     */
    @Query("SELECT COUNT(s) FROM Spell s WHERE s.game.id = :gameId")
    long countByGameId(@Param("gameId") Long gameId);

    // ========== Global vs Game-scoped count queries ==========

    /**
     * Count spells that are still game-scoped (have a game reference)
     */
    @Query("SELECT COUNT(s) FROM Spell s WHERE s.game IS NOT NULL")
    long countByGameIsNotNull();

    /**
     * Count spells that are global (no game reference)
     */
    @Query("SELECT COUNT(s) FROM Spell s WHERE s.game IS NULL")
    long countByGameIsNull();

    /**
     * Find all global spells (no game reference)
     */
    @Query("SELECT s FROM Spell s WHERE s.game IS NULL ORDER BY s.name")
    List<Spell> findAllGlobal();

    /**
     * Find global spell by name
     */
    @Query("SELECT s FROM Spell s WHERE s.game IS NULL AND s.name = :name")
    Optional<Spell> findGlobalByName(@Param("name") String name);

    // ========== Optimized queries with JOIN FETCH for performance ==========

    /**
     * Find a single spell by ID with components and levels loaded
     */
    @Query("SELECT s FROM Spell s " +
           "LEFT JOIN FETCH s.components " +
           "LEFT JOIN FETCH s.spellLevels sl " +
           "LEFT JOIN FETCH sl.rpgClass " +
           "LEFT JOIN FETCH s.rpgClass " +
           "WHERE s.id = :id")
    Optional<Spell> findByIdWithComponentsAndLevels(@Param("id") Long id);

    /**
     * Find all spells for a game with basic fields only (for list views)
     * Uses pagination for performance
     */
    @Query(value = "SELECT s FROM Spell s WHERE s.game.id = :gameId ORDER BY s.name",
           countQuery = "SELECT COUNT(s) FROM Spell s WHERE s.game.id = :gameId")
    Page<Spell> findAllByGameIdPaginatedBasic(@Param("gameId") Long gameId, Pageable pageable);

    /**
     * Find all spells with basic JOIN FETCH for list display (avoids N+1)
     */
    @Query("SELECT DISTINCT s FROM Spell s " +
           "LEFT JOIN FETCH s.spellLevels sl " +
           "LEFT JOIN FETCH sl.rpgClass " +
           "WHERE s.game.id = :gameId " +
           "ORDER BY s.name")
    List<Spell> findAllByGameIdWithLevels(@Param("gameId") Long gameId);

    // ========== Combined Global + Game-specific queries ==========

    /**
     * Find all spells available to a game: global (game IS NULL) + game-specific.
     * This is the main query for fetching mechanics that should be available across games.
     */
    @Query("SELECT DISTINCT s FROM Spell s " +
           "LEFT JOIN FETCH s.spellLevels sl " +
           "LEFT JOIN FETCH sl.rpgClass " +
           "WHERE s.game IS NULL OR s.game.id = :gameId " +
           "ORDER BY s.name")
    List<Spell> findAllAvailableForGame(@Param("gameId") Long gameId);

    /**
     * Find all spells available to a game with pagination
     */
    @Query(value = "SELECT s FROM Spell s WHERE s.game IS NULL OR s.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(s) FROM Spell s WHERE s.game IS NULL OR s.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Spell> findAllAvailableForGamePaginated(@Param("gameId") Long gameId, @Param("search") String search, Pageable pageable);
}