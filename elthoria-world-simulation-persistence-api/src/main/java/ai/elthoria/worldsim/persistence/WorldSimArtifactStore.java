package ai.elthoria.worldsim.persistence;

import java.util.List;
import java.util.Optional;

/** Persistence port for durable world-simulation artifacts. */
public interface WorldSimArtifactStore {

    WorldSimArtifactRecord save(WorldSimArtifactRecord record);

    List<WorldSimArtifactRecord> findBySimulationIdOrderByWeekAscCreatedAtAsc(Long simulationId);

    List<WorldSimArtifactRecord> findBySimulationIdAndKindOrderByWeekAscCreatedAtAsc(
            Long simulationId,
            String kind);

    List<WorldSimArtifactRecord> findBySimulationIdAndKindAndWeekOrderByCreatedAtAsc(
            Long simulationId,
            String kind,
            Integer week);

    Optional<WorldSimArtifactRecord> findBySimulationIdAndArtifactKey(
            Long simulationId,
            String artifactKey);

    Optional<WorldSimArtifactRecord> findBySimulationIdAndId(Long simulationId, Long id);

    void deleteBySimulationId(Long simulationId);

    default List<WorldSimArtifactRecord> list(Long simulationId) {
        return findBySimulationIdOrderByWeekAscCreatedAtAsc(simulationId);
    }

    default List<WorldSimArtifactRecord> filterByKind(Long simulationId, String kind) {
        return findBySimulationIdAndKindOrderByWeekAscCreatedAtAsc(simulationId, kind);
    }

    default List<WorldSimArtifactRecord> filterByKindAndWeek(
            Long simulationId,
            String kind,
            Integer week) {
        return findBySimulationIdAndKindAndWeekOrderByCreatedAtAsc(simulationId, kind, week);
    }

    default Optional<WorldSimArtifactRecord> findByKey(Long simulationId, String artifactKey) {
        return findBySimulationIdAndArtifactKey(simulationId, artifactKey);
    }

    default Optional<WorldSimArtifactRecord> findById(Long simulationId, Long id) {
        return findBySimulationIdAndId(simulationId, id);
    }
}
