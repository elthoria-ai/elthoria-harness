package ai.elthoria.controllers;

import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.items.Accessory;
import ai.elthoria.models.items.Armor;
import ai.elthoria.models.items.Item;
import ai.elthoria.models.items.Weapon;
import ai.elthoria.models.items.*;
import ai.elthoria.models.dto.ItemDTO;
import ai.elthoria.services.ItemService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/items")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class ItemController {
    @Autowired
    private ItemService itemService;

    // General Item endpoints
    @GetMapping
    public ResponseEntity<List<ItemDTO>> getAllItems() {
        List<ItemDTO> items = new ArrayList<>();
        for (Item item : itemService.getAllItems()) {
            ItemDTO itemDTO = item.mapToDTO();
            itemDTO.updateTypeForSerialization();
            items.add(itemDTO);
        }
        return ResponseEntity.ok(items);
    }

    /**
     * Get all items available for a game: global (no game) + game-specific.
     * This is the main endpoint for fetching items that should be available to characters in a game.
     */
    @GetMapping("/available/{gameId}")
    public ResponseEntity<List<ItemDTO>> getItemsAvailableForGame(@PathVariable Long gameId) {
        List<ItemDTO> items = new ArrayList<>();
        for (Item item : itemService.getAllItemsAvailableForGame(gameId)) {
            ItemDTO itemDTO = item.mapToDTO();
            itemDTO.updateTypeForSerialization();
            items.add(itemDTO);
        }
        return ResponseEntity.ok(items);
    }

    @GetMapping("/{itemId}")
    public ResponseEntity<ItemDTO> getItem(@PathVariable Long itemId) {
        return ResponseEntity.ok(itemService.getItem(itemId).mapToDTO());
    }

    @PostMapping
    public ResponseEntity<ItemDTO> createItem(@RequestBody ItemDTO itemDTO) {
        Item item = itemDTO.mapToEntity();
        return ResponseEntity.ok(itemService.createItem(item).mapToDTO());
    }

    @PutMapping("/{itemId}")
    public ResponseEntity<ItemDTO> updateItem(@PathVariable Long itemId, @RequestBody ItemDTO itemDTO) {
        Item item = itemDTO.mapToEntity();
        return ResponseEntity.ok(itemService.updateItem(itemId, item).mapToDTO());
    }

    @DeleteMapping("/{itemId}")
    public ResponseEntity<Void> deleteItem(@PathVariable Long itemId) {
        try {
            itemService.deleteItem(itemId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            // Log the error for debugging
            System.err.println("Error deleting item " + itemId + ": " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // Weapon endpoints
    @PostMapping("/weapons")
    public ResponseEntity<ItemDTO> createWeapon(@RequestBody ItemDTO weaponDTO) {
        Weapon weapon = (Weapon) weaponDTO.mapToEntity();
        return ResponseEntity.ok(itemService.createWeapon(weapon).mapToDTO());
    }

    @GetMapping("/weapons")
    public ResponseEntity<List<ItemDTO>> getAllWeapons() {
        return ResponseEntity.ok(itemService.getAllWeapons().stream()
                .map(Weapon::mapToDTO)
                .collect(Collectors.toList()));
    }

    @GetMapping("/weapons/{weaponId}")
    public ResponseEntity<ItemDTO> getWeapon(@PathVariable Long weaponId) {
        return ResponseEntity.ok(itemService.getWeapon(weaponId).mapToDTO());
    }

    @PutMapping("/weapons/{weaponId}")
    public ResponseEntity<ItemDTO> updateWeapon(@PathVariable Long weaponId, @RequestBody ItemDTO weaponDTO) {
        Weapon weapon = (Weapon) weaponDTO.mapToEntity();
        return ResponseEntity.ok(itemService.updateWeapon(weaponId, weapon).mapToDTO());
    }

    @DeleteMapping("/weapons/{weaponId}")
    public ResponseEntity<Void> deleteWeapon(@PathVariable Long weaponId) {
        try {
            itemService.deleteWeapon(weaponId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            // Log the error for debugging
            System.err.println("Error deleting weapon " + weaponId + ": " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // Armor endpoints
    @PostMapping("/armor")
    public ResponseEntity<ItemDTO> createArmor(@RequestBody ItemDTO armorDTO) {
        Armor armor = (Armor) armorDTO.mapToEntity();
        return ResponseEntity.ok(itemService.createArmor(armor).mapToDTO());
    }

    @GetMapping("/armor")
    public ResponseEntity<List<ItemDTO>> getAllArmor() {
        return ResponseEntity.ok(itemService.getAllArmor().stream()
                .map(Armor::mapToDTO)
                .collect(Collectors.toList()));
    }

    @GetMapping("/armor/{armorId}")
    public ResponseEntity<ItemDTO> getArmor(@PathVariable Long armorId) {
        return ResponseEntity.ok(itemService.getArmor(armorId).mapToDTO());
    }

    @PutMapping("/armor/{armorId}")
    public ResponseEntity<ItemDTO> updateArmor(@PathVariable Long armorId, @RequestBody ItemDTO armorDTO) {
        Armor armor = (Armor) armorDTO.mapToEntity();
        return ResponseEntity.ok(itemService.updateArmor(armorId, armor).mapToDTO());
    }

    @DeleteMapping("/armor/{armorId}")
    public ResponseEntity<Void> deleteArmor(@PathVariable Long armorId) {
        try {
            itemService.deleteArmor(armorId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            // Log the error for debugging
            System.err.println("Error deleting armor " + armorId + ": " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // Accessory endpoints
    @PostMapping("/accessories")
    public ResponseEntity<ItemDTO> createAccessory(@RequestBody ItemDTO accessoryDTO) {
        Accessory accessory = (Accessory) accessoryDTO.mapToEntity();
        return ResponseEntity.ok(itemService.createAccessory(accessory).mapToDTO());
    }

    @GetMapping("/accessories")
    public ResponseEntity<List<ItemDTO>> getAllAccessories() {
        return ResponseEntity.ok(itemService.getAllAccessories().stream()
                .map(Accessory::mapToDTO)
                .collect(Collectors.toList()));
    }

    @GetMapping("/accessories/{accessoryId}")
    public ResponseEntity<ItemDTO> getAccessory(@PathVariable Long accessoryId) {
        return ResponseEntity.ok(itemService.getAccessory(accessoryId).mapToDTO());
    }

    @PutMapping("/accessories/{accessoryId}")
    public ResponseEntity<ItemDTO> updateAccessory(@PathVariable Long accessoryId, @RequestBody ItemDTO accessoryDTO) {
        Accessory accessory = (Accessory) accessoryDTO.mapToEntity();
        return ResponseEntity.ok(itemService.updateAccessory(accessoryId, accessory).mapToDTO());
    }

    @DeleteMapping("/accessories/{accessoryId}")
    public ResponseEntity<Void> deleteAccessory(@PathVariable Long accessoryId) {
        try {
            itemService.deleteAccessory(accessoryId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            // Log the error for debugging
            System.err.println("Error deleting accessory " + accessoryId + ": " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // Item Bonus endpoints
    @PostMapping("/{itemId}/bonuses")
    public ResponseEntity<ItemDTO> addBonusToItem(@PathVariable Long itemId, @RequestBody UnifiedBonus bonus) {
        return ResponseEntity.ok(itemService.addBonusToItem(itemId, bonus).mapToDTO());
    }

    @DeleteMapping("/{itemId}/bonuses/{bonusId}")
    public ResponseEntity<ItemDTO> removeBonusFromItem(@PathVariable Long itemId, @PathVariable Long bonusId) {
        return ResponseEntity.ok(itemService.removeBonusFromItem(itemId, bonusId).mapToDTO());
    }
}
