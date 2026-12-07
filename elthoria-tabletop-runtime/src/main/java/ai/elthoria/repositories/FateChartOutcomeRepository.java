package ai.elthoria.repositories;

import ai.elthoria.models.FateChartOutcome;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FateChartOutcomeRepository extends JpaRepository<FateChartOutcome, Long> {
}
