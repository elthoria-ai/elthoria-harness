package ai.elthoria.worldsim.persistence;

import java.util.List;
import java.util.Optional;

/**
 * Persistence port for world-simulation metadata and state.
 *
 * <p>Implementations own transactions, mapping, and storage concerns. Callers exchange only
 * plain Java records.
 */
public interface WorldSimulationStore {

    WorldSimulationRecord save(WorldSimulationRecord record);

    Optional<WorldSimulationRecord> findById(Long id);

    List<WorldSimulationRecord> findAll();

    List<WorldSimulationRecord> findByGameId(Long gameId);

    List<WorldSimulationRecord> findByGameIdAndStatus(Long gameId, String status);

    List<WorldSimulationRecord> findByGameIdAndPrimary(Long gameId, boolean primary);

    void deleteById(Long id);

    default List<WorldSimulationRecord> findByGameIdAndPrimaryTrue(Long gameId) {
        return findByGameIdAndPrimary(gameId, true);
    }
}
