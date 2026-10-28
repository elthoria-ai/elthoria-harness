package ai.elthoria.worldsim.persistence.jpa;

import ai.elthoria.repositories.WorldSimEventLogRepository;
import ai.elthoria.worldsim.entity.WorldSimEventLogEntry;
import ai.elthoria.worldsim.persistence.WorldSimEventLogRecord;
import ai.elthoria.worldsim.persistence.WorldSimEventLogStore;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;

/** JPA adapter for the neutral world-simulation event-log contract. */
@Repository
public class JpaWorldSimEventLogStore implements WorldSimEventLogStore {

    private final WorldSimEventLogRepository repository;

    public JpaWorldSimEventLogStore(WorldSimEventLogRepository repository) {
        this.repository = repository;
    }

    @Override
    public WorldSimEventLogRecord append(WorldSimEventLogRecord record) {
        return toRecord(repository.save(toEntity(Objects.requireNonNull(record, "record"))));
    }

    @Override
    public List<WorldSimEventLogRecord> recent(Long simulationId, int limit) {
        if (simulationId == null) {
            return List.of();
        }
        return repository.findBySimulationIdOrderByIdDesc(simulationId, PageRequest.of(0, clamp(limit))).stream()
                .map(JpaWorldSimEventLogStore::toRecord)
                .toList();
    }

    @Override
    public List<WorldSimEventLogRecord> since(Long simulationId, Long sinceId, int limit) {
        if (simulationId == null) {
            return List.of();
        }
        if (sinceId == null) {
            return recent(simulationId, limit).stream()
                    .sorted((a, b) -> Long.compare(a.id(), b.id()))
                    .toList();
        }
        return repository.findBySimulationIdAndIdGreaterThanOrderByIdAsc(
                        simulationId, sinceId, PageRequest.of(0, clamp(limit))).stream()
                .map(JpaWorldSimEventLogStore::toRecord)
                .toList();
    }

    @Override
    public long count(Long simulationId) {
        return simulationId == null ? 0L : repository.countBySimulationId(simulationId);
    }

    @Override
    public List<Long> oldestIds(Long simulationId, int limit) {
        if (simulationId == null) {
            return List.of();
        }
        return repository.findIdsOldestFirst(simulationId, PageRequest.of(0, clamp(limit)));
    }

    @Override
    public void deleteIds(List<Long> ids) {
        if (ids != null && !ids.isEmpty()) {
            repository.deleteByIdIn(ids);
        }
    }

    @Override
    public void deleteBySimulationId(Long simulationId) {
        if (simulationId != null) {
            repository.deleteBySimulationId(simulationId);
        }
    }

    public WorldSimEventLogRecord save(WorldSimEventLogRecord record) {
        return append(record);
    }

    public List<WorldSimEventLogRecord> findBySimulationIdOrderByIdDesc(Long simulationId, int limit) {
        return recent(simulationId, limit);
    }

    public List<WorldSimEventLogRecord> findBySimulationIdAndIdGreaterThanOrderByIdAsc(
            Long simulationId, Long sinceId, int limit) {
        return since(simulationId, sinceId, limit);
    }

    public List<Long> findIdsOldestFirst(Long simulationId, int limit) {
        return oldestIds(simulationId, limit);
    }

    public void deleteByIdIn(List<Long> ids) {
        deleteIds(ids);
    }

    public void deleteForSimulation(Long simulationId) {
        deleteBySimulationId(simulationId);
    }

    private static WorldSimEventLogEntry toEntity(WorldSimEventLogRecord record) {
        return WorldSimEventLogEntry.builder()
                .id(record.id())
                .simulationId(record.simulationId())
                .gameId(record.gameId())
                .week(record.week())
                .type(record.type())
                .source(record.source())
                .severity(record.severity())
                .summary(record.summary())
                .applied(record.applied())
                .npcId(record.npcId())
                .characterId(record.characterId())
                .locationRef(record.locationRef())
                .detailsJson(record.detailsJson())
                .createdAt(record.createdAt())
                .build();
    }

    private static WorldSimEventLogRecord toRecord(WorldSimEventLogEntry entity) {
        return new WorldSimEventLogRecord(
                entity.getId(),
                entity.getSimulationId(),
                entity.getGameId(),
                entity.getWeek(),
                entity.getType(),
                entity.getSource(),
                entity.getSeverity(),
                entity.getSummary(),
                entity.isApplied(),
                entity.getNpcId(),
                entity.getCharacterId(),
                entity.getLocationRef(),
                entity.getDetailsJson(),
                entity.getCreatedAt());
    }

    private static int clamp(int limit) {
        return limit <= 0 ? 50 : Math.min(limit, 500);
    }
}
