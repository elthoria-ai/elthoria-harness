package ai.elthoria.services;

import ai.elthoria.repositories.InventoryItemRepository;
import ai.elthoria.repositories.ItemRepository;
import ai.elthoria.models.items.InventoryItem;
import ai.elthoria.models.items.Item;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class InventoryItemService {
    @Autowired
    private InventoryItemRepository inventoryItemRepository;

    @Autowired
    private ItemRepository itemRepository;

    public InventoryItem createInventoryItem(InventoryItem inventoryItem) {
        Item item = inventoryItem.getItem();
        Item referenceById = itemRepository.getReferenceById(item.getId());
        inventoryItem.setItem(referenceById);
        return inventoryItemRepository.save(inventoryItem);
    }

    public InventoryItem getInventoryItemById(Long id) {
        return inventoryItemRepository.findById(id).orElse(null);
    }

    public List<InventoryItem> getAllInventoryItems() {
        return inventoryItemRepository.findAll();
    }

    public List<InventoryItem> getItemsByInventoryId(Long inventoryId) {
        return inventoryItemRepository.findByInventoryId(inventoryId);
    }

    public InventoryItem updateInventoryItem(Long id, InventoryItem inventoryItem) {
        InventoryItem existingInventoryItem = inventoryItemRepository.findById(id).orElse(null);
        if (existingInventoryItem != null) {
            inventoryItem.setId(id);
            return inventoryItemRepository.save(inventoryItem);
        }
        return null;
    }

    public void deleteInventoryItem(Long id) {
        inventoryItemRepository.deleteById(id);
    }

    public InventoryItem toggleEquipped(Long id, boolean equipped) {
        InventoryItem item = inventoryItemRepository.findById(id).orElse(null);
        if (item != null) {
            item.setEquipped(equipped);
            return inventoryItemRepository.save(item);
        }
        return null;
    }

    public InventoryItem updateQuantity(Long id, int quantity) {
        InventoryItem item = inventoryItemRepository.findById(id).orElse(null);
        if (item != null) {
            item.setQuantity(quantity);
            return inventoryItemRepository.save(item);
        }
        return null;
    }
}