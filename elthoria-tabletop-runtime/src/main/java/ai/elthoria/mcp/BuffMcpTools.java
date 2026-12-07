package ai.elthoria.mcp;

import ai.elthoria.models.*;
import ai.elthoria.repositories.BuffRepository;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.services.BuffService;
import ai.elthoria.services.CharacterService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import ai.elthoria.models.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import javax.persistence.EntityManager;

import java.util.*;
import java.util.Arrays;
import java.util.stream.Collectors;

import static ai.elthoria.mcp.McpToolRegistry.*;

/**
 * MCP Tools for Buff Management.
 *
 * Provides tools for:
 * - Creating and managing buff templates
 * - Applying/removing buffs to/from characters
 * - Toggling buff active state
 * - Listing character buffs
 * - Adding bonus effects to buffs
 */
@Component
public class BuffMcpTools {

    @Autowired
    private BuffService buffService;

    @Autowired
    private CharacterService characterService;

    @Autowired
    private BuffRepository buffRepository;

    @Autowired
    private CharacterRepository characterRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private TransactionTemplate transactionTemplate;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                createBuffTool(),
                getBuffTool(),
                listBuffsTool(),
                updateBuffTool(),
                deleteBuffTool(),
                applyBuffToCharacterTool(),
                removeBuffFromCharacterTool(),
                toggleCharacterBuffTool(),
                getCharacterBuffsTool(),
                getActiveCharacterBuffsTool(),
                addEffectToBuffTool(),
                removeEffectFromBuffTool(),
                searchBuffsByTypeTool(),
                findBuffsByBuffTypeTool(),
                setBuffTypeTool(),
                listBuffBonusesTool()
        );
    }

    private McpServerFeatures.SyncToolSpecification createBuffTool() {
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
                        "description": "Name of the buff (e.g., 'Bull's Strength', 'Bless')"
                    },
                    "description": {
                        "type": "string",
                        "description": "Description of the buff's effects"
                    },
                    "duration": {
                        "type": "integer",
                        "description": "Duration in rounds (0 for permanent)"
                    },
                    "bonus_type": {
                        "type": "string",
                        "enum": [%s],
                        "description": "Type of bonus this buff provides. Common types: ATTACK, OFFHAND, DAMAGE_BONUS, OFF_HAND_DAMAGE_BONUS, ARMOR_CLASS, saves, INITIATIVE, HIT_POINTS, SPEED, CMB, CMD. Use ENHANCEMENT/MORALE/etc with ability_type for ability score bonuses. Use *_RESISTANCE types for energy/damage resistances."
                    },
                    "bonus_amount": {
                        "type": "integer",
                        "description": "Amount of the bonus (for resistances, this is the resistance value). Use positive for bonuses, negative for penalties."
                    },
                    "stacking_type": {
                        "type": "string",
                        "enum": ["UNSPECIFIED_TYPE", "ARMOR_TYPE", "SHIELD_TYPE", "ENHANCEMENT_TYPE", "DEFLECTION_TYPE", "NATURAL_TYPE", "DODGE_TYPE", "SIZE_TYPE", "MORALE_TYPE", "COMPETENCE_TYPE", "INSIGHT_TYPE", "LUCK_TYPE", "RACIAL_TYPE", "CIRCUMSTANCE_TYPE", "SACRED_TYPE", "PROFANE_TYPE", "ALCHEMICAL_TYPE", "PENALTY_TYPE"],
                        "description": "Optional stacking category/type (e.g., ENHANCEMENT_TYPE, MORALE_TYPE)"
                    },
                    "ability_type": {
                        "type": "string",
                        "enum": ["STRENGTH", "DEXTERITY", "CONSTITUTION", "INTELLIGENCE", "WISDOM", "CHARISMA"],
                        "description": "Ability type (for ability score buffs)"
                    }
                },
                "required": ["name"]
            }
            """.formatted(allBonusTypes);

        Tool tool = new Tool(
                "create_buff",
                "Create a new buff template that can be applied to characters",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> transactionTemplate.execute(status -> {
                    try {
                        String name = getRequiredString(args, "name");
                        String description = getOptionalString(args, "description");
                        Integer duration = getOptionalInt(args, "duration");
                        String bonusTypeStr = getOptionalString(args, "bonus_type");
                        Integer bonusAmount = getOptionalInt(args, "bonus_amount");
                        String abilityTypeStr = getOptionalString(args, "ability_type");
                        String stackingTypeStr = getOptionalString(args, "stacking_type");

                        Buff buff = Buff.builder()
                                .name(name)
                                .description(description != null ? description : "")
                                .duration(duration != null ? duration : 0)
                                .effects(new ArrayList<>())
                                .build();

                        // Add initial effect if specified
                        if (bonusTypeStr != null && bonusAmount != null) {
                            UnifiedBonusType bonusType = UnifiedBonusType.valueOf(bonusTypeStr);
                            AbilityType abilityType = abilityTypeStr != null ?
                                    AbilityType.valueOf(abilityTypeStr) : null;
                            UnifiedBonusType stackingType = stackingTypeStr != null ?
                                    UnifiedBonusType.valueOf(stackingTypeStr) : UnifiedBonusType.UNSPECIFIED_TYPE;

                            UnifiedBonus effect = UnifiedBonus.builder()
                                    .bonusType(bonusType)
                                    .amount(bonusAmount)
                                    .directAbilityType(abilityType)
                                    .source(BonusSourceType.BUFF)
                                    .buff(buff)
                                    .derivedReferenceBonusType(stackingType)
                                    .build();
                            buff.getEffects().add(effect);
                        }

                        Buff savedBuff = buffService.createBuff(buff);

                        return successResult(createBuffSummary(savedBuff), objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                })
        );
    }

    private McpServerFeatures.SyncToolSpecification getBuffTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "buff_id": {
                        "type": "integer",
                        "description": "Buff ID"
                    },
                    "buff_name": {
                        "type": "string",
                        "description": "Buff name (alternative to ID)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "get_buff",
                "Get details of a specific buff by ID or name",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long buffId = getOptionalLong(args, "buff_id");
                        String buffName = getOptionalString(args, "buff_name");

                        Buff buff;
                        if (buffId != null) {
                            buff = buffRepository.findById(buffId)
                                    .orElseThrow(() -> new RuntimeException("Buff not found: " + buffId));
                        } else if (buffName != null) {
                            buff = buffService.getBuffByName(buffName)
                                    .orElseThrow(() -> new RuntimeException("Buff not found: " + buffName));
                        } else {
                            return errorResult("Either buff_id or buff_name is required");
                        }

                        return successResult(createDetailedBuffInfo(buff), objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listBuffsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "list_buffs",
                "List all available buff templates",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        List<Buff> buffs = buffService.getAllBuffs();

                        List<Map<String, Object>> results = buffs.stream()
                                .map(this::createBuffSummary)
                                .collect(Collectors.toList());

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("count", results.size());
                        response.put("buffs", results);

                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification updateBuffTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "buff_id": {
                        "type": "integer",
                        "description": "Buff ID to update"
                    },
                    "name": {
                        "type": "string",
                        "description": "New name"
                    },
                    "description": {
                        "type": "string",
                        "description": "New description"
                    },
                    "duration": {
                        "type": "integer",
                        "description": "New duration in rounds"
                    }
                },
                "required": ["buff_id"]
            }
            """;

        Tool tool = new Tool(
                "update_buff",
                "Update an existing buff template",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long buffId = getRequiredLong(args, "buff_id");
                        String name = getOptionalString(args, "name");
                        String description = getOptionalString(args, "description");
                        Integer duration = getOptionalInt(args, "duration");

                        Buff buff = buffRepository.findById(buffId)
                                .orElseThrow(() -> new RuntimeException("Buff not found: " + buffId));

                        if (name != null) buff.setName(name);
                        if (description != null) buff.setDescription(description);
                        if (duration != null) buff.setDuration(duration);

                        Buff savedBuff = buffService.updateBuff(buff);

                        return successResult(createBuffSummary(savedBuff), objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification deleteBuffTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "buff_id": {
                        "type": "integer",
                        "description": "Buff ID to delete"
                    }
                },
                "required": ["buff_id"]
            }
            """;

        Tool tool = new Tool(
                "delete_buff",
                "Delete a buff template (also removes from all characters)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long buffId = getRequiredLong(args, "buff_id");

                        buffService.deleteBuff(buffId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("deleted", true);
                        result.put("buff_id", buffId);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification applyBuffToCharacterTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "buff_id": {
                        "type": "integer",
                        "description": "Buff template ID to apply"
                    },
                    "buff_name": {
                        "type": "string",
                        "description": "Buff name (alternative to buff_id)"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "apply_buff_to_character",
                "Apply a buff to a character (starts as enabled)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> transactionTemplate.execute(status -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long buffId = getOptionalLong(args, "buff_id");
                        String buffName = getOptionalString(args, "buff_name");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        Buff buff;
                        if (buffId != null) {
                            buff = buffRepository.findById(buffId)
                                    .orElseThrow(() -> new RuntimeException("Buff not found: " + buffId));
                        } else if (buffName != null) {
                            buff = buffService.getBuffByName(buffName)
                                    .orElseThrow(() -> new RuntimeException("Buff not found: " + buffName));
                        } else {
                            return errorResult("Either buff_id or buff_name is required");
                        }

                        CharacterBuff characterBuff = buffService.addBuffToCharacter(character, buff);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("applied", true);
                        result.put("character_id", characterId);
                        result.put("character_name", character.getName());
                        result.put("buff_id", buff.getId());
                        result.put("buff_name", buff.getName());
                        result.put("enabled", characterBuff.isEnabled());

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                })
        );
    }

    private McpServerFeatures.SyncToolSpecification removeBuffFromCharacterTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "buff_id": {
                        "type": "integer",
                        "description": "Buff ID to remove"
                    }
                },
                "required": ["character_id", "buff_id"]
            }
            """;

        Tool tool = new Tool(
                "remove_buff_from_character",
                "Remove a buff from a character",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long buffId = getRequiredLong(args, "buff_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        Buff buff = buffRepository.findById(buffId)
                                .orElseThrow(() -> new RuntimeException("Buff not found: " + buffId));

                        buffService.removeBuffFromCharacter(character, buff);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("removed", true);
                        result.put("character_id", characterId);
                        result.put("buff_id", buffId);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification toggleCharacterBuffTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "buff_id": {
                        "type": "integer",
                        "description": "Buff ID to toggle"
                    }
                },
                "required": ["character_id", "buff_id"]
            }
            """;

        Tool tool = new Tool(
                "toggle_character_buff",
                "Toggle a buff's enabled/disabled state for a character",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> transactionTemplate.execute(status -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long buffId = getRequiredLong(args, "buff_id");

                        Optional<CharacterBuff> existing = buffService.getCharacterBuffByCharacterAndBuffId(characterId, buffId);
                        CharacterBuff characterBuff;
                        if (existing.isPresent()) {
                            characterBuff = buffService.toggleBuffForCharacter(existing.get());
                        } else {
                            // Auto-create the relationship if it doesn't exist
                            RPGCharacter character = characterService.getCharacterById(characterId)
                                    .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));
                            Buff buff = buffRepository.findById(buffId)
                                    .orElseThrow(() -> new RuntimeException("Buff not found: " + buffId));
                            characterBuff = buffService.addBuffToCharacter(character, buff);
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("toggled", true);
                        result.put("character_id", characterId);
                        result.put("buff_id", buffId);
                        result.put("buff_name", characterBuff.getBuff().getName());
                        result.put("now_enabled", characterBuff.isEnabled());

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                })
        );
    }

    private McpServerFeatures.SyncToolSpecification getCharacterBuffsTool() {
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
                "get_character_buffs",
                "Get all buffs applied to a character (both enabled and disabled)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        List<CharacterBuff> characterBuffs = buffService.getCharacterBuffs(character);

                        List<Map<String, Object>> buffList = characterBuffs.stream()
                                .map(cb -> {
                                    Map<String, Object> info = new LinkedHashMap<>();
                                    info.put("character_buff_id", cb.getId());
                                    info.put("buff_id", cb.getBuff().getId());
                                    info.put("name", cb.getBuff().getName());
                                    info.put("description", cb.getBuff().getDescription());
                                    info.put("enabled", cb.isEnabled());
                                    info.put("duration", cb.getBuff().getDuration());
                                    info.put("effect_count", cb.getBuff().getEffects().size());
                                    return info;
                                })
                                .collect(Collectors.toList());

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("character_name", character.getName());
                        result.put("total_buffs", buffList.size());
                        result.put("active_buffs", characterBuffs.stream().filter(CharacterBuff::isEnabled).count());
                        result.put("buffs", buffList);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getActiveCharacterBuffsTool() {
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
                "get_active_character_buffs",
                "Get only the enabled/active buffs for a character",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        List<CharacterBuff> activeBuffs = buffService.getActiveCharacterBuffs(character);

                        List<Map<String, Object>> buffList = activeBuffs.stream()
                                .map(cb -> createDetailedBuffInfo(cb.getBuff()))
                                .collect(Collectors.toList());

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("character_name", character.getName());
                        result.put("active_buff_count", buffList.size());
                        result.put("buffs", buffList);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification addEffectToBuffTool() {
        // Build enum dynamically from all UnifiedBonusType values
        String allBonusTypes = Arrays.stream(UnifiedBonusType.values())
                .map(Enum::name)
                .map(s -> "\"" + s + "\"")
                .collect(Collectors.joining(", "));

        String schema = """
            {
                "type": "object",
                "properties": {
                    "buff_id": {
                        "type": "integer",
                        "description": "Buff ID to add effect to"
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
                        },
                        "stacking_type": {
                            "type": "string",
                            "enum": ["UNSPECIFIED_TYPE", "ARMOR_TYPE", "SHIELD_TYPE", "ENHANCEMENT_TYPE", "DEFLECTION_TYPE", "NATURAL_TYPE", "DODGE_TYPE", "SIZE_TYPE", "MORALE_TYPE", "COMPETENCE_TYPE", "INSIGHT_TYPE", "LUCK_TYPE", "RACIAL_TYPE", "CIRCUMSTANCE_TYPE", "SACRED_TYPE", "PROFANE_TYPE", "ALCHEMICAL_TYPE", "PENALTY_TYPE"],
                            "description": "Optional stacking category/type (e.g., ENHANCEMENT_TYPE, MORALE_TYPE)"
                        },
                        "source": {
                            "type": "string",
                            "description": "Source description (e.g., 'enhancement', 'morale')"
                        }
                    },
                "required": ["buff_id", "bonus_type", "amount"]
            }
            """.formatted(allBonusTypes);

        Tool tool = new Tool(
                "add_effect_to_buff",
                "Add a bonus effect to an existing buff",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long buffId = getRequiredLong(args, "buff_id");
                        String bonusTypeStr = getRequiredString(args, "bonus_type");
                        Integer amount = getRequiredInt(args, "amount");
                        String abilityTypeStr = getOptionalString(args, "ability_type");
                        String stackingTypeStr = getOptionalString(args, "stacking_type");
                        String source = getOptionalString(args, "source");

                        Buff buff = buffRepository.findById(buffId)
                                .orElseThrow(() -> new RuntimeException("Buff not found: " + buffId));

                        UnifiedBonusType bonusType = UnifiedBonusType.valueOf(bonusTypeStr);
                        AbilityType abilityType = abilityTypeStr != null ?
                                AbilityType.valueOf(abilityTypeStr) : null;
                        UnifiedBonusType stackingType = stackingTypeStr != null ?
                                UnifiedBonusType.valueOf(stackingTypeStr) : UnifiedBonusType.UNSPECIFIED_TYPE;

                        UnifiedBonus bonus = UnifiedBonus.builder()
                                .bonusType(bonusType)
                                .amount(amount)
                                .directAbilityType(abilityType)
                                .source(BonusSourceType.BUFF)
                                .buff(buff)
                                .derivedReferenceBonusType(stackingType)
                                .build();

                        buff.getEffects().add(bonus);
                        Buff savedBuff = buffService.updateBuff(buff);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("added", true);
                        result.put("buff_id", buffId);
                        result.put("buff_name", savedBuff.getName());
                        result.put("effect_count", savedBuff.getEffects().size());

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification removeEffectFromBuffTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "buff_id": {
                        "type": "integer",
                        "description": "Buff ID"
                    },
                    "effect_id": {
                        "type": "integer",
                        "description": "Effect (UnifiedBonus) ID to remove"
                    }
                },
                "required": ["buff_id", "effect_id"]
            }
            """;

        Tool tool = new Tool(
                "remove_effect_from_buff",
                "Remove a bonus effect from a buff",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long buffId = getRequiredLong(args, "buff_id");
                        Long effectId = getRequiredLong(args, "effect_id");

                        Buff buff = buffRepository.findById(buffId)
                                .orElseThrow(() -> new RuntimeException("Buff not found: " + buffId));

                        buffService.removeBuffBonus(buff, effectId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("removed", true);
                        result.put("buff_id", buffId);
                        result.put("effect_id", effectId);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification searchBuffsByTypeTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "ability_type": {
                        "type": "string",
                        "enum": ["STRENGTH", "DEXTERITY", "CONSTITUTION", "INTELLIGENCE", "WISDOM", "CHARISMA"],
                        "description": "Find buffs that affect this ability type"
                    }
                },
                "required": ["ability_type"]
            }
            """;

        Tool tool = new Tool(
                "search_buffs_by_ability",
                "Search for buffs that affect a specific ability type",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String abilityTypeStr = getRequiredString(args, "ability_type");
                        AbilityType abilityType = AbilityType.valueOf(abilityTypeStr);

                        List<Buff> buffs = buffService.getBuffsByAbilityType(abilityType);

                        List<Map<String, Object>> results = buffs.stream()
                                .map(this::createBuffSummary)
                                .collect(Collectors.toList());

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("ability_type", abilityTypeStr);
                        response.put("count", results.size());
                        response.put("buffs", results);

                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification findBuffsByBuffTypeTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "buff_type": {
                        "type": "string",
                        "enum": ["BUFF", "DEBUFF", "CONDITION", "CURSE", "DISEASE", "POISON", "ENVIRONMENTAL", "SPELL_EFFECT", "UNSPECIFIED"],
                        "description": "The type/category of buff to search for. BUFF and SPELL_EFFECT are positive effects. DEBUFF, CONDITION, CURSE, DISEASE, and POISON are negative effects."
                    },
                    "category": {
                        "type": "string",
                        "enum": ["POSITIVE", "NEGATIVE", "ALL"],
                        "description": "Convenience filter: POSITIVE returns BUFF and SPELL_EFFECT types, NEGATIVE returns DEBUFF/CONDITION/CURSE/DISEASE/POISON types, ALL returns everything. If buff_type is specified, this is ignored."
                    },
                    "game_id": {
                        "type": "integer",
                        "description": "Optional game ID to filter buffs by a specific game/campaign"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "find_buffs_by_buff_type",
                "Find buffs by their type/category (BUFF, DEBUFF, CONDITION, CURSE, DISEASE, POISON, etc.). Use this to find all debuffs, conditions, or positive buffs.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String buffTypeStr = getOptionalString(args, "buff_type");
                        String category = getOptionalString(args, "category");
                        Long gameId = getOptionalLong(args, "game_id");

                        List<Buff> buffs;

                        if (buffTypeStr != null) {
                            // Search by specific buff type
                            BuffType buffType = BuffType.valueOf(buffTypeStr);
                            if (gameId != null) {
                                buffs = buffRepository.findByGameIdAndBuffType(gameId, buffType);
                            } else {
                                buffs = buffRepository.findByBuffType(buffType);
                            }
                        } else if (category != null) {
                            // Search by category (positive/negative/all)
                            switch (category.toUpperCase()) {
                                case "POSITIVE":
                                    if (gameId != null) {
                                        buffs = buffRepository.findAllBuffsByGameId(gameId);
                                    } else {
                                        // Combine BUFF and SPELL_EFFECT types
                                        buffs = new ArrayList<>();
                                        buffs.addAll(buffRepository.findByBuffType(BuffType.BUFF));
                                        buffs.addAll(buffRepository.findByBuffType(BuffType.SPELL_EFFECT));
                                    }
                                    break;
                                case "NEGATIVE":
                                    if (gameId != null) {
                                        buffs = buffRepository.findAllDebuffsByGameId(gameId);
                                    } else {
                                        // Combine all negative types
                                        buffs = new ArrayList<>();
                                        buffs.addAll(buffRepository.findByBuffType(BuffType.DEBUFF));
                                        buffs.addAll(buffRepository.findByBuffType(BuffType.CONDITION));
                                        buffs.addAll(buffRepository.findByBuffType(BuffType.CURSE));
                                        buffs.addAll(buffRepository.findByBuffType(BuffType.DISEASE));
                                        buffs.addAll(buffRepository.findByBuffType(BuffType.POISON));
                                    }
                                    break;
                                case "ALL":
                                default:
                                    if (gameId != null) {
                                        buffs = buffRepository.findAllByGameId(gameId);
                                    } else {
                                        buffs = buffRepository.findAll();
                                    }
                                    break;
                            }
                        } else {
                            // No filter specified - return all buffs
                            if (gameId != null) {
                                buffs = buffRepository.findAllByGameId(gameId);
                            } else {
                                buffs = buffRepository.findAll();
                            }
                        }

                        List<Map<String, Object>> results = buffs.stream()
                                .map(buff -> {
                                    Map<String, Object> info = createBuffSummary(buff);
                                    info.put("buff_type", buff.getBuffType() != null ? buff.getBuffType().name() : "UNSPECIFIED");
                                    info.put("is_negative", buff.isDebuff());
                                    info.put("is_positive", buff.isBuff());
                                    return info;
                                })
                                .collect(Collectors.toList());

                        Map<String, Object> response = new LinkedHashMap<>();
                        if (buffTypeStr != null) {
                            response.put("buff_type_filter", buffTypeStr);
                        }
                        if (category != null) {
                            response.put("category_filter", category);
                        }
                        if (gameId != null) {
                            response.put("game_id", gameId);
                        }
                        response.put("count", results.size());
                        response.put("buffs", results);

                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification setBuffTypeTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "buff_id": {
                        "type": "integer",
                        "description": "Buff ID to update"
                    },
                    "buff_name": {
                        "type": "string",
                        "description": "Buff name (alternative to buff_id)"
                    },
                    "buff_type": {
                        "type": "string",
                        "enum": ["BUFF", "DEBUFF", "CONDITION", "CURSE", "DISEASE", "POISON", "ENVIRONMENTAL", "SPELL_EFFECT", "UNSPECIFIED"],
                        "description": "The type/category to set. BUFF/SPELL_EFFECT for positive effects, DEBUFF/CONDITION/CURSE/DISEASE/POISON for negative effects."
                    }
                },
                "required": ["buff_type"]
            }
            """;

        Tool tool = new Tool(
                "set_buff_type",
                "Set or update the type/category of a buff (BUFF, DEBUFF, CONDITION, CURSE, etc.). Use this to initialize buff types or correct miscategorized buffs.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> transactionTemplate.execute(status -> {
                    try {
                        Long buffId = getOptionalLong(args, "buff_id");
                        String buffName = getOptionalString(args, "buff_name");
                        String buffTypeStr = getRequiredString(args, "buff_type");

                        if (buffId == null && buffName == null) {
                            return errorResult("Either buff_id or buff_name is required");
                        }

                        Buff buff;
                        if (buffId != null) {
                            buff = buffRepository.findById(buffId)
                                    .orElseThrow(() -> new RuntimeException("Buff not found with id: " + buffId));
                        } else {
                            buff = buffService.getBuffByName(buffName)
                                    .orElseThrow(() -> new RuntimeException("Buff not found with name: " + buffName));
                        }

                        BuffType oldType = buff.getBuffType();
                        BuffType newType = BuffType.valueOf(buffTypeStr);
                        buff.setBuffType(newType);

                        Buff savedBuff = buffRepository.save(buff);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("buff_id", savedBuff.getId());
                        result.put("buff_name", savedBuff.getName());
                        result.put("old_buff_type", oldType != null ? oldType.name() : "UNSPECIFIED");
                        result.put("new_buff_type", newType.name());
                        result.put("is_negative", savedBuff.isDebuff());
                        result.put("is_positive", savedBuff.isBuff());

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                })
        );
    }

    private McpServerFeatures.SyncToolSpecification listBuffBonusesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "buff_id": {
                        "type": "integer",
                        "description": "Buff ID to get bonuses/effects for"
                    }
                },
                "required": ["buff_id"]
            }
            """;

        Tool tool = new Tool(
                "list_buff_bonuses",
                "List all bonuses/effects provided by a buff",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long buffId = getRequiredLong(args, "buff_id");

                        Buff buff = buffRepository.findById(buffId)
                                .orElseThrow(() -> new RuntimeException("Buff not found: " + buffId));

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("buff_id", buff.getId());
                        result.put("buff_name", buff.getName());
                        result.put("duration", buff.getDuration());

                        List<Map<String, Object>> bonusList = new ArrayList<>();
                        if (buff.getEffects() != null) {
                            for (UnifiedBonus effect : buff.getEffects()) {
                                Map<String, Object> bonusInfo = new LinkedHashMap<>();
                                bonusInfo.put("id", effect.getId());
                                bonusInfo.put("bonus_type", effect.getBonusType() != null ? effect.getBonusType().name() : null);
                                bonusInfo.put("stacking_type", effect.getDerivedReferenceBonusType() != null ? effect.getDerivedReferenceBonusType().name() : null);
                                bonusInfo.put("amount", effect.getAmount());
                                bonusInfo.put("ability_type", effect.getDirectAbilityType() != null ? effect.getDirectAbilityType().name() : null);
                                bonusInfo.put("source", effect.getSource());
                                bonusList.add(bonusInfo);
                            }
                        }
                        result.put("effects", bonusList);
                        result.put("effect_count", bonusList.size());

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    // Helper methods
    private Map<String, Object> createBuffSummary(Buff buff) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", buff.getId());
        summary.put("name", buff.getName());
        summary.put("description", buff.getDescription());
        summary.put("duration", buff.getDuration());
        summary.put("effect_count", buff.getEffects() != null ? buff.getEffects().size() : 0);
        return summary;
    }

    private Map<String, Object> createDetailedBuffInfo(Buff buff) {
        Map<String, Object> info = createBuffSummary(buff);

        // Add detailed effect information
        if (buff.getEffects() != null && !buff.getEffects().isEmpty()) {
                            List<Map<String, Object>> effects = buff.getEffects().stream()
                                    .map(effect -> {
                                        Map<String, Object> effectInfo = new LinkedHashMap<>();
                                        effectInfo.put("id", effect.getId());
                                        effectInfo.put("bonus_type", effect.getBonusType() != null ? effect.getBonusType().name() : null);
                                        if (effect.getDerivedReferenceBonusType() != null) {
                                            effectInfo.put("stacking_type", effect.getDerivedReferenceBonusType().name());
                                        }
                                        effectInfo.put("amount", effect.getAmount());
                                        if (effect.getDirectAbilityType() != null) {
                                            effectInfo.put("ability_type", effect.getDirectAbilityType().name());
                                        }
                                        effectInfo.put("source", effect.getSource());
                        return effectInfo;
                    })
                    .collect(Collectors.toList());
            info.put("effects", effects);
        }

        return info;
    }

}
