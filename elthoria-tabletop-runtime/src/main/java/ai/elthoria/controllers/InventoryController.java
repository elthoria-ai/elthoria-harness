package ai.elthoria.controllers;

import ai.elthoria.models.dto.InventoryDTO;
import ai.elthoria.models.items.Inventory;
import ai.elthoria.services.InventoryService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/inventories")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class InventoryController {
    @Autowired
    private InventoryService inventoryService;
    
    @PostMapping
    public InventoryDTO createInventory(@RequestBody Inventory inventory) {
        return inventoryService.createInventory(inventory).mapToDTO();
    }

    @GetMapping("/{id}")
    public InventoryDTO getInventoryById(@PathVariable Long id) {
        return inventoryService.getInventoryById(id).mapToDTO();
    }

    @GetMapping
    public List<InventoryDTO> getAllInventories() {
        return inventoryService.getAllInventories()
                .stream()
                .map(Inventory::mapToDTO)
                .collect(Collectors.toList());
    }

    @PostMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public InventoryDTO updateInventory(@PathVariable Long id, @RequestBody InventoryDTO inventory) {
        Inventory persisted = inventoryService.getInventoryById(id);
        if (persisted == null) {
            return null;
        }

        Inventory toUpdate = inventory.mapToEntity();
        toUpdate.setId(persisted.getId());
        Inventory ret = inventoryService.updateInventory(id, toUpdate);
        return ret.mapToDTO();
    }

    @PatchMapping("/{id}/gold")
    public InventoryDTO updateGold(@PathVariable Long id, @RequestBody int goldAmount) {
        Inventory inventory = inventoryService.getInventoryById(id);
        inventory.setGold(goldAmount);
        return inventoryService.updateInventory(id, inventory).mapToDTO();
    }

    @DeleteMapping("/{id}")
    public void deleteInventory(@PathVariable Long id) {
        inventoryService.deleteInventory(id);
    }
}