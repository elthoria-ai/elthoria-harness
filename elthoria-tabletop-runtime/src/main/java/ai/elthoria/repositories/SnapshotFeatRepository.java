package ai.elthoria.repositories;

import ai.elthoria.models.SnapshotFeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SnapshotFeatRepository extends JpaRepository<SnapshotFeat, Long> {

    List<SnapshotFeat> findBySnapshotId(Long snapshotId);

    Optional<SnapshotFeat> findBySnapshotIdAndOriginalFeatId(Long snapshotId, Long originalFeatId);

    Optional<SnapshotFeat> findBySnapshotIdAndFeatName(Long snapshotId, String featName);
}
