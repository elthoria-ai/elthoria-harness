package ai.elthoria.repositories;

import ai.elthoria.models.items.Weapon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WeaponRepository extends JpaRepository<Weapon, Long> {
    /**
     * Find first weapon by name (handles duplicates)
     */
    Optional<Weapon> findFirstByName(String name);

    /**
     * Check if weapon with name exists
     */
    boolean existsByName(String name);

    /**
     * @deprecated Use findFirstByName to handle duplicates safely
     */
    @Deprecated
    Optional<Weapon> findByName(String name);
}