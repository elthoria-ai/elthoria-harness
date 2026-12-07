package ai.elthoria.repositories;

import ai.elthoria.models.HexMap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface HexMapRepository extends JpaRepository<HexMap, Long> {
    Optional<HexMap> findById(Long id);
    Optional<HexMap> findByName(String name);

}
