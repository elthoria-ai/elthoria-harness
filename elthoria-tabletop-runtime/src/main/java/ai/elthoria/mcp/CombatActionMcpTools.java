package ai.elthoria.mcp;

import ai.elthoria.models.*;
import ai.elthoria.models.dto.*;
import ai.elthoria.models.items.Weapon;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.ResourcePoolRepository;
import ai.elthoria.repositories.SpellBookRepository;
import ai.elthoria.repositories.SpellRepository;
import ai.elthoria.services.*;
import ai.elthoria.rules.CombatTacticalDecisionService;
import ai.elthoria.util.BonusCalculator;
import ai.elthoria.util.BonusQuery;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import ai.elthoria.models.*;
import ai.elthoria.models.dto.*;
import ai.elthoria.repositories.*;
import ai.elthoria.services.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

import static ai.elthoria.mcp.McpToolRegistry.*;

/**
 * MCP Tools for Combat Actions.
 *
 * Provides tools for:
 * - Rolling attacks with weapons (including damage)
 * - Casting spells (using prepared spells and spell slots)
 * - Using and managing resource pools (ki points, rage rounds, etc.)
 * - Creating and managing resource pool definitions
 */
@Component
public class CombatActionMcpTools {

    @Autowired
    private CharacterService characterService;

    @Autowired
    private ItemService itemService;

    @Autowired
    private SpellService spellService;

    @Autowired
    private PreparedSpellService preparedSpellService;

    @Autowired
    private SpellSlotUsageService spellSlotUsageService;

    @Autowired
    private ResourcePoolService resourcePoolService;

    @Autowired
    private ResourcePoolUsageService resourcePoolUsageService;

    @Autowired
    private SpellBookRepository spellBookRepository;

    @Autowired
    private CharacterRepository characterRepository;

    @Autowired
    private SpellRepository spellRepository;

    @Autowired
    private ResourcePoolRepository resourcePoolRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CombatTacticalDecisionService combatTacticalDecisionService;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                // Attack rolling tools
                rollWeaponAttackTool(),
                rollDamageTool(),
                getAttackBonusBreakdownTool(),
                recommendCombatActionTool(),

                // Spell casting tools
                castSpellTool(),
                useSpellSlotTool(),
                getSpellSlotsRemainingTool(),
                resetSpellSlotsTool(),

                // Resource pool usage tools
                useResourceTool(),
                restoreResourceTool(),
                getResourceStatusTool(),
                getAllResourceStatusTool(),
                resetResourceTool(),
                resetAllResourcesTool(),

                // Resource pool management tools
                listResourcePoolsTool(),
                getResourcePoolTool(),
                createResourcePoolTool(),
                updateResourcePoolTool(),
                deleteResourcePoolTool()
        );
    }

    // ==================== ATTACK ROLLING TOOLS ====================

    private McpServerFeatures.SyncToolSpecification recommendCombatActionTool() {
        String schema = """
            {
              "type": "object",
              "properties": {
                "candidates": {
                  "type": "array",
                  "minItems": 1,
                  "description": "Legal tactical actions with normalized scores in [0,1]",
                  "items": {
                    "type": "object",
                    "properties": {
                      "id": {"type": "string"},
                      "label": {"type": "string"},
                      "expectedDamage": {"type": "number"},
                      "controlValue": {"type": "number"},
                      "successProbability": {"type": "number"},
                      "exposureRisk": {"type": "number"},
                      "resourceCost": {"type": "number"},
                      "targetThreat": {"type": "number"},
                      "allyProtection": {"type": "number"},
                      "evidenceConfidence": {"type": "number"}
                    },
                    "required": ["id", "expectedDamage", "controlValue", "successProbability",
                      "exposureRisk", "resourceCost", "targetThreat", "allyProtection",
                      "evidenceConfidence"]
                  }
                },
                "context": {
                  "type": "object",
                  "properties": {
                    "aggression": {"type": "number"},
                    "protectiveness": {"type": "number"},
                    "riskTolerance": {"type": "number"},
                    "resourceAbundance": {"type": "number"}
                  }
                }
              },
              "required": ["candidates"]
            }
            """;
        Tool tool = new Tool(
                "recommend_combat_action",
                "Rank legal combat actions with explainable DF-QuAD tactical reasoning",
                schema
        );
        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        List<CombatTacticalDecisionService.TacticalCandidate> candidates =
                                objectMapper.convertValue(args.get("candidates"), new TypeReference<>() {});
                        CombatTacticalDecisionService.TacticalContext context = args.get("context") == null
                                ? CombatTacticalDecisionService.TacticalContext.neutral()
                                : objectMapper.convertValue(args.get("context"),
                                        CombatTacticalDecisionService.TacticalContext.class);
                        return successResult(combatTacticalDecisionService.recommend(candidates, context),
                                objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification rollWeaponAttackTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID making the attack"
                    },
                    "weapon_id": {
                        "type": "integer",
                        "description": "Weapon ID to attack with"
                    },
                    "target_ac": {
                        "type": "integer",
                        "description": "Target's armor class (optional, for hit determination)"
                    },
                    "additional_bonus": {
                        "type": "integer",
                        "description": "Additional attack bonus (e.g., from flanking, charging)"
                    },
                    "off_hand": {
                        "type": "boolean",
                        "description": "Is this an off-hand attack?"
                    },
                    "power_attack": {
                        "type": "boolean",
                        "description": "Using Power Attack feat (if available)"
                    },
                    "roll_damage": {
                        "type": "boolean",
                        "description": "Also roll damage if attack hits (default: true)"
                    }
                },
                "required": ["character_id", "weapon_id"]
            }
            """;

        Tool tool = new Tool(
                "roll_weapon_attack",
                "Roll an attack with a specific weapon, including all bonuses",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long weaponId = getRequiredLong(args, "weapon_id");
                        Integer targetAc = getOptionalInt(args, "target_ac");
                        Integer additionalBonus = getOptionalInt(args, "additional_bonus");
                        boolean offHand = getBoolean(args, "off_hand", false);
                        boolean powerAttack = getBoolean(args, "power_attack", false);
                        boolean rollDamage = getBoolean(args, "roll_damage", true);

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        Weapon weapon = (Weapon) itemService.getItem(weaponId);
                        if (weapon == null) {
                            return errorResult("Weapon not found: " + weaponId);
                        }

                        BonusCalculator calculator = new BonusCalculator(character);

                        // Calculate attack bonus
                        CalculatedBonus attackBonus = calculator.calculateBonus(BonusQuery.builder()
                                .unifiedBonusType(UnifiedBonusType.ATTACK)
                                .build());
                        int totalAttackBonus = (int) attackBonus.getFixedBonus();

                        // Add weapon's attack bonus
                        totalAttackBonus += weapon.getAttackBonus();

                        // Add ability modifier (DEX for ranged/finesse, STR otherwise)
                        if (weapon.usesDexterityForAttack()) {
                            totalAttackBonus += calculator.calculateAbilityModifier(AbilityType.DEXTERITY);
                        } else {
                            totalAttackBonus += calculator.calculateAbilityModifier(AbilityType.STRENGTH);
                        }

                        // Apply off-hand penalty
                        if (offHand) {
                            totalAttackBonus -= weapon.isLight() ? 2 : 4;
                        }

                        // Apply power attack penalty
                        int powerAttackBonus = 0;
                        if (powerAttack) {
                            int bab = (int) calculator.calculateBonus(BonusQuery.builder()
                                    .unifiedBonusType(UnifiedBonusType.BASE_ATTACK_BONUS)
                                    .build()).getFixedBonus();
                            int powerAttackPenalty = 1 + (bab / 4);
                            totalAttackBonus -= powerAttackPenalty;
                            powerAttackBonus = powerAttackPenalty * 2;
                        }

                        // Apply additional bonus
                        if (additionalBonus != null) {
                            totalAttackBonus += additionalBonus;
                        }

                        // Roll the d20
                        int dieRoll = (int) (Math.random() * 20) + 1;
                        int total = dieRoll + totalAttackBonus;
                        boolean isCritThreat = dieRoll >= weapon.getCriticalRange();
                        boolean isFumble = dieRoll == 1;

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("character_name", character.getName());
                        result.put("weapon_id", weaponId);
                        result.put("weapon_name", weapon.getName());
                        result.put("die_roll", dieRoll);
                        result.put("attack_bonus", totalAttackBonus);
                        result.put("total", total);
                        result.put("critical_threat", isCritThreat);
                        result.put("fumble", isFumble);

                        if (targetAc != null) {
                            boolean hits = isCritThreat || (!isFumble && total >= targetAc);
                            result.put("target_ac", targetAc);
                            result.put("hits", hits);

                            // Roll damage if hit and requested
                            if (hits && rollDamage) {
                                Map<String, Object> damageResult = rollDamageInternal(
                                        character, weapon, calculator, isCritThreat, powerAttackBonus, offHand);
                                result.put("damage", damageResult);
                            }
                        }

                        // Critical confirmation roll if critical threat
                        if (isCritThreat && targetAc != null) {
                            int confirmRoll = (int) (Math.random() * 20) + 1;
                            int confirmTotal = confirmRoll + totalAttackBonus;
                            boolean confirmed = confirmTotal >= targetAc;
                            result.put("critical_confirm_roll", confirmRoll);
                            result.put("critical_confirm_total", confirmTotal);
                            result.put("critical_confirmed", confirmed);

                            if (confirmed && rollDamage) {
                                // Recalculate damage with critical multiplier
                                Map<String, Object> critDamage = rollDamageInternal(
                                        character, weapon, calculator, true, powerAttackBonus, offHand);
                                result.put("critical_damage", critDamage);
                            }
                        }

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private Map<String, Object> rollDamageInternal(RPGCharacter character, Weapon weapon,
                                                    BonusCalculator calculator, boolean isCritical,
                                                    int powerAttackBonus, boolean offHand) {
        // Roll weapon damage dice
        int baseDamage = weapon.getDamageDice() != null ? weapon.getDamageDice().roll() : 0;

        // Calculate damage bonus
        CalculatedBonus damageBonus = calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.DAMAGE_BONUS)
                .build());
        int totalDamageBonus = (int) damageBonus.getFixedBonus();

        // Add strength modifier (1.5x for two-handed, 0.5x for off-hand)
        int strMod = calculator.calculateAbilityModifier(AbilityType.STRENGTH);
        if (weapon.isTwoHanded()) {
            totalDamageBonus += (int) (strMod * 1.5);
        } else if (offHand) {
            totalDamageBonus += strMod / 2;
        } else {
            totalDamageBonus += strMod;
        }

        // Add power attack bonus
        totalDamageBonus += powerAttackBonus;

        int totalDamage = baseDamage + totalDamageBonus;

        // Apply critical multiplier
        if (isCritical) {
            totalDamage = baseDamage * weapon.getCriticalMultiplier() + totalDamageBonus;
        }

        // Minimum 1 damage
        totalDamage = Math.max(1, totalDamage);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dice_roll", baseDamage);
        result.put("damage_bonus", totalDamageBonus);
        result.put("total", totalDamage);
        result.put("damage_type", weapon.getDamageType() != null ? weapon.getDamageType().name() : "UNTYPED");
        if (isCritical) {
            result.put("critical_multiplier", weapon.getCriticalMultiplier());
        }

        return result;
    }

    private McpServerFeatures.SyncToolSpecification rollDamageTool() {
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
                        "description": "Weapon ID"
                    },
                    "is_critical": {
                        "type": "boolean",
                        "description": "Is this a critical hit?"
                    },
                    "additional_damage": {
                        "type": "integer",
                        "description": "Additional damage (e.g., from sneak attack)"
                    }
                },
                "required": ["character_id", "weapon_id"]
            }
            """;

        Tool tool = new Tool(
                "roll_damage",
                "Roll damage for a weapon attack",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long weaponId = getRequiredLong(args, "weapon_id");
                        boolean isCritical = getBoolean(args, "is_critical", false);
                        Integer additionalDamage = getOptionalInt(args, "additional_damage");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        Weapon weapon = (Weapon) itemService.getItem(weaponId);
                        if (weapon == null) {
                            return errorResult("Weapon not found: " + weaponId);
                        }

                        BonusCalculator calculator = new BonusCalculator(character);
                        Map<String, Object> damageResult = rollDamageInternal(
                                character, weapon, calculator, isCritical, 0, false);

                        if (additionalDamage != null && additionalDamage > 0) {
                            int total = (int) damageResult.get("total") + additionalDamage;
                            damageResult.put("additional_damage", additionalDamage);
                            damageResult.put("total", total);
                        }

                        damageResult.put("character_id", characterId);
                        damageResult.put("character_name", character.getName());
                        damageResult.put("weapon_name", weapon.getName());

                        return successResult(damageResult, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getAttackBonusBreakdownTool() {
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
                        "description": "Weapon ID (optional, for weapon-specific bonuses)"
                    }
                },
                "required": ["character_id"]
            }
            """;

        Tool tool = new Tool(
                "get_attack_bonus_breakdown",
                "Get detailed breakdown of attack bonuses by source",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long weaponId = getOptionalLong(args, "weapon_id");

                        RPGCharacter character = characterService.getCharacterById(characterId)
                                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

                        BonusCalculator calculator = new BonusCalculator(character);

                        CalculatedBonus attackBonus = calculator.calculateBonus(BonusQuery.builder()
                                .unifiedBonusType(UnifiedBonusType.ATTACK)
                                .build());

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("character_name", character.getName());
                        result.put("base_attack_bonus", attackBonus.getFixedBonus());

                        int strMod = calculator.calculateAbilityModifier(AbilityType.STRENGTH);
                        int dexMod = calculator.calculateAbilityModifier(AbilityType.DEXTERITY);
                        result.put("strength_modifier", strMod);
                        result.put("dexterity_modifier", dexMod);

                        if (weaponId != null) {
                            Weapon weapon = (Weapon) itemService.getItem(weaponId);
                            if (weapon != null) {
                                result.put("weapon_name", weapon.getName());
                                result.put("weapon_attack_bonus", weapon.getAttackBonus());
                                result.put("uses_dexterity", weapon.usesDexterityForAttack());
                                result.put("is_light", weapon.isLight());
                                result.put("critical_range", weapon.getCriticalRange());
                                result.put("critical_multiplier", weapon.getCriticalMultiplier());

                                int totalMelee = (int) attackBonus.getFixedBonus() + strMod + weapon.getAttackBonus();
                                int totalRanged = (int) attackBonus.getFixedBonus() + dexMod + weapon.getAttackBonus();
                                result.put("total_melee_attack", totalMelee);
                                result.put("total_ranged_attack", totalRanged);
                            }
                        }

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== SPELL CASTING TOOLS ====================

    private McpServerFeatures.SyncToolSpecification castSpellTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID casting the spell"
                    },
                    "spell_id": {
                        "type": "integer",
                        "description": "Spell ID to cast"
                    },
                    "spellbook_id": {
                        "type": "integer",
                        "description": "Spellbook ID"
                    },
                    "spell_level": {
                        "type": "integer",
                        "description": "Spell level to cast at (for heightened casting)"
                    },
                    "use_slot": {
                        "type": "boolean",
                        "description": "Whether to consume a spell slot (default: true)"
                    }
                },
                "required": ["character_id", "spell_id", "spellbook_id"]
            }
            """;

        Tool tool = new Tool(
                "cast_spell",
                "Cast a spell, consuming a spell slot or prepared spell copy",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long spellId = getRequiredLong(args, "spell_id");
                        Long spellBookId = getRequiredLong(args, "spellbook_id");
                        Integer spellLevel = getOptionalInt(args, "spell_level");
                        boolean useSlot = getBoolean(args, "use_slot", true);

                        Spell spell = spellRepository.findById(spellId)
                                .orElseThrow(() -> new RuntimeException("Spell not found: " + spellId));

                        int castLevel = spellLevel != null ? spellLevel : spell.getLevel();

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("spell_id", spellId);
                        result.put("spell_name", spell.getName());
                        result.put("spell_level", castLevel);
                        result.put("school", spell.getSchool() != null ? spell.getSchool().name() : null);
                        result.put("casting_time", spell.getCastingTime());
                        result.put("range", spell.getRange());
                        result.put("duration", spell.getDuration());

                        if (useSlot) {
                            // Try to use prepared spell first
                            List<PreparedSpellDTO> preparedSpells = preparedSpellService
                                    .getPreparedSpells(characterId, spellBookId);

                            PreparedSpellDTO preparedSpell = preparedSpells.stream()
                                    .filter(ps -> ps.getSpell().getId() == spellId &&
                                            ps.getUsedCopies() < ps.getCopies())
                                    .findFirst()
                                    .orElse(null);

                            if (preparedSpell != null) {
                                preparedSpellService.useSpell(preparedSpell.getId());
                                result.put("slot_consumed", true);
                                result.put("prepared_copies_remaining",
                                        preparedSpell.getCopies() - preparedSpell.getUsedCopies() - 1);
                            } else {
                                // Use spell slot directly
                                SpellSlotUsageDTO usage = spellSlotUsageService.getUsage(characterId, spellBookId);
                                Map<Integer, Integer> usedSlots = usage.getUsedSlots() != null ?
                                        new HashMap<>(usage.getUsedSlots()) : new HashMap<>();
                                int currentlyUsed = usedSlots.getOrDefault(castLevel, 0);
                                usedSlots.put(castLevel, currentlyUsed + 1);
                                usage.setUsedSlots(usedSlots);
                                spellSlotUsageService.saveUsage(usage);
                                result.put("slot_consumed", true);
                                result.put("slots_used_at_level", currentlyUsed + 1);
                            }
                        } else {
                            result.put("slot_consumed", false);
                        }

                        result.put("cast", true);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification useSpellSlotTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "spellbook_id": {
                        "type": "integer",
                        "description": "Spellbook ID"
                    },
                    "spell_level": {
                        "type": "integer",
                        "description": "Spell level to consume"
                    }
                },
                "required": ["character_id", "spellbook_id", "spell_level"]
            }
            """;

        Tool tool = new Tool(
                "use_spell_slot",
                "Consume a spell slot without casting a specific spell",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long spellBookId = getRequiredLong(args, "spellbook_id");
                        Integer spellLevel = getRequiredInt(args, "spell_level");

                        SpellSlotUsageDTO usage = spellSlotUsageService.getUsage(characterId, spellBookId);
                        Map<Integer, Integer> usedSlots = usage.getUsedSlots() != null ?
                                new HashMap<>(usage.getUsedSlots()) : new HashMap<>();
                        int currentlyUsed = usedSlots.getOrDefault(spellLevel, 0);
                        usedSlots.put(spellLevel, currentlyUsed + 1);
                        usage.setUsedSlots(usedSlots);
                        spellSlotUsageService.saveUsage(usage);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("spellbook_id", spellBookId);
                        result.put("spell_level", spellLevel);
                        result.put("slots_used", currentlyUsed + 1);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getSpellSlotsRemainingTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "spellbook_id": {
                        "type": "integer",
                        "description": "Spellbook ID"
                    }
                },
                "required": ["character_id", "spellbook_id"]
            }
            """;

        Tool tool = new Tool(
                "get_spell_slots_remaining",
                "Get remaining spell slots by level",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long spellBookId = getRequiredLong(args, "spellbook_id");

                        SpellSlotUsageDTO usage = spellSlotUsageService.getUsage(characterId, spellBookId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("spellbook_id", spellBookId);
                        result.put("used_slots", usage.getUsedSlots() != null ? usage.getUsedSlots() : new HashMap<>());

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification resetSpellSlotsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "spellbook_id": {
                        "type": "integer",
                        "description": "Spellbook ID"
                    },
                    "reset_prepared": {
                        "type": "boolean",
                        "description": "Also reset prepared spell usage (default: true)"
                    }
                },
                "required": ["character_id", "spellbook_id"]
            }
            """;

        Tool tool = new Tool(
                "reset_spell_slots",
                "Reset spell slots to full (e.g., after rest)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long spellBookId = getRequiredLong(args, "spellbook_id");
                        boolean resetPrepared = getBoolean(args, "reset_prepared", true);

                        spellSlotUsageService.resetUsage(characterId, spellBookId);

                        if (resetPrepared) {
                            preparedSpellService.resetSpellUsage(characterId, spellBookId);
                        }

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("spellbook_id", spellBookId);
                        result.put("slots_reset", true);
                        result.put("prepared_usage_reset", resetPrepared);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== RESOURCE POOL USAGE TOOLS ====================

    private McpServerFeatures.SyncToolSpecification useResourceTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "resource_pool_id": {
                        "type": "integer",
                        "description": "Resource pool ID"
                    },
                    "amount": {
                        "type": "integer",
                        "description": "Amount to spend"
                    },
                    "character_level": {
                        "type": "integer",
                        "description": "Character level (for level-based resources)"
                    }
                },
                "required": ["character_id", "resource_pool_id", "amount"]
            }
            """;

        Tool tool = new Tool(
                "use_resource",
                "Spend points from a resource pool (e.g., ki points, rage rounds)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long resourcePoolId = getRequiredLong(args, "resource_pool_id");
                        Integer amount = getRequiredInt(args, "amount");
                        Integer characterLevel = getOptionalInt(args, "character_level");

                        ResourcePoolUsageDTO usage = resourcePoolUsageService.getUsage(characterId, resourcePoolId);
                        Map<Integer, Integer> usedPoints = usage.getUsedPoints() != null ?
                                new HashMap<>(usage.getUsedPoints()) : new HashMap<>();

                        int level = characterLevel != null ? characterLevel : 1;
                        int currentlyUsed = usedPoints.getOrDefault(level, 0);
                        usedPoints.put(level, currentlyUsed + amount);
                        usage.setUsedPoints(usedPoints);

                        resourcePoolUsageService.saveUsage(usage);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("resource_pool_id", resourcePoolId);
                        result.put("resource_name", usage.getResourcePool() != null ?
                                usage.getResourcePool().getName() : "Unknown");
                        result.put("amount_spent", amount);
                        result.put("total_spent", currentlyUsed + amount);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification restoreResourceTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "resource_pool_id": {
                        "type": "integer",
                        "description": "Resource pool ID"
                    },
                    "amount": {
                        "type": "integer",
                        "description": "Amount to restore"
                    },
                    "character_level": {
                        "type": "integer",
                        "description": "Character level (for level-based resources)"
                    }
                },
                "required": ["character_id", "resource_pool_id", "amount"]
            }
            """;

        Tool tool = new Tool(
                "restore_resource",
                "Restore points to a resource pool",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long resourcePoolId = getRequiredLong(args, "resource_pool_id");
                        Integer amount = getRequiredInt(args, "amount");
                        Integer characterLevel = getOptionalInt(args, "character_level");

                        ResourcePoolUsageDTO usage = resourcePoolUsageService.getUsage(characterId, resourcePoolId);
                        Map<Integer, Integer> usedPoints = usage.getUsedPoints() != null ?
                                new HashMap<>(usage.getUsedPoints()) : new HashMap<>();

                        int level = characterLevel != null ? characterLevel : 1;
                        int currentlyUsed = usedPoints.getOrDefault(level, 0);
                        int newUsed = Math.max(0, currentlyUsed - amount);
                        usedPoints.put(level, newUsed);
                        usage.setUsedPoints(usedPoints);

                        resourcePoolUsageService.saveUsage(usage);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("resource_pool_id", resourcePoolId);
                        result.put("resource_name", usage.getResourcePool() != null ?
                                usage.getResourcePool().getName() : "Unknown");
                        result.put("amount_restored", amount);
                        result.put("total_spent", newUsed);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getResourceStatusTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "resource_pool_id": {
                        "type": "integer",
                        "description": "Resource pool ID"
                    }
                },
                "required": ["character_id", "resource_pool_id"]
            }
            """;

        Tool tool = new Tool(
                "get_resource_status",
                "Get current status of a resource pool for a character",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long resourcePoolId = getRequiredLong(args, "resource_pool_id");

                        ResourcePoolUsageDTO usage = resourcePoolUsageService.getUsage(characterId, resourcePoolId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("resource_pool_id", resourcePoolId);

                        if (usage.getResourcePool() != null) {
                            result.put("resource_name", usage.getResourcePool().getName());
                            result.put("description", usage.getResourcePool().getDescription());
                        }

                        result.put("used_points", usage.getUsedPoints() != null ? usage.getUsedPoints() : new HashMap<>());

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getAllResourceStatusTool() {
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
                "get_all_resource_status",
                "Get status of all resource pools for a character",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");

                        List<ResourcePoolUsageDTO> usages = resourcePoolUsageService
                                .getUsagesByCharacterId(characterId);

                        List<Map<String, Object>> resourceList = usages.stream()
                                .map(usage -> {
                                    Map<String, Object> resourceInfo = new LinkedHashMap<>();
                                    resourceInfo.put("resource_pool_id", usage.getResourcePool() != null ?
                                            usage.getResourcePool().getId() : null);
                                    resourceInfo.put("resource_name", usage.getResourcePool() != null ?
                                            usage.getResourcePool().getName() : "Unknown");
                                    resourceInfo.put("used_points", usage.getUsedPoints());
                                    return resourceInfo;
                                })
                                .collect(Collectors.toList());

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("resources", resourceList);
                        result.put("count", resourceList.size());

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification resetResourceTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID"
                    },
                    "resource_pool_id": {
                        "type": "integer",
                        "description": "Resource pool ID"
                    }
                },
                "required": ["character_id", "resource_pool_id"]
            }
            """;

        Tool tool = new Tool(
                "reset_resource",
                "Reset a resource pool to full (e.g., after rest)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");
                        Long resourcePoolId = getRequiredLong(args, "resource_pool_id");

                        resourcePoolUsageService.resetUsage(characterId, resourcePoolId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("resource_pool_id", resourcePoolId);
                        result.put("reset", true);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification resetAllResourcesTool() {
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
                "reset_all_resources",
                "Reset all resource pools for a character to full",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long characterId = getRequiredLong(args, "character_id");

                        List<ResourcePoolUsageDTO> resetUsages = resourcePoolUsageService
                                .resetAllUsagesByCharacterId(characterId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("character_id", characterId);
                        result.put("resources_reset", resetUsages.size());
                        result.put("reset", true);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    // ==================== RESOURCE POOL MANAGEMENT TOOLS ====================

    private McpServerFeatures.SyncToolSpecification listResourcePoolsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "rpg_class_id": {
                        "type": "integer",
                        "description": "Filter by RPG class ID (optional)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "list_resource_pools",
                "List all available resource pools",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long rpgClassId = getOptionalLong(args, "rpg_class_id");

                        List<ResourcePoolDTO> pools;
                        if (rpgClassId != null) {
                            pools = resourcePoolService.getResourcePoolsByRpgClassId(rpgClassId);
                        } else {
                            pools = resourcePoolService.getAllResourcePools();
                        }

                        List<Map<String, Object>> poolList = pools.stream()
                                .map(pool -> {
                                    Map<String, Object> info = new LinkedHashMap<>();
                                    info.put("id", pool.getId());
                                    info.put("name", pool.getName());
                                    info.put("description", pool.getDescription());
                                    info.put("icon", pool.getIcon());
                                    info.put("has_levels", pool.isHasLevels());
                                    if (pool.getRpgClass() != null) {
                                        info.put("class_name", pool.getRpgClass().getName());
                                    }
                                    return info;
                                })
                                .collect(Collectors.toList());

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("resource_pools", poolList);
                        result.put("count", poolList.size());

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification getResourcePoolTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "resource_pool_id": {
                        "type": "integer",
                        "description": "Resource pool ID"
                    }
                },
                "required": ["resource_pool_id"]
            }
            """;

        Tool tool = new Tool(
                "get_resource_pool",
                "Get detailed information about a resource pool including level progression",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long resourcePoolId = getRequiredLong(args, "resource_pool_id");

                        ResourcePoolDTO pool = resourcePoolService.getResourcePoolById(resourcePoolId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("id", pool.getId());
                        result.put("name", pool.getName());
                        result.put("description", pool.getDescription());
                        result.put("icon", pool.getIcon());
                        result.put("has_levels", pool.isHasLevels());
                        result.put("max_level", pool.getMaxLevel());

                        if (pool.getRpgClass() != null) {
                            result.put("rpg_class_id", pool.getRpgClass().getId());
                            result.put("rpg_class_name", pool.getRpgClass().getName());
                        }

                        if (pool.getResourcePoolLevels() != null && !pool.getResourcePoolLevels().isEmpty()) {
                            List<Map<String, Object>> levels = pool.getResourcePoolLevels().stream()
                                    .sorted((a, b) -> Integer.compare(a.getLevel(), b.getLevel()))
                                    .map(level -> {
                                        Map<String, Object> levelInfo = new LinkedHashMap<>();
                                        levelInfo.put("level", level.getLevel());
                                        levelInfo.put("max_points", level.getMaxPoints());
                                        if (level.getDescription() != null) {
                                            levelInfo.put("description", level.getDescription());
                                        }
                                        return levelInfo;
                                    })
                                    .collect(Collectors.toList());
                            result.put("levels", levels);
                        }

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification createResourcePoolTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "name": {
                        "type": "string",
                        "description": "Resource pool name (e.g., 'Ki Points', 'Rage Rounds')"
                    },
                    "description": {
                        "type": "string",
                        "description": "Description of the resource"
                    },
                    "icon": {
                        "type": "string",
                        "description": "Icon name or path"
                    },
                    "rpg_class_id": {
                        "type": "integer",
                        "description": "Associated RPG class ID (optional)"
                    },
                    "has_levels": {
                        "type": "boolean",
                        "description": "Whether resource scales with level"
                    },
                    "max_level": {
                        "type": "integer",
                        "description": "Maximum level for scaling"
                    },
                    "base_points": {
                        "type": "integer",
                        "description": "Base number of points at level 1"
                    },
                    "points_per_level": {
                        "type": "integer",
                        "description": "Points gained per level (for auto-generating levels)"
                    }
                },
                "required": ["name", "description"]
            }
            """;

        Tool tool = new Tool(
                "create_resource_pool",
                "Create a new resource pool (e.g., for custom class abilities)",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String name = getRequiredString(args, "name");
                        String description = getRequiredString(args, "description");
                        String icon = getOptionalString(args, "icon");
                        Long rpgClassId = getOptionalLong(args, "rpg_class_id");
                        boolean hasLevels = getBoolean(args, "has_levels", false);
                        Integer maxLevel = getOptionalInt(args, "max_level");
                        Integer basePoints = getOptionalInt(args, "base_points");
                        Integer pointsPerLevel = getOptionalInt(args, "points_per_level");

                        ResourcePoolDTO poolDTO = ResourcePoolDTO.builder()
                                .name(name)
                                .description(description)
                                .icon(icon != null ? icon : "default")
                                .hasLevels(hasLevels)
                                .maxLevel(maxLevel != null ? maxLevel : 20)
                                .build();

                        if (rpgClassId != null) {
                            RPGClassDTO classDTO = RPGClassDTO.builder().id(rpgClassId).build();
                            poolDTO.setRpgClass(classDTO);
                        }

                        // Auto-generate level progression if parameters provided
                        if (hasLevels && basePoints != null && pointsPerLevel != null) {
                            Set<ResourcePoolLevelDTO> levels = new HashSet<>();
                            int maxLvl = maxLevel != null ? maxLevel : 20;
                            for (int lvl = 1; lvl <= maxLvl; lvl++) {
                                ResourcePoolLevelDTO levelDTO = ResourcePoolLevelDTO.builder()
                                        .level(lvl)
                                        .maxPoints(basePoints + (lvl - 1) * pointsPerLevel)
                                        .build();
                                levels.add(levelDTO);
                            }
                            poolDTO.setResourcePoolLevels(levels);
                        }

                        ResourcePoolDTO savedPool = resourcePoolService.createResourcePool(poolDTO);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("id", savedPool.getId());
                        result.put("name", savedPool.getName());
                        result.put("created", true);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification updateResourcePoolTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "resource_pool_id": {
                        "type": "integer",
                        "description": "Resource pool ID to update"
                    },
                    "name": {
                        "type": "string",
                        "description": "New name"
                    },
                    "description": {
                        "type": "string",
                        "description": "New description"
                    },
                    "icon": {
                        "type": "string",
                        "description": "New icon"
                    }
                },
                "required": ["resource_pool_id"]
            }
            """;

        Tool tool = new Tool(
                "update_resource_pool",
                "Update an existing resource pool",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long resourcePoolId = getRequiredLong(args, "resource_pool_id");
                        String name = getOptionalString(args, "name");
                        String description = getOptionalString(args, "description");
                        String icon = getOptionalString(args, "icon");

                        ResourcePoolDTO existingPool = resourcePoolService.getResourcePoolById(resourcePoolId);

                        if (name != null) existingPool.setName(name);
                        if (description != null) existingPool.setDescription(description);
                        if (icon != null) existingPool.setIcon(icon);

                        ResourcePoolDTO updatedPool = resourcePoolService.updateResourcePool(resourcePoolId, existingPool);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("id", updatedPool.getId());
                        result.put("name", updatedPool.getName());
                        result.put("updated", true);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification deleteResourcePoolTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "resource_pool_id": {
                        "type": "integer",
                        "description": "Resource pool ID to delete"
                    }
                },
                "required": ["resource_pool_id"]
            }
            """;

        Tool tool = new Tool(
                "delete_resource_pool",
                "Delete a resource pool",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long resourcePoolId = getRequiredLong(args, "resource_pool_id");

                        resourcePoolService.deleteResourcePool(resourcePoolId);

                        Map<String, Object> result = new LinkedHashMap<>();
                        result.put("resource_pool_id", resourcePoolId);
                        result.put("deleted", true);

                        return successResult(result, objectMapper);
                    } catch (Exception e) {
                        return errorResult(e.getMessage());
                    }
                }
        );
    }
}
