package ai.elthoria.repositories;

import ai.elthoria.models.PointOfInterest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PointOfInterestRepository extends JpaRepository<PointOfInterest, Long> {
    List<PointOfInterest> findAllByGameId(Long gameId);
    List<PointOfInterest> findAllByRegionId(Long regionId);
}
