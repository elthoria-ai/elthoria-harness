package ai.elthoria.repositories;

import ai.elthoria.models.ClassFeatAvailability;
import ai.elthoria.models.Feat;
import ai.elthoria.models.RPGClass;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ClassFeatAvailabilityRepository extends JpaRepository<ClassFeatAvailability, Long> {
    List<ClassFeatAvailability> findByRpgClassAndMinLevelLessThanEqual(RPGClass rpgClass, int level);

    @Query("SELECT cfa FROM ClassFeatAvailability cfa WHERE cfa.rpgClass = :rpgClass AND cfa.minLevel <= :level AND cfa.feat.type = :featType")
    List<ClassFeatAvailability> findAvailableFeatsOfType(@Param("rpgClass") RPGClass rpgClass, @Param("level") int level, @Param("featType") Feat.FeatType featType);
}