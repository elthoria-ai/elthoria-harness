package ai.elthoria.repositories;

import ai.elthoria.models.ResourcePool;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ResourcePoolRepository extends JpaRepository<ResourcePool, Long> {
    List<ResourcePool> findByRpgClassId(Long rpgClassId);
    List<ResourcePool> findByRpgClassIdIn(List<Long> rpgClassIds);
    Optional<ResourcePool> findByIdAndRpgClassId(Long id, Long rpgClassId);

    /**
     * Find first resource pool by name (handles duplicates)
     */
    Optional<ResourcePool> findFirstByName(String name);

    /**
     * Check if resource pool with name exists
     */
    boolean existsByName(String name);

    /**
     * @deprecated Use findFirstByName to handle duplicates safely
     */
    @Deprecated
    Optional<ResourcePool> findByName(String name);
}
