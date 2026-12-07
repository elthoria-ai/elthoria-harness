package ai.elthoria.repositories;

import ai.elthoria.models.BuffLoadout;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for BuffLoadout entities.
 */
@Repository
public interface BuffLoadoutRepository extends JpaRepository<BuffLoadout, Long> {

    /**
     * Find all loadouts for a specific game, ordered by name
     */
    List<BuffLoadout> findByGameIdOrderByNameAsc(Long gameId);

    /**
     * Find a loadout by name within a specific game
     */
    Optional<BuffLoadout> findByNameAndGameId(String name, Long gameId);

    /**
     * Check if a loadout with the given name exists in the game
     */
    boolean existsByNameAndGameId(String name, Long gameId);

    /**
     * Find loadouts by game with entries eagerly loaded (avoids N+1 queries)
     */
    @Query("SELECT DISTINCT l FROM BuffLoadout l LEFT JOIN FETCH l.entries e LEFT JOIN FETCH e.buff WHERE l.game.id = :gameId ORDER BY l.name")
    List<BuffLoadout> findByGameIdWithEntries(@Param("gameId") Long gameId);

    /**
     * Find a single loadout by ID with entries loaded
     */
    @Query("SELECT l FROM BuffLoadout l LEFT JOIN FETCH l.entries e LEFT JOIN FETCH e.buff WHERE l.id = :id")
    Optional<BuffLoadout> findByIdWithEntries(@Param("id") Long id);

    /**
     * Count loadouts in a game
     */
    long countByGameId(Long gameId);

    /**
     * Delete all loadouts for a game
     */
    void deleteByGameId(Long gameId);
}
