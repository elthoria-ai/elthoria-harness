package ai.elthoria.repositories;

import ai.elthoria.models.items.WeaponAttack;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WeaponAttackRepository extends JpaRepository<WeaponAttack, Long> {
    // You can add custom query methods here if needed
}
