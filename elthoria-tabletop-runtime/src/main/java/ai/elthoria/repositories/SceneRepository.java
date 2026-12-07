package ai.elthoria.repositories;

import ai.elthoria.models.Scene;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SceneRepository extends JpaRepository<Scene, Long> {
    List<Scene> findByActIdOrderByOrderInAct(Long actId);
}