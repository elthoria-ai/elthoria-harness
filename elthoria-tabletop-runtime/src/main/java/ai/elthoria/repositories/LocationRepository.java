package ai.elthoria.repositories;

import ai.elthoria.models.Location;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LocationRepository extends JpaRepository<Location, Long> {

    /** Locations with an explicit GM-set world status (intact|damaged|destroyed|discovered|hidden). */
    List<Location> findByWorldStatusIsNotNull();
}