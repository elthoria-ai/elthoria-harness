package ai.elthoria.controllers;

import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.dto.*;
import ai.elthoria.models.dto.*;
import ai.elthoria.services.CharacterService;
import ai.elthoria.services.EquipmentService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/characters/{characterId}/equipment")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class EquipmentController {
    @Autowired
    private CharacterService characterService;
    
    @Autowired
    private EquipmentService equipmentService;

    // Add new equipment
    @PostMapping("/weapons")
    public ResponseEntity<RPGCharacterDTO> addWeapon(
            @PathVariable Long characterId,
            @RequestBody WeaponRequest weaponRequest) {
        RPGCharacter character = equipmentService.addAndEquipWeapon(characterId, weaponRequest);
        return ResponseEntity.ok(character.mapToDTO());
    }

    @PostMapping("/armor")
    public ResponseEntity<RPGCharacterDTO> addArmor(
            @PathVariable Long characterId,
            @RequestBody ArmorRequest armorRequest) {
        RPGCharacter character = equipmentService.addAndEquipArmor(characterId, armorRequest);
        return ResponseEntity.ok(character.mapToDTO());
    }

    @PostMapping("/accessories")
    public ResponseEntity<RPGCharacterDTO> addAccessory(
            @PathVariable Long characterId,
            @RequestBody AccessoryRequest accessoryRequest) {
        RPGCharacter character = equipmentService.addAndEquipAccessory(characterId, accessoryRequest);
        return ResponseEntity.ok(character.mapToDTO());
    }
    
    // Existing equipment management
    @PostMapping("/weapons/{weaponId}/equip")
    public ResponseEntity<RPGCharacterDTO> equipWeapon(
            @PathVariable Long characterId,
            @PathVariable Long weaponId) {
        RPGCharacter character = characterService.equipWeapon(characterId, weaponId);
        return ResponseEntity.ok(character.mapToDTO());
    }
    
    @PostMapping("/weapons/{weaponId}/unequip")
    public ResponseEntity<RPGCharacterDTO> unequipWeapon(
            @PathVariable Long characterId,
            @PathVariable Long weaponId) {
        RPGCharacter character = characterService.unequipWeapon(characterId, weaponId);
        return ResponseEntity.ok(character.mapToDTO());
    }
    
    @PostMapping("/armor/{armorId}/equip")
    public ResponseEntity<RPGCharacterDTO> equipArmor(
            @PathVariable Long characterId,
            @PathVariable Long armorId) {
        RPGCharacter character = characterService.equipArmor(characterId, armorId);
        return ResponseEntity.ok(character.mapToDTO());
    }
    
    @PostMapping("/armor/unequip")
    public ResponseEntity<RPGCharacterDTO> unequipArmor(
            @PathVariable Long characterId) {
        RPGCharacter character = characterService.unequipCurrentArmor(characterId);
        return ResponseEntity.ok(character.mapToDTO());
    }
    
    @PostMapping("/accessories/{accessoryId}/equip")
    public ResponseEntity<RPGCharacterDTO> equipAccessory(
            @PathVariable Long characterId,
            @PathVariable Long accessoryId) {
        RPGCharacter character = characterService.equipAccessory(characterId, accessoryId, true);
        return ResponseEntity.ok(character.mapToDTO());
    }
    
    @PostMapping("/accessories/{accessoryId}/unequip")
    public ResponseEntity<RPGCharacterDTO> unequipAccessory(
            @PathVariable Long characterId,
            @PathVariable Long accessoryId) {
        RPGCharacter character = characterService.unequipAccessory(characterId, accessoryId, true);
        return ResponseEntity.ok(character.mapToDTO());
    }
    
    @GetMapping("/current")
    public ResponseEntity<EquipmentResponse> getCurrentEquipment(@PathVariable Long characterId) {
        RPGCharacter character = characterService.getCharacterById(characterId)
            .orElseThrow(() -> new RuntimeException("Character not found"));
        
        return ResponseEntity.ok(EquipmentResponse.builder()
            .weapons(character.getEquippedWeapons().stream()
                .map(weapon -> weapon.mapToDTO())
                .collect(Collectors.toList()))
            .armor(character.getEquippedArmor() != null ? 
                character.getEquippedArmor().mapToDTO() : null)
            .accessories(character.getInventory().getEquippedAccessories().stream()
                .map(accessory -> accessory.mapToDTO())
                .collect(Collectors.toList()))
            .build());
    }
}