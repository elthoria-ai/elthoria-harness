package ai.elthoria.repositories;

import ai.elthoria.models.SnapshotItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SnapshotItemRepository extends JpaRepository<SnapshotItem, Long> {

    List<SnapshotItem> findBySnapshotId(Long snapshotId);

    Optional<SnapshotItem> findBySnapshotIdAndOriginalItemId(Long snapshotId, Long originalItemId);

    Optional<SnapshotItem> findBySnapshotIdAndItemName(Long snapshotId, String itemName);
}
