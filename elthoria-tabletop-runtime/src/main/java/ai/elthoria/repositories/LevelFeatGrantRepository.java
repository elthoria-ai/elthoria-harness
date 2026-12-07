package ai.elthoria.repositories;

import ai.elthoria.models.LevelFeatGrant;
import ai.elthoria.models.RPGClass;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LevelFeatGrantRepository extends JpaRepository<LevelFeatGrant, Long> {
    List<LevelFeatGrant> findByRpgClassAndLevel(RPGClass rpgClass, int level);
    List<LevelFeatGrant> findByRpgClassAndLevelLessThanEqual(RPGClass rpgClass, int level);
}