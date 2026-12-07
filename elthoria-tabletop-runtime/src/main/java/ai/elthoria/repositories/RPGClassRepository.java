// File: src/main/java/org/campaignbuilder/repositories/RPGClassRepository.java

package ai.elthoria.repositories;

import ai.elthoria.models.RPGClass;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for RPGClass.
 */
public interface RPGClassRepository extends JpaRepository<RPGClass, Long> {

    /**
     * Find first RPGClass by name (handles duplicates)
     */
    Optional<RPGClass> findFirstByName(String name);

    /**
     * Check if class with name exists
     */
    boolean existsByName(String name);

    /**
     * Finds an RPGClass by its name.
     *
     * @param name The name of the RPG class.
     * @return An Optional containing the RPGClass if found, else empty.
     * @deprecated Use findFirstByName to handle duplicates safely
     */
    @Deprecated
    Optional<RPGClass> findByName(String name);

    // ========== Game-scoped queries ==========

    /**
     * Find all RPG classes for a specific game
     */
    @Query("SELECT c FROM RPGClass c WHERE c.game.id = :gameId ORDER BY c.name")
    List<RPGClass> findAllByGameId(@Param("gameId") Long gameId);

    /**
     * Find RPG classes by game with pagination and search
     */
    @Query(value = "SELECT c FROM RPGClass c WHERE c.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(c) FROM RPGClass c WHERE c.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<RPGClass> findAllByGameIdPaginated(@Param("gameId") Long gameId, @Param("search") String search, Pageable pageable);

    /**
     * Find RPG class by name within a specific game
     */
    @Query("SELECT c FROM RPGClass c WHERE c.game.id = :gameId AND c.name = :name")
    Optional<RPGClass> findByNameAndGameId(@Param("name") String name, @Param("gameId") Long gameId);

    /**
     * Count RPG classes in a game
     */
    @Query("SELECT COUNT(c) FROM RPGClass c WHERE c.game.id = :gameId")
    long countByGameId(@Param("gameId") Long gameId);

    // ========== Global vs Game-scoped count queries ==========

    /**
     * Count classes that are still game-scoped (have a game reference)
     */
    @Query("SELECT COUNT(c) FROM RPGClass c WHERE c.game IS NOT NULL")
    long countByGameIsNotNull();

    /**
     * Count classes that are global (no game reference)
     */
    @Query("SELECT COUNT(c) FROM RPGClass c WHERE c.game IS NULL")
    long countByGameIsNull();

    /**
     * Find all global classes (no game reference)
     */
    @Query("SELECT c FROM RPGClass c WHERE c.game IS NULL ORDER BY c.name")
    List<RPGClass> findAllGlobal();

    /**
     * Find global class by name
     */
    @Query("SELECT c FROM RPGClass c WHERE c.game IS NULL AND c.name = :name")
    Optional<RPGClass> findGlobalByName(@Param("name") String name);

    // ========== Combined Global + Game-specific queries ==========

    /**
     * Find all classes available to a game: global (game IS NULL) + game-specific.
     * This is the main query for fetching mechanics that should be available across games.
     */
    @Query("SELECT DISTINCT c FROM RPGClass c " +
           "WHERE c.game IS NULL OR c.game.id = :gameId " +
           "ORDER BY c.name")
    List<RPGClass> findAllAvailableForGame(@Param("gameId") Long gameId);

    /**
     * Find all classes available to a game with pagination
     */
    @Query(value = "SELECT c FROM RPGClass c WHERE c.game IS NULL OR c.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(c) FROM RPGClass c WHERE c.game IS NULL OR c.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<RPGClass> findAllAvailableForGamePaginated(@Param("gameId") Long gameId, @Param("search") String search, Pageable pageable);
}
