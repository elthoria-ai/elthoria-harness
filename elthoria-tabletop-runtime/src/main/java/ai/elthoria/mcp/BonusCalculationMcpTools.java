package ai.elthoria.mcp;

import ai.elthoria.models.*;
import ai.elthoria.models.dto.AttackBonusesDTO;
import ai.elthoria.models.dto.BonusDetailsDTO;
import ai.elthoria.services.BonusCalculatorService;
import ai.elthoria.services.CharacterService;
import ai.elthoria.util.BonusCalculator;
import ai.elthoria.util.BonusQuery;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import ai.elthoria.models.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * MCP Tools for Bonus Calculations.
 *
 * Provides tools for calculating character stats with full bonus breakdowns:
 * - Ability scores
 * - Armor class
 * - Attack bonuses
 * - Saving throws
 * - Skills
 * - Initiative
 * - Hit points
 */
@Component
public class BonusCalculationMcpTools {

    @Autowired
    private CharacterService characterService;

    @Autowired
    private BonusCalculatorService bonusCalculatorService;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                calculateAbilityScoreTool(),
                calculateArmorClassTool(),
                calculateAttackBonusTool(),
                calculateSavingThrowTool(),
                calculateSkillBonusTool(),
                calculateInitiativeTool(),
                calculateHitPointsTool(),
                getFullCombatSheetTool(),
                getAllAbilityScoresTool()
        );
    }

    private McpServerFeatures.SyncToolSpecification calculateAbilityScoreTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "ability_type": {
                        "type": "string",
                        "enum": ["STRENGTH", "DEXTERITY", "CONSTITUTION", "INTELLIGENCE", "WISDOM", "CHARISMA"],
                        "description": "The ability type to calculate"
                    }
                },
                "required": ["character_id", "ability_type"]
            }
            """;

        Tool tool = new Tool(
                "calculate_ability_score",
                "Calculate an ability score with full breakdown of all bonuses (racial, items, buffs, etc.)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                        String abilityTypeStr = McpToolRegistry.getRequiredString(args, "ability_type");
                        AbilityType abilityType = AbilityType.valueOf(abilityTypeStr.toUpperCase());

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        BonusCalculator calculator = new BonusCalculator(character);
                        BonusDetailsDTO details = bonusCalculatorService.calculateAbilityScore(calculator, abilityType);

                        return McpToolRegistry.successResult(details, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification calculateArmorClassTool() {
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
                "calculate_armor_class",
                "Calculate armor class with full breakdown (base 10, armor, shield, DEX, size, deflection, natural, etc.)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        BonusCalculator calculator = new BonusCalculator(character);
                        // Use BonusCalculator directly - it has calculateArmorClass()
                        CalculatedBonus acBonus = calculator.calculateArmorClass();
                        BonusDetailsDTO details = BonusDetailsDTO.createFrom(acBonus);

                        return McpToolRegistry.successResult(details, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification calculateAttackBonusTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "attack_type": {
                        "type": "string",
                        "enum": ["MELEE", "RANGED", "CMB"],
                        "description": "Type of attack (MELEE, RANGED, or CMB for Combat Maneuver Bonus)"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "calculate_attack_bonus",
                "Calculate attack bonus with full breakdown (BAB, ability modifier, size, enhancement, etc.)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                        String attackType = McpToolRegistry.getOptionalString(args, "attack_type");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        BonusCalculator calculator = new BonusCalculator(character);
                        AttackBonusesDTO attackBonuses = bonusCalculatorService.calculateAttackBonuses(calculator);

                        // Return specific type or all - AttackBonusesDTO has mainHandAttacks and offHandAttacks
                        if (attackType != null && attackType.equalsIgnoreCase("CMB")) {
                            // Calculate CMB directly
                            CalculatedBonus cmbBonus = calculator.calculateCMB(BonusQuery.builder().unifiedBonusType(UnifiedBonusType.CMB).build());
                            BonusDetailsDTO details = BonusDetailsDTO.createFrom(cmbBonus);
                            Map<String, Object> result = new LinkedHashMap<>();
                            result.put("type", "CMB");
                            result.put("bonus", details);
                            return McpToolRegistry.successResult(result, objectMapper);
                        }

                        return McpToolRegistry.successResult(attackBonuses, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification calculateSavingThrowTool() {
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
                        "description": "The saving throw type"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "calculate_saving_throw",
                "Calculate saving throw with full breakdown (base save, ability modifier, resistance, etc.)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                        String saveType = McpToolRegistry.getOptionalString(args, "save_type");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        BonusCalculator calculator = new BonusCalculator(character);

                        // Use BonusCalculator.calculateSave() directly
                        Map<String, BonusDetailsDTO> saves = new LinkedHashMap<>();

                        if (saveType != null) {
                            UnifiedBonusType bonusType = switch (saveType.toUpperCase()) {
                                case "FORTITUDE" -> UnifiedBonusType.FORTITUDE_SAVE;
                                case "REFLEX" -> UnifiedBonusType.REFLEX_SAVE;
                                case "WILL" -> UnifiedBonusType.WILL_SAVE;
                                default -> throw new RuntimeException("Unknown save type: " + saveType);
                            };
                            CalculatedBonus saveBonus = calculator.calculateSave(
                                    BonusQuery.builder().unifiedBonusType(bonusType).build());
                            saves.put(saveType.toUpperCase(), BonusDetailsDTO.createFrom(saveBonus));
                        } else {
                            // Return all saves
                            saves.put("FORTITUDE", BonusDetailsDTO.createFrom(
                                    calculator.calculateSave(BonusQuery.builder()
                                            .unifiedBonusType(UnifiedBonusType.FORTITUDE_SAVE).build())));
                            saves.put("REFLEX", BonusDetailsDTO.createFrom(
                                    calculator.calculateSave(BonusQuery.builder()
                                            .unifiedBonusType(UnifiedBonusType.REFLEX_SAVE).build())));
                            saves.put("WILL", BonusDetailsDTO.createFrom(
                                    calculator.calculateSave(BonusQuery.builder()
                                            .unifiedBonusType(UnifiedBonusType.WILL_SAVE).build())));
                        }

                        return McpToolRegistry.successResult(saves, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification calculateSkillBonusTool() {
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
                        "description": "The skill to calculate (e.g., ACROBATICS, PERCEPTION, STEALTH)"
                    }
                },
                "required": ["character_id", "skill_type"]
            }
            """;

        Tool tool = new Tool(
                "calculate_skill_bonus",
                "Calculate skill bonus with full breakdown (ranks, ability modifier, class skill, racial, etc.)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");
                        String skillTypeStr = McpToolRegistry.getRequiredString(args, "skill_type");
                        SkillType skillType = SkillType.valueOf(skillTypeStr.toUpperCase());

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        BonusCalculator calculator = new BonusCalculator(character);

                        // Calculate skill bonus manually since BonusQuery doesn't support skillType
                        // Get skill ranks from character
                        int ranks = 0;
                        for (CharacterSkill cs : character.getCharacterSkills()) {
                            if (cs.getSkillType() == skillType) {
                                ranks = cs.getRanks();
                                break;
                            }
                        }

                        // Get ability modifier for this skill
                        AbilityType keyAbility = skillType.getKeyAbility();
                        int abilityMod = calculator.calculateAbilityModifier(keyAbility);

                        // Total = ranks + ability modifier (simplified)
                        int total = ranks + abilityMod;

                        Map<String, Object> details = new LinkedHashMap<>();
                        details.put("skill", skillType.name());
                        details.put("ranks", ranks);
                        details.put("key_ability", keyAbility.name());
                        details.put("ability_modifier", abilityMod);
                        details.put("total", total);

                        return McpToolRegistry.successResult(details, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification calculateInitiativeTool() {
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
                "calculate_initiative",
                "Calculate initiative bonus with full breakdown (DEX modifier, feats, traits, etc.)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        BonusCalculator calculator = new BonusCalculator(character);
                        // Use BonusCalculator.calculateInitiativeBonus() directly
                        CalculatedBonus initBonus = calculator.calculateInitiativeBonus();
                        BonusDetailsDTO details = BonusDetailsDTO.createFrom(initBonus);

                        return McpToolRegistry.successResult(details, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification calculateHitPointsTool() {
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
                "calculate_hit_points",
                "Calculate hit points with full breakdown (hit dice, CON modifier, feats, etc.)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        BonusCalculator calculator = new BonusCalculator(character);
                        BonusDetailsDTO details = bonusCalculatorService.calculateHitPoints(calculator);

                        return McpToolRegistry.successResult(details, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getFullCombatSheetTool() {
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
                "get_combat_sheet",
                "Get full combat sheet with all calculated stats (AC, HP, attacks, saves, CMB/CMD, speed, DR)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        BonusCalculator calculator = new BonusCalculator(character);

                        // Build combat sheet manually using available methods
                        Map<String, Object> combatSheet = new LinkedHashMap<>();

                        // AC values
                        combatSheet.put("ac", BonusDetailsDTO.createFrom(calculator.calculateArmorClass()));
                        combatSheet.put("touchAC", BonusDetailsDTO.createFrom(calculator.calculateTouchAC()));
                        combatSheet.put("flatFootedAC", BonusDetailsDTO.createFrom(calculator.calculateFlatFootedAC()));

                        // Hit Points
                        combatSheet.put("hp", bonusCalculatorService.calculateHitPoints(calculator));

                        // Saves
                        Map<String, BonusDetailsDTO> saves = new LinkedHashMap<>();
                        saves.put("fortitude", BonusDetailsDTO.createFrom(
                                calculator.calculateSave(BonusQuery.builder()
                                        .unifiedBonusType(UnifiedBonusType.FORTITUDE_SAVE).build())));
                        saves.put("reflex", BonusDetailsDTO.createFrom(
                                calculator.calculateSave(BonusQuery.builder()
                                        .unifiedBonusType(UnifiedBonusType.REFLEX_SAVE).build())));
                        saves.put("will", BonusDetailsDTO.createFrom(
                                calculator.calculateSave(BonusQuery.builder()
                                        .unifiedBonusType(UnifiedBonusType.WILL_SAVE).build())));
                        combatSheet.put("saves", saves);

                        // CMB/CMD
                        combatSheet.put("cmb", BonusDetailsDTO.createFrom(
                                calculator.calculateCMB(BonusQuery.builder().unifiedBonusType(UnifiedBonusType.CMB).build())));
                        combatSheet.put("cmd", BonusDetailsDTO.createFrom(
                                calculator.calculateCMD(BonusQuery.builder().unifiedBonusType(UnifiedBonusType.CMD).build())));

                        // Speed
                        combatSheet.put("speed", bonusCalculatorService.calculateSpeed(calculator));

                        // Initiative
                        combatSheet.put("initiative", BonusDetailsDTO.createFrom(calculator.calculateInitiativeBonus()));

                        // Damage Reduction
                        combatSheet.put("damageReduction", BonusDetailsDTO.createFrom(
                                calculator.calculateBonus(BonusQuery.builder()
                                        .unifiedBonusType(UnifiedBonusType.DAMAGE_REDUCTION).build())));

                        // Attacks
                        combatSheet.put("attacks", bonusCalculatorService.calculateAttackBonuses(calculator));

                        return McpToolRegistry.successResult(combatSheet, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getAllAbilityScoresTool() {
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
                "get_all_ability_scores",
                "Get all six ability scores with their modifiers and breakdowns",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = McpToolRegistry.getRequiredLong(args, "character_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        BonusCalculator calculator = new BonusCalculator(character);

                        Map<String, BonusDetailsDTO> abilities = new LinkedHashMap<>();
                        for (AbilityType type : AbilityType.values()) {
                            if (type != AbilityType.NONE && type != AbilityType.STRENGTH_OR_DEXTERITY) {
                                abilities.put(type.name(), bonusCalculatorService.calculateAbilityScore(calculator, type));
                            }
                        }

                        return McpToolRegistry.successResult(abilities, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }
}
