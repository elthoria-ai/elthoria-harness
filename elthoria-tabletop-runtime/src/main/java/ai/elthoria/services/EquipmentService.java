package ai.elthoria.services;

import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.items.Accessory;
import ai.elthoria.models.items.Armor;
import ai.elthoria.models.items.InventoryItem;
import ai.elthoria.models.items.Weapon;
import ai.elthoria.repositories.AccessoryRepository;
import ai.elthoria.repositories.ArmorRepository;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.WeaponRepository;
import ai.elthoria.models.*;
import ai.elthoria.models.dto.AccessoryRequest;
import ai.elthoria.models.dto.ArmorRequest;
import ai.elthoria.models.dto.WeaponRequest;
import ai.elthoria.models.items.*;
import ai.elthoria.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EquipmentService {
    @Autowired
    private CharacterRepository characterRepository;

    @Autowired
    private WeaponRepository weaponRepository;

    @Autowired
    private ArmorRepository armorRepository;

    @Autowired
    private AccessoryRepository accessoryRepository;

    @Autowired
    private ItemService itemService;
    @Autowired
    private InventoryItemService inventoryItemService;

    @Transactional
    public RPGCharacter equipWeapon(RPGCharacter character, Weapon weapon) {
        // Add to inventory if not present
        if (!character.getInventory().hasItem(weapon)) {
            character.getInventory().addItem(weapon, 1);
        }

        character.getInventory().equipWeapon(weapon);

        return characterRepository.save(character);
    }

    @Transactional
    public RPGCharacter unequipWeapon(RPGCharacter character, Weapon weapon) {
        character.getInventory().unequipWeapon(weapon);
        return characterRepository.save(character);
    }

    @Transactional
    public RPGCharacter equipArmor(RPGCharacter character, Armor armor) {
        // Add to inventory if not present
        if (!character.getInventory().hasItem(armor)) {
            character.getInventory().addItem(armor, 1);
        }



        character.getInventory().equipArmor(armor);
        return characterRepository.save(character);
    }

    @Transactional
    public RPGCharacter unequipArmor(RPGCharacter character, Armor armor) {
        character.getInventory().unequipArmor();
        return characterRepository.save(character);
    }

    @Transactional
    public RPGCharacter addAndEquipWeapon(Long characterId, WeaponRequest request) {
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        Weapon weapon = itemService.createWeapon(request);
        weapon = weaponRepository.save(weapon);

        return equipWeapon(character, weapon);
    }

    @Transactional
    public RPGCharacter addAndEquipArmor(Long characterId, ArmorRequest request) {
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        Armor armor = itemService.createArmor(request);
        armor = armorRepository.save(armor);

        return equipArmor(character, armor);
    }

    @Transactional
    public RPGCharacter addAndEquipAccessory(Long characterId, AccessoryRequest request) {
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        Accessory accessory = itemService.createAccessory(request);
        accessory = accessoryRepository.save(accessory);

        InventoryItem inventoryItem = character.getInventory().addItem(accessory, 1);
        inventoryItemService.createInventoryItem(inventoryItem);
        character.getInventory().addEquippedAccessories(accessory);


        return characterRepository.save(character);
    }


}
