package ai.elthoria.repositories;

import ai.elthoria.worldsim.entity.WorldSimEventLogEntry;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorldSimEventLogRepository extends JpaRepository<WorldSimEventLogEntry, Long> {

    /** Newest first — what a reader wants when they sit down and ask what they missed. */
    List<WorldSimEventLogEntry> findBySimulationIdOrderByIdDesc(Long simulationId, Pageable pageable);

    /** Oldest first from a watermark — what a live surface wants to catch up in order. */
    List<WorldSimEventLogEntry> findBySimulationIdAndIdGreaterThanOrderByIdAsc(Long simulationId,
                                                                              Long sinceId,
                                                                              Pageable pageable);

    List<WorldSimEventLogEntry> findByGameIdOrderByIdDesc(Long gameId, Pageable pageable);

    long countBySimulationId(Long simulationId);

    @Query("select e.id from WorldSimEventLogEntry e where e.simulationId = :simulationId order by e.id asc")
    List<Long> findIdsOldestFirst(@Param("simulationId") Long simulationId, Pageable pageable);

    @Modifying
    @Query("delete from WorldSimEventLogEntry e where e.id in :ids")
    void deleteByIdIn(@Param("ids") List<Long> ids);

    void deleteBySimulationId(Long simulationId);
}
