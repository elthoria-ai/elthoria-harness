package ai.elthoria.repositories;

import ai.elthoria.models.items.Item;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {
    /**
     * Find first item by name (handles duplicates)
     */
    Optional<Item> findFirstByName(String name);

    /**
     * Check if item with name exists
     */
    boolean existsByName(String name);

    /**
     * @deprecated Use findFirstByName to handle duplicates safely
     */
    @Deprecated
    Optional<Item> findByName(String name);

    Optional<Item> findByNameAndDtype(String name, String dtype);

    /**
     * Optimized query to fetch all items with their bonuses in a single query.
     * This prevents N+1 queries when loading items for the equipment manager.
     */
    @Query("SELECT DISTINCT i FROM Item i LEFT JOIN FETCH i.bonuses")
    List<Item> findAllWithBonuses();

    // ========== Game-scoped queries ==========

    /**
     * Find all items for a specific game
     */
    @Query("SELECT i FROM Item i WHERE i.game.id = :gameId ORDER BY i.name")
    List<Item> findAllByGameId(@Param("gameId") Long gameId);

    /**
     * Find all items for a specific game with bonuses eagerly loaded
     */
    @Query("SELECT DISTINCT i FROM Item i LEFT JOIN FETCH i.bonuses WHERE i.game.id = :gameId ORDER BY i.name")
    List<Item> findAllByGameIdWithBonuses(@Param("gameId") Long gameId);

    /**
     * Find items by game with pagination and search
     */
    @Query(value = "SELECT i FROM Item i WHERE i.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(i.name) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(i) FROM Item i WHERE i.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(i.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Item> findAllByGameIdPaginated(@Param("gameId") Long gameId, @Param("search") String search, Pageable pageable);

    /**
     * Find item by name within a specific game
     */
    @Query("SELECT i FROM Item i WHERE i.game.id = :gameId AND i.name = :name")
    Optional<Item> findByNameAndGameId(@Param("name") String name, @Param("gameId") Long gameId);

    /**
     * Find item by name and dtype within a specific game
     */
    @Query("SELECT i FROM Item i WHERE i.game.id = :gameId AND i.name = :name AND TYPE(i) = :dtype")
    Optional<Item> findByNameAndDtypeAndGameId(@Param("name") String name, @Param("dtype") Class<? extends Item> dtype, @Param("gameId") Long gameId);

    /**
     * Count items in a game
     */
    @Query("SELECT COUNT(i) FROM Item i WHERE i.game.id = :gameId")
    long countByGameId(@Param("gameId") Long gameId);

    // ========== Global vs Game-scoped count queries ==========

    /**
     * Count items that are still game-scoped (have a game reference)
     */
    @Query("SELECT COUNT(i) FROM Item i WHERE i.game IS NOT NULL")
    long countByGameIsNotNull();

    /**
     * Count items that are global (no game reference)
     */
    @Query("SELECT COUNT(i) FROM Item i WHERE i.game IS NULL")
    long countByGameIsNull();

    /**
     * Find all global items (no game reference)
     */
    @Query("SELECT i FROM Item i WHERE i.game IS NULL ORDER BY i.name")
    List<Item> findAllGlobal();

    /**
     * Find global item by name
     */
    @Query("SELECT i FROM Item i WHERE i.game IS NULL AND i.name = :name")
    Optional<Item> findGlobalByName(@Param("name") String name);

    // ========== Combined Global + Game-specific queries ==========

    /**
     * Find all items available to a game: global (game IS NULL) + game-specific.
     * This is the main query for fetching mechanics that should be available across games.
     */
    @Query("SELECT DISTINCT i FROM Item i LEFT JOIN FETCH i.bonuses " +
           "WHERE i.game IS NULL OR i.game.id = :gameId " +
           "ORDER BY i.name")
    List<Item> findAllAvailableForGame(@Param("gameId") Long gameId);

    /**
     * Find all items available to a game with pagination
     */
    @Query(value = "SELECT i FROM Item i WHERE i.game IS NULL OR i.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(i.name) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(i) FROM Item i WHERE i.game IS NULL OR i.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(i.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Item> findAllAvailableForGamePaginated(@Param("gameId") Long gameId, @Param("search") String search, Pageable pageable);
}