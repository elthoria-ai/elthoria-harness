package ai.elthoria.worldsim.persistence;

import java.util.List;
import java.util.Optional;

/** Persistence port for serialized simulation week results. */
public interface WorldSimWeekResultStore {

    WorldSimWeekResultRecord save(WorldSimWeekResultRecord record);

    List<WorldSimWeekResultRecord> findBySimulationIdOrderByWeekAsc(Long simulationId);

    Optional<WorldSimWeekResultRecord> findBySimulationIdAndWeek(Long simulationId, int week);

    Optional<WorldSimWeekResultRecord> findFirstBySimulationIdOrderByWeekDesc(Long simulationId);

    void deleteBySimulationId(Long simulationId);

    default List<WorldSimWeekResultRecord> list(Long simulationId) {
        return findBySimulationIdOrderByWeekAsc(simulationId);
    }

    default Optional<WorldSimWeekResultRecord> latest(Long simulationId) {
        return findFirstBySimulationIdOrderByWeekDesc(simulationId);
    }

    default Optional<WorldSimWeekResultRecord> byWeek(Long simulationId, int week) {
        return findBySimulationIdAndWeek(simulationId, week);
    }
}
