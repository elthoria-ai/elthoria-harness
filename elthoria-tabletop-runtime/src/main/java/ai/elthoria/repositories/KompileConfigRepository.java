package ai.elthoria.repositories;

import ai.elthoria.models.KompileConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface KompileConfigRepository extends JpaRepository<KompileConfig, Long> {
    default Optional<KompileConfig> findFirst() {
        return findAll().stream().findFirst();
    }
}
