package ai.elthoria.repositories;

import ai.elthoria.models.GroundingAlert;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroundingAlertRepository extends JpaRepository<GroundingAlert, Long> {
}
