package ai.elthoria.controllers;

import ai.elthoria.models.items.InventoryItem;
import ai.elthoria.models.dto.InventoryItemDTO;
import ai.elthoria.services.InventoryItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/inventory-items")
@CrossOrigin(origins = "*")
public class InventoryItemController {
    @Autowired
    private InventoryItemService inventoryItemService;

    @PostMapping
    public ResponseEntity<InventoryItemDTO> createInventoryItem(@RequestBody InventoryItemDTO inventoryItemDTO) {
        InventoryItem inventoryItem = inventoryItemDTO.mapToEntity();
        return ResponseEntity.ok(inventoryItemService.createInventoryItem(inventoryItem).mapToDTO());
    }

    @GetMapping("/{id}")
    public ResponseEntity<InventoryItemDTO> getInventoryItemById(@PathVariable Long id) {
        InventoryItem item = inventoryItemService.getInventoryItemById(id);
        return item != null ? ResponseEntity.ok(item.mapToDTO()) : ResponseEntity.notFound().build();
    }

    @GetMapping
    public ResponseEntity<List<InventoryItemDTO>> getAllInventoryItems() {
        List<InventoryItemDTO> items = inventoryItemService.getAllInventoryItems().stream()
                .map(InventoryItem::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(items);
    }

    @GetMapping("/inventory/{inventoryId}")
    public ResponseEntity<List<InventoryItemDTO>> getInventoryItemsByInventoryId(@PathVariable Long inventoryId) {
        List<InventoryItemDTO> items = inventoryItemService.getItemsByInventoryId(inventoryId).stream()
                .map(InventoryItem::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(items);
    }

    @PutMapping("/{id}")
    public ResponseEntity<InventoryItemDTO> updateInventoryItem(@PathVariable Long id, @RequestBody InventoryItemDTO inventoryItemDTO) {
        InventoryItem updated = inventoryItemService.updateInventoryItem(id, inventoryItemDTO.mapToEntity());
        return updated != null ? ResponseEntity.ok(updated.mapToDTO()) : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInventoryItem(@PathVariable Long id) {
        inventoryItemService.deleteInventoryItem(id);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{id}/equip")
    public ResponseEntity<InventoryItemDTO> toggleEquipped(@PathVariable Long id, @RequestBody boolean equipped) {
        InventoryItem updated = inventoryItemService.toggleEquipped(id, equipped);
        return updated != null ? ResponseEntity.ok(updated.mapToDTO()) : ResponseEntity.notFound().build();
    }

    @PatchMapping("/{id}/quantity")
    public ResponseEntity<InventoryItemDTO> updateQuantity(@PathVariable Long id, @RequestBody int quantity) {
        InventoryItem updated = inventoryItemService.updateQuantity(id, quantity);
        return updated != null ? ResponseEntity.ok(updated.mapToDTO()) : ResponseEntity.notFound().build();
    }
}