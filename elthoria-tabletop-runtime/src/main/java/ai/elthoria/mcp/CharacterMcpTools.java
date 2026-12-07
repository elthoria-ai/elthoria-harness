package ai.elthoria.mcp;

import ai.elthoria.models.*;
import ai.elthoria.models.dto.AbilityScoresDTO;
import ai.elthoria.models.dto.HitPointsDTO;
import ai.elthoria.repositories.*;
import ai.elthoria.services.CharacterService;
import ai.elthoria.services.InventoryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import ai.elthoria.mcp.McpActionLogService.UndoInfo;
import ai.elthoria.models.*;
import ai.elthoria.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import static ai.elthoria.mcp.McpToolRegistry.*;
import static ai.elthoria.mcp.McpToolWrapper.*;

/**
 * MCP Tools for Character Management.
 *
 * Provides tools for:
 * - Creating characters
 * - Getting character details
 * - Updating characters
 * - Managing character classes (multiclassing)
 * - Listing characters
 */
@Component
public class CharacterMcpTools {

    @Autowired
    private CharacterService characterService;

    @Autowired
    private CharacterRepository characterRepository;

    @Autowired
    private RaceRepository raceRepository;

    @Autowired
    private RPGClassRepository rpgClassRepository;

    @Autowired
    private FeatRepository featRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private McpToolWrapper toolWrapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                createCharacterTool(),
                getCharacterTool(),
                listCharactersTool(),
                updateCharacterTool(),
                editCharacterTool(),
                deleteCharacterTool(),
                addClassLevelTool(),
                getCharacterSummaryTool(),
                updateAbilityScoresTool(),
                addFeatTool(),
                removeFeatTool(),
                updateHitPointsTool()
        );
    }

    private McpServerFeatures.SyncToolSpecification createCharacterTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "name": {
                        "type": "string",
                        "description": "Character name"
                    },
                    "race_id": {
                        "type": "integer",
                        "description": "Race ID"
                    },
                    "class_id": {
                        "type": "integer",
                        "description": "Starting class ID"
                    },
                    "strength": {
                        "type": "integer",
                        "description": "Strength score (default 10)"
                    },
                    "dexterity": {
                        "type": "integer",
                        "description": "Dexterity score (default 10)"
                    },
                    "constitution": {
                        "type": "integer",
                        "description": "Constitution score (default 10)"
                    },
                    "intelligence": {
                        "type": "integer",
                        "description": "Intelligence score (default 10)"
                    },
                    "wisdom": {
                        "type": "integer",
                        "description": "Wisdom score (default 10)"
                    },
                    "charisma": {
                        "type": "integer",
                        "description": "Charisma score (default 10)"
                    }
                },
                "required": ["name", "race_id", "class_id"]
            }
            """;

        Tool tool = new Tool(
                "create_character",
                "Create a new RPG character with specified race, class, and ability scores",
                schema
        );

        return toolWrapper.wrapUndoable(
                tool,
                (exchange, args) -> {
                    try {
                        String name = getRequiredString(args, "name");
                        Long raceId = getRequiredLong(args, "race_id");
                        Long classId = getRequiredLong(args, "class_id");

                        // Get ability scores with defaults
                        int str = getOptionalInt(args, "strength") != null ? getOptionalInt(args, "strength") : 10;
                        int dex = getOptionalInt(args, "dexterity") != null ? getOptionalInt(args, "dexterity") : 10;
                        int con = getOptionalInt(args, "constitution") != null ? getOptionalInt(args, "constitution") : 10;
                        int intel = getOptionalInt(args, "intelligence") != null ? getOptionalInt(args, "intelligence") : 10;
                        int wis = getOptionalInt(args, "wisdom") != null ? getOptionalInt(args, "wisdom") : 10;
                        int cha = getOptionalInt(args, "charisma") != null ? getOptionalInt(args, "charisma") : 10;

                        // Get race and class
                        Race race = raceRepository.findById(raceId)
                                .orElseThrow(() -> new RuntimeException("Race not found: " + raceId));
                        RPGClass rpgClass = rpgClassRepository.findById(classId)
                                .orElseThrow(() -> new RuntimeException("Class not found: " + classId));

                        // Create stat block with abilities
                        List<Ability> abilities = createAbilities(str, dex, con, intel, wis, cha);
                        StatBlock statBlock = StatBlock.builder()
                                .abilities(abilities)
                                .baseSpeed(race.getSpeed())
                                .build();

                        // Create character
                        RPGCharacter character = RPGCharacter.builder()
                                .name(name)
                                .race(race)
                                .statBlock(statBlock)
                                .alignment(Alignment.NEUTRAL)
                                .build();

                        // Set bidirectional relationships
                        statBlock.setCharacter(character);
                        abilities.forEach(a -> a.setStatBlock(statBlock));

                        // Save character
                        character = characterRepository.save(character);

                        // Add class level
                        CharacterClass characterClass = CharacterClass.builder()
                                .rpgClass(rpgClass)
                                .level(1)
                                .character(character)
                                .build();
                        character.getCharacterClasses().add(characterClass);
                        character = characterRepository.save(character);

                        // Create undo info - undoing a create means delete
                        UndoInfo undoInfo = createUndoInfo("character", character.getId());

                        return UndoableResult.of(successResult(character.mapToDTO(true), objectMapper), undoInfo);
                    } catch (Exception e) {
                        return UndoableResult.notUndoable(errorResult(e.getMessage()));
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getCharacterTool() {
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
                "get_character",
                "Get detailed information about a character including stats, equipment, and abilities",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));
                        return successResult(character.mapToDTO(true), objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listCharactersTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "list_characters",
                "List all characters in a campaign",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    return transactionTemplate.execute(status -> {
                        try {
                            List<RPGCharacter> characters = StreamSupport.stream(characterRepository.findAll().spliterator(), false)
                                    .collect(Collectors.toList());

                            List<Map<String, Object>> summaries = characters.stream()
                                    .map(this::createCharacterSummary)
                                    .collect(Collectors.toList());

                            return successResult(summaries, objectMapper);
                        } catch (Exception e) {
                            return errorResult(e.getMessage());
                        }
                    });
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification updateCharacterTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "name": {
                        "type": "string",
                        "description": "New character name"
                    },
                    "alignment": {
                        "type": "string",
                        "description": "New alignment (e.g., LAWFUL_GOOD, NEUTRAL, CHAOTIC_EVIL)"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "update_character",
                "Update character properties like name or alignment",
                schema
        );

        return toolWrapper.wrapUndoable(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        // Capture previous state for undo
                        Map<String, Object> previousState = new LinkedHashMap<>();
                        previousState.put("name", character.getName());
                        if (character.getAlignment() != null) {
                            previousState.put("alignment", character.getAlignment().name());
                        }

                        String name = getOptionalString(args, "name");
                        if (name != null) {
                            character.setName(name);
                        }

                        String alignment = getOptionalString(args, "alignment");
                        if (alignment != null) {
                            character.setAlignment(Alignment.valueOf(alignment.toUpperCase()));
                        }

                        character = characterRepository.save(character);

                        // Create undo info - undoing an update means reverting to previous state
                        UndoInfo undoInfo = updateUndoInfo("character", characterId, previousState);

                        return UndoableResult.of(successResult(character.mapToDTO(true), objectMapper), undoInfo);
                    } catch (Exception e) {
                        return UndoableResult.notUndoable(errorResult(e.getMessage()));
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification editCharacterTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID to edit"
                    },
                    "name": {
                        "type": "string",
                        "description": "New character name"
                    },
                    "alignment": {
                        "type": "string",
                        "enum": ["LAWFUL_GOOD", "NEUTRAL_GOOD", "CHAOTIC_GOOD", "LAWFUL_NEUTRAL", "NEUTRAL", "CHAOTIC_NEUTRAL", "LAWFUL_EVIL", "NEUTRAL_EVIL", "CHAOTIC_EVIL"],
                        "description": "New character alignment"
                    },
                    "strength": {
                        "type": "integer",
                        "description": "New base strength score"
                    },
                    "dexterity": {
                        "type": "integer",
                        "description": "New base dexterity score"
                    },
                    "constitution": {
                        "type": "integer",
                        "description": "New base constitution score"
                    },
                    "intelligence": {
                        "type": "integer",
                        "description": "New base intelligence score"
                    },
                    "wisdom": {
                        "type": "integer",
                        "description": "New base wisdom score"
                    },
                    "charisma": {
                        "type": "integer",
                        "description": "New base charisma score"
                    },
                    "current_hp": {
                        "type": "integer",
                        "description": "New current hit points"
                    },
                    "race_id": {
                        "type": "integer",
                        "description": "New race ID"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "edit_character",
                "Comprehensive character edit - update name, alignment, ability scores, hit points, or race in a single call",
                schema
        );

        return toolWrapper.wrapUndoable(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        // Capture previous state for undo
                        Map<String, Object> previousState = new LinkedHashMap<>();
                        previousState.put("name", character.getName());
                        if (character.getAlignment() != null) {
                            previousState.put("alignment", character.getAlignment().name());
                        }
                        if (character.getRace() != null) {
                            previousState.put("raceId", character.getRace().getId());
                        }

                        // Update name
                        String name = getOptionalString(args, "name");
                        if (name != null) {
                            character.setName(name);
                        }

                        // Update alignment
                        String alignment = getOptionalString(args, "alignment");
                        if (alignment != null) {
                            character.setAlignment(Alignment.valueOf(alignment.toUpperCase()));
                        }

                        // Update race
                        Long raceId = getOptionalLong(args, "race_id");
                        if (raceId != null) {
                            Race race = raceRepository.findById(raceId)
                                    .orElseThrow(() -> new RuntimeException("Race not found: " + raceId));
                            character.setRace(race);
                        }

                        // Hit points before and after this call, so a hero dropped to zero
                        // through the GM's tool reaches the world like any other death.
                        Integer priorHitPoints = null;
                        Integer appliedHitPoints = null;

                        // Update ability scores if any provided
                        StatBlock statBlock = character.getStatBlock();
                        if (statBlock != null) {
                            priorHitPoints = statBlock.getHitPoints();
                            Map<String, Integer> prevAbilities = new LinkedHashMap<>();
                            prevAbilities.put("strength", statBlock.getStrength());
                            prevAbilities.put("dexterity", statBlock.getDexterity());
                            prevAbilities.put("constitution", statBlock.getConstitution());
                            prevAbilities.put("intelligence", statBlock.getIntelligence());
                            prevAbilities.put("wisdom", statBlock.getWisdom());
                            prevAbilities.put("charisma", statBlock.getCharisma());
                            prevAbilities.put("hitPoints", statBlock.getHitPoints());
                            previousState.put("abilities", prevAbilities);

                            boolean abilityChanged = false;
                            Integer str = getOptionalInt(args, "strength");
                            Integer dex = getOptionalInt(args, "dexterity");
                            Integer con = getOptionalInt(args, "constitution");
                            Integer intel = getOptionalInt(args, "intelligence");
                            Integer wis = getOptionalInt(args, "wisdom");
                            Integer cha = getOptionalInt(args, "charisma");
                            Integer currentHp = getOptionalInt(args, "current_hp");

                            // Update individual ability scores via abilities collection
                            if (statBlock.getAbilities() != null) {
                                for (Ability ability : statBlock.getAbilities()) {
                                    if (ability.getType() != null) {
                                        switch (ability.getType()) {
                                            case STRENGTH:
                                                if (str != null) { ability.setBaseScore(str); abilityChanged = true; }
                                                break;
                                            case DEXTERITY:
                                                if (dex != null) { ability.setBaseScore(dex); abilityChanged = true; }
                                                break;
                                            case CONSTITUTION:
                                                if (con != null) { ability.setBaseScore(con); abilityChanged = true; }
                                                break;
                                            case INTELLIGENCE:
                                                if (intel != null) { ability.setBaseScore(intel); abilityChanged = true; }
                                                break;
                                            case WISDOM:
                                                if (wis != null) { ability.setBaseScore(wis); abilityChanged = true; }
                                                break;
                                            case CHARISMA:
                                                if (cha != null) { ability.setBaseScore(cha); abilityChanged = true; }
                                                break;
                                            default:
                                                break;
                                        }
                                    }
                                }
                            }

                            // Update hit points
                            if (currentHp != null) {
                                statBlock.setHitPoints(currentHp);
                                appliedHitPoints = currentHp;
                            }
                        }

                        character = characterRepository.save(character);
                        characterService.notifyIfFallen(character, priorHitPoints, appliedHitPoints);

                        // Create undo info
                        UndoInfo undoInfo = updateUndoInfo("character", characterId, previousState);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("updated", true);
                        result.put("character_id", character.getId());
                        result.put("name", character.getName());
                        result.put("alignment", character.getAlignment() != null ? character.getAlignment().name() : null);
                        result.put("race", character.getRace() != null ? character.getRace().getName() : null);

                        return UndoableResult.of(successResult(result, objectMapper), undoInfo);
                    } catch (Exception e) {
                        return UndoableResult.notUndoable(errorResult(e.getMessage()));
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification deleteCharacterTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID to delete"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "delete_character",
                "Delete a character from the campaign",
                schema
        );

        return toolWrapper.wrapUndoable(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");

                        // Capture character state before deletion for restore
                        RPGCharacter character = characterRepository.findById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));
                        Object previousState = character.mapToDTO(true);

                        characterRepository.deleteById(characterId);

                        // Create undo info - undoing a delete means restore
                        UndoInfo undoInfo = deleteUndoInfo("character", previousState);

                        return UndoableResult.of(
                                successResult(Map.of("deleted", true, "character_id", characterId), objectMapper),
                                undoInfo
                        );
                    } catch (Exception e) {
                        return UndoableResult.notUndoable(errorResult(e.getMessage()));
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification addClassLevelTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "class_id": {
                        "type": "integer",
                        "description": "Class ID to add level in"
                    },
                    "levels": {
                        "type": "integer",
                        "description": "Number of levels to add (default 1)"
                    }
                },
                "required": ["character_id", "class_id"]
            }
            """;

        Tool tool = new Tool(
                "add_class_level",
                "Add class level(s) to a character. Supports multiclassing.",
                schema
        );

        return toolWrapper.wrapUndoable(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long classId = getRequiredLong(args, "class_id");
                        int levels = getOptionalInt(args, "levels") != null ? getOptionalInt(args, "levels") : 1;

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));
                        RPGClass rpgClass = rpgClassRepository.findById(classId)
                                .orElseThrow(() -> new RuntimeException("Class not found: " + classId));

                        // Check if character already has levels in this class
                        final long finalClassId = classId;
                        Optional<CharacterClass> existingClass = character.getCharacterClasses().stream()
                                .filter(cc -> cc.getRpgClass().getId() == finalClassId)
                                .findFirst();

                        if (existingClass.isPresent()) {
                            // Add levels to existing class
                            existingClass.get().setLevel(existingClass.get().getLevel() + levels);
                        } else {
                            // Add new class (multiclass)
                            CharacterClass newClass = CharacterClass.builder()
                                    .rpgClass(rpgClass)
                                    .level(levels)
                                    .character(character)
                                    .build();
                            character.getCharacterClasses().add(newClass);
                        }

                        character = characterRepository.save(character);

                        // Create undo info - undoing add class level means removing those levels
                        Map<String, Object> params = new LinkedHashMap<>();
                        params.put("characterId", characterId);
                        params.put("classId", classId);
                        params.put("levels", levels);
                        UndoInfo undoInfo = addRelationUndoInfo("character_class", params);

                        return UndoableResult.of(successResult(character.mapToDTO(true), objectMapper), undoInfo);
                    } catch (Exception e) {
                        return UndoableResult.notUndoable(errorResult(e.getMessage()));
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getCharacterSummaryTool() {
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
                "get_character_summary",
                "Get a brief summary of a character (name, race, classes, level)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));
                        return successResult(createCharacterSummary(character), objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification updateAbilityScoresTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "strength": {
                        "type": "integer",
                        "description": "New strength base score"
                    },
                    "dexterity": {
                        "type": "integer",
                        "description": "New dexterity base score"
                    },
                    "constitution": {
                        "type": "integer",
                        "description": "New constitution base score"
                    },
                    "intelligence": {
                        "type": "integer",
                        "description": "New intelligence base score"
                    },
                    "wisdom": {
                        "type": "integer",
                        "description": "New wisdom base score"
                    },
                    "charisma": {
                        "type": "integer",
                        "description": "New charisma base score"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "update_ability_scores",
                "Update a character's base ability scores. Only specified scores will be updated.",
                schema
        );

        return toolWrapper.wrapUndoable(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");

                        // Get current character to retrieve existing scores
                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        StatBlock statBlock = character.getStatBlock();
                        if (statBlock == null) {
                            return UndoableResult.notUndoable(errorResult("Character has no stat block"));
                        }

                        // Capture previous ability scores for undo
                        Map<String, Object> previousState = new LinkedHashMap<>();
                        Map<String, Integer> previousAbilities = new LinkedHashMap<>();
                        previousAbilities.put("strength", statBlock.getStrength());
                        previousAbilities.put("dexterity", statBlock.getDexterity());
                        previousAbilities.put("constitution", statBlock.getConstitution());
                        previousAbilities.put("intelligence", statBlock.getIntelligence());
                        previousAbilities.put("wisdom", statBlock.getWisdom());
                        previousAbilities.put("charisma", statBlock.getCharisma());
                        previousState.put("abilities", previousAbilities);

                        // Get current scores as defaults
                        int str = getOptionalInt(args, "strength") != null ? getOptionalInt(args, "strength") : statBlock.getStrength();
                        int dex = getOptionalInt(args, "dexterity") != null ? getOptionalInt(args, "dexterity") : statBlock.getDexterity();
                        int con = getOptionalInt(args, "constitution") != null ? getOptionalInt(args, "constitution") : statBlock.getConstitution();
                        int intel = getOptionalInt(args, "intelligence") != null ? getOptionalInt(args, "intelligence") : statBlock.getIntelligence();
                        int wis = getOptionalInt(args, "wisdom") != null ? getOptionalInt(args, "wisdom") : statBlock.getWisdom();
                        int cha = getOptionalInt(args, "charisma") != null ? getOptionalInt(args, "charisma") : statBlock.getCharisma();

                        AbilityScoresDTO abilityScores = AbilityScoresDTO.builder()
                                .strength(str)
                                .dexterity(dex)
                                .constitution(con)
                                .intelligence(intel)
                                .wisdom(wis)
                                .charisma(cha)
                                .build();

                        RPGCharacter updated = characterService.updateAbilityScores(characterId, abilityScores);

                        // Create undo info - revert to previous ability scores
                        UndoInfo undoInfo = updateUndoInfo("character", characterId, previousState);

                        return UndoableResult.of(successResult(updated.mapToDTO(true), objectMapper), undoInfo);
                    } catch (Exception e) {
                        return UndoableResult.notUndoable(errorResult(e.getMessage()));
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification addFeatTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "feat_id": {
                        "type": "integer",
                        "description": "Feat ID to add"
                    }
                },
                "required": ["character_id", "feat_id"]
            }
            """;

        Tool tool = new Tool(
                "add_feat",
                "Add a feat to a character",
                schema
        );

        return toolWrapper.wrapUndoable(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long featId = getRequiredLong(args, "feat_id");

                        // Verify feat exists
                        featRepository.findById(featId)
                                .orElseThrow(() -> new RuntimeException("Feat not found: " + featId));

                        RPGCharacter updated = characterService.addFeat(characterId, featId);

                        // Create undo info - undoing add feat means remove feat
                        Map<String, Object> params = new LinkedHashMap<>();
                        params.put("characterId", characterId);
                        params.put("featId", featId);
                        UndoInfo undoInfo = addRelationUndoInfo("character_feat", params);

                        return UndoableResult.of(successResult(updated.mapToDTO(true), objectMapper), undoInfo);
                    } catch (Exception e) {
                        return UndoableResult.notUndoable(errorResult(e.getMessage()));
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification removeFeatTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "feat_id": {
                        "type": "integer",
                        "description": "Feat ID to remove"
                    }
                },
                "required": ["character_id", "feat_id"]
            }
            """;

        Tool tool = new Tool(
                "remove_feat",
                "Remove a feat from a character",
                schema
        );

        return toolWrapper.wrapUndoable(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long featId = getRequiredLong(args, "feat_id");

                        RPGCharacter updated = characterService.removeFeat(characterId, featId);

                        // Create undo info - undoing remove feat means add feat back
                        Map<String, Object> params = new LinkedHashMap<>();
                        params.put("characterId", characterId);
                        params.put("featId", featId);
                        UndoInfo undoInfo = removeRelationUndoInfo("character_feat", params);

                        return UndoableResult.of(successResult(updated.mapToDTO(true), objectMapper), undoInfo);
                    } catch (Exception e) {
                        return UndoableResult.notUndoable(errorResult(e.getMessage()));
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification updateHitPointsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "current_hp": {
                        "type": "integer",
                        "description": "New current HP value"
                    },
                    "damage": {
                        "type": "integer",
                        "description": "Amount of damage to apply (will be subtracted from current HP)"
                    },
                    "healing": {
                        "type": "integer",
                        "description": "Amount of healing to apply (will be added to current HP)"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "update_hit_points",
                "Update a character's current hit points. Can set directly, apply damage, or apply healing.",
                schema
        );

        return toolWrapper.wrapUndoable(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        StatBlock statBlock = character.getStatBlock();
                        if (statBlock == null) {
                            return UndoableResult.notUndoable(errorResult("Character has no stat block"));
                        }

                        // Capture previous hit points for undo
                        int previousHitPoints = statBlock.getHitPoints();
                        int hitPoints = previousHitPoints;

                        // Priority: direct set > damage > healing
                        Integer directSet = getOptionalInt(args, "current_hp");
                        Integer damage = getOptionalInt(args, "damage");
                        Integer healing = getOptionalInt(args, "healing");

                        if (directSet != null) {
                            hitPoints = directSet;
                        } else if (damage != null) {
                            hitPoints = hitPoints - damage;
                        } else if (healing != null) {
                            hitPoints = hitPoints + healing;
                        } else {
                            return UndoableResult.notUndoable(errorResult("Must specify current_hp, damage, or healing"));
                        }

                        HitPointsDTO hpDTO = HitPointsDTO.builder()
                                .currentHp(hitPoints)
                                .build();

                        RPGCharacter updated = characterService.updateHitPoints(characterId, hpDTO);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("hit_points", updated.getStatBlock().getHitPoints());
                        result.put("previous_hit_points", previousHitPoints);

                        // Create undo info - revert to previous hit points
                        Map<String, Object> previousState = new LinkedHashMap<>();
                        previousState.put("hitPoints", previousHitPoints);
                        UndoInfo undoInfo = updateUndoInfo("character", characterId, previousState);

                        return UndoableResult.of(successResult(result, objectMapper), undoInfo);
                    } catch (Exception e) {
                        return UndoableResult.notUndoable(errorResult(e.getMessage()));
                    }
                }
        );
    }

    // Helper methods

    private List<Ability> createAbilities(int str, int dex, int con, int intel, int wis, int cha) {
        return List.of(
                Ability.builder().type(AbilityType.STRENGTH).baseScore(str).build(),
                Ability.builder().type(AbilityType.DEXTERITY).baseScore(dex).build(),
                Ability.builder().type(AbilityType.CONSTITUTION).baseScore(con).build(),
                Ability.builder().type(AbilityType.INTELLIGENCE).baseScore(intel).build(),
                Ability.builder().type(AbilityType.WISDOM).baseScore(wis).build(),
                Ability.builder().type(AbilityType.CHARISMA).baseScore(cha).build()
        );
    }

    private Map<String, Object> createCharacterSummary(RPGCharacter character) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", character.getId());
        summary.put("name", character.getName());
        summary.put("race", character.getRace() != null ? character.getRace().getName() : "Unknown");

        // Calculate total level and class breakdown
        int totalLevel = 0;
        List<String> classes = new ArrayList<>();
        for (CharacterClass cc : character.getCharacterClasses()) {
            totalLevel += cc.getLevel();
            classes.add(cc.getRpgClass().getName() + " " + cc.getLevel());
        }
        summary.put("level", totalLevel);
        summary.put("classes", classes);
        summary.put("alignment", character.getAlignment() != null ? character.getAlignment().name() : "NEUTRAL");

        return summary;
    }
}
