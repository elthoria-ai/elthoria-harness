package ai.elthoria.services;

import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.InventoryRepository;
import ai.elthoria.models.items.Inventory;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.items.Item;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InventoryService {
    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private CharacterRepository characterRepository;
    @Transactional
    public Inventory createInventory(Inventory inventory) {
        return inventoryRepository.save(inventory);
    }

    public Inventory getInventoryById(Long id) {
        return inventoryRepository.findById(id).orElse(null);
    }

    public List<Inventory> getAllInventories() {
        return inventoryRepository.findAll();
    }

    @Transactional
    public Inventory updateInventory(Long id, Inventory inventory) {
        Inventory existingInventory = inventoryRepository.findById(id).orElse(null);
        if (existingInventory != null) {
            return inventoryRepository.save(inventory);
        }
        return null;
    }

    public void deleteInventory(Long id) {
        inventoryRepository.deleteById(id);
    }

    @Transactional
    public RPGCharacter updateCharacterInventory(Long characterId, Inventory inventory) {
        RPGCharacter character = characterRepository.findById(characterId).orElse(null);
        if (character != null) {
            character.setInventory(inventory);
            return characterRepository.save(character);
        }
        return null;
    }

    public boolean itemInInventory(Inventory inventory, Item item) {
        return inventory.getItems().stream()
                .anyMatch(invItem -> invItem.getItem().getId() == item.getId());
    }

    public void addItemToInventory(Inventory inventory, Item item, int quantity) {
        inventory.addItem(item, quantity);
    }

}
