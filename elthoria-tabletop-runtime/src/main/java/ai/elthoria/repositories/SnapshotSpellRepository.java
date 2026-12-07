package ai.elthoria.repositories;

import ai.elthoria.models.SnapshotSpell;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SnapshotSpellRepository extends JpaRepository<SnapshotSpell, Long> {

    List<SnapshotSpell> findBySnapshotId(Long snapshotId);

    Optional<SnapshotSpell> findBySnapshotIdAndOriginalSpellId(Long snapshotId, Long originalSpellId);

    Optional<SnapshotSpell> findBySnapshotIdAndSpellName(Long snapshotId, String spellName);
}
