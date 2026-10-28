package ai.elthoria.repositories;

import ai.elthoria.worldsim.entity.WorldSimWeekResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WorldSimWeekResultRepository extends JpaRepository<WorldSimWeekResult, Long> {

    List<WorldSimWeekResult> findBySimulationIdOrderByWeekAsc(Long simulationId);

    Optional<WorldSimWeekResult> findBySimulationIdAndWeek(Long simulationId, int week);

    Optional<WorldSimWeekResult> findFirstBySimulationIdOrderByWeekDesc(Long simulationId);

    void deleteBySimulationId(Long simulationId);
}
