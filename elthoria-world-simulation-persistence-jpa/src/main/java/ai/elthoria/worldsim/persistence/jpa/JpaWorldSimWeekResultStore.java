package ai.elthoria.worldsim.persistence.jpa;

import ai.elthoria.repositories.WorldSimWeekResultRepository;
import ai.elthoria.worldsim.entity.WorldSimWeekResult;
import ai.elthoria.worldsim.persistence.WorldSimWeekResultRecord;
import ai.elthoria.worldsim.persistence.WorldSimWeekResultStore;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** JPA adapter for the neutral persisted week-result contract. */
@Repository
public class JpaWorldSimWeekResultStore implements WorldSimWeekResultStore {

    private final WorldSimWeekResultRepository repository;

    public JpaWorldSimWeekResultStore(WorldSimWeekResultRepository repository) {
        this.repository = repository;
    }

    @Override
    public WorldSimWeekResultRecord save(WorldSimWeekResultRecord record) {
        return toRecord(repository.save(toEntity(Objects.requireNonNull(record, "record"))));
    }

    @Override
    public List<WorldSimWeekResultRecord> findBySimulationIdOrderByWeekAsc(Long simulationId) {
        return repository.findBySimulationIdOrderByWeekAsc(simulationId).stream()
                .map(JpaWorldSimWeekResultStore::toRecord)
                .toList();
    }

    @Override
    public Optional<WorldSimWeekResultRecord> findFirstBySimulationIdOrderByWeekDesc(Long simulationId) {
        return repository.findFirstBySimulationIdOrderByWeekDesc(simulationId)
                .map(JpaWorldSimWeekResultStore::toRecord);
    }

    @Override
    public Optional<WorldSimWeekResultRecord> findBySimulationIdAndWeek(Long simulationId, int week) {
        return repository.findBySimulationIdAndWeek(simulationId, week)
                .map(JpaWorldSimWeekResultStore::toRecord);
    }

    @Override
    public void deleteBySimulationId(Long simulationId) {
        repository.deleteBySimulationId(simulationId);
    }

    public List<WorldSimWeekResultRecord> listBySimulationId(Long simulationId) {
        return findBySimulationIdOrderByWeekAsc(simulationId);
    }

    public Optional<WorldSimWeekResultRecord> latestBySimulationId(Long simulationId) {
        return findFirstBySimulationIdOrderByWeekDesc(simulationId);
    }

    private static WorldSimWeekResult toEntity(WorldSimWeekResultRecord record) {
        return WorldSimWeekResult.builder()
                .id(record.id())
                .simulationId(record.simulationId())
                .week(record.week())
                .resultJson(record.resultJson())
                .createdAt(record.createdAt())
                .build();
    }

    private static WorldSimWeekResultRecord toRecord(WorldSimWeekResult entity) {
        return new WorldSimWeekResultRecord(
                entity.getId(),
                entity.getSimulationId(),
                entity.getWeek(),
                entity.getResultJson(),
                entity.getCreatedAt());
    }
}
