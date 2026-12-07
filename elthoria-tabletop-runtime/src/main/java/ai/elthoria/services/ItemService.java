package ai.elthoria.services;

import ai.elthoria.models.BonusSourceType;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.UnifiedBonusType;
import ai.elthoria.models.dto.AccessoryRequest;
import ai.elthoria.models.dto.ArmorCreationRequest;
import ai.elthoria.models.dto.ArmorRequest;
import ai.elthoria.models.dto.WeaponRequest;
import ai.elthoria.models.items.*;
import ai.elthoria.repositories.*;
import ai.elthoria.models.*;
import ai.elthoria.models.dto.*;
import ai.elthoria.models.items.*;
import ai.elthoria.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ItemService {
    @Autowired
    private WeaponRepository weaponRepository;

    @Autowired
    private ArmorRepository armorRepository;

    @Autowired
    private AccessoryRepository accessoryRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private UnifiedBonusRepository unifiedBonusRepository;

    @Autowired
    private UnifiedBonusApplicationRepository unifiedBonusApplicationRepository;

    @Autowired
    private InventoryItemRepository inventoryItemRepository;
    
    @PersistenceContext
    private EntityManager entityManager;

    // General Item methods
    public List<Item> getAllItems() {
        // Use optimized query to fetch items with bonuses in a single query
        // This prevents N+1 queries when loading items for the equipment manager
        return itemRepository.findAllWithBonuses();
    }

    /**
     * Get all items available for a game: global + game-specific.
     * This is the main method for fetching items that should be available to characters in a game.
     */
    public List<Item> getAllItemsAvailableForGame(Long gameId) {
        return itemRepository.findAllAvailableForGame(gameId);
    }

    public Item getItem(Long itemId) {
        return itemRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Item not found: " + itemId));
    }

    public Item createItem(Item item) {
        if(item instanceof Weapon) {
            return createWeapon((Weapon) item);
        } else if(item instanceof Armor) {
            return createArmor((Armor) item);
        } else if(item instanceof Accessory) {
            return createAccessory((Accessory) item);
        }

        if (item.getBonuses() != null) {
            item.updateReferences();
        }
        return itemRepository.save(item);
    }

    @Transactional
    public Item updateItem(Long itemId, Item item) {
        if(item instanceof Weapon) {
            return updateWeapon(itemId, (Weapon) item);
        } else if(item instanceof Armor) {
            return updateArmor(itemId, (Armor) item);
        } else if(item instanceof Accessory) {
            return updateAccessory(itemId, (Accessory) item);
        }
        Item existingItem = itemRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Item not found: " + itemId));

        existingItem.setName(item.getName());
        existingItem.setDescription(item.getDescription());
        existingItem.setWeight(item.getWeight());
        existingItem.setItemValue(item.getItemValue());
        existingItem.setRarity(item.getRarity());

        if (item.getBonuses() != null) {
            // More careful bonus update handling
            updateItemBonuses(existingItem, item.getBonuses());
        }

        return itemRepository.save(existingItem);
    }
    
    /**
     * Properly update item bonuses while maintaining relationships
     */
    private void updateItemBonuses(Item existingItem, Set<UnifiedBonus> newBonuses) {
        // Track existing bonuses by ID for comparison
        Set<Long> existingBonusIds = existingItem.getBonuses().stream()
                .map(UnifiedBonus::getId)
                .filter(id -> id > 0)
                .collect(Collectors.toSet());
        
        Set<Long> newBonusIds = newBonuses.stream()
                .map(UnifiedBonus::getId)
                .filter(id -> id > 0)
                .collect(Collectors.toSet());
        
        // Remove bonuses that are no longer present
        List<UnifiedBonus> toRemove = existingItem.getBonuses().stream()
                .filter(bonus -> bonus.getId() > 0 && !newBonusIds.contains(bonus.getId()))
                .collect(Collectors.toList());
        
        for (UnifiedBonus bonus : toRemove) {
            existingItem.getBonuses().remove(bonus);
            bonus.setItem(null);
            unifiedBonusRepository.delete(bonus);
        }
        
        // Update existing bonuses
        for (UnifiedBonus newBonus : newBonuses) {
            if (newBonus.getId() > 0 && existingBonusIds.contains(newBonus.getId())) {
                // Find and update existing bonus
                UnifiedBonus existingBonus = existingItem.getBonuses().stream()
                        .filter(b -> b.getId() == newBonus.getId())
                        .findFirst()
                        .orElse(null);
                
                if (existingBonus != null) {
                    // Update the existing bonus fields
                    existingBonus.setBonusType(newBonus.getBonusType());
                    existingBonus.setAmount(newBonus.getAmount());
                    existingBonus.setDirectAbilityType(newBonus.getDirectAbilityType());
                    existingBonus.setPenaltyType(newBonus.getPenaltyType());
                    existingBonus.setPenalty(newBonus.getPenalty());
                    // Update other fields as needed
                }
            } else {
                // Add new bonus
                newBonus.setItem(existingItem);
                existingItem.getBonuses().add(newBonus);
            }
        }
        
        existingItem.updateReferences();
    }

    @Transactional
    public void deleteItem(Long itemId) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Item not found: " + itemId));

        // Clean up relationships before deletion
        if (item.getBonuses() != null) {
            for (UnifiedBonus bonus : new ArrayList<>(item.getBonuses())) {
                bonus.setItem(null);
            }
            item.getBonuses().clear();
        }

        // Delete the item (cascades will handle InventoryItems)
        itemRepository.delete(item);
    }

    // Weapon methods
    public Weapon createWeapon(Weapon weapon) {
        return weaponRepository.save(weapon);
    }

    @Transactional
    public Weapon createWeapon(WeaponRequest request) {
        Weapon weapon = Weapon.builder()
                .name(request.getName())
                .weaponType(request.getType())
                .proficiency(request.getProficiency())
                .category(request.getCategory())
                .damageType(request.getDamageType())
                .damageDice(request.getDamageDice())
                .criticalMultiplier(request.getCriticalMultiplier())
                .criticalRange(request.getCriticalRange())
                .bonuses(new HashSet<>(request.getBonuses()))
                .hand(request.getHand())
                .build();

        if(request.getBonuses() != null && !request.getBonuses().isEmpty()) {
            weapon.setBonuses(new HashSet<>(request.getBonuses()));
            weapon.updateReferences();
        }

        if(weapon.getBonuses() == null) {
            weapon.setBonuses(new HashSet<>());
        }

        if(request.getEnhancement() > 0) {
            weapon.getBonuses().add(UnifiedBonus.builder()
                    .bonusType(request.getHand() == Weapon.Hand.MAIN_HAND ||
                            request.getHand() == Weapon.Hand.TWO_HANDED ?
                            UnifiedBonusType.ATTACK : UnifiedBonusType.OFFHAND)
                    .item(weapon)
                    .source(BonusSourceType.ITEM)
                    .amount(request.getEnhancement())
                    .build());
            weapon.getBonuses().add(UnifiedBonus.builder()
                    .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                    .item(weapon)
                    .source(BonusSourceType.ITEM)
                    .amount(request.getEnhancement())
                    .build());
        }

        weapon.updateReferences();
        weapon = weaponRepository.save(weapon);
        return weaponRepository.save(weapon);
    }

    @Transactional
    public Item addBonusToItem(Long itemId, UnifiedBonus bonus) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Item not found: " + itemId));

        bonus.setItem(item);
        bonus.setSource(BonusSourceType.ITEM);
        bonus.setSourceId(itemId);
        // Persist Dice entities and wire up BonusDice relationships before save
        if (bonus.getBonusDice() != null) {
            for (BonusDice bd : bonus.getBonusDice()) {
                bd.setUnifiedBonus(bonus);
                if (bd.getDice() != null && bd.getDice().getDiceId() == 0) {
                    entityManager.persist(bd.getDice());
                }
            }
        }
        unifiedBonusRepository.save(bonus);

        return itemRepository.save(item);
    }

    @Transactional
    public Item removeBonusFromItem(Long itemId, Long bonusId) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Item not found: " + itemId));

        UnifiedBonus bonus = unifiedBonusRepository.findById(bonusId)
                .orElseThrow(() -> new RuntimeException("Bonus not found: " + bonusId));

        if (item.getId() != (bonus.getItem().getId())) {
            throw new RuntimeException("Bonus " + bonusId + " is not associated with item " + itemId);
        }

        // Remove from item's collection first, then delete
        item.getBonuses().removeIf(b -> b.getId() == bonusId);
        unifiedBonusApplicationRepository.deleteByUnifiedBonusId(bonusId);
        unifiedBonusRepository.delete(bonus);
        entityManager.flush();

        return itemRepository.findById(itemId).orElseThrow();
    }

    @Transactional
    public Armor createArmor(ArmorRequest request) {
        Armor armor = Armor.builder()
                .name(request.getName())
                .armorType(request.getType())
                .armorBonus(request.getArmorBonus())
                .maxDexBonus(request.getMaxDexBonus())
                .armorCheckPenalty(request.getArmorCheckPenalty())
                .arcaneSpellFailureChance(request.getArcaneSpellFailureChance())
                .build();

        if(armor.getBonuses() == null) {
            armor.setBonuses(new HashSet<>());
        }

        if(request.getEnhancement() > 0) {
            armor.getBonuses().add(UnifiedBonus.builder()
                    .bonusType(UnifiedBonusType.ARMOR_CLASS)
                    .item(armor)
                    .source(BonusSourceType.ITEM)
                    .amount(request.getEnhancement())
                    .build());
        }

        armor.updateReferences();
        armor = armorRepository.save(armor);
        return armorRepository.save(armor);
    }

    @Transactional
    public Accessory createAccessory(AccessoryRequest request) {
        Accessory accessory = Accessory.builder()
                .name(request.getName())
                .bonuses(new HashSet<>(request.getBonuses()))
                .accessoryType(request.getType())
                .build();

        accessory = accessoryRepository.save(accessory);
        return accessoryRepository.save(accessory);
    }

    @Transactional
    public Accessory createEnhancedAccessory(AccessoryType type, String name, List<UnifiedBonus> inputBonuses) {
        Accessory accessory = Accessory.builder()
                .accessoryType(type)
                .name(name)
                .bonuses(new HashSet<>(inputBonuses))
                .build();

        accessory = accessoryRepository.save(accessory);
        return accessoryRepository.save(accessory);
    }

    @Transactional
    public Armor createEnhancedArmor(ArmorCreationRequest request) {
        Armor armor = Armor.builder()
                .armorType(request.getType())
                .name(request.getName())
                .armorBonus(request.getArmorBonus())
                .maxDexBonus(request.getMaxDexBonus())
                .bonuses(new HashSet<>(request.getBonuses()))
                .armorCheckPenalty(request.getArmorCheckPenalty())
                .arcaneSpellFailureChance(request.getArcaneSpellFailureChance())
                .build();

        armor = armorRepository.save(armor);
        return armorRepository.save(armor);
    }

    public Armor createArmor(Armor armor) {
        return armorRepository.save(armor);
    }

    public List<Armor> getAllArmor() {
        return armorRepository.findAll();
    }

    public Accessory createAccessory(Accessory accessory) {
        //ensure all bonuses and the like if any are set to this accessory
        accessory.updateReferences();
        return accessoryRepository.save(accessory);
    }

    public List<Weapon> getAllWeapons() {
        return weaponRepository.findAll();
    }

    public List<Accessory> getAllAccessories() {
        return accessoryRepository.findAll();
    }

    public Weapon getWeapon(Long weaponId) {
        return weaponRepository.findById(weaponId)
                .orElseThrow(() -> new RuntimeException("Weapon not found: " + weaponId));
    }

    public Armor getArmor(Long armorId) {
        return armorRepository.findById(armorId)
                .orElseThrow(() -> new RuntimeException("Armor not found: " + armorId));
    }

    public Accessory getAccessory(Long accessoryId) {
        return accessoryRepository.findById(accessoryId)
                .orElseThrow(() -> new RuntimeException("Accessory not found: " + accessoryId));
    }


    @Transactional
    public Weapon updateWeapon(Long weaponId, Weapon weapon) {
        Weapon existingWeapon = weaponRepository.findById(weaponId)
                .orElseThrow(() -> new RuntimeException("Weapon not found: " + weaponId));

        existingWeapon.setName(weapon.getName());
        existingWeapon.setWeaponType(weapon.getWeaponType());
        existingWeapon.setProficiency(weapon.getProficiency());
        existingWeapon.setCategory(weapon.getCategory());
        existingWeapon.setDamageType(weapon.getDamageType());
        existingWeapon.setDamageDice(weapon.getDamageDice());
        existingWeapon.setCriticalMultiplier(weapon.getCriticalMultiplier());
        existingWeapon.setCriticalRange(weapon.getCriticalRange());
        existingWeapon.setHand(weapon.getHand());
        existingWeapon.setDamageDiceSmall(weapon.getDamageDiceSmall());
        existingWeapon.setRange(weapon.getRange());
        existingWeapon.setSpecial(weapon.getSpecial());
        existingWeapon.setCost(weapon.getCost());
        existingWeapon.setDescription(weapon.getDescription());
        existingWeapon.setWeight(weapon.getWeight());
        existingWeapon.setItemValue(weapon.getItemValue());
        existingWeapon.setRarity(weapon.getRarity());

        // THIS IS THE MISSING LINE - weaponProperties was never being updated!
        existingWeapon.setWeaponProperties(weapon.getWeaponProperties());

        if (weapon.getBonuses() != null) {
            // Use the improved bonus update method
            updateItemBonuses(existingWeapon, weapon.getBonuses());
        }

        return weaponRepository.save(existingWeapon);
    }
    @Transactional
    public Armor updateArmor(Long armorId, Armor armor) {
        Armor existingArmor = armorRepository.findById(armorId)
                .orElseThrow(() -> new RuntimeException("Armor not found: " + armorId));

        existingArmor.setName(armor.getName());
        existingArmor.setArmorType(armor.getArmorType());
        existingArmor.setArmorBonus(armor.getArmorBonus());
        existingArmor.setMaxDexBonus(armor.getMaxDexBonus());
        existingArmor.setArmorCheckPenalty(armor.getArmorCheckPenalty());
        existingArmor.setArcaneSpellFailureChance(armor.getArcaneSpellFailureChance());
        existingArmor.setDescription(armor.getDescription());
        existingArmor.setWeight(armor.getWeight());
        existingArmor.setItemValue(armor.getItemValue());
        existingArmor.setRarity(armor.getRarity());
        
        if (armor.getBonuses() != null) {
            // Use the improved bonus update method
            updateItemBonuses(existingArmor, armor.getBonuses());
        }
        
        return armorRepository.save(existingArmor);
    }

    @Transactional
    public Accessory updateAccessory(Long accessoryId, Accessory accessory) {
        Accessory existingAccessory = accessoryRepository.findById(accessoryId)
                .orElseThrow(() -> new RuntimeException("Accessory not found: " + accessoryId));

        existingAccessory.setName(accessory.getName());
        existingAccessory.setAccessoryType(accessory.getAccessoryType());
        existingAccessory.setDescription(accessory.getDescription());
        existingAccessory.setWeight(accessory.getWeight());
        existingAccessory.setItemValue(accessory.getItemValue());
        existingAccessory.setRarity(accessory.getRarity());

        if (accessory.getBonuses() != null) {
            // Use the improved bonus update method
            updateItemBonuses(existingAccessory, accessory.getBonuses());
        }
        
        return accessoryRepository.save(existingAccessory);
    }
    
    @Transactional
    public void deleteWeapon(Long weaponId) {
        Weapon weapon = weaponRepository.findById(weaponId)
                .orElseThrow(() -> new RuntimeException("Weapon not found: " + weaponId));
        
        // Clean up bonuses before deletion
        if (weapon.getBonuses() != null) {
            for (UnifiedBonus bonus : new ArrayList<>(weapon.getBonuses())) {
                bonus.setItem(null);
            }
            weapon.getBonuses().clear();
        }
        
        weaponRepository.delete(weapon);
    }

    @Transactional
    public void deleteArmor(Long armorId) {
        Armor armor = armorRepository.findById(armorId)
                .orElseThrow(() -> new RuntimeException("Armor not found: " + armorId));
        
        // Clean up bonuses before deletion
        if (armor.getBonuses() != null) {
            for (UnifiedBonus bonus : new ArrayList<>(armor.getBonuses())) {
                bonus.setItem(null);
            }
            armor.getBonuses().clear();
        }
        
        armorRepository.delete(armor);
    }

    @Transactional
    public void deleteAccessory(Long accessoryId) {
        Accessory accessory = accessoryRepository.findById(accessoryId)
                .orElseThrow(() -> new RuntimeException("Accessory not found: " + accessoryId));
        
        // Clean up bonuses before deletion
        if (accessory.getBonuses() != null) {
            for (UnifiedBonus bonus : new ArrayList<>(accessory.getBonuses())) {
                bonus.setItem(null);
            }
            accessory.getBonuses().clear();
        }
        
        accessoryRepository.delete(accessory);
    }
}
