package ai.elthoria.util;

import ai.elthoria.models.*;
import ai.elthoria.models.bonusapplication.UnifiedBonusApplication;
import ai.elthoria.models.hp.CombatantHP;
import ai.elthoria.models.items.*;
import lombok.NoArgsConstructor;
import ai.elthoria.models.*;
import ai.elthoria.models.items.*;
import ai.elthoria.models.npc.Attack;
import ai.elthoria.models.npc.Defense;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.models.npc.Offense;
import ai.elthoria.models.npc.Statistics;

import java.util.*;

/**
 * Utility class for converting NPCs to temporary RPGCharacters for bonus calculation purposes.
 */
@NoArgsConstructor
public class NPCConverter {

    public static RPGCharacter convertForBonusCalculation(NPC npc, CombatantHP combatantHP) {
        RPGCharacter character = new RPGCharacter();
        character.setName(npc.getName());
        
        // Create StatBlock
        StatBlock statBlock = new StatBlock();
        
        // Convert Statistics to Abilities
        Statistics stats = npc.getStatistics();
        if (stats != null) {
            Ability strength = createAbility(AbilityType.STRENGTH, stats.getStrength(), statBlock);
            Ability dexterity = createAbility(AbilityType.DEXTERITY, stats.getDexterity(), statBlock);
            Ability constitution = createAbility(AbilityType.CONSTITUTION, stats.getConstitution(), statBlock);
            Ability intelligence = createAbility(AbilityType.INTELLIGENCE, stats.getIntelligence(), statBlock);
            Ability wisdom = createAbility(AbilityType.WISDOM, stats.getWisdom(), statBlock);
            Ability charisma = createAbility(AbilityType.CHARISMA, stats.getCharisma(), statBlock);
            
            statBlock.getAbilities().add(strength);
            statBlock.getAbilities().add(dexterity);
            statBlock.getAbilities().add(constitution);
            statBlock.getAbilities().add(intelligence);
            statBlock.getAbilities().add(wisdom);
            statBlock.getAbilities().add(charisma);
        }

        // Handle Defense stats
        Defense defense = npc.getDefense();
        if (defense != null) {
            // Base AC
            int acValue = defense.getAc();
            UnifiedBonus acBonus = UnifiedBonus.builder()
                    .bonusType(UnifiedBonusType.ARMOR_CLASS)
                    .amount(acValue)
                    .source(BonusSourceType.DEFAULT_SETTING)
                    .build();
            addBonusApplication(statBlock, acBonus);

            // Touch AC
            UnifiedBonus touchAcBonus = UnifiedBonus.builder()
                    .bonusType(UnifiedBonusType.TOUCH_ARMOR_CLASS)
                    .amount(defense.getTouchAc())
                    .source(BonusSourceType.DEFAULT_SETTING)
                    .build();
            addBonusApplication(statBlock, touchAcBonus);

            // Flat-footed AC
            UnifiedBonus flatFootedBonus = UnifiedBonus.builder()
                    .bonusType(UnifiedBonusType.FLAT_FOOTED_ARMOR_CLASS)
                    .amount(defense.getFlatFootedAc())
                    .source(BonusSourceType.DEFAULT_SETTING)
                    .build();
            addBonusApplication(statBlock, flatFootedBonus);

            // Saves - use int values directly
            addSaveBonus(statBlock, UnifiedBonusType.FORTITUDE_SAVE, defense.getFortitudeSave());
            addSaveBonus(statBlock, UnifiedBonusType.REFLEX_SAVE, defense.getReflexSave());
            addSaveBonus(statBlock, UnifiedBonusType.WILL_SAVE, defense.getWillSave());
            
            // HP
            if (combatantHP != null) {
                statBlock.setHitPoints(combatantHP.getMaxHP());
            } else {
                try {
                    statBlock.setHitPoints(Integer.parseInt(defense.getHp()));
                } catch (NumberFormatException e) {
                    statBlock.setHitPoints(0);
                }
            }
        }

        // Set initiative modifier
        if (npc.getInitiativeModifier() != null) {
            try {
                int initMod = Integer.parseInt(npc.getInitiativeModifier().replaceAll("[^-\\d]", ""));
                UnifiedBonus initBonus = UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.INITIATIVE)
                        .amount(initMod)
                        .source(BonusSourceType.DEFAULT_SETTING)
                        .build();
                addBonusApplication(statBlock, initBonus);
            } catch (NumberFormatException e) {
                // Skip if not a valid number
            }
        }

        // Create and setup inventory
        Inventory inventory = new Inventory();
        inventory.setItems(new HashSet<>());
        character.setInventory(inventory);

        // Handle Combat Gear
        if (npc.getCombatGear() != null) {
            for (String itemName : npc.getCombatGear()) {
                Item item = parseItemFromString(itemName);
                if (item != null) {
                    InventoryItem invItem = createInventoryItem(inventory, item, true);
                    inventory.getItems().add(invItem);
                }
            }
        }

        // Handle Other Gear
        if (npc.getOtherGear() != null) {
            for (String itemName : npc.getOtherGear()) {
                Item item = parseItemFromString(itemName);
                if (item != null) {
                    InventoryItem invItem = createInventoryItem(inventory, item, false);
                    inventory.getItems().add(invItem);
                }
            }
        }

        // Handle Offense/attacks
        Offense offense = npc.getOffense();
        if (offense != null) {
            // Handle melee attacks
            if (offense.getMeleeAttacks() != null) {
                for (Attack attack : offense.getMeleeAttacks()) {
                    Weapon weapon = createWeaponFromAttack(attack, true);
                    if (weapon != null) {
                        InventoryItem invItem = createInventoryItem(inventory, weapon, true);
                        inventory.getItems().add(invItem);
                    }
                }
            }

            // Handle ranged attacks
            if (offense.getRangedAttacks() != null) {
                for (Attack attack : offense.getRangedAttacks()) {
                    Weapon weapon = createWeaponFromAttack(attack, false);
                    if (weapon != null) {
                        InventoryItem invItem = createInventoryItem(inventory, weapon, true);
                        inventory.getItems().add(invItem);
                    }
                }
            }
        }

        character.setStatBlock(statBlock);
        return character;
    }

    private static void addSaveBonus(StatBlock statBlock, UnifiedBonusType saveType, int amount) {
        UnifiedBonus bonus = UnifiedBonus.builder()
                .bonusType(saveType)
                .amount(amount)
                .source(BonusSourceType.DEFAULT_SETTING)
                .build();
        addBonusApplication(statBlock, bonus);
    }

    private static InventoryItem createInventoryItem(Inventory inventory, Item item, boolean equipped) {
        InventoryItem invItem = new InventoryItem();
        invItem.setInventory(inventory);
        invItem.setItem(item);
        invItem.setEquipped(equipped);
        invItem.setQuantity(1);
        return invItem;
    }

    private static Ability createAbility(AbilityType type, int score, StatBlock statBlock) {
        Ability ability = new Ability();
        ability.setType(type);
        ability.setBaseScore(score);
        ability.setTotalScore(score);
        ability.setBonuses(new ArrayList<>());
        ability.setStatBlock(statBlock);
        return ability;
    }

    private static void addBonusApplication(StatBlock statBlock, UnifiedBonus bonus) {
        UnifiedBonusApplication application = new UnifiedBonusApplication();
        application.setUnifiedBonus(bonus);
        application.setActive(true);
        application.setStatBlock(statBlock);
        application.setTemporary(false);
        statBlock.getBonusApplications().add(application);
    }

    private static Item parseItemFromString(String itemName) {
        if (itemName == null || itemName.trim().isEmpty()) {
            return null;
        }

        // Try to identify item type from name
        if (itemName.toLowerCase().contains("armor") || 
            itemName.toLowerCase().contains("shield") || 
            itemName.toLowerCase().contains("plate") || 
            itemName.toLowerCase().contains("mail")) {
            return createArmor(itemName);
        } else if (itemName.toLowerCase().contains("sword") || 
                   itemName.toLowerCase().contains("axe") || 
                   itemName.toLowerCase().contains("bow") || 
                   itemName.toLowerCase().contains("spear")) {
            return createBasicWeapon(itemName);
        } else {
            // Default to basic item
            Item item = new Item();
            item.setName(itemName);
            item.setBonuses(new HashSet<>());
            return item;
        }
    }

    private static Armor createArmor(String name) {
        Armor armor = new Armor();
        armor.setName(name);
        armor.setBonuses(new HashSet<>());
        
        // Add basic armor bonus
        UnifiedBonus armorBonus = UnifiedBonus.builder()
                .bonusType(UnifiedBonusType.ARMOR)
                .amount(2) // Default modest bonus
                .source(BonusSourceType.ITEM)
                .build();
        armorBonus.setItem(armor);
        armor.getBonuses().add(armorBonus);
        
        return armor;
    }

    private static Weapon createBasicWeapon(String name) {
        Weapon weapon = new Weapon();
        weapon.setName(name);
        weapon.setBonuses(new HashSet<>());
        
        // Add basic weapon bonus
        UnifiedBonus attackBonus = UnifiedBonus.builder()
                .bonusType(UnifiedBonusType.ATTACK)
                .amount(1) // Default modest bonus
                .source(BonusSourceType.ITEM)
                .build();
        attackBonus.setItem(weapon);
        weapon.getBonuses().add(attackBonus);
        
        return weapon;
    }

    private static Weapon createWeaponFromAttack(Attack attack, boolean isMelee) {
        if (attack == null || attack.getName() == null) {
            return null;
        }

        Weapon weapon = new Weapon();
        weapon.setName(attack.getName());
        weapon.setBonuses(new HashSet<>());
        weapon.setHand(Weapon.Hand.MAIN_HAND);

        // Set weapon properties
        Set<WeaponProperty> properties = new HashSet<>();
        if (isMelee) {
            properties.add(WeaponProperty.MELEE);
        } else {
            properties.add(WeaponProperty.RANGED);
        }
        weapon.setWeaponProperties(properties);

        // Parse attack bonus
        if (attack.getAttackBonus() != null) {
            try {
                int bonus = Integer.parseInt(attack.getAttackBonus().replaceAll("[^-\\d]", ""));
                UnifiedBonus attackBonus = UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.ATTACK)
                        .amount(bonus)
                        .source(BonusSourceType.ITEM)
                        .build();
                attackBonus.setItem(weapon);
                weapon.getBonuses().add(attackBonus);
            } catch (NumberFormatException e) {
                // Skip if not a valid number
            }
        }

        // Parse critical range if present
        if (attack.getCriticalRange() != null && !attack.getCriticalRange().isEmpty()) {
            String critRange = attack.getCriticalRange().replaceAll("[^\\d-]", "");
            String[] parts = critRange.split("-");
            try {
                if (parts.length > 1) {
                    weapon.setCriticalRange(Integer.parseInt(parts[0]));
                    weapon.setCriticalMultiplier(Integer.parseInt(parts[1]));
                } else if (parts.length == 1) {
                    weapon.setCriticalMultiplier(Integer.parseInt(parts[0]));
                    weapon.setCriticalRange(20); // Default critical range
                }
            } catch (NumberFormatException e) {
                weapon.setCriticalRange(20);
                weapon.setCriticalMultiplier(2);
            }
        }

        return weapon;
    }

    /**
     * Safely parse an integer from a string, returning 0 on failure.
     * Extracts the first numeric portion from strings like "15, touch 11, flat-footed 13"
     */
    private static int parseIntSafe(String value) {
        if (value == null || value.isEmpty()) {
            return 0;
        }
        // Try to extract first number from string
        String cleaned = value.replaceAll("[^-\\d].*", "").replaceAll("[^-\\d]", "");
        if (cleaned.isEmpty()) {
            // Try extracting just digits
            cleaned = value.replaceAll("[^\\d]", "");
        }
        if (cleaned.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(cleaned);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
