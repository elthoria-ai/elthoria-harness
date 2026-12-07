package ai.elthoria.repositories;

import ai.elthoria.models.SnapshotClass;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SnapshotClassRepository extends JpaRepository<SnapshotClass, Long> {

    List<SnapshotClass> findBySnapshotId(Long snapshotId);

    Optional<SnapshotClass> findBySnapshotIdAndOriginalClassId(Long snapshotId, Long originalClassId);

    Optional<SnapshotClass> findBySnapshotIdAndClassName(Long snapshotId, String className);
}
