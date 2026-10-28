package ai.elthoria.worldsim.persistence.jpa;

import ai.elthoria.repositories.WorldSimulationRepository;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.SimStatus;
import ai.elthoria.worldsim.persistence.WorldSimulationRecord;
import ai.elthoria.worldsim.persistence.WorldSimulationStore;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * JPA-backed implementation of the neutral world-simulation store.
 *
 * <p>The entity and Spring Data repository are owned by this module; callers receive only
 * persistence-api records.</p>
 */
@Repository
public class JpaWorldSimulationStore implements WorldSimulationStore {

    private final WorldSimulationRepository repository;

    public JpaWorldSimulationStore(WorldSimulationRepository repository) {
        this.repository = repository;
    }

    @Override
    public WorldSimulationRecord save(WorldSimulationRecord record) {
        return toRecord(repository.save(toEntity(Objects.requireNonNull(record, "record"))));
    }

    @Override
    public Optional<WorldSimulationRecord> findById(Long id) {
        return repository.findById(id).map(JpaWorldSimulationStore::toRecord);
    }

    @Override
    public List<WorldSimulationRecord> findAll() {
        return repository.findAll().stream().map(JpaWorldSimulationStore::toRecord).toList();
    }

    @Override
    public List<WorldSimulationRecord> findByGameId(Long gameId) {
        return repository.findByGameId(gameId).stream().map(JpaWorldSimulationStore::toRecord).toList();
    }

    @Override
    public List<WorldSimulationRecord> findByGameIdAndStatus(Long gameId, String status) {
        return repository.findByGameIdAndStatus(gameId, toStatus(status)).stream()
                .map(JpaWorldSimulationStore::toRecord)
                .toList();
    }

    @Override
    public List<WorldSimulationRecord> findByGameIdAndPrimary(Long gameId, boolean primary) {
        if (primary) {
            return findByGameIdAndPrimaryTrue(gameId);
        }
        return repository.findByGameId(gameId).stream()
                .filter(entity -> !entity.isPrimary())
                .map(JpaWorldSimulationStore::toRecord)
                .toList();
    }

    @Override
    public List<WorldSimulationRecord> findByGameIdAndPrimaryTrue(Long gameId) {
        return repository.findByGameIdAndPrimaryTrue(gameId).stream()
                .map(JpaWorldSimulationStore::toRecord)
                .toList();
    }

    /**
     * Convenience status query for neutral consumers that need a running scan.
     * The current JPA repository has no derived status-only query, so this remains
     * a read-only in-memory filter over the repository result.
     */
    public List<WorldSimulationRecord> findByStatus(String status) {
        SimStatus expected = toStatus(status);
        return repository.findAll().stream()
                .filter(entity -> entity.getStatus() == expected)
                .map(JpaWorldSimulationStore::toRecord)
                .toList();
    }

    @Override
    public void deleteById(Long id) {
        repository.deleteById(id);
    }

    private static WorldSimulation toEntity(WorldSimulationRecord record) {
        return WorldSimulation.builder()
                .id(record.id())
                .gameId(record.gameId())
                .name(record.name())
                .seed(record.seed())
                .simConfigVersion(record.simConfigVersion())
                .currentWeek(record.currentWeek())
                .season(record.season())
                .status(toStatus(record.status()))
                .mapEntityId(record.mapEntityId())
                .primary(record.primary())
                .stateJson(record.stateJson())
                .settingsJson(record.settingsJson())
                .stateVersion(record.stateVersion() == null ? 0L : record.stateVersion())
                .createdAt(record.createdAt())
                .updatedAt(record.updatedAt())
                .build();
    }

    private static WorldSimulationRecord toRecord(WorldSimulation entity) {
        return new WorldSimulationRecord(
                entity.getId(),
                entity.getGameId(),
                entity.getName(),
                entity.getSeed(),
                entity.getSimConfigVersion(),
                entity.getCurrentWeek(),
                entity.getSeason(),
                entity.getStatus() == null ? null : entity.getStatus().name(),
                entity.getMapEntityId(),
                entity.isPrimary(),
                entity.getStateJson(),
                entity.getSettingsJson(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getStateVersion());
    }

    private static SimStatus toStatus(String status) {
        if (status == null || status.isBlank()) {
            return SimStatus.RUNNING;
        }
        try {
            return SimStatus.valueOf(status);
        } catch (IllegalArgumentException ignored) {
            return SimStatus.RUNNING;
        }
    }
}
