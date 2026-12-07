package ai.elthoria.repositories;

import ai.elthoria.models.HistoricalEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HistoricalEventRepository extends JpaRepository<HistoricalEvent, Long> {}

