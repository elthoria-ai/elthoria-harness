package ai.elthoria.mcp;

import ai.elthoria.models.*;
import ai.elthoria.services.CharacterService;
import ai.elthoria.services.DiceRollerService;
import ai.elthoria.worldsim.oracle.FateChart;
import ai.elthoria.services.TableLookupService;
import ai.elthoria.util.BonusCalculator;
import ai.elthoria.util.BonusQuery;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import ai.elthoria.models.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static ai.elthoria.mcp.McpToolRegistry.*;

/**
 * MCP Tools for Dice Rolling.
 *
 * Provides tools for:
 * - Rolling dice with various expressions
 * - Rolling attacks with character bonuses
 * - Rolling skill checks
 * - Rolling saving throws
 * - Table lookups (bundled neutral defaults and caller-imported tables)
 */
@Component
public class DiceMcpTools {

    @Autowired
    private DiceRollerService diceRollerService;

    @Autowired
    private TableLookupService tableLookupService;

    @Autowired
    private CharacterService characterService;

    @Autowired
    private ObjectMapper objectMapper;

    // Pattern to parse dice expressions like "2d6+5", "1d20", "3d8-2"
    private static final Pattern DICE_PATTERN = Pattern.compile("(\\d+)d(\\d+)([+-]\\d+)?");

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                rollDiceTool(),
                rollAttackTool(),
                rollSkillCheckTool(),
                rollSavingThrowTool(),
                lookupChaosFatorTool(),
                lookupEventMeaningTool()
        );
    }

    private McpServerFeatures.SyncToolSpecification rollDiceTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "dice_expression": {
                        "type": "string",
                        "description": "Dice expression (e.g., '2d6+5', '1d20', '3d8-2')"
                    },
                    "advantage": {
                        "type": "boolean",
                        "description": "Roll with advantage (roll twice, take higher)"
                    },
                    "disadvantage": {
                        "type": "boolean",
                        "description": "Roll with disadvantage (roll twice, take lower)"
                    }
                },
                "required": ["dice_expression"]
            }
            """;

        Tool tool = new Tool(
                "roll_dice",
                "Roll dice using standard notation (e.g., 2d6+5)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String expression = getRequiredString(args, "dice_expression");
                        boolean advantage = getBoolean(args, "advantage", false);
                        boolean disadvantage = getBoolean(args, "disadvantage", false);

                        Matcher matcher = DICE_PATTERN.matcher(expression.toLowerCase().replace(" ", ""));
                        if (!matcher.matches()) {
                            return errorResult("Invalid dice expression: " + expression + ". Use format like '2d6+5'");
                        }

                        int numDice = Integer.parseInt(matcher.group(1));
                        int dieSize = Integer.parseInt(matcher.group(2));
                        int modifier = matcher.group(3) != null ? Integer.parseInt(matcher.group(3)) : 0;

                        List<Integer> rolls = new ArrayList<>();
                        int total = 0;

                        if (advantage || disadvantage) {
                            // Roll twice for advantage/disadvantage
                            int roll1 = rollDice(numDice, dieSize);
                            int roll2 = rollDice(numDice, dieSize);
                            rolls.add(roll1);
                            rolls.add(roll2);
                            total = (advantage ? Math.max(roll1, roll2) : Math.min(roll1, roll2)) + modifier;
                        } else {
                            for (int i = 0; i < numDice; i++) {
                                int roll = (int) (Math.random() * dieSize) + 1;
                                rolls.add(roll);
                                total += roll;
                            }
                            total += modifier;
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("expression", expression);
                        result.put("rolls", rolls);
                        result.put("modifier", modifier);
                        result.put("total", total);
                        if (advantage) result.put("advantage", true);
                        if (disadvantage) result.put("disadvantage", true);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification rollAttackTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID making the attack"
                    },
                    "attack_type": {
                        "type": "string",
                        "enum": ["MELEE", "RANGED"],
                        "description": "Type of attack"
                    },
                    "target_ac": {
                        "type": "integer",
                        "description": "Target's armor class (optional, for hit determination)"
                    },
                    "advantage": {
                        "type": "boolean",
                        "description": "Roll with advantage"
                    },
                    "disadvantage": {
                        "type": "boolean",
                        "description": "Roll with disadvantage"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "roll_attack",
                "Roll an attack with character's bonuses",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        String attackType = getOptionalString(args, "attack_type");
                        Integer targetAc = getOptionalInt(args, "target_ac");
                        boolean advantage = getBoolean(args, "advantage", false);
                        boolean disadvantage = getBoolean(args, "disadvantage", false);

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        BonusCalculator calculator = new BonusCalculator(character);

                        // Get attack bonus - use ATTACK type for both melee and ranged
                        // (the specific attack type is determined by weapon properties, not bonus type)
                        CalculatedBonus bonus = calculator.calculateBonus(BonusQuery.builder()
                                .unifiedBonusType(UnifiedBonusType.ATTACK)
                                .build());
                        int attackBonus = (int) bonus.getFixedBonus();

                        // Roll the d20
                        int roll1 = (int) (Math.random() * 20) + 1;
                        int roll2 = (int) (Math.random() * 20) + 1;
                        int dieRoll;

                        if (advantage && !disadvantage) {
                            dieRoll = Math.max(roll1, roll2);
                        } else if (disadvantage && !advantage) {
                            dieRoll = Math.min(roll1, roll2);
                        } else {
                            dieRoll = roll1;
                        }

                        int total = dieRoll + attackBonus;
                        boolean isCrit = dieRoll == 20;
                        boolean isFumble = dieRoll == 1;

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("character_name", character.getName());
                        result.put("attack_type", attackType != null ? attackType : "MELEE");
                        result.put("die_roll", dieRoll);
                        result.put("attack_bonus", attackBonus);
                        result.put("total", total);
                        result.put("natural_20", isCrit);
                        result.put("natural_1", isFumble);

                        if (advantage || disadvantage) {
                            result.put("all_rolls", List.of(roll1, roll2));
                            result.put("advantage", advantage);
                            result.put("disadvantage", disadvantage);
                        }

                        if (targetAc != null) {
                            boolean hits = isCrit || (!isFumble && total >= targetAc);
                            result.put("target_ac", targetAc);
                            result.put("hits", hits);
                        }

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification rollSkillCheckTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "skill_type": {
                        "type": "string",
                        "description": "Skill to check (e.g., PERCEPTION, STEALTH, ACROBATICS)"
                    },
                    "dc": {
                        "type": "integer",
                        "description": "Difficulty Class (optional)"
                    }
                },
                "required": ["character_id", "skill_type"]
            }
            """;

        Tool tool = new Tool(
                "roll_skill_check",
                "Roll a skill check with character's bonuses",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        String skillTypeStr = getRequiredString(args, "skill_type");
                        Integer dc = getOptionalInt(args, "dc");

                        SkillType skillType = SkillType.valueOf(skillTypeStr.toUpperCase());

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        BonusCalculator calculator = new BonusCalculator(character);

                        // Calculate skill bonus manually since BonusQuery doesn't support skillType
                        int ranks = 0;
                        for (CharacterSkill cs : character.getCharacterSkills()) {
                            if (cs.getSkillType() == skillType) {
                                ranks = cs.getRanks();
                                break;
                            }
                        }
                        AbilityType keyAbility = skillType.getKeyAbility();
                        int abilityMod = calculator.calculateAbilityModifier(keyAbility);
                        int skillBonusValue = ranks + abilityMod;

                        int dieRoll = (int) (Math.random() * 20) + 1;
                        int total = dieRoll + skillBonusValue;

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("character_name", character.getName());
                        result.put("skill", skillType.name());
                        result.put("die_roll", dieRoll);
                        result.put("skill_bonus", skillBonusValue);
                        result.put("total", total);
                        result.put("natural_20", dieRoll == 20);
                        result.put("natural_1", dieRoll == 1);

                        if (dc != null) {
                            result.put("dc", dc);
                            result.put("success", total >= dc);
                        }

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification rollSavingThrowTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "save_type": {
                        "type": "string",
                        "enum": ["FORTITUDE", "REFLEX", "WILL"],
                        "description": "Type of saving throw"
                    },
                    "dc": {
                        "type": "integer",
                        "description": "Difficulty Class (optional)"
                    }
                },
                "required": ["character_id", "save_type"]
            }
            """;

        Tool tool = new Tool(
                "roll_saving_throw",
                "Roll a saving throw with character's bonuses",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        String saveTypeStr = getRequiredString(args, "save_type");
                        Integer dc = getOptionalInt(args, "dc");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        BonusCalculator calculator = new BonusCalculator(character);

                        UnifiedBonusType saveType;
                        switch (saveTypeStr.toUpperCase()) {
                            case "FORTITUDE":
                                saveType = UnifiedBonusType.FORTITUDE_SAVE;
                                break;
                            case "REFLEX":
                                saveType = UnifiedBonusType.REFLEX_SAVE;
                                break;
                            case "WILL":
                                saveType = UnifiedBonusType.WILL_SAVE;
                                break;
                            default:
                                return errorResult("Unknown save type: " + saveTypeStr);
                        }

                        CalculatedBonus saveBonus = calculator.calculateBonus(BonusQuery.builder()
                                .unifiedBonusType(saveType)
                                .build());

                        int dieRoll = (int) (Math.random() * 20) + 1;
                        int saveBonusValue = (int) saveBonus.getFixedBonus();
                        int total = dieRoll + saveBonusValue;

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("character_name", character.getName());
                        result.put("save_type", saveTypeStr);
                        result.put("die_roll", dieRoll);
                        result.put("save_bonus", saveBonusValue);
                        result.put("total", total);
                        result.put("natural_20", dieRoll == 20);
                        result.put("natural_1", dieRoll == 1);

                        if (dc != null) {
                            result.put("dc", dc);
                            result.put("success", total >= dc);
                        }

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification lookupChaosFatorTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "chaos_factor": {
                        "type": "integer",
                        "description": "Current chaos factor (1-9)",
                        "minimum": 1,
                        "maximum": 9
                    },
                    "odds": {
                        "type": "string",
                        "description": "Odds of yes answer (e.g., 'Likely', 'Very Likely', '50/50')"
                    }
                },
                "required": ["chaos_factor", "odds"]
            }
            """;

        Tool tool = new Tool(
                "lookup_chaos_factor",
                "Resolve a generic percentile fate-chart question with an EXPLICIT chaos factor and odds. "
                        + "Prefer the fate_check tool when a world simulation is running — it reads the "
                        + "sim's live chaos factor and can log the ruling as world canon.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Integer chaosFactor = getRequiredInt(args, "chaos_factor");
                        String odds = getRequiredString(args, "odds");

                        int roll = diceRollerService.rollDie(100);
                        FateChart.Result verdict = FateChart.resolve(odds, chaosFactor, roll);

                        Map<String, Object> resultMap = new LinkedHashMap<>();
                        resultMap.put("chaos_factor", verdict.chaosFactor());
                        resultMap.put("odds", verdict.odds().name());
                        resultMap.put("roll", verdict.roll());
                        resultMap.put("yes_target", verdict.yesTarget());
                        resultMap.put("answer", verdict.answer());
                        resultMap.put("exceptional", verdict.exceptional());
                        resultMap.put("random_event", verdict.randomEvent());

                        return successResult(resultMap, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification lookupEventMeaningTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "table": {
                        "type": "string",
                        "enum": ["ACTION", "SUBJECT"],
                        "description": "Which meaning table to use"
                    }
                },
                "required": ["table"]
            }
            """;

        Tool tool = new Tool(
                "lookup_event_meaning",
                "Lookup random event meaning from bundled neutral or caller-imported tables",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String table = getRequiredString(args, "table");

                        // Use lookupAction or lookupSubject based on table type
                        String meaning;
                        if ("ACTION".equalsIgnoreCase(table)) {
                            meaning = tableLookupService.lookupAction();
                        } else if ("SUBJECT".equalsIgnoreCase(table)) {
                            meaning = tableLookupService.lookupSubject();
                        } else {
                            // Default to general meaning table
                            meaning = tableLookupService.lookupMeaning();
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("table", table);
                        result.put("meaning", meaning);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    // Helper methods

    private int rollDice(int numDice, int dieSize) {
        int total = 0;
        for (int i = 0; i < numDice; i++) {
            total += (int) (Math.random() * dieSize) + 1;
        }
        return total;
    }
}
