package ai.elthoria.repositories;

import ai.elthoria.models.ResourcePoolUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ResourcePoolUsageRepository extends JpaRepository<ResourcePoolUsage, Long> {
    List<ResourcePoolUsage> findAllByCharacterIdAndResourcePoolId(Long characterId, Long resourcePoolId);
    List<ResourcePoolUsage> findByCharacterId(Long characterId);
}
