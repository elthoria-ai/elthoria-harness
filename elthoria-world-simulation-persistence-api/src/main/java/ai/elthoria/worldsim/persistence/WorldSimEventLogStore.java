package ai.elthoria.worldsim.persistence;

import java.util.List;

/** Persistence port for append-only simulation event logs and bounded retention. */
public interface WorldSimEventLogStore {

    WorldSimEventLogRecord append(WorldSimEventLogRecord record);

    List<WorldSimEventLogRecord> recent(Long simulationId, int limit);

    List<WorldSimEventLogRecord> since(Long simulationId, Long sinceId, int limit);

    long count(Long simulationId);

    List<Long> oldestIds(Long simulationId, int limit);

    void deleteIds(List<Long> ids);

    void deleteBySimulationId(Long simulationId);

    default WorldSimEventLogRecord save(WorldSimEventLogRecord record) {
        return append(record);
    }

    default List<WorldSimEventLogRecord> findRecent(Long simulationId, int limit) {
        return recent(simulationId, limit);
    }

    default List<WorldSimEventLogRecord> findSince(Long simulationId, Long sinceId, int limit) {
        return since(simulationId, sinceId, limit);
    }

    default long countBySimulationId(Long simulationId) {
        return count(simulationId);
    }

    default List<Long> findIdsOldestFirst(Long simulationId, int limit) {
        return oldestIds(simulationId, limit);
    }

    default void deleteByIdIn(List<Long> ids) {
        deleteIds(ids);
    }
}
