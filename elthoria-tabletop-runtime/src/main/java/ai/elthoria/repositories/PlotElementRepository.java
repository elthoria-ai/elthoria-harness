package ai.elthoria.repositories;

import ai.elthoria.models.PlotElement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PlotElementRepository extends JpaRepository<PlotElement, Long> {
    List<PlotElement> findByGameIdOrderByCreatedAtDesc(Long gameId);
    List<PlotElement> findByGameIdAndStatus(Long gameId, String status);
    List<PlotElement> findByParentElementId(Long parentElementId);
    List<PlotElement> findBySessionId(String sessionId);
}
