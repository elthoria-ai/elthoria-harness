package ai.elthoria.repositories;

import ai.elthoria.models.initiative.InitiativeTracker;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import javax.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

@Repository
public interface InitiativeTrackerRepository extends JpaRepository<InitiativeTracker, Long> {
    Optional<InitiativeTracker> findByEncounterId(Long encounterId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = "entries")
    Optional<InitiativeTracker> findOneByIdAndGameId(Long id, Long gameId);

    @EntityGraph(attributePaths = "entries")
    Optional<InitiativeTracker> findByIdAndGameIdAndIsActiveTrue(Long id, Long gameId);

    @EntityGraph(attributePaths = "entries")
    Optional<InitiativeTracker> findByIdAndGameIdIsNullAndIsActiveTrue(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = "entries")
    Optional<InitiativeTracker> findOneByIdAndGameIdIsNullAndIsActiveTrue(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = "entries")
    Optional<InitiativeTracker> findOneByIdAndGameIdAndIsActiveTrue(Long id, Long gameId);

    @EntityGraph(attributePaths = "entries")
    Optional<InitiativeTracker> findFirstByGameIdAndIsActiveTrueOrderByUpdatedAtDescIdDesc(Long gameId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<InitiativeTracker> findAllByGameIdAndIsActiveTrueOrderByUpdatedAtDescIdDesc(Long gameId);

    long countByGameIdAndIsActiveTrue(Long gameId);
}