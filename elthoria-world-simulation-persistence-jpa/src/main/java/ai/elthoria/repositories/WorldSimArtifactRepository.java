package ai.elthoria.repositories;

import ai.elthoria.worldsim.entity.WorldSimArtifact;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WorldSimArtifactRepository extends JpaRepository<WorldSimArtifact, Long> {

    List<WorldSimArtifact> findBySimulationIdOrderByWeekAscCreatedAtAsc(Long simulationId);

    List<WorldSimArtifact> findBySimulationIdAndKindOrderByWeekAscCreatedAtAsc(Long simulationId, String kind);

    List<WorldSimArtifact> findBySimulationIdAndKindAndWeekOrderByCreatedAtAsc(Long simulationId, String kind, Integer week);

    Optional<WorldSimArtifact> findBySimulationIdAndArtifactKey(Long simulationId, String artifactKey);

    Optional<WorldSimArtifact> findBySimulationIdAndId(Long simulationId, Long id);

    void deleteBySimulationId(Long simulationId);
}
