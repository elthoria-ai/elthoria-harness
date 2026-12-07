package ai.elthoria.mcp;

import ai.elthoria.models.*;
import ai.elthoria.models.items.SavingThrowProgression;
import ai.elthoria.models.spells.SpellSchool;
import ai.elthoria.repositories.*;
import ai.elthoria.services.FeatService;
import ai.elthoria.services.RPGClassService;
import ai.elthoria.services.RaceService;
import ai.elthoria.services.SpellService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import ai.elthoria.models.*;
import ai.elthoria.repositories.*;
import ai.elthoria.services.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.Arrays;
import java.util.stream.Collectors;

import static ai.elthoria.mcp.McpToolRegistry.*;

/**
 * MCP Tools for Game Mechanics Management.
 *
 * Provides tools for:
 * - Race management (list, get, create, update, delete)
 * - RPGClass management (list, get, create, update, delete)
 * - Feat management (list, get, create, update, delete)
 * - Spell management (list, get, search)
 */
@Component
public class GameMechanicsMcpTools {

    @Autowired
    private RaceService raceService;

    @Autowired
    private RPGClassService rpgClassService;

    @Autowired
    private FeatService featService;

    @Autowired
    private SpellService spellService;

    @Autowired
    private RaceRepository raceRepository;

    @Autowired
    private RPGClassRepository rpgClassRepository;

    @Autowired
    private FeatRepository featRepository;

    @Autowired
    private SpellRepository spellRepository;

    @Autowired
    private ClassFeatureRepository classFeatureRepository;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                // Race tools
                listRacesTool(),
                getRaceTool(),
                createRaceTool(),
                updateRaceTool(),
                deleteRaceTool(),
                addRaceBonusTool(),
                listRaceBonusesTool(),
                // RPGClass tools
                listClassesTool(),
                getRPGClassTool(),
                createRPGClassTool(),
                updateRPGClassTool(),
                deleteRPGClassTool(),
                listClassFeatureBonusesTool(),
                // Feat tools
                listFeatsTool(),
                getFeatTool(),
                createFeatTool(),
                editFeatTool(),
                addBonusToFeatTool(),
                deleteFeatTool(),
                listFeatBonusesTool(),
                // Spell tools
                listSpellsTool()
        );
    }

    // ==================== RACE TOOLS ====================

    private McpServerFeatures.SyncToolSpecification listRacesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "list_races",
                "List all available races in the campaign",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        List<Race> races = raceService.getAllRaces();

                        List<Map<String, Object>> results = races.stream()
                                .map(this::createRaceSummary)
                                .collect(Collectors.toList());

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("count", results.size());
                        response.put("races", results);

                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getRaceTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "race_id": {
                        "type": "integer",
                        "description": "Race ID"
                    },
                    "race_name": {
                        "type": "string",
                        "description": "Race name (alternative to ID)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "get_race",
                "Get detailed information about a specific race",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long raceId = getOptionalLong(args, "race_id");
                        String raceName = getOptionalString(args, "race_name");

                        Race race;
                        if (raceId != null) {
                            race = raceService.getRaceById(raceId);
                            if (race == null) {
                                return errorResult("Race not found: " + raceId);
                            }
                        } else if (raceName != null) {
                            race = raceRepository.findFirstByName(raceName)
                                    .orElse(null);
                            if (race == null) {
                                return errorResult("Race not found: " + raceName);
                            }
                        } else {
                            return errorResult("Either race_id or race_name is required");
                        }

                        return successResult(createDetailedRaceInfo(race), objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification createRaceTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "name": {
                        "type": "string",
                        "description": "Race name"
                    },
                    "description": {
                        "type": "string",
                        "description": "Race description"
                    },
                    "speed": {
                        "type": "integer",
                        "description": "Base movement speed in feet"
                    },
                    "physical_characteristics": {
                        "type": "string",
                        "description": "Physical traits description"
                    },
                    "culture": {
                        "type": "string",
                        "description": "Cultural background"
                    }
                },
                "required": ["name"]
            }
            """;

        Tool tool = new Tool(
                "create_race",
                "Create a new race",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String name = getRequiredString(args, "name");
                        String description = getOptionalString(args, "description");
                        Integer speed = getOptionalInt(args, "speed");
                        String physicalCharacteristics = getOptionalString(args, "physical_characteristics");
                        String culture = getOptionalString(args, "culture");

                        Race race = Race.builder()
                                .name(name)
                                .description(description != null ? description : "")
                                .speed(speed != null ? speed : 30)
                                .physicalCharacteristics(physicalCharacteristics)
                                .culture(culture)
                                .bonuses(new ArrayList<>())
                                .specialAbilities(new HashMap<>())
                                .build();

                        Race savedRace = raceService.createRace(race);

                        return successResult(createRaceSummary(savedRace), objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification updateRaceTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "race_id": {
                        "type": "integer",
                        "description": "Race ID to update"
                    },
                    "name": {
                        "type": "string",
                        "description": "New name"
                    },
                    "description": {
                        "type": "string",
                        "description": "New description"
                    },
                    "speed": {
                        "type": "integer",
                        "description": "New base speed"
                    }
                },
                "required": ["race_id"]
            }
            """;

        Tool tool = new Tool(
                "update_race",
                "Update an existing race",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long raceId = getRequiredLong(args, "race_id");
                        String name = getOptionalString(args, "name");
                        String description = getOptionalString(args, "description");
                        Integer speed = getOptionalInt(args, "speed");

                        Race existingRace = raceService.getRaceById(raceId);
                        if (existingRace == null) {
                            return errorResult("Race not found: " + raceId);
                        }

                        // Update simple properties only
                        if (name != null) existingRace.setName(name);
                        if (description != null) existingRace.setDescription(description);
                        if (speed != null) existingRace.setSpeed(speed);

                        // Save directly - avoids complex bonus handling in updateRace()
                        Race savedRace = raceRepository.save(existingRace);

                        return successResult(createRaceSummary(savedRace), objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification deleteRaceTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "race_id": {
                        "type": "integer",
                        "description": "Race ID to delete"
                    }
                },
                "required": ["race_id"]
            }
            """;

        Tool tool = new Tool(
                "delete_race",
                "Delete a race from the campaign",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long raceId = getRequiredLong(args, "race_id");

                        raceService.deleteRace(raceId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("deleted", true);
                        result.put("race_id", raceId);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification addRaceBonusTool() {
        // Build enum dynamically from all UnifiedBonusType values
        String allBonusTypes = Arrays.stream(UnifiedBonusType.values())
                .map(Enum::name)
                .map(s -> "\"" + s + "\"")
                .collect(Collectors.joining(", "));

        String schema = """
            {
                "type": "object",
                "properties": {
                    "race_id": {
                        "type": "integer",
                        "description": "Race ID"
                    },
                    "bonus_type": {
                        "type": "string",
                        "enum": [%s],
                        "description": "Type of bonus. Common types: ATTACK, OFFHAND, DAMAGE_BONUS, OFF_HAND_DAMAGE_BONUS, ARMOR_CLASS, saves (FORTITUDE_SAVE, REFLEX_SAVE, WILL_SAVE, ALL_SAVES), INITIATIVE, HIT_POINTS, SPEED, CMB, CMD. Use ENHANCEMENT/MORALE/RACIAL/etc with ability_type for ability score bonuses. Use *_RESISTANCE types for energy/damage resistances."
                    },
                    "amount": {
                        "type": "integer",
                        "description": "Bonus amount (for resistances, this is the resistance value, e.g., 5 for Fire Resistance 5). Use positive for bonuses, negative for penalties."
                    },
                    "ability_type": {
                        "type": "string",
                        "enum": ["STRENGTH", "DEXTERITY", "CONSTITUTION", "INTELLIGENCE", "WISDOM", "CHARISMA"],
                        "description": "Ability type (for ability score bonuses)"
                    }
                },
                "required": ["race_id", "bonus_type", "amount"]
            }
            """.formatted(allBonusTypes);

        Tool tool = new Tool(
                "add_race_bonus",
                "Add a racial bonus to a race",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long raceId = getRequiredLong(args, "race_id");
                        String bonusTypeStr = getRequiredString(args, "bonus_type");
                        Integer amount = getRequiredInt(args, "amount");
                        String abilityTypeStr = getOptionalString(args, "ability_type");

                        // Create the bonus - service will set race reference and source
                        UnifiedBonus bonus = UnifiedBonus.builder()
                                .bonusType(UnifiedBonusType.valueOf(bonusTypeStr))
                                .amount(amount)
                                .build();

                        if (abilityTypeStr != null) {
                            bonus.setDirectAbilityType(AbilityType.valueOf(abilityTypeStr));
                        }

                        // Use dedicated service method - avoids DTO round-trip
                        Race savedRace = raceService.addBonusToRace(raceId, bonus);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("added", true);
                        result.put("race_id", raceId);
                        result.put("race_name", savedRace.getName());
                        result.put("bonus_count", savedRace.getBonuses().size());

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listRaceBonusesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "race_id": {
                        "type": "integer",
                        "description": "Race ID to get bonuses for"
                    }
                },
                "required": ["race_id"]
            }
            """;

        Tool tool = new Tool(
                "list_race_bonuses",
                "List all bonuses provided by a race (ability modifiers, skill bonuses, etc.)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long raceId = getRequiredLong(args, "race_id");

                        Race race = raceRepository.findById(raceId)
                                .orElseThrow(() -> new RuntimeException("Race not found: " + raceId));

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("race_id", race.getId());
                        result.put("race_name", race.getName());

                        List<Map<String, Object>> bonusList = new ArrayList<>();
                        if (race.getBonuses() != null) {
                            for (UnifiedBonus bonus : race.getBonuses()) {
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
                        result.put("special_abilities", race.getSpecialAbilities());

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== RPG CLASS TOOLS ====================

    private McpServerFeatures.SyncToolSpecification listClassesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "list_classes",
                "List all available RPG classes",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        List<RPGClass> classes = rpgClassService.getAllRPGClasses();

                        List<Map<String, Object>> results = classes.stream()
                                .map(this::createClassSummary)
                                .collect(Collectors.toList());

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("count", results.size());
                        response.put("classes", results);

                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getRPGClassTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "class_id": {
                        "type": "integer",
                        "description": "Class ID"
                    },
                    "class_name": {
                        "type": "string",
                        "description": "Class name (alternative to ID)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "get_class",
                "Get detailed information about a specific RPG class",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long classId = getOptionalLong(args, "class_id");
                        String className = getOptionalString(args, "class_name");

                        RPGClass rpgClass;
                        if (classId != null) {
                            rpgClass = rpgClassService.getRPGClassById(classId)
                                    .orElseThrow(() -> new RuntimeException("Class not found: " + classId));
                        } else if (className != null) {
                            rpgClass = rpgClassRepository.findFirstByName(className)
                                    .orElseThrow(() -> new RuntimeException("Class not found: " + className));
                        } else {
                            return errorResult("Either class_id or class_name is required");
                        }

                        return successResult(createDetailedClassInfo(rpgClass), objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification createRPGClassTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "name": {
                        "type": "string",
                        "description": "Class name"
                    },
                    "description": {
                        "type": "string",
                        "description": "Class description"
                    },
                    "role": {
                        "type": "string",
                        "description": "Class role (e.g., 'Melee Combat', 'Arcane Spellcaster')"
                    },
                    "hit_die": {
                        "type": "string",
                        "enum": ["D4", "D6", "D8", "D10", "D12"],
                        "description": "Hit die type"
                    },
                    "skill_points": {
                        "type": "integer",
                        "description": "Skill points per level"
                    },
                    "base_attack_progression": {
                        "type": "string",
                        "enum": ["FULL", "MEDIUM", "POOR"],
                        "description": "Base attack bonus progression"
                    },
                    "fortitude_save_progression": {
                        "type": "string",
                        "enum": ["GOOD", "POOR"],
                        "description": "Fortitude save progression"
                    },
                    "reflex_save_progression": {
                        "type": "string",
                        "enum": ["GOOD", "POOR"],
                        "description": "Reflex save progression"
                    },
                    "will_save_progression": {
                        "type": "string",
                        "enum": ["GOOD", "POOR"],
                        "description": "Will save progression"
                    }
                },
                "required": ["name"]
            }
            """;

        Tool tool = new Tool(
                "create_class",
                "Create a new RPG class",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String name = getRequiredString(args, "name");
                        String description = getOptionalString(args, "description");
                        String role = getOptionalString(args, "role");
                        String hitDieStr = getOptionalString(args, "hit_die");
                        Integer skillPoints = getOptionalInt(args, "skill_points");
                        String babProgStr = getOptionalString(args, "base_attack_progression");
                        String fortProgStr = getOptionalString(args, "fortitude_save_progression");
                        String refProgStr = getOptionalString(args, "reflex_save_progression");
                        String willProgStr = getOptionalString(args, "will_save_progression");

                        RPGClass.RPGClassBuilder builder = RPGClass.builder()
                                .name(name)
                                .description(description != null ? description : "");

                        if (role != null) builder.role(role);
                        if (skillPoints != null) builder.skillPoints(skillPoints);

                        if (hitDieStr != null) {
                            builder.hitDice(Dice.builder()
                                    .number(1)
                                    .type(Dice.DiceType.valueOf(hitDieStr))
                                    .build());
                        }

                        if (babProgStr != null) {
                            builder.baseAttackBonusProgression(BaseAttackBonusProgression.valueOf(babProgStr));
                        }
                        if (fortProgStr != null) {
                            builder.fortitudeSaveProgression(SavingThrowProgression.valueOf(fortProgStr));
                        }
                        if (refProgStr != null) {
                            builder.reflexSaveProgression(SavingThrowProgression.valueOf(refProgStr));
                        }
                        if (willProgStr != null) {
                            builder.willSaveProgression(SavingThrowProgression.valueOf(willProgStr));
                        }

                        RPGClass rpgClass = builder.build();
                        RPGClass savedClass = rpgClassService.createRPGClass(rpgClass);

                        return successResult(createClassSummary(savedClass), objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification updateRPGClassTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "class_id": {
                        "type": "integer",
                        "description": "Class ID to update"
                    },
                    "name": {
                        "type": "string",
                        "description": "New name"
                    },
                    "description": {
                        "type": "string",
                        "description": "New description"
                    },
                    "role": {
                        "type": "string",
                        "description": "New role"
                    }
                },
                "required": ["class_id"]
            }
            """;

        Tool tool = new Tool(
                "update_class",
                "Update an existing RPG class",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long classId = getRequiredLong(args, "class_id");
                        String name = getOptionalString(args, "name");
                        String description = getOptionalString(args, "description");
                        String role = getOptionalString(args, "role");

                        RPGClass existingClass = rpgClassService.getRPGClassById(classId)
                                .orElseThrow(() -> new RuntimeException("Class not found: " + classId));

                        if (name != null) existingClass.setName(name);
                        if (description != null) existingClass.setDescription(description);
                        if (role != null) existingClass.setRole(role);

                        RPGClass savedClass = rpgClassService.updateRPGClass(classId, existingClass);

                        return successResult(createClassSummary(savedClass), objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification deleteRPGClassTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "class_id": {
                        "type": "integer",
                        "description": "Class ID to delete"
                    }
                },
                "required": ["class_id"]
            }
            """;

        Tool tool = new Tool(
                "delete_class",
                "Delete an RPG class",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long classId = getRequiredLong(args, "class_id");

                        rpgClassService.deleteRPGClass(classId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("deleted", true);
                        result.put("class_id", classId);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listClassFeatureBonusesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "class_feature_id": {
                        "type": "integer",
                        "description": "Class feature ID to get bonuses for"
                    },
                    "class_id": {
                        "type": "integer",
                        "description": "RPG class ID to get all feature bonuses for (lists bonuses from all features)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "list_class_feature_bonuses",
                "List all bonuses provided by class features. Provide either class_feature_id for a specific feature, or class_id for all features of a class.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long classFeatureId = getOptionalLong(args, "class_feature_id");
                        Long classId = getOptionalLong(args, "class_id");

                        Map<String, Object> result = new LinkedHashMap<>();

                        if (classFeatureId != null) {
                            // Get bonuses for a specific class feature
                            ClassFeature feature = classFeatureRepository.findById(classFeatureId)
                                    .orElseThrow(() -> new RuntimeException("Class feature not found: " + classFeatureId));

                            result.put("class_feature_id", feature.getId());
                            result.put("feature_name", feature.getName());
                            result.put("level", feature.getLevel());
                            result.put("enabled", feature.isEnabled());

                            List<Map<String, Object>> bonusList = createBonusListFromFeature(feature);
                            result.put("bonuses", bonusList);
                            result.put("bonus_count", bonusList.size());
                        } else if (classId != null) {
                            // Get bonuses from all features of a class
                            RPGClass rpgClass = rpgClassRepository.findById(classId)
                                    .orElseThrow(() -> new RuntimeException("Class not found: " + classId));

                            result.put("class_id", rpgClass.getId());
                            result.put("class_name", rpgClass.getName());

                            List<Map<String, Object>> featuresList = new ArrayList<>();
                            if (rpgClass.getClassFeatures() != null) {
                                for (ClassFeature feature : rpgClass.getClassFeatures()) {
                                    Map<String, Object> featureInfo = new LinkedHashMap<>();
                                    featureInfo.put("feature_id", feature.getId());
                                    featureInfo.put("feature_name", feature.getName());
                                    featureInfo.put("level", feature.getLevel());
                                    featureInfo.put("enabled", feature.isEnabled());
                                    featureInfo.put("bonuses", createBonusListFromFeature(feature));
                                    featuresList.add(featureInfo);
                                }
                            }
                            result.put("features", featuresList);
                            result.put("feature_count", featuresList.size());
                        } else {
                            return errorResult("Either class_feature_id or class_id must be provided");
                        }

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private List<Map<String, Object>> createBonusListFromFeature(ClassFeature feature) {
        List<Map<String, Object>> bonusList = new ArrayList<>();
        if (feature.getBonuses() != null) {
            for (UnifiedBonus bonus : feature.getBonuses()) {
                Map<String, Object> bonusInfo = new LinkedHashMap<>();
                bonusInfo.put("id", bonus.getId());
                bonusInfo.put("bonus_type", bonus.getBonusType() != null ? bonus.getBonusType().name() : null);
                bonusInfo.put("amount", bonus.getAmount());
                bonusInfo.put("ability_type", bonus.getDirectAbilityType() != null ? bonus.getDirectAbilityType().name() : null);
                bonusInfo.put("source", bonus.getSource());
                bonusList.add(bonusInfo);
            }
        }
        return bonusList;
    }

    // ==================== FEAT TOOLS ====================

    private McpServerFeatures.SyncToolSpecification listFeatsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {}
            }
            """;

        Tool tool = new Tool(
                "list_feats",
                "List all available feats",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        List<Feat> feats = featRepository.findAll();

                        List<Map<String, Object>> results = feats.stream()
                                .map(this::createFeatSummary)
                                .collect(Collectors.toList());

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("count", results.size());
                        response.put("feats", results);

                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getFeatTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "feat_id": {
                        "type": "integer",
                        "description": "Feat ID"
                    },
                    "feat_name": {
                        "type": "string",
                        "description": "Feat name (alternative to ID)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "get_feat",
                "Get detailed information about a specific feat",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long featId = getOptionalLong(args, "feat_id");
                        String featName = getOptionalString(args, "feat_name");

                        Feat feat;
                        if (featId != null) {
                            feat = featService.getFeat(featId);
                        } else if (featName != null) {
                            feat = featService.getFeatByName(featName);
                        } else {
                            return errorResult("Either feat_id or feat_name is required");
                        }

                        if (feat == null) {
                            return errorResult("Feat not found");
                        }

                        return successResult(createDetailedFeatInfo(feat), objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification createFeatTool() {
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
                        "description": "Feat name"
                    },
                    "description": {
                        "type": "string",
                        "description": "Feat description and effects"
                    },
                    "prerequisites": {
                        "type": "string",
                        "description": "Prerequisites for the feat"
                    },
                    "feat_type": {
                        "type": "string",
                        "enum": ["GENERAL", "COMBAT", "METAMAGIC", "ITEM_CREATION", "MONSTER", "TEAMWORK", "CRITICAL"],
                        "description": "Type of feat"
                    },
                    "bonus_type": {
                        "type": "string",
                        "enum": [%s],
                        "description": "Type of bonus this feat provides (optional). Common types: ATTACK, OFFHAND, DAMAGE_BONUS, OFF_HAND_DAMAGE_BONUS, ATTACK_PENALTY_ADJUSTMENT_OFF_HAND (reduces TWF penalties), ADDITIONAL_OFF_HAND_ATTACK (extra attacks). Use ENHANCEMENT/MORALE/etc with ability_type for ability score bonuses. Use *_RESISTANCE types for energy/damage resistances."
                    },
                    "bonus_amount": {
                        "type": "integer",
                        "description": "Amount of bonus (optional, for resistances this is the resistance value). Use positive for bonuses, negative for penalties."
                    }
                },
                "required": ["name"]
            }
            """.formatted(allBonusTypes);

        Tool tool = new Tool(
                "create_feat",
                "Create a new feat",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String name = getRequiredString(args, "name");
                        String description = getOptionalString(args, "description");
                        String prerequisites = getOptionalString(args, "prerequisites");
                        String featTypeStr = getOptionalString(args, "feat_type");
                        String bonusTypeStr = getOptionalString(args, "bonus_type");
                        Integer bonusAmount = getOptionalInt(args, "bonus_amount");

                        Feat.FeatBuilder builder = Feat.builder()
                                .name(name)
                                .description(description != null ? description : "")
                                .prerequisites(prerequisites != null ? prerequisites : "");

                        if (featTypeStr != null) {
                            builder.type(Feat.FeatType.valueOf(featTypeStr));
                        }

                        Feat feat = builder.build();

                        // Add bonus if specified
                        if (bonusTypeStr != null && bonusAmount != null) {
                            UnifiedBonus bonus = UnifiedBonus.builder()
                                    .bonusType(UnifiedBonusType.valueOf(bonusTypeStr))
                                    .amount(bonusAmount)
                                    .source(BonusSourceType.FEAT)
                                    .feat(feat)
                                    .build();

                            if (feat.getBonuses() == null) {
                                feat.setBonuses(new HashSet<>());
                            }
                            feat.getBonuses().add(bonus);
                        }

                        Feat savedFeat = featService.createFeat(feat);

                        return successResult(createFeatSummary(savedFeat), objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification editFeatTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "feat_id": {
                        "type": "integer",
                        "description": "Feat ID to edit"
                    },
                    "name": {
                        "type": "string",
                        "description": "New name for the feat"
                    },
                    "description": {
                        "type": "string",
                        "description": "New description and effects"
                    },
                    "prerequisites": {
                        "type": "string",
                        "description": "New prerequisites for the feat"
                    },
                    "feat_type": {
                        "type": "string",
                        "enum": ["GENERAL", "COMBAT", "METAMAGIC", "ITEM_CREATION", "MONSTER", "TEAMWORK", "CRITICAL"],
                        "description": "New type of feat"
                    }
                },
                "required": ["feat_id"]
            }
            """;

        Tool tool = new Tool(
                "edit_feat",
                "Edit an existing feat's properties (name, description, prerequisites, type)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long featId = getRequiredLong(args, "feat_id");
                        String name = getOptionalString(args, "name");
                        String description = getOptionalString(args, "description");
                        String prerequisites = getOptionalString(args, "prerequisites");
                        String featTypeStr = getOptionalString(args, "feat_type");

                        Feat existingFeat = featService.getFeat(featId);
                        if (existingFeat == null) {
                            return errorResult("Feat not found: " + featId);
                        }

                        // Update simple properties only
                        if (name != null) existingFeat.setName(name);
                        if (description != null) existingFeat.setDescription(description);
                        if (prerequisites != null) existingFeat.setPrerequisites(prerequisites);
                        if (featTypeStr != null) existingFeat.setType(Feat.FeatType.valueOf(featTypeStr));

                        // Save directly - avoids complex bonus handling in updateFeat()
                        Feat savedFeat = featRepository.save(existingFeat);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("updated", true);
                        result.put("feat_id", savedFeat.getId());
                        result.put("feat_name", savedFeat.getName());
                        result.put("feat_type", savedFeat.getType() != null ? savedFeat.getType().name() : null);
                        result.put("description", savedFeat.getDescription());
                        result.put("prerequisites", savedFeat.getPrerequisites());

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification addBonusToFeatTool() {
        // Build enum dynamically from all UnifiedBonusType values
        String allBonusTypes = Arrays.stream(UnifiedBonusType.values())
                .map(Enum::name)
                .map(s -> "\"" + s + "\"")
                .collect(Collectors.joining(", "));

        String schema = """
            {
                "type": "object",
                "properties": {
                    "feat_id": {
                        "type": "integer",
                        "description": "Feat ID"
                    },
                    "bonus_type": {
                        "type": "string",
                        "enum": [%s],
                        "description": "Type of bonus. Common types: ATTACK (main hand attacks), OFFHAND (off-hand attacks), DAMAGE_BONUS (main hand damage), OFF_HAND_DAMAGE_BONUS (off-hand damage), ATTACK_PENALTY_OFF_HAND/ATTACK_PENALTY_MAIN_HAND (penalties), ATTACK_PENALTY_ADJUSTMENT_OFF_HAND (reduces TWF penalties), ADDITIONAL_OFF_HAND_ATTACK/ADDITIONAL_MAIN_HAND_ATTACK (extra attacks). Use ENHANCEMENT/MORALE/etc with ability_type for ability score bonuses. Use *_RESISTANCE types for energy/damage resistances."
                    },
                    "amount": {
                        "type": "integer",
                        "description": "Bonus amount (for resistances, this is the resistance value). Use positive values for bonuses, negative for penalties."
                    }
                },
                "required": ["feat_id", "bonus_type", "amount"]
            }
            """.formatted(allBonusTypes);

        Tool tool = new Tool(
                "add_bonus_to_feat",
                "Add a bonus effect to an existing feat",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long featId = getRequiredLong(args, "feat_id");
                        String bonusTypeStr = getRequiredString(args, "bonus_type");
                        Integer amount = getRequiredInt(args, "amount");

                        // Create the bonus - service will set feat reference and source
                        UnifiedBonus bonus = UnifiedBonus.builder()
                                .bonusType(UnifiedBonusType.valueOf(bonusTypeStr))
                                .amount(amount)
                                .build();

                        // Use dedicated service method - avoids DTO round-trip
                        Feat savedFeat = featService.addBonusToFeat(featId, bonus);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("added", true);
                        result.put("feat_id", featId);
                        result.put("feat_name", savedFeat.getName());
                        result.put("bonus_count", savedFeat.getBonuses() != null ? savedFeat.getBonuses().size() : 0);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification deleteFeatTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "feat_id": {
                        "type": "integer",
                        "description": "Feat ID to delete"
                    }
                },
                "required": ["feat_id"]
            }
            """;

        Tool tool = new Tool(
                "delete_feat",
                "Delete a feat",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long featId = getRequiredLong(args, "feat_id");

                        featRepository.deleteById(featId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("deleted", true);
                        result.put("feat_id", featId);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification listFeatBonusesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "feat_id": {
                        "type": "integer",
                        "description": "Feat ID to get bonuses for"
                    }
                },
                "required": ["feat_id"]
            }
            """;

        Tool tool = new Tool(
                "list_feat_bonuses",
                "List all bonuses provided by a feat",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long featId = getRequiredLong(args, "feat_id");

                        Feat feat = featRepository.findById(featId)
                                .orElseThrow(() -> new RuntimeException("Feat not found: " + featId));

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("feat_id", feat.getId());
                        result.put("feat_name", feat.getName());
                        result.put("feat_type", feat.getType() != null ? feat.getType().name() : null);

                        List<Map<String, Object>> bonusList = new ArrayList<>();
                        if (feat.getBonuses() != null) {
                            for (UnifiedBonus bonus : feat.getBonuses()) {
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

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== SPELL TOOLS ====================

    private McpServerFeatures.SyncToolSpecification listSpellsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "spell_level": {
                        "type": "integer",
                        "description": "Filter by spell level (0-9)"
                    },
                    "school": {
                        "type": "string",
                        "enum": ["ABJURATION", "CONJURATION", "DIVINATION", "ENCHANTMENT", "EVOCATION", "ILLUSION", "NECROMANCY", "TRANSMUTATION", "UNIVERSAL"],
                        "description": "Filter by spell school"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "list_spells",
                "List all available spells (optionally filtered by level or school)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Integer spellLevel = getOptionalInt(args, "spell_level");
                        String schoolStr = getOptionalString(args, "school");

                        List<Spell> spells = spellRepository.findAll();

                        // Filter by level if specified
                        if (spellLevel != null) {
                            final Integer level = spellLevel;
                            spells = spells.stream()
                                    .filter(s -> s.getLevel() == level)
                                    .collect(Collectors.toList());
                        }

                        // Filter by school if specified
                        if (schoolStr != null) {
                            SpellSchool school = SpellSchool.valueOf(schoolStr);
                            spells = spells.stream()
                                    .filter(s -> s.getSchool() == school)
                                    .collect(Collectors.toList());
                        }

                        List<Map<String, Object>> results = spells.stream()
                                .map(this::createSpellSummary)
                                .collect(Collectors.toList());

                        Map<String, Object> response = new LinkedHashMap<>();
                        response.put("count", results.size());
                        response.put("spells", results);

                        return successResult(response, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== HELPER METHODS ====================

    private Map<String, Object> createRaceSummary(Race race) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", race.getId());
        summary.put("name", race.getName());
        summary.put("speed", race.getSpeed());
        summary.put("bonus_count", race.getBonuses() != null ? race.getBonuses().size() : 0);
        summary.put("special_abilities_count", race.getSpecialAbilities() != null ? race.getSpecialAbilities().size() : 0);
        return summary;
    }

    private Map<String, Object> createDetailedRaceInfo(Race race) {
        Map<String, Object> info = createRaceSummary(race);
        info.put("description", race.getDescription());
        info.put("physical_characteristics", race.getPhysicalCharacteristics());
        info.put("culture", race.getCulture());
        info.put("history", race.getHistory());

        if (race.getBonuses() != null && !race.getBonuses().isEmpty()) {
            List<Map<String, Object>> bonuses = race.getBonuses().stream()
                    .map(bonus -> {
                        Map<String, Object> bonusInfo = new LinkedHashMap<>();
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

        if (race.getSpecialAbilities() != null && !race.getSpecialAbilities().isEmpty()) {
            info.put("special_abilities", race.getSpecialAbilities());
        }

        return info;
    }

    private Map<String, Object> createClassSummary(RPGClass rpgClass) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", rpgClass.getId());
        summary.put("name", rpgClass.getName());
        summary.put("role", rpgClass.getRole());
        summary.put("hit_die", rpgClass.getHitDice() != null ? rpgClass.getHitDice().getType().name() : null);
        summary.put("bab_progression", rpgClass.getBaseAttackBonusProgression() != null ? rpgClass.getBaseAttackBonusProgression().name() : null);
        return summary;
    }

    private Map<String, Object> createDetailedClassInfo(RPGClass rpgClass) {
        Map<String, Object> info = createClassSummary(rpgClass);
        info.put("description", rpgClass.getDescription());
        info.put("skill_points", rpgClass.getSkillPoints());
        info.put("fortitude_save", rpgClass.getFortitudeSaveProgression() != null ? rpgClass.getFortitudeSaveProgression().name() : null);
        info.put("reflex_save", rpgClass.getReflexSaveProgression() != null ? rpgClass.getReflexSaveProgression().name() : null);
        info.put("will_save", rpgClass.getWillSaveProgression() != null ? rpgClass.getWillSaveProgression().name() : null);
        info.put("proficiencies", rpgClass.getProficiencies());

        if (rpgClass.getClassFeatures() != null) {
            List<Map<String, Object>> features = rpgClass.getClassFeatures().stream()
                    .map(feature -> {
                        Map<String, Object> featureInfo = new LinkedHashMap<>();
                        featureInfo.put("name", feature.getName());
                        featureInfo.put("level", feature.getLevel());
                        featureInfo.put("description", feature.getDescription());
                        return featureInfo;
                    })
                    .collect(Collectors.toList());
            info.put("class_features", features);
        }

        return info;
    }

    private Map<String, Object> createFeatSummary(Feat feat) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", feat.getId());
        summary.put("name", feat.getName());
        summary.put("feat_type", feat.getType() != null ? feat.getType().name() : null);
        summary.put("prerequisites", feat.getPrerequisites());
        summary.put("bonus_count", feat.getBonuses() != null ? feat.getBonuses().size() : 0);
        return summary;
    }

    private Map<String, Object> createDetailedFeatInfo(Feat feat) {
        Map<String, Object> info = createFeatSummary(feat);
        info.put("description", feat.getDescription());

        if (feat.getBonuses() != null && !feat.getBonuses().isEmpty()) {
            List<Map<String, Object>> bonuses = feat.getBonuses().stream()
                    .map(bonus -> {
                        Map<String, Object> bonusInfo = new LinkedHashMap<>();
                        bonusInfo.put("id", bonus.getId());
                        bonusInfo.put("bonus_type", bonus.getBonusType() != null ? bonus.getBonusType().name() : null);
                        bonusInfo.put("amount", bonus.getAmount());
                        return bonusInfo;
                    })
                    .collect(Collectors.toList());
            info.put("bonuses", bonuses);
        }

        return info;
    }

    private Map<String, Object> createSpellSummary(Spell spell) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", spell.getId());
        summary.put("name", spell.getName());
        summary.put("level", spell.getLevel());
        summary.put("school", spell.getSchool() != null ? spell.getSchool().name() : null);
        summary.put("casting_time", spell.getCastingTime());
        return summary;
    }

    private Map<String, Object> createDetailedSpellInfo(Spell spell) {
        Map<String, Object> info = createSpellSummary(spell);
        info.put("description", spell.getDescription());
        info.put("range", spell.getRange());
        info.put("duration", spell.getDuration());
        info.put("target", spell.getTarget());
        info.put("saving_throw", spell.getSavingThrow());
        info.put("spell_resistance", spell.getSpellResistance());
        info.put("components", spell.getComponents());
        return info;
    }
}
