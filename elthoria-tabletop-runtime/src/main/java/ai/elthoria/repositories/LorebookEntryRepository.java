package ai.elthoria.repositories;

import ai.elthoria.models.LorebookEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LorebookEntryRepository extends JpaRepository<LorebookEntry, Long> {

    void deleteByLorebookId(Long lorebookId);

    List<LorebookEntry> findByLorebookId(Long lorebookId);

    List<LorebookEntry> findByLorebookIdIn(List<Long> lorebookIds);

    @Query("SELECT e FROM LorebookEntry e WHERE e.lorebookId IN :lorebookIds AND e.enabled = true")
    List<LorebookEntry> findEnabledEntriesForLorebooks(@Param("lorebookIds") List<Long> lorebookIds);
}
