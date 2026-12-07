package ai.elthoria.repositories;

import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.items.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InventoryRepository extends JpaRepository<Inventory, Long> {
    Optional<Inventory> findById(Long id);

    Inventory findByCharacter(RPGCharacter rpgCharacter);
}
