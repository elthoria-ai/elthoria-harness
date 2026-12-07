package ai.elthoria.repositories;

import ai.elthoria.models.items.Armor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ArmorRepository extends JpaRepository<Armor, Long> {
    /**
     * Find first armor by name (handles duplicates)
     */
    Optional<Armor> findFirstByName(String name);

    /**
     * Check if armor with name exists
     */
    boolean existsByName(String name);

    /**
     * @deprecated Use findFirstByName to handle duplicates safely
     */
    @Deprecated
    Optional<Armor> findByName(String name);
}