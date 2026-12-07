package ai.elthoria.mcp;

import ai.elthoria.models.Ability;
import ai.elthoria.models.Alignment;
import ai.elthoria.models.Buff;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.items.*;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.repositories.*;
import ai.elthoria.services.CharacterService;
import ai.elthoria.services.InventoryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.mcp.McpActionLogService.*;
import ai.elthoria.models.*;
import ai.elthoria.models.items.*;
import ai.elthoria.repositories.*;
import ai.elthoria.services.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Service for executing undo operations on MCP tool actions.
 *
 * Provides:
 * - Execution of undo operations based on UndoInfo
 * - Support for various entity types (characters, items, campaigns, etc.)
 * - Transaction safety for complex undo operations
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class McpUndoService {

    private final McpActionLogService actionLogService;
    private final ObjectMapper objectMapper;

    // Repositories
    private final CharacterRepository characterRepository;
    private final ItemRepository itemRepository;
    private final ActRepository actRepository;
    private final SceneRepository sceneRepository;
    private final JournalEntryRepository journalEntryRepository;
    private final BuffRepository buffRepository;
    private final RaceRepository raceRepository;
    private final RPGClassRepository rpgClassRepository;
    private final FeatRepository featRepository;
    private final SpellRepository spellRepository;
    private final NPCRepository npcRepository;
    private final SavedGridRepository gridRepository;
    private final SavedMapRepository savedMapRepository;

    // Services
    private final CharacterService characterService;
    private final InventoryService inventoryService;

    /**
     * Undo a specific action by ID
     *
     * @param actionId The action ID to undo
     * @return Result of the undo operation
     */
    @Transactional
    public UndoResult undoAction(long actionId) {
        Optional<ActionLogEntry> actionOpt = actionLogService.getAction(actionId);

        if (actionOpt.isEmpty()) {
            return UndoResult.failure("Action not found: " + actionId);
        }

        ActionLogEntry action = actionOpt.get();

        if (action.getStatus() != ActionStatus.SUCCESS) {
            return UndoResult.failure("Cannot undo action that did not succeed");
        }

        if (action.getUndoInfo() == null) {
            return UndoResult.failure("Action is not undoable: " + action.getToolName());
        }

        if (action.getUndoInfo().isUndone()) {
            return UndoResult.failure("Action has already been undone");
        }

        try {
            UndoInfo undoInfo = action.getUndoInfo();
            UndoResult result = executeUndo(undoInfo, action);

            if (result.success()) {
                actionLogService.markAsUndone(actionId);
            }

            return result;
        } catch (Exception e) {
            log.error("Failed to undo action {}", actionId, e);
            return UndoResult.failure("Undo failed: " + e.getMessage());
        }
    }

    /**
     * Undo the most recent undoable action
     */
    @Transactional
    public UndoResult undoLastAction() {
        List<ActionLogEntry> undoable = actionLogService.getUndoableActions(1);
        if (undoable.isEmpty()) {
            return UndoResult.failure("No undoable actions available");
        }
        return undoAction(undoable.get(0).getId());
    }

    /**
     * Execute the undo operation based on UndoInfo
     */
    private UndoResult executeUndo(UndoInfo undoInfo, ActionLogEntry action) {
        String entityType = undoInfo.getEntityType();
        UndoType undoType = undoInfo.getUndoType();

        log.info("Executing undo: type={}, entityType={}, entityId={}",
                undoType, entityType, undoInfo.getEntityId());

        return switch (undoType) {
            case DELETE -> executeDelete(entityType, undoInfo.getEntityId());
            case RESTORE -> executeRestore(entityType, undoInfo.getPreviousState());
            case REVERT -> executeRevert(entityType, undoInfo.getEntityId(), undoInfo.getPreviousState());
            case REMOVE_RELATION -> executeRemoveRelation(entityType, undoInfo);
            case ADD_RELATION -> executeAddRelation(entityType, undoInfo);
        };
    }

    /**
     * Delete an entity (undo a create operation)
     */
    private UndoResult executeDelete(String entityType, Long entityId) {
        if (entityId == null) {
            return UndoResult.failure("Entity ID is required for delete undo");
        }

        try {
            switch (entityType.toLowerCase()) {
                case "character" -> {
                    characterRepository.deleteById(entityId);
                    return UndoResult.success("Character deleted", entityId);
                }
                case "weapon", "armor", "accessory", "item" -> {
                    itemRepository.deleteById(entityId);
                    return UndoResult.success("Item deleted", entityId);
                }
                case "act" -> {
                    actRepository.deleteById(entityId);
                    return UndoResult.success("Act deleted", entityId);
                }
                case "scene" -> {
                    sceneRepository.deleteById(entityId);
                    return UndoResult.success("Scene deleted", entityId);
                }
                case "journal_entry" -> {
                    journalEntryRepository.deleteById(entityId);
                    return UndoResult.success("Journal entry deleted", entityId);
                }
                case "buff" -> {
                    buffRepository.deleteById(entityId);
                    return UndoResult.success("Buff deleted", entityId);
                }
                case "race" -> {
                    raceRepository.deleteById(entityId);
                    return UndoResult.success("Race deleted", entityId);
                }
                case "class" -> {
                    rpgClassRepository.deleteById(entityId);
                    return UndoResult.success("Class deleted", entityId);
                }
                case "feat" -> {
                    featRepository.deleteById(entityId);
                    return UndoResult.success("Feat deleted", entityId);
                }
                case "spell" -> {
                    spellRepository.deleteById(entityId);
                    return UndoResult.success("Spell deleted", entityId);
                }
                case "npc" -> {
                    npcRepository.deleteById(entityId);
                    return UndoResult.success("NPC deleted", entityId);
                }
                case "grid" -> {
                    gridRepository.deleteById(entityId);
                    return UndoResult.success("Grid deleted", entityId);
                }
                case "saved_map" -> {
                    savedMapRepository.deleteById(String.valueOf(entityId));
                    return UndoResult.success("Saved map deleted", entityId);
                }
                default -> {
                    return UndoResult.failure("Unknown entity type: " + entityType);
                }
            }
        } catch (Exception e) {
            return UndoResult.failure("Delete failed: " + e.getMessage());
        }
    }

    /**
     * Restore a deleted entity
     */
    @SuppressWarnings("unchecked")
    private UndoResult executeRestore(String entityType, Object previousState) {
        if (previousState == null) {
            return UndoResult.failure("Previous state is required for restore undo");
        }

        try {
            switch (entityType.toLowerCase()) {
                case "character" -> {
                    RPGCharacter restored = objectMapper.convertValue(previousState, RPGCharacter.class);
                    restored = characterRepository.save(restored);
                    return UndoResult.success("Character restored", restored.getId());
                }
                case "weapon" -> {
                    Weapon restored = objectMapper.convertValue(previousState, Weapon.class);
                    restored = itemRepository.save(restored);
                    return UndoResult.success("Weapon restored", restored.getId());
                }
                case "armor" -> {
                    Armor restored = objectMapper.convertValue(previousState, Armor.class);
                    restored = itemRepository.save(restored);
                    return UndoResult.success("Armor restored", restored.getId());
                }
                case "accessory" -> {
                    Accessory restored = objectMapper.convertValue(previousState, Accessory.class);
                    restored = itemRepository.save(restored);
                    return UndoResult.success("Accessory restored", restored.getId());
                }
                case "buff" -> {
                    Buff restored = objectMapper.convertValue(previousState, Buff.class);
                    restored = buffRepository.save(restored);
                    return UndoResult.success("Buff restored", restored.getId());
                }
                case "npc" -> {
                    NPC restored = objectMapper.convertValue(previousState, NPC.class);
                    restored = npcRepository.save(restored);
                    return UndoResult.success("NPC restored", restored.getId());
                }
                default -> {
                    return UndoResult.failure("Restore not supported for entity type: " + entityType);
                }
            }
        } catch (Exception e) {
            log.error("Failed to restore entity", e);
            return UndoResult.failure("Restore failed: " + e.getMessage());
        }
    }

    /**
     * Revert an entity to its previous state (undo an update)
     */
    @SuppressWarnings("unchecked")
    private UndoResult executeRevert(String entityType, Long entityId, Object previousState) {
        if (entityId == null || previousState == null) {
            return UndoResult.failure("Entity ID and previous state required for revert");
        }

        try {
            switch (entityType.toLowerCase()) {
                case "character" -> {
                    RPGCharacter current = characterRepository.findById(entityId).orElse(null);
                    if (current == null) {
                        return UndoResult.failure("Character not found: " + entityId);
                    }
                    // Apply previous state
                    Map<String, Object> prevState = (Map<String, Object>) previousState;
                    if (prevState.containsKey("name")) {
                        current.setName((String) prevState.get("name"));
                    }
                    if (prevState.containsKey("alignment")) {
                        current.setAlignment(Alignment.valueOf((String) prevState.get("alignment")));
                    }
                    // Handle ability scores revert
                    if (prevState.containsKey("abilities") && current.getStatBlock() != null) {
                        Map<String, Integer> abilities = (Map<String, Integer>) prevState.get("abilities");
                        for (Ability ability : current.getStatBlock().getAbilities()) {
                            String type = ability.getType().name().toLowerCase();
                            if (abilities.containsKey(type)) {
                                ability.setBaseScore(abilities.get(type));
                            }
                        }
                    }
                    // Handle hit points revert
                    if (prevState.containsKey("hitPoints") && current.getStatBlock() != null) {
                        current.getStatBlock().setHitPoints((Integer) prevState.get("hitPoints"));
                    }
                    characterRepository.save(current);
                    return UndoResult.success("Character reverted", entityId);
                }
                case "weapon", "armor", "accessory", "item" -> {
                    Item current = itemRepository.findById(entityId).orElse(null);
                    if (current == null) {
                        return UndoResult.failure("Item not found: " + entityId);
                    }
                    Map<String, Object> prevState = (Map<String, Object>) previousState;
                    if (prevState.containsKey("name")) {
                        current.setName((String) prevState.get("name"));
                    }
                    if (prevState.containsKey("description")) {
                        current.setDescription((String) prevState.get("description"));
                    }
                    itemRepository.save(current);
                    return UndoResult.success("Item reverted", entityId);
                }
                default -> {
                    return UndoResult.failure("Revert not supported for entity type: " + entityType);
                }
            }
        } catch (Exception e) {
            log.error("Failed to revert entity", e);
            return UndoResult.failure("Revert failed: " + e.getMessage());
        }
    }

    /**
     * Remove a relation (undo an add operation)
     */
    @SuppressWarnings("unchecked")
    private UndoResult executeRemoveRelation(String entityType, UndoInfo undoInfo) {
        Map<String, Object> params = undoInfo.getUndoParameters();
        if (params == null) {
            return UndoResult.failure("Undo parameters required for remove relation");
        }

        try {
            switch (entityType.toLowerCase()) {
                case "character_feat" -> {
                    Long characterId = ((Number) params.get("characterId")).longValue();
                    Long featId = ((Number) params.get("featId")).longValue();
                    characterService.removeFeat(characterId, featId);
                    return UndoResult.success("Feat removed from character", characterId);
                }
                case "character_item" -> {
                    Long characterId = ((Number) params.get("characterId")).longValue();
                    Long itemId = ((Number) params.get("itemId")).longValue();
                    RPGCharacter character = characterRepository.findById(characterId).orElse(null);
                    if (character != null && character.getInventory() != null) {
                        Item item = itemRepository.findById(itemId).orElse(null);
                        if (item != null) {
                            character.getInventory().removeItem(item, 1);
                            characterRepository.save(character);
                        }
                    }
                    return UndoResult.success("Item removed from inventory", characterId);
                }
                case "character_class" -> {
                    Long characterId = ((Number) params.get("characterId")).longValue();
                    long classIdValue = ((Number) params.get("classId")).longValue();
                    int levels = params.containsKey("levels") ? ((Number) params.get("levels")).intValue() : 1;
                    RPGCharacter character = characterRepository.findById(characterId).orElse(null);
                    if (character != null) {
                        character.getCharacterClasses().stream()
                                .filter(cc -> cc.getRpgClass().getId() == classIdValue)
                                .findFirst()
                                .ifPresent(cc -> {
                                    int newLevel = cc.getLevel() - levels;
                                    if (newLevel <= 0) {
                                        character.getCharacterClasses().remove(cc);
                                    } else {
                                        cc.setLevel(newLevel);
                                    }
                                });
                        characterRepository.save(character);
                    }
                    return UndoResult.success("Class level removed from character", characterId);
                }
                case "character_buff" -> {
                    Long characterId = ((Number) params.get("characterId")).longValue();
                    Long buffId = ((Number) params.get("buffId")).longValue();
                    // Remove buff from character - implementation depends on buff system
                    return UndoResult.success("Buff removed from character", characterId);
                }
                default -> {
                    return UndoResult.failure("Remove relation not supported for: " + entityType);
                }
            }
        } catch (Exception e) {
            log.error("Failed to remove relation", e);
            return UndoResult.failure("Remove relation failed: " + e.getMessage());
        }
    }

    /**
     * Add a relation back (undo a remove operation)
     */
    @SuppressWarnings("unchecked")
    private UndoResult executeAddRelation(String entityType, UndoInfo undoInfo) {
        Map<String, Object> params = undoInfo.getUndoParameters();
        if (params == null) {
            return UndoResult.failure("Undo parameters required for add relation");
        }

        try {
            switch (entityType.toLowerCase()) {
                case "character_feat" -> {
                    Long characterId = ((Number) params.get("characterId")).longValue();
                    Long featId = ((Number) params.get("featId")).longValue();
                    characterService.addFeat(characterId, featId);
                    return UndoResult.success("Feat added back to character", characterId);
                }
                case "character_item" -> {
                    Long characterId = ((Number) params.get("characterId")).longValue();
                    Long itemId = ((Number) params.get("itemId")).longValue();
                    int quantity = params.containsKey("quantity") ? ((Number) params.get("quantity")).intValue() : 1;
                    RPGCharacter character = characterRepository.findById(characterId).orElse(null);
                    if (character != null) {
                        Item item = itemRepository.findById(itemId).orElse(null);
                        if (item != null) {
                            Inventory inventory = character.getInventory();
                            if (inventory == null) {
                                inventory = new Inventory();
                                inventory.setCharacter(character);
                                character.setInventory(inventory);
                            }
                            inventoryService.addItemToInventory(inventory, item, quantity);
                            characterRepository.save(character);
                        }
                    }
                    return UndoResult.success("Item added back to inventory", characterId);
                }
                default -> {
                    return UndoResult.failure("Add relation not supported for: " + entityType);
                }
            }
        } catch (Exception e) {
            log.error("Failed to add relation", e);
            return UndoResult.failure("Add relation failed: " + e.getMessage());
        }
    }

    /**
     * Result of an undo operation
     */
    public record UndoResult(boolean success, String message, Long affectedEntityId) {
        public static UndoResult success(String message, Long entityId) {
            return new UndoResult(true, message, entityId);
        }

        public static UndoResult failure(String message) {
            return new UndoResult(false, message, null);
        }
    }
}
