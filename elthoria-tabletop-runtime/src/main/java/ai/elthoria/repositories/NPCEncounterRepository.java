package ai.elthoria.repositories;

import ai.elthoria.models.npc.NPCEncounter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import javax.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

/**
 * Campaign-scoped NPC encounter rows. Scoped lookups only match explicitly
 * owned rows; null-owned legacy encounters never appear in a campaign result,
 * and a legacy lookup never sees campaign-owned rows.
 */
@Repository
public interface NPCEncounterRepository extends JpaRepository<NPCEncounter, Long> {

    /** Newest legacy (null-owned) encounter; the browser session's default. */
    Optional<NPCEncounter> findFirstByGameIsNullOrderByIdDesc();

    /** Newest encounter owned by the given campaign. */
    Optional<NPCEncounter> findFirstByGameIdOrderByIdDesc(Long gameId);

    /** All encounters owned by the given campaign. */
    List<NPCEncounter> findByGameIdOrderByIdDesc(Long gameId);

    /** Legacy (null-owned) encounters only. */
    List<NPCEncounter> findByGameIsNullOrderByIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM NPCEncounter e WHERE e.id = :id AND e.game.id = :gameId")
    Optional<NPCEncounter> findLockedForGame(@Param("id") Long id, @Param("gameId") Long gameId);

    /** Null gameId selects only null-owned rows; a scoped request never falls back. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM NPCEncounter e WHERE e.id = :id AND (:gameId IS NULL AND e.game IS NULL)")
    Optional<NPCEncounter> findLockedLegacy(@Param("id") Long id, @Param("gameId") Long gameId);
}
