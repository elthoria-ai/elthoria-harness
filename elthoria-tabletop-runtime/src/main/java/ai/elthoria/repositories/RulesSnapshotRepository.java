package ai.elthoria.repositories;

import ai.elthoria.models.RulesSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RulesSnapshotRepository extends JpaRepository<RulesSnapshot, Long> {

    Optional<RulesSnapshot> findByNameAndVersion(String name, String version);

    Optional<RulesSnapshot> findFirstByActiveTrue();

    List<RulesSnapshot> findAllByOrderByCreatedAtDesc();
}
