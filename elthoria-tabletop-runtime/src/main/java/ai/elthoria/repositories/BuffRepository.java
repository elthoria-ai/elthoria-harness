package ai.elthoria.repositories;

import ai.elthoria.models.Buff;
import ai.elthoria.models.BuffType;
import ai.elthoria.models.AbilityType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BuffRepository extends JpaRepository<Buff, Long> {
    /**
     * Find first buff by name (handles duplicates)
     */
    Optional<Buff> findFirstByName(String name);

    /**
     * Check if buff with name exists
     */
    boolean existsByName(String name);

    /**
     * @deprecated Use findFirstByName to handle duplicates safely
     */
    @Deprecated
    Optional<Buff> findByName(String name);

    List<Buff> findAll();
    List<Buff> findByEffects_DirectAbilityType(AbilityType abilityType);

    // ========== Game-scoped queries ==========

    /**
     * Find all buffs for a specific game
     */
    @Query("SELECT b FROM Buff b WHERE b.game.id = :gameId ORDER BY b.name")
    List<Buff> findAllByGameId(@Param("gameId") Long gameId);

    /**
     * Find buffs by game with pagination and search
     */
    @Query(value = "SELECT b FROM Buff b WHERE b.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(b) FROM Buff b WHERE b.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Buff> findAllByGameIdPaginated(@Param("gameId") Long gameId, @Param("search") String search, Pageable pageable);

    /**
     * Find buffs by ability type within a specific game
     */
    @Query("SELECT b FROM Buff b JOIN b.effects e WHERE b.game.id = :gameId AND e.directAbilityType = :abilityType")
    List<Buff> findByEffectsAbilityTypeAndGameId(@Param("abilityType") AbilityType abilityType, @Param("gameId") Long gameId);

    /**
     * Find buff by name within a specific game
     */
    @Query("SELECT b FROM Buff b WHERE b.game.id = :gameId AND b.name = :name")
    Optional<Buff> findByNameAndGameId(@Param("name") String name, @Param("gameId") Long gameId);

    /**
     * Count buffs in a game
     */
    @Query("SELECT COUNT(b) FROM Buff b WHERE b.game.id = :gameId")
    long countByGameId(@Param("gameId") Long gameId);

    // ========== Optimized queries with JOIN FETCH for performance ==========

    /**
     * Find all buff IDs ordered by name (first step of two-query approach to avoid HHH000104)
     */
    @Query("SELECT b.id FROM Buff b ORDER BY b.name")
    List<Long> findAllIdsOrderByName();

    /**
     * Find all buffs with effects eagerly loaded for the given IDs
     */
    @Query("SELECT DISTINCT b FROM Buff b LEFT JOIN FETCH b.effects WHERE b.id IN :ids ORDER BY b.name")
    List<Buff> findAllWithEffectsByIds(@Param("ids") List<Long> ids);

    /**
     * Find buff IDs by game ordered by name (first step of two-query approach)
     */
    @Query("SELECT b.id FROM Buff b WHERE b.game.id = :gameId ORDER BY b.name")
    List<Long> findAllIdsByGameId(@Param("gameId") Long gameId);

    /**
     * Find buffs by game with effects eagerly loaded for the given IDs
     */
    @Query("SELECT DISTINCT b FROM Buff b LEFT JOIN FETCH b.effects WHERE b.id IN :ids ORDER BY b.name")
    List<Buff> findAllByGameIdWithEffectsByIds(@Param("ids") List<Long> ids);

    /**
     * Find a single buff by ID with effects loaded
     */
    @Query("SELECT b FROM Buff b LEFT JOIN FETCH b.effects WHERE b.id = :id")
    Optional<Buff> findByIdWithEffects(@Param("id") Long id);

    /**
     * Find first buff by name with effects eagerly loaded
     */
    @Query("SELECT b FROM Buff b LEFT JOIN FETCH b.effects WHERE b.name = :name")
    Optional<Buff> findFirstByNameWithEffects(@Param("name") String name);

    // ========== BuffType filtering queries ==========

    /**
     * Find all buffs of a specific type
     */
    List<Buff> findByBuffType(BuffType buffType);

    /**
     * Find all buffs of a specific type within a game
     */
    @Query("SELECT b FROM Buff b WHERE b.game.id = :gameId AND b.buffType = :buffType ORDER BY b.name")
    List<Buff> findByGameIdAndBuffType(@Param("gameId") Long gameId, @Param("buffType") BuffType buffType);

    /**
     * Find all debuffs (negative effects) within a game
     */
    @Query("SELECT b FROM Buff b WHERE b.game.id = :gameId AND b.buffType IN ('DEBUFF', 'CONDITION', 'CURSE', 'DISEASE', 'POISON') ORDER BY b.name")
    List<Buff> findAllDebuffsByGameId(@Param("gameId") Long gameId);

    /**
     * Find debuffs by game with pagination and search
     */
    @Query(value = "SELECT b FROM Buff b WHERE b.game.id = :gameId " +
           "AND b.buffType IN ('DEBUFF', 'CONDITION', 'CURSE', 'DISEASE', 'POISON') " +
           "AND (:search IS NULL OR :search = '' OR LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(b) FROM Buff b WHERE b.game.id = :gameId " +
           "AND b.buffType IN ('DEBUFF', 'CONDITION', 'CURSE', 'DISEASE', 'POISON') " +
           "AND (:search IS NULL OR :search = '' OR LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Buff> findAllDebuffsByGameIdPaginated(@Param("gameId") Long gameId, @Param("search") String search, Pageable pageable);

    /**
     * Find all positive buffs within a game
     */
    @Query("SELECT b FROM Buff b WHERE b.game.id = :gameId AND b.buffType IN ('BUFF', 'SPELL_EFFECT') ORDER BY b.name")
    List<Buff> findAllBuffsByGameId(@Param("gameId") Long gameId);

    // ========== Global vs Game-scoped count queries ==========

    /**
     * Count buffs that are still game-scoped (have a game reference)
     */
    @Query("SELECT COUNT(b) FROM Buff b WHERE b.game IS NOT NULL")
    long countByGameIsNotNull();

    /**
     * Count buffs that are global (no game reference)
     */
    @Query("SELECT COUNT(b) FROM Buff b WHERE b.game IS NULL")
    long countByGameIsNull();

    /**
     * Find all global buffs (no game reference)
     */
    @Query("SELECT b FROM Buff b WHERE b.game IS NULL ORDER BY b.name")
    List<Buff> findAllGlobal();

    /**
     * Find global buff by name
     */
    @Query("SELECT b FROM Buff b WHERE b.game IS NULL AND b.name = :name")
    Optional<Buff> findGlobalByName(@Param("name") String name);

    // ========== Combined Global + Game-specific queries ==========

    /**
     * Find IDs of all buffs available to a game: global (game IS NULL) + game-specific.
     * First step of two-query approach to avoid HHH000104 in-memory pagination warning.
     */
    @Query("SELECT b.id FROM Buff b WHERE b.game IS NULL OR b.game.id = :gameId ORDER BY b.name")
    List<Long> findAllAvailableForGameIds(@Param("gameId") Long gameId);

    /**
     * Find all buffs with effects by IDs. Second step of two-query approach.
     */
    @Query("SELECT DISTINCT b FROM Buff b LEFT JOIN FETCH b.effects WHERE b.id IN :ids ORDER BY b.name")
    List<Buff> findAllAvailableForGameWithEffectsByIds(@Param("ids") List<Long> ids);

    /**
     * Find all buffs available to a game with pagination
     */
    @Query(value = "SELECT b FROM Buff b WHERE b.game IS NULL OR b.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(b) FROM Buff b WHERE b.game IS NULL OR b.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Buff> findAllAvailableForGamePaginated(@Param("gameId") Long gameId, @Param("search") String search, Pageable pageable);
}