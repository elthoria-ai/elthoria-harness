package ai.elthoria.mcp;

import ai.elthoria.models.*;
import ai.elthoria.models.items.*;
import ai.elthoria.repositories.*;
import ai.elthoria.services.CharacterService;
import ai.elthoria.services.EquipmentService;
import ai.elthoria.services.InventoryService;
import ai.elthoria.services.ItemService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

import static ai.elthoria.mcp.McpToolRegistry.*;
import static ai.elthoria.mcp.McpToolWrapper.*;

/**
 * MCP Tools for Equipment and Inventory Management.
 *
 * Provides tools for:
 * - Equipping/unequipping weapons, armor, accessories
 * - Inventory management
 * - Gold management
 */
@Component
public class EquipmentMcpTools {

    @Autowired
    private CharacterService characterService;

    @Autowired
    private EquipmentService equipmentService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private ItemService itemService;

    @Autowired
    private WeaponRepository weaponRepository;

    @Autowired
    private ArmorRepository armorRepository;

    @Autowired
    private AccessoryRepository accessoryRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private McpToolWrapper toolWrapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                // Equip/unequip tools
                equipWeaponTool(),
                unequipWeaponTool(),
                equipArmorTool(),
                unequipArmorTool(),
                equipAccessoryTool(),
                getEquippedItemsTool(),
                updateGoldTool(),
                getInventoryTool(),
                // Item listing tools
                listWeaponsTool(),
                listArmorTool(),
                listAccessoriesTool(),
                listAllItemsTool(),
                // Item creation tools
                createWeaponTool(),
                createArmorTool(),
                createAccessoryTool(),
                // Item management tools
                getItemTool(),
                editItemTool(),
                deleteItemTool(),
                addBonusToItemTool(),
                removeBonusFromItemTool(),
                listItemBonusesTool(),
                // Inventory management
                addItemToInventoryTool(),
                removeItemFromInventoryTool()
        );
    }

    private McpServerFeatures.SyncToolSpecification equipWeaponTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "weapon_id": {
                        "type": "integer",
                        "description": "Weapon ID to equip"
                    }
                },
                "required": ["character_id", "weapon_id"]
            }
            """;

        Tool tool = new Tool(
                "equip_weapon",
                "Equip a weapon to a character",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                Long weaponId = McpToolRegistry.getRequiredLong(args, "weapon_id");

                Weapon weapon = weaponRepository.findById(weaponId)
                        .orElseThrow(() -> new RuntimeException("Weapon not found: " + weaponId));

                // Use the Long, Long signature
                RPGCharacter character = characterService.equipWeapon(characterId, weaponId);

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("equipped", true);
                result.put("character_id", characterId);
                result.put("weapon_id", weaponId);
                result.put("weapon_name", weapon.getName());

                // Create undo info to unequip the weapon
                Map<String, Object> undoParams = new LinkedHashMap<>();
                undoParams.put("characterId", characterId);
                undoParams.put("weaponId", weaponId);
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.removeRelationUndoInfo("character_weapon", undoParams);

                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification unequipWeaponTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "weapon_id": {
                        "type": "integer",
                        "description": "Weapon ID to unequip"
                    }
                },
                "required": ["character_id", "weapon_id"]
            }
            """;

        Tool tool = new Tool(
                "unequip_weapon",
                "Unequip a weapon from a character",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                Long weaponId = McpToolRegistry.getRequiredLong(args, "weapon_id");

                // Use the Long, Long signature
                RPGCharacter character = characterService.unequipWeapon(characterId, weaponId);

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("unequipped", true);
                result.put("character_id", characterId);
                result.put("weapon_id", weaponId);

                // Create undo info to re-equip the weapon
                Map<String, Object> undoParams = new LinkedHashMap<>();
                undoParams.put("characterId", characterId);
                undoParams.put("weaponId", weaponId);
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.addRelationUndoInfo("character_weapon", undoParams);

                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification equipArmorTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "armor_id": {
                        "type": "integer",
                        "description": "Armor ID to equip"
                    }
                },
                "required": ["character_id", "armor_id"]
            }
            """;

        Tool tool = new Tool(
                "equip_armor",
                "Equip armor to a character (replaces currently equipped armor)",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                Long armorId = McpToolRegistry.getRequiredLong(args, "armor_id");

                Armor armor = armorRepository.findById(armorId)
                        .orElseThrow(() -> new RuntimeException("Armor not found: " + armorId));

                // Use the Long, Long signature
                RPGCharacter character = characterService.equipArmor(characterId, armorId);

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("equipped", true);
                result.put("character_id", characterId);
                result.put("armor_id", armorId);
                result.put("armor_name", armor.getName());

                // Create undo info to unequip the armor
                Map<String, Object> undoParams = new LinkedHashMap<>();
                undoParams.put("characterId", characterId);
                undoParams.put("armorId", armorId);
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.removeRelationUndoInfo("character_armor", undoParams);

                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification unequipArmorTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "unequip_armor",
                "Unequip all armor from a character",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");

                // Track previous armor for undo
                RPGCharacter characterBefore = characterService.getCharacterById(characterId)
                        .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                Long previousArmorId = null;
                if (characterBefore.getInventory() != null && characterBefore.getInventory().getItems() != null) {
                    for (InventoryItem item : characterBefore.getInventory().getItems()) {
                        if (item.isEquipped() && item.getItem() instanceof Armor) {
                            previousArmorId = item.getItem().getId();
                            break;
                        }
                    }
                }

                // Use the Long signature
                RPGCharacter character = characterService.unequipCurrentArmor(characterId);

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("unequipped", true);
                result.put("character_id", characterId);

                // Create undo info to re-equip the armor (if there was one)
                McpActionLogService.UndoInfo undoInfo = null;
                if (previousArmorId != null) {
                    Map<String, Object> undoParams = new LinkedHashMap<>();
                    undoParams.put("characterId", characterId);
                    undoParams.put("armorId", previousArmorId);
                    undoInfo = McpToolWrapper.addRelationUndoInfo("character_armor", undoParams);
                }

                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification equipAccessoryTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "accessory_id": {
                        "type": "integer",
                        "description": "Accessory ID to equip"
                    }
                },
                "required": ["character_id", "accessory_id"]
            }
            """;

        Tool tool = new Tool(
                "equip_accessory",
                "Equip an accessory (ring, cloak, etc.) to a character",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                Long accessoryId = McpToolRegistry.getRequiredLong(args, "accessory_id");

                Accessory accessory = accessoryRepository.findById(accessoryId)
                        .orElseThrow(() -> new RuntimeException("Accessory not found: " + accessoryId));

                // Use the Long, Long, boolean signature
                RPGCharacter character = characterService.equipAccessory(characterId, accessoryId, true);

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("equipped", true);
                result.put("character_id", characterId);
                result.put("accessory_id", accessoryId);
                result.put("accessory_name", accessory.getName());

                // Create undo info to unequip the accessory
                Map<String, Object> undoParams = new LinkedHashMap<>();
                undoParams.put("characterId", characterId);
                undoParams.put("accessoryId", accessoryId);
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.removeRelationUndoInfo("character_accessory", undoParams);

                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification getEquippedItemsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "get_equipped_items",
                "Get all currently equipped items for a character",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);

                        // Get equipped items from inventory
                        Inventory inventory = character.getInventory();
                        List<Map<String, Object>> weapons = new ArrayList<>();
                        List<Map<String, Object>> armors = new ArrayList<>();
                        List<Map<String, Object>> accessories = new ArrayList<>();

                        if (inventory != null && inventory.getItems() != null) {
                            for (InventoryItem invItem : inventory.getItems()) {
                                if (invItem.isEquipped() && invItem.getItem() != null) {
                                    Item item = invItem.getItem();
                                    Map<String, Object> itemInfo = new LinkedHashMap<>();
                                    itemInfo.put("id", item.getId());
                                    itemInfo.put("name", item.getName());

                                    if (item instanceof Weapon) {
                                        Weapon w = (Weapon) item;
                                        itemInfo.put("damage", w.getDamageDice() != null ? w.getDamageDice().toString() : "");
                                        weapons.add(itemInfo);
                                    } else if (item instanceof Armor) {
                                        Armor a = (Armor) item;
                                        itemInfo.put("armor_bonus", a.getArmorBonus());
                                        armors.add(itemInfo);
                                    } else if (item instanceof Accessory) {
                                        accessories.add(itemInfo);
                                    }
                                }
                            }
                        }

                        result.put("weapons", weapons);
                        result.put("armor", armors.isEmpty() ? null : armors);
                        result.put("accessories", accessories);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification updateGoldTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "amount": {
                        "type": "integer",
                        "description": "Amount to add (positive) or subtract (negative)"
                    }
                },
                "required": ["character_id", "amount"]
            }
            """;

        Tool tool = new Tool(
                "update_gold",
                "Add or subtract gold from a character's inventory",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                Integer amount = McpToolRegistry.getRequiredInt(args, "amount");

                RPGCharacter character = characterService.getCharacterById(characterId)
                        .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                Inventory inventory = character.getInventory();
                if (inventory == null) {
                    return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult("Character has no inventory"));
                }

                int previousGold = inventory.getGold();
                int newGold = previousGold + amount;
                if (newGold < 0) {
                    return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult("Insufficient gold. Current: " + previousGold + ", trying to subtract: " + Math.abs(amount)));
                }

                inventory.setGold(newGold);
                // Use the Long, Inventory signature
                inventoryService.updateInventory(inventory.getId(), inventory);

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("character_id", characterId);
                result.put("previous_gold", previousGold);
                result.put("change", amount);
                result.put("new_gold", newGold);

                // Create undo info to revert gold
                Map<String, Object> previousState = new LinkedHashMap<>();
                previousState.put("gold", previousGold);
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.updateUndoInfo("inventory", inventory.getId(), previousState);

                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification getInventoryTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "get_inventory",
                "Get a character's inventory including gold and items",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        Inventory inventory = character.getInventory();
                        if (inventory == null) {
                            return McpToolRegistry.successResult(Map.of("character_id", characterId, "gold", 0, "items", List.of()), objectMapper);
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("gold", inventory.getGold());

                        List<Map<String, Object>> items = new ArrayList<>();
                        if (inventory.getItems() != null) {
                            for (InventoryItem item : inventory.getItems()) {
                                if (item.getItem() != null) {
                                    Map<String, Object> itemInfo = new LinkedHashMap<>();
                                    itemInfo.put("id", item.getItem().getId());
                                    itemInfo.put("name", item.getItem().getName());
                                    itemInfo.put("quantity", item.getQuantity());
                                    itemInfo.put("equipped", item.isEquipped());
                                    items.add(itemInfo);
                                }
                            }
                        }
                        result.put("items", items);

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== ITEM LISTING TOOLS ====================

    private McpServerFeatures.SyncToolSpecification listWeaponsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "list_weapons",
                "List all available weapons in the campaign",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        List<Weapon> weapons = itemService.getAllWeapons();

                        List<Map<String, Object>> results = weapons.stream()
                                .map(this::createWeaponSummary)
                                .collect(Collectors.toList());

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("count", results.size());
                        response.put("weapons", results);

                        return McpToolRegistry.successResult(response, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listArmorTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "list_armor",
                "List all available armor in the campaign",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        List<Armor> armors = itemService.getAllArmor();

                        List<Map<String, Object>> results = armors.stream()
                                .map(this::createArmorSummary)
                                .collect(Collectors.toList());

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("count", results.size());
                        response.put("armor", results);

                        return McpToolRegistry.successResult(response, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listAccessoriesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "list_accessories",
                "List all available accessories (rings, cloaks, etc.) in the campaign",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        List<Accessory> accessories = itemService.getAllAccessories();

                        List<Map<String, Object>> results = accessories.stream()
                                .map(this::createAccessorySummary)
                                .collect(Collectors.toList());

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("count", results.size());
                        response.put("accessories", results);

                        return McpToolRegistry.successResult(response, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listAllItemsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "list_all_items",
                "List all items (weapons, armor, and accessories) in the campaign",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        List<Item> items = itemService.getAllItems();

                        List<Map<String, Object>> results = items.stream()
                                .map(this::createItemSummary)
                                .collect(Collectors.toList());

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("count", results.size());
                        response.put("items", results);

                        return McpToolRegistry.successResult(response, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== ITEM CREATION TOOLS ====================

    private McpServerFeatures.SyncToolSpecification createWeaponTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "name": {
                        "type": "string",
                        "description": "Weapon name (e.g., '+1 Longsword', 'Masterwork Greataxe')"
                    },
                    "weapon_type": {
                        "type": "string",
                        "enum": ["SLASHING", "PIERCING", "BLUDGEONING"],
                        "description": "Weapon damage type"
                    },
                    "proficiency": {
                        "type": "string",
                        "enum": ["SIMPLE", "MARTIAL", "EXOTIC"],
                        "description": "Weapon proficiency category"
                    },
                    "category": {
                        "type": "string",
                        "enum": ["UNARMED", "LIGHT", "ONE_HANDED", "TWO_HANDED", "RANGED"],
                        "description": "Weapon category"
                    },
                    "damage_dice": {
                        "type": "string",
                        "description": "Damage dice (e.g., '1d8', '2d6')"
                    },
                    "critical_multiplier": {
                        "type": "integer",
                        "description": "Critical hit multiplier (e.g., 2 for x2, 3 for x3)"
                    },
                    "critical_range": {
                        "type": "integer",
                        "description": "Critical threat range minimum (e.g., 19 for 19-20)"
                    },
                    "enhancement": {
                        "type": "integer",
                        "description": "Enhancement bonus (1-5)"
                    },
                    "hand": {
                        "type": "string",
                        "enum": ["MAIN_HAND", "OFF_HAND", "TWO_HANDED"],
                        "description": "Hand slot"
                    }
                },
                "required": ["name"]
            }
            """;

        Tool tool = new Tool(
                "create_weapon",
                "Create a new weapon",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                String name = McpToolRegistry.getRequiredString(args, "name");
                String weaponTypeStr = McpToolRegistry.getOptionalString(args, "weapon_type");
                String proficiencyStr = McpToolRegistry.getOptionalString(args, "proficiency");
                String categoryStr = McpToolRegistry.getOptionalString(args, "category");
                String damageDice = McpToolRegistry.getOptionalString(args, "damage_dice");
                Integer critMultiplier = McpToolRegistry.getOptionalInt(args, "critical_multiplier");
                Integer critRange = McpToolRegistry.getOptionalInt(args, "critical_range");
                Integer enhancement = McpToolRegistry.getOptionalInt(args, "enhancement");
                String handStr = McpToolRegistry.getOptionalString(args, "hand");

                Weapon.WeaponBuilder builder = Weapon.builder()
                        .name(name)
                        .bonuses(new HashSet<>());

                if (weaponTypeStr != null) {
                    builder.damageType(DamageType.valueOf(weaponTypeStr));
                }
                if (proficiencyStr != null) {
                    builder.proficiency(WeaponProficiency.valueOf(proficiencyStr));
                }
                if (categoryStr != null) {
                    builder.category(WeaponCategory.valueOf(categoryStr));
                }
                if (damageDice != null) {
                    builder.damageDice(Dice.fromString(damageDice));
                }
                if (critMultiplier != null) {
                    builder.criticalMultiplier(critMultiplier);
                }
                if (critRange != null) {
                    builder.criticalRange(critRange);
                }
                if (handStr != null) {
                    builder.hand(Weapon.Hand.valueOf(handStr));
                }

                Weapon weapon = builder.build();

                // Add enhancement bonuses if specified
                if (enhancement != null && enhancement > 0) {
                    Weapon.Hand hand = handStr != null ? Weapon.Hand.valueOf(handStr) : Weapon.Hand.MAIN_HAND;
                    UnifiedBonusType attackType = (hand == Weapon.Hand.MAIN_HAND || hand == Weapon.Hand.TWO_HANDED)
                            ? UnifiedBonusType.ATTACK : UnifiedBonusType.OFFHAND;

                    weapon.getBonuses().add(UnifiedBonus.builder()
                            .bonusType(attackType)
                            .amount(enhancement)
                            .source(BonusSourceType.ITEM)
                            .item(weapon)
                            .build());
                    weapon.getBonuses().add(UnifiedBonus.builder()
                            .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                            .amount(enhancement)
                            .source(BonusSourceType.ITEM)
                            .item(weapon)
                            .build());
                }

                Weapon savedWeapon = itemService.createWeapon(weapon);

                // Create undo info to delete the weapon
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.createUndoInfo("weapon", savedWeapon.getId());

                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(createWeaponSummary(savedWeapon), objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification createArmorTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "name": {
                        "type": "string",
                        "description": "Armor name (e.g., '+1 Full Plate', 'Mithral Chain Shirt')"
                    },
                    "armor_type": {
                        "type": "string",
                        "enum": ["LIGHT", "MEDIUM", "HEAVY", "SHIELD"],
                        "description": "Armor category"
                    },
                    "armor_bonus": {
                        "type": "integer",
                        "description": "Base armor bonus to AC"
                    },
                    "max_dex_bonus": {
                        "type": "integer",
                        "description": "Maximum DEX bonus allowed"
                    },
                    "armor_check_penalty": {
                        "type": "integer",
                        "description": "Armor check penalty (as negative number)"
                    },
                    "arcane_spell_failure": {
                        "type": "integer",
                        "description": "Arcane spell failure chance (0-100)"
                    },
                    "enhancement": {
                        "type": "integer",
                        "description": "Enhancement bonus (1-5)"
                    }
                },
                "required": ["name"]
            }
            """;

        Tool tool = new Tool(
                "create_armor",
                "Create new armor",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                String name = McpToolRegistry.getRequiredString(args, "name");
                String armorTypeStr = McpToolRegistry.getOptionalString(args, "armor_type");
                Integer armorBonus = McpToolRegistry.getOptionalInt(args, "armor_bonus");
                Integer maxDexBonus = McpToolRegistry.getOptionalInt(args, "max_dex_bonus");
                Integer armorCheckPenalty = McpToolRegistry.getOptionalInt(args, "armor_check_penalty");
                Integer arcaneSpellFailure = McpToolRegistry.getOptionalInt(args, "arcane_spell_failure");
                Integer enhancement = McpToolRegistry.getOptionalInt(args, "enhancement");

                Armor.ArmorBuilder builder = Armor.builder()
                        .name(name)
                        .bonuses(new HashSet<>());

                if (armorTypeStr != null) {
                    builder.armorType(ArmorType.valueOf(armorTypeStr));
                }
                if (armorBonus != null) {
                    builder.armorBonus(armorBonus);
                }
                if (maxDexBonus != null) {
                    builder.maxDexBonus(maxDexBonus);
                }
                if (armorCheckPenalty != null) {
                    builder.armorCheckPenalty(armorCheckPenalty);
                }
                if (arcaneSpellFailure != null) {
                    builder.arcaneSpellFailureChance(arcaneSpellFailure);
                }

                Armor armor = builder.build();

                // Add enhancement bonus if specified
                if (enhancement != null && enhancement > 0) {
                    armor.getBonuses().add(UnifiedBonus.builder()
                            .bonusType(UnifiedBonusType.ARMOR_CLASS)
                            .amount(enhancement)
                            .source(BonusSourceType.ITEM)
                            .item(armor)
                            .build());
                }

                Armor savedArmor = itemService.createArmor(armor);

                // Create undo info to delete the armor
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.createUndoInfo("armor", savedArmor.getId());

                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(createArmorSummary(savedArmor), objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification createAccessoryTool() {
        // Build enum dynamically from all UnifiedBonusType values
        String allBonusTypes = Arrays.stream(UnifiedBonusType.values())
                .map(Enum::name)
                .map(s -> "\"" + s + "\"")
                .collect(Collectors.joining(", "));

        String schema = """
            {
                "type": "object",
                "properties": {
                    "name": {
                        "type": "string",
                        "description": "Accessory name (e.g., 'Ring of Protection +1', 'Cloak of Resistance +2')"
                    },
                    "accessory_type": {
                        "type": "string",
                        "enum": ["RING", "AMULET", "CLOAK", "BELT", "BOOTS", "BRACERS", "GLOVES", "HEADBAND", "HELM", "IOUN_STONE", "OTHER"],
                        "description": "Type of accessory slot"
                    },
                    "bonus_type": {
                        "type": "string",
                        "enum": [%s],
                        "description": "Type of bonus this accessory provides. Common types: ATTACK, OFFHAND, DAMAGE_BONUS, OFF_HAND_DAMAGE_BONUS, ARMOR_CLASS, saves, INITIATIVE, HIT_POINTS, SPEED, CMB, CMD. Use ENHANCEMENT/MORALE/etc with ability_type for ability score bonuses. Use *_RESISTANCE types for energy/damage resistances."
                    },
                    "bonus_amount": {
                        "type": "integer",
                        "description": "Bonus amount (for resistances, this is the resistance value). Use positive for bonuses, negative for penalties."
                    },
                    "ability_type": {
                        "type": "string",
                        "enum": ["STRENGTH", "DEXTERITY", "CONSTITUTION", "INTELLIGENCE", "WISDOM", "CHARISMA"],
                        "description": "Ability type (for ability score bonuses)"
                    }
                },
                "required": ["name"]
            }
            """.formatted(allBonusTypes);

        Tool tool = new Tool(
                "create_accessory",
                "Create a new accessory (ring, cloak, etc.)",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                String name = McpToolRegistry.getRequiredString(args, "name");
                String accessoryTypeStr = McpToolRegistry.getOptionalString(args, "accessory_type");
                String bonusTypeStr = McpToolRegistry.getOptionalString(args, "bonus_type");
                Integer bonusAmount = McpToolRegistry.getOptionalInt(args, "bonus_amount");
                String abilityTypeStr = McpToolRegistry.getOptionalString(args, "ability_type");

                Accessory.AccessoryBuilder builder = Accessory.builder()
                        .name(name)
                        .bonuses(new HashSet<>());

                if (accessoryTypeStr != null) {
                    builder.accessoryType(AccessoryType.valueOf(accessoryTypeStr));
                }

                Accessory accessory = builder.build();

                // Add bonus if specified
                if (bonusTypeStr != null && bonusAmount != null) {
                    UnifiedBonus.UnifiedBonusBuilder bonusBuilder = UnifiedBonus.builder()
                            .bonusType(UnifiedBonusType.valueOf(bonusTypeStr))
                            .amount(bonusAmount)
                            .source(BonusSourceType.ITEM)
                            .item(accessory);

                    if (abilityTypeStr != null) {
                        bonusBuilder.directAbilityType(AbilityType.valueOf(abilityTypeStr));
                    }

                    accessory.getBonuses().add(bonusBuilder.build());
                }

                Accessory savedAccessory = itemService.createAccessory(accessory);

                // Create undo info to delete the accessory
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.createUndoInfo("accessory", savedAccessory.getId());

                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(createAccessorySummary(savedAccessory), objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    // ==================== ITEM MANAGEMENT TOOLS ====================

    private McpServerFeatures.SyncToolSpecification getItemTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "item_id": {
                        "type": "integer",
                        "description": "Item ID"
                    }
                },
                "required": ["item_id"]
            }
            """;

        Tool tool = new Tool(
                "get_item",
                "Get detailed information about a specific item",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long itemId = McpToolRegistry.getRequiredLong(args, "item_id");

                        Item item = itemService.getItem(itemId);

                        return McpToolRegistry.successResult(createDetailedItemInfo(item), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification editItemTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "item_id": {
                        "type": "integer",
                        "description": "Item ID to edit"
                    },
                    "name": {
                        "type": "string",
                        "description": "New item name"
                    },
                    "description": {
                        "type": "string",
                        "description": "New item description"
                    },
                    "weight": {
                        "type": "integer",
                        "description": "New weight in pounds"
                    },
                    "value": {
                        "type": "integer",
                        "description": "New gold piece value"
                    },
                    "rarity": {
                        "type": "string",
                        "description": "New item rarity"
                    },
                    "weapon_type": {
                        "type": "string",
                        "enum": ["SLASHING", "PIERCING", "BLUDGEONING"],
                        "description": "For weapons: new damage type"
                    },
                    "damage_dice": {
                        "type": "string",
                        "description": "For weapons: new damage dice (e.g., '1d8', '2d6')"
                    },
                    "critical_multiplier": {
                        "type": "integer",
                        "description": "For weapons: new critical multiplier (2, 3, or 4)"
                    },
                    "critical_range": {
                        "type": "integer",
                        "description": "For weapons: new critical threat range minimum (e.g., 19 for 19-20)"
                    },
                    "armor_bonus": {
                        "type": "integer",
                        "description": "For armor: new armor bonus to AC"
                    },
                    "max_dex_bonus": {
                        "type": "integer",
                        "description": "For armor: new maximum DEX bonus"
                    },
                    "armor_check_penalty": {
                        "type": "integer",
                        "description": "For armor: new armor check penalty (as negative number)"
                    },
                    "arcane_spell_failure": {
                        "type": "integer",
                        "description": "For armor: new arcane spell failure chance (0-100)"
                    },
                    "accessory_type": {
                        "type": "string",
                        "enum": ["RING", "AMULET", "CLOAK", "BELT", "BOOTS", "BRACERS", "GLOVES", "HEADBAND", "HELM", "IOUN_STONE", "OTHER"],
                        "description": "For accessories: new accessory slot type"
                    }
                },
                "required": ["item_id"]
            }
            """;

        Tool tool = new Tool(
                "edit_item",
                "Edit an existing item (weapon, armor, or accessory) properties",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long itemId = McpToolRegistry.getRequiredLong(args, "item_id");

                        Item existingItem = itemService.getItem(itemId);
                        if (existingItem == null) {
                            return McpToolRegistry.errorResult("Item not found: " + itemId);
                        }

                        // Common item properties
                        String name = McpToolRegistry.getOptionalString(args, "name");
                        String description = McpToolRegistry.getOptionalString(args, "description");
                        Integer weight = McpToolRegistry.getOptionalInt(args, "weight");
                        Integer value = McpToolRegistry.getOptionalInt(args, "value");
                        String rarity = McpToolRegistry.getOptionalString(args, "rarity");

                        if (name != null) existingItem.setName(name);
                        if (description != null) existingItem.setDescription(description);
                        if (weight != null) existingItem.setWeight(weight);
                        if (value != null) existingItem.setItemValue(value);
                        if (rarity != null) existingItem.setRarity(rarity);

                        // Weapon-specific properties
                        if (existingItem instanceof Weapon) {
                            Weapon weapon = (Weapon) existingItem;
                            String weaponTypeStr = McpToolRegistry.getOptionalString(args, "weapon_type");
                            String damageDice = McpToolRegistry.getOptionalString(args, "damage_dice");
                            Integer critMultiplier = McpToolRegistry.getOptionalInt(args, "critical_multiplier");
                            Integer critRange = McpToolRegistry.getOptionalInt(args, "critical_range");

                            if (weaponTypeStr != null) weapon.setDamageType(DamageType.valueOf(weaponTypeStr));
                            if (damageDice != null) weapon.setDamageDice(Dice.fromString(damageDice));
                            if (critMultiplier != null) weapon.setCriticalMultiplier(critMultiplier);
                            if (critRange != null) weapon.setCriticalRange(critRange);
                        }

                        // Armor-specific properties
                        if (existingItem instanceof Armor) {
                            Armor armor = (Armor) existingItem;
                            Integer armorBonus = McpToolRegistry.getOptionalInt(args, "armor_bonus");
                            Integer maxDexBonus = McpToolRegistry.getOptionalInt(args, "max_dex_bonus");
                            Integer armorCheckPenalty = McpToolRegistry.getOptionalInt(args, "armor_check_penalty");
                            Integer arcaneSpellFailure = McpToolRegistry.getOptionalInt(args, "arcane_spell_failure");

                            if (armorBonus != null) armor.setArmorBonus(armorBonus);
                            if (maxDexBonus != null) armor.setMaxDexBonus(maxDexBonus);
                            if (armorCheckPenalty != null) armor.setArmorCheckPenalty(armorCheckPenalty);
                            if (arcaneSpellFailure != null) armor.setArcaneSpellFailureChance(arcaneSpellFailure);
                        }

                        // Accessory-specific properties
                        if (existingItem instanceof Accessory) {
                            Accessory accessory = (Accessory) existingItem;
                            String accessoryTypeStr = McpToolRegistry.getOptionalString(args, "accessory_type");

                            if (accessoryTypeStr != null) accessory.setAccessoryType(AccessoryType.valueOf(accessoryTypeStr));
                        }

                        Item savedItem = itemService.updateItem(itemId, existingItem);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("updated", true);
                        result.put("item_id", savedItem.getId());
                        result.put("item_name", savedItem.getName());
                        result.put("item_type", savedItem instanceof Weapon ? "WEAPON" :
                                                savedItem instanceof Armor ? "ARMOR" :
                                                savedItem instanceof Accessory ? "ACCESSORY" : "ITEM");

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification deleteItemTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "item_id": {
                        "type": "integer",
                        "description": "Item ID to delete"
                    }
                },
                "required": ["item_id"]
            }
            """;

        Tool tool = new Tool(
                "delete_item",
                "Delete an item from the campaign",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long itemId = McpToolRegistry.getRequiredLong(args, "item_id");

                // Capture previous state for undo
                Item item = itemService.getItem(itemId);
                String itemType = item instanceof Weapon ? "weapon" :
                                  item instanceof Armor ? "armor" :
                                  item instanceof Accessory ? "accessory" : "item";

                itemService.deleteItem(itemId);

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("deleted", true);
                result.put("item_id", itemId);

                // Create undo info to restore the item
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.deleteUndoInfo(itemType, item);

                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification addBonusToItemTool() {
        // Build enum dynamically from all UnifiedBonusType values
        String allBonusTypes = Arrays.stream(UnifiedBonusType.values())
                .map(Enum::name)
                .map(s -> "\"" + s + "\"")
                .collect(Collectors.joining(", "));

        String schema = """
            {
                "type": "object",
                "properties": {
                    "item_id": {
                        "type": "integer",
                        "description": "Item ID"
                    },
                    "bonus_type": {
                        "type": "string",
                        "enum": [%s],
                        "description": "Type of bonus. Common types: ATTACK, OFFHAND, DAMAGE_BONUS, OFF_HAND_DAMAGE_BONUS, ARMOR_CLASS, saves, INITIATIVE, HIT_POINTS, SPEED, CMB, CMD. Use ENHANCEMENT/MORALE/etc with ability_type for ability score bonuses. Use *_RESISTANCE types for energy/damage resistances."
                    },
                    "amount": {
                        "type": "integer",
                        "description": "Bonus amount (for resistances, this is the resistance value). Use positive for bonuses, negative for penalties."
                    },
                    "ability_type": {
                        "type": "string",
                        "enum": ["STRENGTH", "DEXTERITY", "CONSTITUTION", "INTELLIGENCE", "WISDOM", "CHARISMA"],
                        "description": "Ability type (for ability score bonuses)"
                    }
                },
                "required": ["item_id", "bonus_type", "amount"]
            }
            """.formatted(allBonusTypes);

        Tool tool = new Tool(
                "add_bonus_to_item",
                "Add a bonus effect to an item",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long itemId = McpToolRegistry.getRequiredLong(args, "item_id");
                String bonusTypeStr = McpToolRegistry.getRequiredString(args, "bonus_type");
                Integer amount = McpToolRegistry.getRequiredInt(args, "amount");
                String abilityTypeStr = McpToolRegistry.getOptionalString(args, "ability_type");

                UnifiedBonus.UnifiedBonusBuilder bonusBuilder = UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.valueOf(bonusTypeStr))
                        .amount(amount)
                        .source(BonusSourceType.ITEM);

                if (abilityTypeStr != null) {
                    bonusBuilder.directAbilityType(AbilityType.valueOf(abilityTypeStr));
                }

                Item updatedItem = itemService.addBonusToItem(itemId, bonusBuilder.build());

                // Find the newly added bonus ID for undo
                Long newBonusId = null;
                if (updatedItem.getBonuses() != null) {
                    for (UnifiedBonus bonus : updatedItem.getBonuses()) {
                        if (bonus.getBonusType().name().equals(bonusTypeStr) && bonus.getAmount() == amount) {
                            newBonusId = bonus.getId();
                            break;
                        }
                    }
                }

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("added", true);
                result.put("item_id", itemId);
                result.put("item_name", updatedItem.getName());
                result.put("bonus_count", updatedItem.getBonuses() != null ? updatedItem.getBonuses().size() : 0);

                // Create undo info to remove the bonus
                Map<String, Object> undoParams = new LinkedHashMap<>();
                undoParams.put("itemId", itemId);
                undoParams.put("bonusId", newBonusId);
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.removeRelationUndoInfo("item_bonus", undoParams);

                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification removeBonusFromItemTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "item_id": {
                        "type": "integer",
                        "description": "Item ID"
                    },
                    "bonus_id": {
                        "type": "integer",
                        "description": "Bonus ID to remove"
                    }
                },
                "required": ["item_id", "bonus_id"]
            }
            """;

        Tool tool = new Tool(
                "remove_bonus_from_item",
                "Remove a bonus effect from an item",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long itemId = McpToolRegistry.getRequiredLong(args, "item_id");
                Long bonusId = McpToolRegistry.getRequiredLong(args, "bonus_id");

                // Capture bonus details for undo
                Item item = itemService.getItem(itemId);
                UnifiedBonus bonusToRemove = null;
                if (item.getBonuses() != null) {
                    for (UnifiedBonus bonus : item.getBonuses()) {
                        if (bonus.getId() == bonusId.longValue()) {
                            bonusToRemove = bonus;
                            break;
                        }
                    }
                }

                Item updatedItem = itemService.removeBonusFromItem(itemId, bonusId);

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("removed", true);
                result.put("item_id", itemId);
                result.put("bonus_id", bonusId);

                // Create undo info to re-add the bonus
                Map<String, Object> undoParams = new LinkedHashMap<>();
                undoParams.put("itemId", itemId);
                if (bonusToRemove != null) {
                    undoParams.put("bonusType", bonusToRemove.getBonusType() != null ? bonusToRemove.getBonusType().name() : null);
                    undoParams.put("amount", bonusToRemove.getAmount());
                    if (bonusToRemove.getDirectAbilityType() != null) {
                        undoParams.put("abilityType", bonusToRemove.getDirectAbilityType().name());
                    }
                }
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.addRelationUndoInfo("item_bonus", undoParams);

                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification listItemBonusesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "item_id": {
                        "type": "integer",
                        "description": "Item ID to get bonuses for"
                    }
                },
                "required": ["item_id"]
            }
            """;

        Tool tool = new Tool(
                "list_item_bonuses",
                "List all bonuses provided by an item (weapon, armor, or accessory)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long itemId = McpToolRegistry.getRequiredLong(args, "item_id");

                        Item item = itemService.getItem(itemId);
                        if (item == null) {
                            return McpToolRegistry.errorResult("Item not found: " + itemId);
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("item_id", item.getId());
                        result.put("item_name", item.getName());
                        result.put("item_type", item instanceof Weapon ? "WEAPON" :
                                                item instanceof Armor ? "ARMOR" :
                                                item instanceof Accessory ? "ACCESSORY" : "ITEM");

                        List<Map<String, Object>> bonusList = new ArrayList<>();
                        if (item.getBonuses() != null) {
                            for (UnifiedBonus bonus : item.getBonuses()) {
                                Map<String, Object> bonusInfo = new LinkedHashMap<>();
                                bonusInfo.put("id", bonus.getId());
                                bonusInfo.put("bonus_type", bonus.getBonusType() != null ? bonus.getBonusType().name() : null);
                                bonusInfo.put("amount", bonus.getAmount());
                                bonusInfo.put("ability_type", bonus.getDirectAbilityType() != null ? bonus.getDirectAbilityType().name() : null);
                                bonusInfo.put("source", bonus.getSource());
                                bonusList.add(bonusInfo);
                            }
                        }
                        result.put("bonuses", bonusList);
                        result.put("bonus_count", bonusList.size());

                        return McpToolRegistry.successResult(result, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== INVENTORY MANAGEMENT TOOLS ====================

    private McpServerFeatures.SyncToolSpecification addItemToInventoryTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "item_id": {
                        "type": "integer",
                        "description": "Item ID to add"
                    },
                    "quantity": {
                        "type": "integer",
                        "description": "Quantity to add (default 1)"
                    }
                },
                "required": ["character_id", "item_id"]
            }
            """;

        Tool tool = new Tool(
                "add_item_to_inventory",
                "Add an item to a character's inventory",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                Long itemId = McpToolRegistry.getRequiredLong(args, "item_id");
                Integer quantity = McpToolRegistry.getOptionalInt(args, "quantity");

                RPGCharacter character = characterService.getCharacterById(characterId)
                        .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                Item item = itemService.getItem(itemId);

                Inventory inventory = character.getInventory();
                if (inventory == null) {
                    return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult("Character has no inventory"));
                }

                int qty = quantity != null ? quantity : 1;
                inventoryService.addItemToInventory(inventory, item, qty);
                inventoryService.updateInventory(inventory.getId(), inventory);

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("added", true);
                result.put("character_id", characterId);
                result.put("item_id", itemId);
                result.put("item_name", item.getName());
                result.put("quantity", qty);

                // Create undo info to remove the item
                Map<String, Object> undoParams = new LinkedHashMap<>();
                undoParams.put("characterId", characterId);
                undoParams.put("itemId", itemId);
                undoParams.put("quantity", qty);
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.removeRelationUndoInfo("character_item", undoParams);

                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification removeItemFromInventoryTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "item_id": {
                        "type": "integer",
                        "description": "Item ID to remove"
                    },
                    "quantity": {
                        "type": "integer",
                        "description": "Quantity to remove (default 1, use -1 for all)"
                    }
                },
                "required": ["character_id", "item_id"]
            }
            """;

        Tool tool = new Tool(
                "remove_item_from_inventory",
                "Remove an item from a character's inventory",
                schema
        );

        return toolWrapper.wrapUndoable(tool, (exchange, args) -> {
            try {
                Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                Long itemId = McpToolRegistry.getRequiredLong(args, "item_id");
                Integer quantity = McpToolRegistry.getOptionalInt(args, "quantity");

                RPGCharacter character = characterService.getCharacterById(characterId)
                        .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                Inventory inventory = character.getInventory();
                if (inventory == null) {
                    return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult("Character has no inventory"));
                }

                // Find and remove the item from inventory
                int qtyToRemove = quantity != null ? quantity : 1;
                int actualQtyRemoved = 0;
                boolean removed = false;
                if (inventory.getItems() != null) {
                    for (InventoryItem invItem : inventory.getItems()) {
                        if (invItem.getItem() != null && invItem.getItem().getId() == itemId) {
                            if (qtyToRemove < 0 || invItem.getQuantity() <= qtyToRemove) {
                                // Remove all
                                actualQtyRemoved = invItem.getQuantity();
                                inventory.getItems().remove(invItem);
                            } else {
                                // Reduce quantity
                                actualQtyRemoved = qtyToRemove;
                                invItem.setQuantity(invItem.getQuantity() - qtyToRemove);
                            }
                            removed = true;
                            break;
                        }
                    }
                }

                if (!removed) {
                    return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult("Item not found in inventory"));
                }

                inventoryService.updateInventory(inventory.getId(), inventory);

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("removed", true);
                result.put("character_id", characterId);
                result.put("item_id", itemId);
                result.put("quantity", actualQtyRemoved);

                // Create undo info to re-add the item
                Map<String, Object> undoParams = new LinkedHashMap<>();
                undoParams.put("characterId", characterId);
                undoParams.put("itemId", itemId);
                undoParams.put("quantity", actualQtyRemoved);
                McpActionLogService.UndoInfo undoInfo = McpToolWrapper.addRelationUndoInfo("character_item", undoParams);

                return McpToolWrapper.UndoableResult.of(McpToolRegistry.successResult(result, objectMapper), undoInfo);
            } catch (Exception e) {
                return McpToolWrapper.UndoableResult.notUndoable(McpToolRegistry.errorResult(e.getMessage()));
            }
        });
    }

    // ==================== HELPER METHODS ====================

    private Map<String, Object> createWeaponSummary(Weapon weapon) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", weapon.getId());
        summary.put("name", weapon.getName());
        summary.put("type", "WEAPON");
        summary.put("damage", weapon.getDamageDice() != null ? weapon.getDamageDice().toString() : null);
        summary.put("damage_type", weapon.getDamageType() != null ? weapon.getDamageType().name() : null);
        summary.put("proficiency", weapon.getProficiency() != null ? weapon.getProficiency().name() : null);
        summary.put("category", weapon.getCategory() != null ? weapon.getCategory().name() : null);
        summary.put("critical", weapon.getCriticalRange() + "-20/x" + weapon.getCriticalMultiplier());
        summary.put("bonus_count", weapon.getBonuses() != null ? weapon.getBonuses().size() : 0);
        return summary;
    }

    private Map<String, Object> createArmorSummary(Armor armor) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", armor.getId());
        summary.put("name", armor.getName());
        summary.put("type", "ARMOR");
        summary.put("armor_type", armor.getArmorType() != null ? armor.getArmorType().name() : null);
        summary.put("armor_bonus", armor.getArmorBonus());
        summary.put("max_dex", armor.getMaxDexBonus());
        summary.put("check_penalty", armor.getArmorCheckPenalty());
        summary.put("spell_failure", armor.getArcaneSpellFailureChance());
        summary.put("bonus_count", armor.getBonuses() != null ? armor.getBonuses().size() : 0);
        return summary;
    }

    private Map<String, Object> createAccessorySummary(Accessory accessory) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", accessory.getId());
        summary.put("name", accessory.getName());
        summary.put("type", "ACCESSORY");
        summary.put("accessory_type", accessory.getAccessoryType() != null ? accessory.getAccessoryType().name() : null);
        summary.put("bonus_count", accessory.getBonuses() != null ? accessory.getBonuses().size() : 0);
        return summary;
    }

    private Map<String, Object> createItemSummary(Item item) {
        if (item instanceof Weapon) {
            return createWeaponSummary((Weapon) item);
        } else if (item instanceof Armor) {
            return createArmorSummary((Armor) item);
        } else if (item instanceof Accessory) {
            return createAccessorySummary((Accessory) item);
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", item.getId());
        summary.put("name", item.getName());
        summary.put("type", "ITEM");
        summary.put("bonus_count", item.getBonuses() != null ? item.getBonuses().size() : 0);
        return summary;
    }

    private Map<String, Object> createDetailedItemInfo(Item item) {
        Map<String, Object> info;

        if (item instanceof Weapon) {
            info = createWeaponSummary((Weapon) item);
            Weapon w = (Weapon) item;
            info.put("hand", w.getHand() != null ? w.getHand().name() : null);
            info.put("range", w.getRange());
            info.put("special", w.getSpecial());
        } else if (item instanceof Armor) {
            info = createArmorSummary((Armor) item);
        } else if (item instanceof Accessory) {
            info = createAccessorySummary((Accessory) item);
        } else {
            info = createItemSummary(item);
        }

        // Add bonus details
        if (item.getBonuses() != null && !item.getBonuses().isEmpty()) {
            List<Map<String, Object>> bonuses = item.getBonuses().stream()
                    .map(bonus -> {
                        Map<String, Object> bonusInfo = new LinkedHashMap<>();
                        bonusInfo.put("id", bonus.getId());
                        bonusInfo.put("bonus_type", bonus.getBonusType() != null ? bonus.getBonusType().name() : null);
                        bonusInfo.put("amount", bonus.getAmount());
                        if (bonus.getDirectAbilityType() != null) {
                            bonusInfo.put("ability_type", bonus.getDirectAbilityType().name());
                        }
                        return bonusInfo;
                    })
                    .collect(Collectors.toList());
            info.put("bonuses", bonuses);
        }

        info.put("description", item.getDescription());
        info.put("weight", item.getWeight());
        info.put("value", item.getItemValue());
        info.put("rarity", item.getRarity());

        return info;
    }
}
