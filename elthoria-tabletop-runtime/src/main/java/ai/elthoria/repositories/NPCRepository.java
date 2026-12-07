package ai.elthoria.repositories;

import ai.elthoria.models.npc.NPC;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NPCRepository extends JpaRepository<NPC, Long> {
    /**
     * Find first NPC by exact name match (case-sensitive).
     * Use this when duplicates may exist and you only need one result.
     */
    Optional<NPC> findFirstByName(String name);

    /**
     * Find all NPCs by exact name match (case-sensitive).
     * Use this when you need to handle duplicate names explicitly.
     */
    List<NPC> findAllByName(String name);

    /**
     * Find all NPCs whose name matches ignoring case. Used when resolving a combatant
     * name typed at the table back to the bestiary — callers must decide what to do
     * when more than one NPC answers to the name.
     */
    List<NPC> findAllByNameIgnoreCase(String name);

    /**
     * Check if NPC with given name exists
     */
    boolean existsByName(String name);

    /** NPCs with an explicit GM-set world status (alive|dead|missing|allied|hostile). */
    List<NPC> findByWorldStatusIsNotNull();

    /**
     * Find NPCs by environment and CR range.
     * Environment is matched with LIKE for flexibility.
     */
    @Query("SELECT n FROM NPC n WHERE " +
           "(:environment IS NULL OR LOWER(n.environment) LIKE LOWER(CONCAT('%', :environment, '%'))) AND " +
           "(:crMin IS NULL OR n.xp >= :crMin) AND " +
           "(:crMax IS NULL OR n.xp <= :crMax)")
    List<NPC> findByEnvironmentAndCRRange(
        @Param("environment") String environment,
        @Param("crMin") Integer crMin,
        @Param("crMax") Integer crMax
    );

    /**
     * Find NPCs by creature type.
     */
    @Query("SELECT n FROM NPC n WHERE LOWER(n.creatureType) = LOWER(:creatureType)")
    List<NPC> findByCreatureType(@Param("creatureType") String creatureType);

    /**
     * Comprehensive NPC search with multiple filters.
     * Supports environment, creature type, CR range, name pattern, alignment, and size.
     */
    @Query("SELECT n FROM NPC n WHERE " +
           "(:environment IS NULL OR LOWER(n.environment) LIKE LOWER(CONCAT('%', :environment, '%'))) AND " +
           "(:creatureType IS NULL OR LOWER(n.creatureType) = LOWER(:creatureType)) AND " +
           "(:crMin IS NULL OR n.xp >= :crMin) AND " +
           "(:crMax IS NULL OR n.xp <= :crMax) AND " +
           "(:namePattern IS NULL OR LOWER(n.name) LIKE LOWER(CONCAT('%', :namePattern, '%'))) AND " +
           "(:alignment IS NULL OR LOWER(n.alignment) LIKE LOWER(CONCAT('%', :alignment, '%'))) AND " +
           "(:size IS NULL OR LOWER(n.size) = LOWER(:size))")
    List<NPC> searchNPCs(
        @Param("environment") String environment,
        @Param("creatureType") String creatureType,
        @Param("crMin") Integer crMin,
        @Param("crMax") Integer crMax,
        @Param("namePattern") String namePattern,
        @Param("alignment") String alignment,
        @Param("size") String size,
        Pageable pageable
    );

    /**
     * Find unique/boss monsters.
     */
    @Query("SELECT n FROM NPC n WHERE n.uniqueMonster = true")
    List<NPC> findUniqueMonsters();

    /**
     * Find NPCs by challenge rating string (e.g., "1/4", "5").
     */
    @Query("SELECT n FROM NPC n WHERE n.challengeRating = :cr")
    List<NPC> findByChallengeRating(@Param("cr") String cr);
}
