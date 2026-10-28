package ai.elthoria.repositories;

import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.SimStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorldSimulationRepository extends JpaRepository<WorldSimulation, Long> {

    List<WorldSimulation> findByGameId(Long gameId);

    List<WorldSimulation> findByGameIdAndStatus(Long gameId, SimStatus status);

    List<WorldSimulation> findByGameIdAndPrimaryTrue(Long gameId);
}
