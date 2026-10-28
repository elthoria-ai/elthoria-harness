package ai.elthoria.worldsim.persistence.jpa;

import ai.elthoria.repositories.WorldSimArtifactRepository;
import ai.elthoria.worldsim.entity.WorldSimArtifact;
import ai.elthoria.worldsim.persistence.WorldSimArtifactRecord;
import ai.elthoria.worldsim.persistence.WorldSimArtifactStore;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** JPA adapter for neutral world-simulation artifact persistence. */
@Repository
public class JpaWorldSimArtifactStore implements WorldSimArtifactStore {

    private final WorldSimArtifactRepository repository;

    public JpaWorldSimArtifactStore(WorldSimArtifactRepository repository) {
        this.repository = repository;
    }

    @Override
    public WorldSimArtifactRecord save(WorldSimArtifactRecord record) {
        return toRecord(repository.save(toEntity(Objects.requireNonNull(record, "record"))));
    }

    @Override
    public List<WorldSimArtifactRecord> findBySimulationIdOrderByWeekAscCreatedAtAsc(Long simulationId) {
        return repository.findBySimulationIdOrderByWeekAscCreatedAtAsc(simulationId).stream()
                .map(JpaWorldSimArtifactStore::toRecord)
                .toList();
    }

    @Override
    public List<WorldSimArtifactRecord> findBySimulationIdAndKindOrderByWeekAscCreatedAtAsc(
            Long simulationId, String kind) {
        return repository.findBySimulationIdAndKindOrderByWeekAscCreatedAtAsc(simulationId, kind).stream()
                .map(JpaWorldSimArtifactStore::toRecord)
                .toList();
    }

    @Override
    public List<WorldSimArtifactRecord> findBySimulationIdAndKindAndWeekOrderByCreatedAtAsc(
            Long simulationId, String kind, Integer week) {
        return repository.findBySimulationIdAndKindAndWeekOrderByCreatedAtAsc(simulationId, kind, week).stream()
                .map(JpaWorldSimArtifactStore::toRecord)
                .toList();
    }

    @Override
    public Optional<WorldSimArtifactRecord> findBySimulationIdAndArtifactKey(
            Long simulationId, String artifactKey) {
        return repository.findBySimulationIdAndArtifactKey(simulationId, artifactKey)
                .map(JpaWorldSimArtifactStore::toRecord);
    }

    @Override
    public Optional<WorldSimArtifactRecord> findBySimulationIdAndId(Long simulationId, Long id) {
        return repository.findBySimulationIdAndId(simulationId, id)
                .map(JpaWorldSimArtifactStore::toRecord);
    }

    @Override
    public void deleteBySimulationId(Long simulationId) {
        repository.deleteBySimulationId(simulationId);
    }

    public List<WorldSimArtifactRecord> list(Long simulationId, String kind, Integer week) {
        if (kind != null && !kind.isBlank() && week != null) {
            return findBySimulationIdAndKindAndWeekOrderByCreatedAtAsc(simulationId, kind, week);
        }
        if (kind != null && !kind.isBlank()) {
            return findBySimulationIdAndKindOrderByWeekAscCreatedAtAsc(simulationId, kind);
        }
        List<WorldSimArtifactRecord> records = findBySimulationIdOrderByWeekAscCreatedAtAsc(simulationId);
        return week == null ? records : records.stream().filter(record -> week.equals(record.week())).toList();
    }

    public Optional<WorldSimArtifactRecord> findByKey(Long simulationId, String artifactKey) {
        return findBySimulationIdAndArtifactKey(simulationId, artifactKey);
    }

    private static WorldSimArtifact toEntity(WorldSimArtifactRecord record) {
        return WorldSimArtifact.builder()
                .id(record.id())
                .gameId(record.gameId())
                .simulationId(record.simulationId())
                .week(record.week())
                .kind(record.kind())
                .artifactKey(record.artifactKey())
                .name(record.name())
                .contentType(record.contentType())
                .payloadJson(record.payloadJson())
                .payloadBytes(record.payloadBytes())
                .createdAt(record.createdAt())
                .updatedAt(record.updatedAt())
                .build();
    }

    private static WorldSimArtifactRecord toRecord(WorldSimArtifact entity) {
        return new WorldSimArtifactRecord(
                entity.getId(),
                entity.getGameId(),
                entity.getSimulationId(),
                entity.getWeek(),
                entity.getKind(),
                entity.getArtifactKey(),
                entity.getName(),
                entity.getContentType(),
                entity.getPayloadJson(),
                entity.getPayloadBytes(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }
}
