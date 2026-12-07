package ai.elthoria.repositories;

import ai.elthoria.models.npc.NPCEncounterEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import javax.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

@Repository
public interface NPCEncounterEntryRepository extends JpaRepository<NPCEncounterEntry, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<NPCEncounterEntry> findOneByIdAndEncounterGameId(Long id, Long gameId);

    @Query("SELECT e FROM NPCEncounterEntry e WHERE e.npc.id = ?1")
    List<NPCEncounterEntry> entriesByNPC(Long npcId);
}
