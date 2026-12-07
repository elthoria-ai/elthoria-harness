package ai.elthoria.repositories;

import ai.elthoria.models.items.Accessory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AccessoryRepository extends JpaRepository<Accessory, Long> {
    /**
     * Find first accessory by name (handles duplicates)
     */
    Optional<Accessory> findFirstByName(String name);

    /**
     * Check if accessory with name exists
     */
    boolean existsByName(String name);

    /**
     * @deprecated Use findFirstByName to handle duplicates safely
     */
    @Deprecated
    Optional<Accessory> findByName(String name);
}