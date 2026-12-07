package ai.elthoria.repositories;

import ai.elthoria.models.items.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {
    List<InventoryItem> findByInventoryId(Long inventoryId);

    List<InventoryItem> findByItemId(Long itemId);

    void deleteAllByInventoryId(long id);
}