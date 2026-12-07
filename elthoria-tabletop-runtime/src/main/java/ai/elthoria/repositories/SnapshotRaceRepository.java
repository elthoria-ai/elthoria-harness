package ai.elthoria.repositories;

import ai.elthoria.models.SnapshotRace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SnapshotRaceRepository extends JpaRepository<SnapshotRace, Long> {

    List<SnapshotRace> findBySnapshotId(Long snapshotId);

    Optional<SnapshotRace> findBySnapshotIdAndOriginalRaceId(Long snapshotId, Long originalRaceId);

    Optional<SnapshotRace> findBySnapshotIdAndRaceName(Long snapshotId, String raceName);
}
