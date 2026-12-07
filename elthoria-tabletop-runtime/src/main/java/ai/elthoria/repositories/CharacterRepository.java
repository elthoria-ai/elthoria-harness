package ai.elthoria.repositories;

import ai.elthoria.models.RPGCharacter;
import org.springframework.data.jpa.repository.Lock;
import javax.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CharacterRepository extends JpaRepository<RPGCharacter, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RPGCharacter> findOneByIdAndGameId(Long id, Long gameId);
    
    @Query("SELECT DISTINCT c FROM RPGCharacter c " +
           "LEFT JOIN c.characterClasses cc " +
           "LEFT JOIN cc.rpgClass rc " +
           "WHERE (:name IS NULL OR LOWER(c.name) LIKE LOWER(CONCAT('%', :name, '%'))) " +
           "AND (:className IS NULL OR LOWER(rc.name) = LOWER(:className)) " +
           "AND (:minLevel IS NULL) " +
           "AND (:maxLevel IS NULL)")
    Page<RPGCharacter> searchCharacters(
            @Param("name") String name,
            @Param("className") String className,
            @Param("minLevel") Integer minLevel,
            @Param("maxLevel") Integer maxLevel,
            Pageable pageable);
            
    @Query("SELECT c FROM RPGCharacter c WHERE c.name = :name")
    RPGCharacter findByName(@Param("name") String name);

    Optional<RPGCharacter> findById(Long id);

    Optional<RPGCharacter> findByIdAndGameId(Long id, Long gameId);

    /**
     * Fetch character with all associations eagerly loaded.
     * Uses DISTINCT to handle collection joins properly.
     */
    @Query("SELECT DISTINCT c FROM RPGCharacter c " +
           "LEFT JOIN FETCH c.statBlock sb " +
           "LEFT JOIN FETCH c.race r " +
           "LEFT JOIN FETCH c.inventory i " +
           "LEFT JOIN FETCH c.characterClasses cc " +
           "LEFT JOIN FETCH cc.rpgClass rc " +
           "LEFT JOIN FETCH c.characterBuffs cb " +
           "LEFT JOIN FETCH cb.buff b " +
           "LEFT JOIN FETCH c.characterFeats cf " +
           "LEFT JOIN FETCH cf.feat f " +
           "WHERE c.id = :id")
    Optional<RPGCharacter> findByIdWithAllAssociations(@Param("id") Long id);

    /**
     * Lightweight query returning only id and name for dropdown selectors.
     * Much faster than loading full entities.
     */
    @Query("SELECT c.id, c.name FROM RPGCharacter c ORDER BY c.name")
    List<Object[]> findAllIdAndName();

    /**
     * Lightweight query for character list view. Fetches only essential display data
     * (id, name, description, race, classes) without loading full nested objects.
     * Loads characterClasses and race eagerly to avoid N+1 but excludes heavy data.
     */
    @Query("SELECT DISTINCT c FROM RPGCharacter c " +
           "LEFT JOIN FETCH c.race r " +
           "LEFT JOIN FETCH c.characterClasses cc " +
           "LEFT JOIN FETCH cc.rpgClass rc " +
           "LEFT JOIN FETCH c.statBlock sb " +
           "LEFT JOIN FETCH c.profilePicture pp " +
           "ORDER BY c.name")
    List<RPGCharacter> findAllForListView();

    /**
     * Paginated lightweight query for character list view with search.
     */
    @Query(value = "SELECT DISTINCT c FROM RPGCharacter c " +
           "LEFT JOIN FETCH c.race r " +
           "LEFT JOIN FETCH c.characterClasses cc " +
           "LEFT JOIN FETCH cc.rpgClass rc " +
           "LEFT JOIN FETCH c.statBlock sb " +
           "LEFT JOIN FETCH c.profilePicture pp " +
           "WHERE (:search IS NULL OR :search = '' OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(c.description) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(DISTINCT c) FROM RPGCharacter c " +
           "LEFT JOIN c.characterClasses cc " +
           "LEFT JOIN cc.rpgClass rc " +
           "WHERE (:search IS NULL OR :search = '' OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(c.description) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<RPGCharacter> findAllForListViewPaginated(@Param("search") String search, Pageable pageable);

    // ========== Game-scoped queries ==========

    /**
     * Find all characters for a specific game
     */
    @Query("SELECT DISTINCT c FROM RPGCharacter c " +
           "LEFT JOIN FETCH c.race r " +
           "LEFT JOIN FETCH c.characterClasses cc " +
           "LEFT JOIN FETCH cc.rpgClass rc " +
           "LEFT JOIN FETCH c.statBlock sb " +
           "LEFT JOIN FETCH c.profilePicture pp " +
           "WHERE c.game.id = :gameId " +
           "ORDER BY c.name")
    List<RPGCharacter> findAllByGameId(@Param("gameId") Long gameId);

    /**
     * Find characters by game with pagination and search
     */
    @Query(value = "SELECT DISTINCT c FROM RPGCharacter c " +
           "LEFT JOIN FETCH c.race r " +
           "LEFT JOIN FETCH c.characterClasses cc " +
           "LEFT JOIN FETCH cc.rpgClass rc " +
           "LEFT JOIN FETCH c.statBlock sb " +
           "LEFT JOIN FETCH c.profilePicture pp " +
           "WHERE c.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(c.description) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(DISTINCT c) FROM RPGCharacter c " +
           "WHERE c.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(c.description) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<RPGCharacter> findAllByGameIdPaginated(@Param("gameId") Long gameId, @Param("search") String search, Pageable pageable);

    /**
     * Find character IDs and names for a specific game
     */
    @Query("SELECT c.id, c.name FROM RPGCharacter c WHERE c.game.id = :gameId ORDER BY c.name")
    List<Object[]> findAllIdAndNameByGameId(@Param("gameId") Long gameId);

    /**
     * Count characters in a game
     */
    @Query("SELECT COUNT(c) FROM RPGCharacter c WHERE c.game.id = :gameId")
    long countByGameId(@Param("gameId") Long gameId);

    /**
     * Fetch multiple characters with all associations eagerly loaded.
     * Used for batch combat sheet generation.
     */
    @Query("SELECT DISTINCT c FROM RPGCharacter c " +
           "LEFT JOIN FETCH c.statBlock sb " +
           "LEFT JOIN FETCH c.race r " +
           "LEFT JOIN FETCH c.inventory i " +
           "LEFT JOIN FETCH c.characterClasses cc " +
           "LEFT JOIN FETCH cc.rpgClass rc " +
           "LEFT JOIN FETCH c.characterBuffs cb " +
           "LEFT JOIN FETCH cb.buff b " +
           "LEFT JOIN FETCH c.characterFeats cf " +
           "LEFT JOIN FETCH cf.feat f " +
           "WHERE c.id IN :ids")
    List<RPGCharacter> findAllByIdInWithAllAssociations(@Param("ids") List<Long> ids);

    /**
     * Fetch all characters for a game with all associations eagerly loaded.
     * Used for batch combat sheet generation for a game's party.
     */
    @Query("SELECT DISTINCT c FROM RPGCharacter c " +
           "LEFT JOIN FETCH c.statBlock sb " +
           "LEFT JOIN FETCH c.race r " +
           "LEFT JOIN FETCH c.inventory i " +
           "LEFT JOIN FETCH c.characterClasses cc " +
           "LEFT JOIN FETCH cc.rpgClass rc " +
           "LEFT JOIN FETCH c.characterBuffs cb " +
           "LEFT JOIN FETCH cb.buff b " +
           "LEFT JOIN FETCH c.characterFeats cf " +
           "LEFT JOIN FETCH cf.feat f " +
           "WHERE c.game.id = :gameId")
    List<RPGCharacter> findAllByGameIdWithAllAssociations(@Param("gameId") Long gameId);
}