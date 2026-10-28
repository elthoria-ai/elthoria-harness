package ai.elthoria.rules;

import ai.elthoria.models.UnifiedBonusType;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Canonical Pathfinder 1e class feature definitions for all 11 core classes.
 *
 * <p>Sourced from the Pathfinder 1e SRD. Each entry describes a class feature gained
 * at a specific class level, including any associated mechanical bonus that can be
 * mapped to {@link UnifiedBonusType}.</p>
 *
 * <p>Use {@link #getFeaturesForClass(String)} to retrieve the full level-by-level
 * feature list for a given class name (case-insensitive).</p>
 *
 * <p>Features with a {@code bonusScaling} formula are recalculated at runtime by
 * the bonus engine using the character's current class level. The formula language
 * is a simple arithmetic expression over the variable {@code level}:</p>
 * <ul>
 *   <li>{@code "level/2"}            — integer division of class level by 2</li>
 *   <li>{@code "1+level/4"}          — 1 plus integer-division quotient</li>
 *   <li>{@code "ceil(level/2)"}      — ceiling division variant</li>
 *   <li>{@code "floor((level-1)/3)"} — floor of shifted quotient, used for Trap Sense</li>
 * </ul>
 */
@Component
@Slf4j
public class ClassFeatureTable {

    // -------------------------------------------------------------------------
    // Inner value-type — one class-feature definition
    // -------------------------------------------------------------------------

    /**
     * Immutable description of a single class feature gained at a specific level.
     */
    @Getter
    public static final class ClassFeatureDefinition {

        /** Display name of the feature, e.g. "Sneak Attack". */
        private final String name;

        /** Full SRD description of the feature. */
        private final String description;

        /** Class level at which this feature is gained (1–20). */
        private final int level;

        /**
         * Name of the {@link UnifiedBonusType} enum constant that represents the
         * mechanical effect of this feature, or {@code null} if the feature is
         * purely narrative / ability-granting with no single unified bonus.
         */
        private final String bonusType;

        /**
         * Flat bonus amount when the feature provides a fixed numeric benefit.
         * {@code 0} when the feature is purely descriptive or uses {@link #bonusScaling}.
         */
        private final int bonusAmount;

        /**
         * Formula string for scaling bonuses, e.g. {@code "floor((level-1)/3)+1"}.
         * {@code null} when the bonus is flat or purely descriptive.
         */
        private final String bonusScaling;

        /**
         * {@code true} if the feature is always active (passive), {@code false} if it
         * requires activation (action, resource expenditure, etc.).
         */
        private final boolean isPassive;

        private ClassFeatureDefinition(String name, String description, int level,
                                       String bonusType, int bonusAmount,
                                       String bonusScaling, boolean isPassive) {
            this.name = name;
            this.description = description;
            this.level = level;
            this.bonusType = bonusType;
            this.bonusAmount = bonusAmount;
            this.bonusScaling = bonusScaling;
            this.isPassive = isPassive;
        }

        /** Convenience factory — no mechanical bonus. */
        static ClassFeatureDefinition passive(String name, String desc, int level) {
            return new ClassFeatureDefinition(name, desc, level, null, 0, null, true);
        }

        /** Convenience factory — flat typed bonus, always active. */
        static ClassFeatureDefinition flatPassive(String name, String desc, int level,
                                                   String bonusType, int amount) {
            return new ClassFeatureDefinition(name, desc, level, bonusType, amount, null, true);
        }

        /** Convenience factory — scaling typed bonus, always active. */
        static ClassFeatureDefinition scalingPassive(String name, String desc, int level,
                                                      String bonusType, String formula) {
            return new ClassFeatureDefinition(name, desc, level, bonusType, 0, formula, true);
        }

        /** Convenience factory — no mechanical bonus, activated ability. */
        static ClassFeatureDefinition active(String name, String desc, int level) {
            return new ClassFeatureDefinition(name, desc, level, null, 0, null, false);
        }

        /** Convenience factory — flat typed bonus, activated ability. */
        static ClassFeatureDefinition flatActive(String name, String desc, int level,
                                                  String bonusType, int amount) {
            return new ClassFeatureDefinition(name, desc, level, bonusType, amount, null, false);
        }

        /** Convenience factory — scaling typed bonus, activated ability. */
        static ClassFeatureDefinition scalingActive(String name, String desc, int level,
                                                     String bonusType, String formula) {
            return new ClassFeatureDefinition(name, desc, level, bonusType, 0, formula, false);
        }
    }

    // -------------------------------------------------------------------------
    // Feature tables — one static list per class
    // -------------------------------------------------------------------------

    private static final Map<String, List<ClassFeatureDefinition>> TABLES = new HashMap<>();

    static {
        TABLES.put("barbarian", buildBarbarian());
        TABLES.put("fighter",   buildFighter());
        TABLES.put("rogue",     buildRogue());
        TABLES.put("cleric",    buildCleric());
        TABLES.put("wizard",    buildWizard());
        TABLES.put("sorcerer",  buildSorcerer());
        TABLES.put("bard",      buildBard());
        TABLES.put("monk",      buildMonk());
        TABLES.put("paladin",   buildPaladin());
        TABLES.put("ranger",    buildRanger());
        TABLES.put("druid",     buildDruid());
    }

    // =========================================================================
    // Public API
    // =========================================================================

    /**
     * Returns all class-feature definitions for the given class, ordered by level ascending.
     *
     * @param className canonical class name (case-insensitive), e.g. {@code "barbarian"}
     * @return unmodifiable list of feature definitions; empty list if class is unknown
     */
    public List<ClassFeatureDefinition> getFeaturesForClass(String className) {
        if (className == null) {
            log.warn("getFeaturesForClass called with null className");
            return Collections.emptyList();
        }
        List<ClassFeatureDefinition> features = TABLES.get(className.toLowerCase());
        if (features == null) {
            log.warn("Unknown class '{}' requested in ClassFeatureTable", className);
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(features);
    }

    // =========================================================================
    // BARBARIAN
    // =========================================================================

    private static List<ClassFeatureDefinition> buildBarbarian() {
        List<ClassFeatureDefinition> f = new ArrayList<>();

        // Level 1
        f.add(ClassFeatureDefinition.flatPassive(
            "Fast Movement",
            "A barbarian's base land speed is faster than the norm for her race by +10 feet. " +
            "This benefit applies only when wearing no armor, light armor, or medium armor, " +
            "and not carrying a heavy load.",
            1, "SPEED", 10));
        f.add(ClassFeatureDefinition.active(
            "Rage",
            "A barbarian can call upon inner reserves of strength and ferocity, granting her " +
            "additional combat prowess. She can rage for a number of rounds per day equal to " +
            "4 + her Constitution modifier. At each level after 1st, she can rage for 2 additional " +
            "rounds per day. While raging, a barbarian gains a +2 morale bonus to STR and CON, " +
            "a +1 morale bonus on Will saves, and -2 to AC.",
            1));

        // Level 2
        f.add(ClassFeatureDefinition.active(
            "Rage Power",
            "As a barbarian gains levels, she learns to use her rage in new ways. Starting at 2nd " +
            "level, a barbarian gains a rage power. She gains another rage power for every two " +
            "levels of barbarian attained after 2nd. A barbarian gains the benefits of rage powers " +
            "only while raging.",
            2));
        f.add(ClassFeatureDefinition.passive(
            "Uncanny Dodge",
            "At 2nd level, a barbarian gains the ability to react to danger before her senses would " +
            "normally allow her to do so. She cannot be caught flat-footed, nor does she lose her " +
            "Dexterity bonus to AC if the attacker is invisible. She still loses her Dexterity bonus " +
            "to AC if immobilized.",
            2));

        // Level 3
        f.add(ClassFeatureDefinition.scalingPassive(
            "Trap Sense",
            "At 3rd level, a barbarian gains a +1 bonus on Reflex saves made to avoid traps and " +
            "a +1 dodge bonus to AC against attacks made by traps. These bonuses increase by +1 " +
            "every three barbarian levels thereafter (6th, 9th, 12th, 15th, and 18th).",
            3, "REFLEX_SAVE", "floor((level-1)/3)"));

        // Level 4
        f.add(ClassFeatureDefinition.active(
            "Rage Power",
            "At 4th level, a barbarian gains another rage power.",
            4));

        // Level 5
        f.add(ClassFeatureDefinition.passive(
            "Improved Uncanny Dodge",
            "At 5th level and higher, a barbarian can no longer be flanked. This defense denies a " +
            "rogue the ability to sneak attack the barbarian by flanking her, unless the attacker " +
            "has at least four more rogue levels than the target has barbarian levels.",
            5));

        // Level 6
        f.add(ClassFeatureDefinition.active(
            "Rage Power",
            "At 6th level, a barbarian gains another rage power.",
            6));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Trap Sense +2",
            "At 6th level, the barbarian's trap sense bonus increases to +2.",
            6, "REFLEX_SAVE", "floor((level-1)/3)"));

        // Level 7
        f.add(ClassFeatureDefinition.scalingPassive(
            "Damage Reduction",
            "At 7th level, a barbarian gains damage reduction. Subtract 1 from the damage the " +
            "barbarian takes each time she is dealt damage from a weapon or a natural attack. " +
            "This damage reduction increases by 1 for every three barbarian levels beyond 7th " +
            "(10th, 13th, 16th, and 19th). Damage reduction can reduce damage to 0 but not below 0.",
            7, "DAMAGE_REDUCTION", "floor((level-4)/3)+1"));

        // Level 8
        f.add(ClassFeatureDefinition.active(
            "Rage Power",
            "At 8th level, a barbarian gains another rage power.",
            8));

        // Level 9
        f.add(ClassFeatureDefinition.scalingPassive(
            "Trap Sense +3",
            "At 9th level, the barbarian's trap sense bonus increases to +3.",
            9, "REFLEX_SAVE", "floor((level-1)/3)"));

        // Level 10
        f.add(ClassFeatureDefinition.active(
            "Rage Power",
            "At 10th level, a barbarian gains another rage power.",
            10));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Damage Reduction 2/-",
            "At 10th level, the barbarian's damage reduction increases to 2/-.",
            10, "DAMAGE_REDUCTION", "floor((level-4)/3)+1"));

        // Level 11
        f.add(ClassFeatureDefinition.active(
            "Greater Rage",
            "At 11th level, when a barbarian enters rage, the morale bonus to her Strength and " +
            "Constitution increases to +4 and the morale bonus on her Will saves increases to +2.",
            11));

        // Level 12
        f.add(ClassFeatureDefinition.active(
            "Rage Power",
            "At 12th level, a barbarian gains another rage power.",
            12));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Trap Sense +4",
            "At 12th level, the barbarian's trap sense bonus increases to +4.",
            12, "REFLEX_SAVE", "floor((level-1)/3)"));

        // Level 13
        f.add(ClassFeatureDefinition.scalingPassive(
            "Damage Reduction 3/-",
            "At 13th level, the barbarian's damage reduction increases to 3/-.",
            13, "DAMAGE_REDUCTION", "floor((level-4)/3)+1"));

        // Level 14
        f.add(ClassFeatureDefinition.active(
            "Rage Power",
            "At 14th level, a barbarian gains another rage power.",
            14));
        f.add(ClassFeatureDefinition.flatPassive(
            "Indomitable Will",
            "While in rage, a barbarian of 14th level or higher gains a +4 bonus on Will saves to " +
            "resist enchantment spells. This bonus stacks with all other modifiers, including the " +
            "morale bonus on Will saves the barbarian also receives during her rage.",
            14, "WILL_SAVE", 4));

        // Level 15
        f.add(ClassFeatureDefinition.scalingPassive(
            "Trap Sense +5",
            "At 15th level, the barbarian's trap sense bonus increases to +5.",
            15, "REFLEX_SAVE", "floor((level-1)/3)"));

        // Level 16
        f.add(ClassFeatureDefinition.active(
            "Rage Power",
            "At 16th level, a barbarian gains another rage power.",
            16));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Damage Reduction 4/-",
            "At 16th level, the barbarian's damage reduction increases to 4/-.",
            16, "DAMAGE_REDUCTION", "floor((level-4)/3)+1"));

        // Level 17
        f.add(ClassFeatureDefinition.passive(
            "Tireless Rage",
            "Starting at 17th level, a barbarian no longer becomes fatigued at the end of her rage.",
            17));

        // Level 18
        f.add(ClassFeatureDefinition.active(
            "Rage Power",
            "At 18th level, a barbarian gains another rage power.",
            18));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Trap Sense +6",
            "At 18th level, the barbarian's trap sense bonus increases to +6.",
            18, "REFLEX_SAVE", "floor((level-1)/3)"));

        // Level 19
        f.add(ClassFeatureDefinition.scalingPassive(
            "Damage Reduction 5/-",
            "At 19th level, the barbarian's damage reduction increases to 5/-.",
            19, "DAMAGE_REDUCTION", "floor((level-4)/3)+1"));

        // Level 20
        f.add(ClassFeatureDefinition.active(
            "Rage Power",
            "At 20th level, a barbarian gains another rage power.",
            20));
        f.add(ClassFeatureDefinition.active(
            "Mighty Rage",
            "At 20th level, when a barbarian enters rage, the morale bonus to her Strength and " +
            "Constitution increases to +6 and the morale bonus on her Will saves increases to +3.",
            20));

        return f;
    }

    // =========================================================================
    // FIGHTER
    // =========================================================================

    private static List<ClassFeatureDefinition> buildFighter() {
        List<ClassFeatureDefinition> f = new ArrayList<>();

        // Level 1
        f.add(ClassFeatureDefinition.passive(
            "Bonus Combat Feat",
            "At 1st level, and at every even level thereafter, a fighter gains a bonus feat in " +
            "addition to those gained from normal advancement. These bonus feats must be selected " +
            "from those listed as combat feats, sometimes also called fighter bonus feats.",
            1));

        // Level 2
        f.add(ClassFeatureDefinition.passive(
            "Bonus Combat Feat",
            "At 2nd level, a fighter gains a bonus combat feat.",
            2));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Bravery",
            "Starting at 2nd level, a fighter gains a +1 bonus on Will saves against fear. " +
            "This bonus increases by +1 for every four levels beyond 2nd (6th, 10th, 14th, and 18th).",
            2, "WILL_SAVE", "floor((level+2)/4)"));

        // Level 3
        f.add(ClassFeatureDefinition.scalingPassive(
            "Armor Training",
            "Starting at 3rd level, a fighter learns to be more maneuverable while wearing armor. " +
            "Whenever he is wearing armor, he reduces the armor check penalty by 1 (to a minimum " +
            "of 0) and increases the maximum Dexterity bonus allowed by his armor by 1. Every four " +
            "levels thereafter (7th, 11th, and 15th), these bonuses increase by +1 each time, to a " +
            "maximum –4 reduction of the armor check penalty and a +4 increase of the maximum " +
            "Dexterity bonus allowed. In addition, a fighter can also move at his normal speed while " +
            "wearing medium armor. At 7th level, a fighter can move at his normal speed while wearing " +
            "heavy armor.",
            3, "ARMOR_CHECK_PENALTY", "floor((level+1)/4)"));

        // Level 4
        f.add(ClassFeatureDefinition.passive(
            "Bonus Combat Feat",
            "At 4th level, a fighter gains a bonus combat feat.",
            4));

        // Level 5
        f.add(ClassFeatureDefinition.scalingPassive(
            "Weapon Training",
            "Starting at 5th level, a fighter can select one group of weapons, as noted below. " +
            "Whenever he attacks with a weapon from this group, he gains a +1 bonus on attack and " +
            "damage rolls. Every four levels thereafter (9th, 13th, and 17th), a fighter becomes " +
            "further trained in another group of weapons. Each time he also gains a +1 bonus on " +
            "attack and damage rolls with one weapon group already selected.",
            5, "ATTACK", "floor((level+3)/4)"));

        // Level 6
        f.add(ClassFeatureDefinition.passive(
            "Bonus Combat Feat",
            "At 6th level, a fighter gains a bonus combat feat.",
            6));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Bravery +2",
            "At 6th level, the fighter's bravery bonus against fear increases to +2.",
            6, "WILL_SAVE", "floor((level+2)/4)"));

        // Level 7
        f.add(ClassFeatureDefinition.scalingPassive(
            "Armor Training 2",
            "At 7th level, the fighter's armor training bonus increases: the armor check penalty " +
            "reduction is now 2, and the maximum Dexterity bonus increase is now 2.",
            7, "ARMOR_CHECK_PENALTY", "floor((level+1)/4)"));

        // Level 8
        f.add(ClassFeatureDefinition.passive(
            "Bonus Combat Feat",
            "At 8th level, a fighter gains a bonus combat feat.",
            8));

        // Level 9
        f.add(ClassFeatureDefinition.scalingPassive(
            "Weapon Training 2",
            "At 9th level, the fighter gains Weapon Training in a second weapon group, and the " +
            "bonus to the first group also increases.",
            9, "ATTACK", "floor((level+3)/4)"));

        // Level 10
        f.add(ClassFeatureDefinition.passive(
            "Bonus Combat Feat",
            "At 10th level, a fighter gains a bonus combat feat.",
            10));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Bravery +3",
            "At 10th level, the fighter's bravery bonus against fear increases to +3.",
            10, "WILL_SAVE", "floor((level+2)/4)"));

        // Level 11
        f.add(ClassFeatureDefinition.scalingPassive(
            "Armor Training 3",
            "At 11th level, the fighter's armor training bonus increases: armor check penalty " +
            "reduction is 3, maximum Dexterity bonus increase is 3.",
            11, "ARMOR_CHECK_PENALTY", "floor((level+1)/4)"));

        // Level 12
        f.add(ClassFeatureDefinition.passive(
            "Bonus Combat Feat",
            "At 12th level, a fighter gains a bonus combat feat.",
            12));

        // Level 13
        f.add(ClassFeatureDefinition.scalingPassive(
            "Weapon Training 3",
            "At 13th level, the fighter gains Weapon Training in a third weapon group, and bonuses " +
            "to previous groups also increase.",
            13, "ATTACK", "floor((level+3)/4)"));

        // Level 14
        f.add(ClassFeatureDefinition.passive(
            "Bonus Combat Feat",
            "At 14th level, a fighter gains a bonus combat feat.",
            14));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Bravery +4",
            "At 14th level, the fighter's bravery bonus against fear increases to +4.",
            14, "WILL_SAVE", "floor((level+2)/4)"));

        // Level 15
        f.add(ClassFeatureDefinition.scalingPassive(
            "Armor Training 4",
            "At 15th level, the fighter's armor training bonus increases: armor check penalty " +
            "reduction is 4, maximum Dexterity bonus increase is 4.",
            15, "ARMOR_CHECK_PENALTY", "floor((level+1)/4)"));

        // Level 16
        f.add(ClassFeatureDefinition.passive(
            "Bonus Combat Feat",
            "At 16th level, a fighter gains a bonus combat feat.",
            16));

        // Level 17
        f.add(ClassFeatureDefinition.scalingPassive(
            "Weapon Training 4",
            "At 17th level, the fighter gains Weapon Training in a fourth weapon group, and bonuses " +
            "to previous groups also increase.",
            17, "ATTACK", "floor((level+3)/4)"));

        // Level 18
        f.add(ClassFeatureDefinition.passive(
            "Bonus Combat Feat",
            "At 18th level, a fighter gains a bonus combat feat.",
            18));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Bravery +5",
            "At 18th level, the fighter's bravery bonus against fear increases to +5.",
            18, "WILL_SAVE", "floor((level+2)/4)"));

        // Level 19
        f.add(ClassFeatureDefinition.flatPassive(
            "Armor Mastery",
            "At 19th level, whenever the fighter is wearing armor, he gains DR 5/-.",
            19, "DAMAGE_REDUCTION", 5));

        // Level 20
        f.add(ClassFeatureDefinition.passive(
            "Bonus Combat Feat",
            "At 20th level, a fighter gains a bonus combat feat.",
            20));
        f.add(ClassFeatureDefinition.passive(
            "Weapon Mastery",
            "At 20th level, a fighter chooses one weapon, such as the longsword, greataxe, or " +
            "longbow. Any attacks made with that weapon automatically confirm all critical threats " +
            "and have their damage multiplier increased by 1 (×2 becomes ×3, for example). In " +
            "addition, he cannot be disarmed while wielding a weapon of this type.",
            20));

        return f;
    }

    // =========================================================================
    // ROGUE
    // =========================================================================

    private static List<ClassFeatureDefinition> buildRogue() {
        List<ClassFeatureDefinition> f = new ArrayList<>();

        // Level 1
        f.add(ClassFeatureDefinition.scalingPassive(
            "Sneak Attack",
            "If a rogue can catch an opponent when he is unable to defend himself effectively " +
            "from her attack, she can strike a vital spot for extra damage. The rogue's attack " +
            "deals extra damage anytime her target would be denied a Dexterity bonus to AC, or " +
            "when the rogue flanks her target. This extra damage is 1d6 at 1st level, and " +
            "increases by 1d6 every two rogue levels thereafter. Ranged attacks can count as sneak " +
            "attacks only if the target is within 30 feet.",
            1, "SNEAK_ATTACK", "ceil(level/2)"));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Trapfinding",
            "A rogue adds 1/2 her level to Perception skill checks made to locate traps and to " +
            "Disable Device skill checks (minimum +1). A rogue can use Disable Device to disarm " +
            "magic traps.",
            1, "PERCEPTION_SKILL", "level/2"));

        // Level 2
        f.add(ClassFeatureDefinition.passive(
            "Evasion",
            "At 2nd level and higher, a rogue can avoid even magical and unusual attacks with great " +
            "agility. If she makes a successful Reflex saving throw against an attack that normally " +
            "deals half damage on a successful save, she instead takes no damage. Evasion can be " +
            "used only if the rogue is wearing light armor or no armor.",
            2));
        f.add(ClassFeatureDefinition.active(
            "Rogue Talent",
            "As a rogue gains experience, she learns a number of talents that aid her and confound " +
            "her foes. Starting at 2nd level, a rogue gains one rogue talent. She gains an " +
            "additional rogue talent for every 2 levels of rogue attained after 2nd level.",
            2));

        // Level 3
        f.add(ClassFeatureDefinition.scalingPassive(
            "Sneak Attack +2d6",
            "At 3rd level, the rogue's sneak attack damage increases to +2d6.",
            3, "SNEAK_ATTACK", "ceil(level/2)"));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Trap Sense",
            "At 3rd level, a rogue gains an intuitive sense that alerts her to danger from traps, " +
            "giving her a +1 bonus on Reflex saves made to avoid traps and a +1 dodge bonus to AC " +
            "against attacks made by traps. These bonuses rise to +2 every three rogue levels " +
            "thereafter (6th, 9th, 12th, 15th, and 18th).",
            3, "REFLEX_SAVE", "floor((level-1)/3)"));

        // Level 4
        f.add(ClassFeatureDefinition.active(
            "Rogue Talent",
            "At 4th level, a rogue gains another rogue talent.",
            4));
        f.add(ClassFeatureDefinition.passive(
            "Uncanny Dodge",
            "Starting at 4th level, a rogue can react to danger before her senses would normally " +
            "allow her to do so. She cannot be caught flat-footed, nor does she lose her Dexterity " +
            "bonus to AC if the attacker is invisible.",
            4));

        // Level 5
        f.add(ClassFeatureDefinition.scalingPassive(
            "Sneak Attack +3d6",
            "At 5th level, the rogue's sneak attack damage increases to +3d6.",
            5, "SNEAK_ATTACK", "ceil(level/2)"));

        // Level 6
        f.add(ClassFeatureDefinition.active(
            "Rogue Talent",
            "At 6th level, a rogue gains another rogue talent.",
            6));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Trap Sense +2",
            "At 6th level, the rogue's trap sense bonus increases to +2.",
            6, "REFLEX_SAVE", "floor((level-1)/3)"));

        // Level 7
        f.add(ClassFeatureDefinition.scalingPassive(
            "Sneak Attack +4d6",
            "At 7th level, the rogue's sneak attack damage increases to +4d6.",
            7, "SNEAK_ATTACK", "ceil(level/2)"));

        // Level 8
        f.add(ClassFeatureDefinition.active(
            "Rogue Talent",
            "At 8th level, a rogue gains another rogue talent.",
            8));
        f.add(ClassFeatureDefinition.passive(
            "Improved Uncanny Dodge",
            "At 8th level and higher, a rogue can no longer be flanked. This defense denies " +
            "another rogue the ability to sneak attack the character by flanking her, unless the " +
            "attacker has at least four more rogue levels than the target does.",
            8));

        // Level 9
        f.add(ClassFeatureDefinition.scalingPassive(
            "Sneak Attack +5d6",
            "At 9th level, the rogue's sneak attack damage increases to +5d6.",
            9, "SNEAK_ATTACK", "ceil(level/2)"));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Trap Sense +3",
            "At 9th level, the rogue's trap sense bonus increases to +3.",
            9, "REFLEX_SAVE", "floor((level-1)/3)"));

        // Level 10
        f.add(ClassFeatureDefinition.active(
            "Advanced Talents",
            "At 10th level, and every 2 levels thereafter, a rogue can choose an advanced talent " +
            "in place of a regular rogue talent.",
            10));
        f.add(ClassFeatureDefinition.active(
            "Rogue Talent",
            "At 10th level, a rogue gains another rogue talent (may select advanced talents).",
            10));

        // Level 11
        f.add(ClassFeatureDefinition.scalingPassive(
            "Sneak Attack +6d6",
            "At 11th level, the rogue's sneak attack damage increases to +6d6.",
            11, "SNEAK_ATTACK", "ceil(level/2)"));

        // Level 12
        f.add(ClassFeatureDefinition.active(
            "Advanced Talents",
            "At 12th level, a rogue can choose an advanced talent in place of a regular rogue talent.",
            12));
        f.add(ClassFeatureDefinition.active(
            "Rogue Talent",
            "At 12th level, a rogue gains another rogue talent.",
            12));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Trap Sense +4",
            "At 12th level, the rogue's trap sense bonus increases to +4.",
            12, "REFLEX_SAVE", "floor((level-1)/3)"));

        // Level 13
        f.add(ClassFeatureDefinition.scalingPassive(
            "Sneak Attack +7d6",
            "At 13th level, the rogue's sneak attack damage increases to +7d6.",
            13, "SNEAK_ATTACK", "ceil(level/2)"));

        // Level 14
        f.add(ClassFeatureDefinition.active(
            "Advanced Talents",
            "At 14th level, a rogue can choose an advanced talent in place of a regular rogue talent.",
            14));
        f.add(ClassFeatureDefinition.active(
            "Rogue Talent",
            "At 14th level, a rogue gains another rogue talent.",
            14));

        // Level 15
        f.add(ClassFeatureDefinition.scalingPassive(
            "Sneak Attack +8d6",
            "At 15th level, the rogue's sneak attack damage increases to +8d6.",
            15, "SNEAK_ATTACK", "ceil(level/2)"));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Trap Sense +5",
            "At 15th level, the rogue's trap sense bonus increases to +5.",
            15, "REFLEX_SAVE", "floor((level-1)/3)"));

        // Level 16
        f.add(ClassFeatureDefinition.active(
            "Advanced Talents",
            "At 16th level, a rogue can choose an advanced talent in place of a regular rogue talent.",
            16));
        f.add(ClassFeatureDefinition.active(
            "Rogue Talent",
            "At 16th level, a rogue gains another rogue talent.",
            16));

        // Level 17
        f.add(ClassFeatureDefinition.scalingPassive(
            "Sneak Attack +9d6",
            "At 17th level, the rogue's sneak attack damage increases to +9d6.",
            17, "SNEAK_ATTACK", "ceil(level/2)"));

        // Level 18
        f.add(ClassFeatureDefinition.active(
            "Advanced Talents",
            "At 18th level, a rogue can choose an advanced talent in place of a regular rogue talent.",
            18));
        f.add(ClassFeatureDefinition.active(
            "Rogue Talent",
            "At 18th level, a rogue gains another rogue talent.",
            18));
        f.add(ClassFeatureDefinition.scalingPassive(
            "Trap Sense +6",
            "At 18th level, the rogue's trap sense bonus increases to +6.",
            18, "REFLEX_SAVE", "floor((level-1)/3)"));

        // Level 19
        f.add(ClassFeatureDefinition.scalingPassive(
            "Sneak Attack +10d6",
            "At 19th level, the rogue's sneak attack damage increases to +10d6.",
            19, "SNEAK_ATTACK", "ceil(level/2)"));

        // Level 20
        f.add(ClassFeatureDefinition.active(
            "Advanced Talents",
            "At 20th level, a rogue can choose an advanced talent in place of a regular rogue talent.",
            20));
        f.add(ClassFeatureDefinition.active(
            "Rogue Talent",
            "At 20th level, a rogue gains another rogue talent.",
            20));
        f.add(ClassFeatureDefinition.active(
            "Master Strike",
            "Upon reaching 20th level, a rogue becomes incredibly deadly when she sneak attacks. " +
            "Each time the rogue deals sneak attack damage, she can choose one of the following " +
            "three effects: the target can be put to sleep for 1d4 hours, paralyzed for 2d6 rounds, " +
            "or slain. Regardless of the effect chosen, the target receives a Fortitude save to " +
            "negate the additional effect. The DC of this save is equal to 10 + 1/2 the rogue's " +
            "level + the rogue's Intelligence modifier.",
            20));

        return f;
    }

    // =========================================================================
    // CLERIC
    // =========================================================================

    private static List<ClassFeatureDefinition> buildCleric() {
        List<ClassFeatureDefinition> f = new ArrayList<>();

        // Level 1
        f.add(ClassFeatureDefinition.passive(
            "Aura",
            "A cleric of a chaotic, evil, good, or lawful deity has a particularly powerful aura " +
            "corresponding to the deity's alignment (see detect evil for details).",
            1));
        f.add(ClassFeatureDefinition.scalingActive(
            "Channel Energy",
            "Regardless of alignment, any cleric can release a wave of energy by channeling the " +
            "power of her faith through her holy (or unholy) symbol. This energy can be used to " +
            "cause or heal damage, depending on the type of energy channeled and the creatures " +
            "targeted. A good cleric (or a neutral cleric who worships a good deity) channels " +
            "positive energy and can choose to deal damage to undead creatures or to heal living " +
            "creatures. Channeling energy causes a burst that affects all creatures of one type " +
            "in a 30-foot radius centered on the cleric. The amount of damage dealt or healed is " +
            "equal to 1d6 points of damage plus 1d6 points of damage for every two cleric levels " +
            "beyond 1st. Creatures that take damage from channeled energy receive a Will save to " +
            "halve the damage. The DC of this save is equal to 10 + 1/2 the cleric's level + " +
            "the cleric's Charisma modifier. Clerics can use this ability a number of times per " +
            "day equal to 3 + their Charisma modifier.",
            1, "CHANNEL_ENERGY", "ceil(level/2)"));
        f.add(ClassFeatureDefinition.passive(
            "Domains",
            "A cleric's deity influences her alignment, what magic she can perform, her values, " +
            "and how others see her. A cleric chooses two domains from among those belonging to " +
            "her deity. A cleric can select an alignment domain (Chaos, Evil, Good, or Law) only " +
            "if her alignment matches that domain. Each domain grants a number of domain powers, " +
            "dependent upon the level of the cleric, as well as a number of bonus spells.",
            1));
        f.add(ClassFeatureDefinition.passive(
            "Orisons",
            "Clerics can prepare a number of orisons, or 0-level spells, each day. These spells " +
            "are cast like any other spell, but they are not expended when cast and may be used " +
            "again.",
            1));
        f.add(ClassFeatureDefinition.passive(
            "Spontaneous Casting",
            "A good cleric (or a neutral cleric of a good deity) can channel stored spell energy " +
            "into healing spells that the cleric did not prepare ahead of time. The cleric can " +
            "'lose' any prepared spell that is not an orison or domain spell in order to cast any " +
            "cure spell of the same spell level or lower. An evil cleric (or a neutral cleric of " +
            "an evil deity) can't convert prepared spells to cure spells but can convert them to " +
            "inflict spells.",
            1));

        // Channel Energy scaling entries (every 2 levels after 1st)
        for (int lvl : new int[]{3, 5, 7, 9, 11, 13, 15, 17, 19}) {
            int dice = (lvl + 1) / 2;
            f.add(ClassFeatureDefinition.scalingActive(
                "Channel Energy " + dice + "d6",
                "At " + lvl + "th level, the cleric's channel energy increases to " + dice + "d6.",
                lvl, "CHANNEL_ENERGY", "ceil(level/2)"));
        }

        return f;
    }

    // =========================================================================
    // WIZARD
    // =========================================================================

    private static List<ClassFeatureDefinition> buildWizard() {
        List<ClassFeatureDefinition> f = new ArrayList<>();

        // Level 1
        f.add(ClassFeatureDefinition.passive(
            "Arcane Bond",
            "At 1st level, wizards form a powerful bond with an object or a creature. This bond " +
            "can take one of two forms: a familiar or a bonded object. A familiar is a magical " +
            "pet that enhances the wizard's skills and senses and can aid him in magic, while a " +
            "bonded object is an item a wizard can use to cast additional spells or to serve as a " +
            "focus for his magic.",
            1));
        f.add(ClassFeatureDefinition.passive(
            "Arcane School",
            "A wizard can choose to specialize in one school of magic, gaining additional spells " +
            "and powers based on that school. This choice must be made at 1st level, and once made, " +
            "it cannot be changed. A wizard that does not select a school receives the universalist " +
            "school instead.",
            1));
        f.add(ClassFeatureDefinition.passive(
            "Cantrips",
            "Wizards can prepare a number of cantrips, or 0-level spells, each day. These spells " +
            "are cast like any other spell, but they are not expended when cast and may be used " +
            "again. Cantrips prepared using other spell slots, due to metamagic feats applied to " +
            "them, are expended normally.",
            1));
        f.add(ClassFeatureDefinition.passive(
            "Scribe Scroll",
            "At 1st level, a wizard gains Scribe Scroll as a bonus feat.",
            1));

        // Bonus feats at levels 5, 10, 15, 20
        for (int lvl : new int[]{5, 10, 15, 20}) {
            f.add(ClassFeatureDefinition.passive(
                "Bonus Feat",
                "At " + lvl + "th level, and every 5 levels thereafter, a wizard gains a bonus " +
                "feat. At each such opportunity, he can choose a metamagic feat, an item creation " +
                "feat, or Spell Mastery.",
                lvl));
        }

        return f;
    }

    // =========================================================================
    // SORCERER
    // =========================================================================

    private static List<ClassFeatureDefinition> buildSorcerer() {
        List<ClassFeatureDefinition> f = new ArrayList<>();

        // Level 1
        f.add(ClassFeatureDefinition.active(
            "Bloodline Power",
            "Each sorcerer has a source of magic somewhere in her heritage that grants her spells, " +
            "bonus feats, an additional class skill, and other special abilities. This source can " +
            "represent a variety of origins, but it is commonly associated with a creature type or " +
            "an idealized form of magic. At 1st level, the sorcerer learns the first power of her " +
            "bloodline.",
            1));
        f.add(ClassFeatureDefinition.passive(
            "Cantrips",
            "Sorcerers learn a number of cantrips, or 0-level spells, as noted on Table: Sorcerer " +
            "Spells Known. These spells are cast like any other spell, but they do not consume any " +
            "slots and may be used again.",
            1));
        f.add(ClassFeatureDefinition.passive(
            "Eschew Materials",
            "A sorcerer gains Eschew Materials as a bonus feat at 1st level.",
            1));

        // Level 3
        f.add(ClassFeatureDefinition.active(
            "Bloodline Power",
            "At 3rd level, the sorcerer gains the second power of her bloodline.",
            3));
        f.add(ClassFeatureDefinition.passive(
            "Bloodline Spell",
            "Each sorcerer bloodline adds an additional spell to the sorcerer's list of spells " +
            "known at 3rd level (and again at 5th, 7th, 11th, 13th, 17th, and 19th levels). " +
            "These spells are in addition to the number of spells given on Table: Sorcerer Spells " +
            "Known. These spells cannot be exchanged for different spells at higher levels.",
            3));

        // Level 5
        f.add(ClassFeatureDefinition.passive(
            "Bloodline Spell",
            "At 5th level, the sorcerer gains a 2nd bloodline bonus spell.",
            5));

        // Level 7
        f.add(ClassFeatureDefinition.passive(
            "Bloodline Feat",
            "At 7th level (and again at 13th and 19th), the sorcerer gains a bonus feat from her " +
            "bloodline's list of bonus feats.",
            7));
        f.add(ClassFeatureDefinition.passive(
            "Bloodline Spell",
            "At 7th level, the sorcerer gains a 3rd bloodline bonus spell.",
            7));

        // Level 9
        f.add(ClassFeatureDefinition.active(
            "Bloodline Power",
            "At 9th level, the sorcerer gains the third power of her bloodline.",
            9));

        // Level 11
        f.add(ClassFeatureDefinition.passive(
            "Bloodline Spell",
            "At 11th level, the sorcerer gains a 4th bloodline bonus spell.",
            11));

        // Level 13
        f.add(ClassFeatureDefinition.passive(
            "Bloodline Feat",
            "At 13th level, the sorcerer gains a 2nd bonus feat from her bloodline.",
            13));
        f.add(ClassFeatureDefinition.passive(
            "Bloodline Spell",
            "At 13th level, the sorcerer gains a 5th bloodline bonus spell.",
            13));

        // Level 15
        f.add(ClassFeatureDefinition.active(
            "Bloodline Power",
            "At 15th level, the sorcerer gains the fourth power of her bloodline.",
            15));

        // Level 17
        f.add(ClassFeatureDefinition.passive(
            "Bloodline Spell",
            "At 17th level, the sorcerer gains a 6th bloodline bonus spell.",
            17));

        // Level 19
        f.add(ClassFeatureDefinition.passive(
            "Bloodline Feat",
            "At 19th level, the sorcerer gains a 3rd bonus feat from her bloodline.",
            19));
        f.add(ClassFeatureDefinition.passive(
            "Bloodline Spell",
            "At 19th level, the sorcerer gains a 7th bloodline bonus spell.",
            19));

        // Level 20
        f.add(ClassFeatureDefinition.active(
            "Bloodline Power (Capstone)",
            "At 20th level, the sorcerer gains the capstone power of her bloodline.",
            20));

        return f;
    }

    // =========================================================================
    // BARD
    // =========================================================================

    private static List<ClassFeatureDefinition> buildBard() {
        List<ClassFeatureDefinition> f = new ArrayList<>();

        // Level 1
        f.add(ClassFeatureDefinition.scalingPassive(
            "Bardic Knowledge",
            "A bard adds half his class level (minimum 1) to all Knowledge skill checks and may " +
            "make all Knowledge skill checks untrained.",
            1, "KNOWLEDGE", "level/2"));
        f.add(ClassFeatureDefinition.active(
            "Bardic Performance",
            "A bard is trained to use the Perform skill to create magical effects on those around " +
            "him, including himself if desired. He can use this ability for a number of rounds per " +
            "day equal to 4 + his Charisma modifier. At each level after 1st a bard can use bardic " +
            "performance for 2 additional rounds per day. Each bardic performance has audible " +
            "components, visual components, or both.",
            1));
        f.add(ClassFeatureDefinition.passive(
            "Cantrips",
            "Bards learn a number of cantrips, or 0-level spells, as noted on Table: Bard Spells " +
            "Known. These spells are cast like any other spells, but they do not consume any slots " +
            "and may be used again.",
            1));
        f.add(ClassFeatureDefinition.active(
            "Countersong",
            "At 1st level, a bard learns to counter magic effects that depend on sound (but not " +
            "spells that simply have verbal components). Each round of the countersong he makes a " +
            "Perform (keyboard, percussion, wind, string, or sing) skill check. Any creature within " +
            "30 feet of the bard (including the bard himself) that is affected by a sonic or " +
            "language-dependent magical attack may use the bard's Perform check result in place of " +
            "its saving throw if, after the saving throw is rolled, the Perform check result proves " +
            "to be higher.",
            1));
        f.add(ClassFeatureDefinition.active(
            "Distraction",
            "At 1st level, a bard can use his performance to counter magic effects that depend on " +
            "sight. Each round of the distraction, he makes a Perform (act, comedy, dance, or " +
            "oratory) skill check. Any creature within 30 feet of the bard (including the bard " +
            "himself) that is affected by an illusion (pattern) or illusion (figment) magical " +
            "attack may use the bard's Perform check result in place of its saving throw if, after " +
            "the saving throw is rolled, the Perform check result proves to be higher.",
            1));
        f.add(ClassFeatureDefinition.active(
            "Fascinate",
            "At 1st level, a bard can use his performance to cause one or more creatures to become " +
            "fascinated with him. Each creature to be fascinated must be within 90 feet, able to " +
            "see and hear the bard, and capable of paying attention to him.",
            1));
        f.add(ClassFeatureDefinition.flatActive(
            "Inspire Courage +1",
            "A 1st level bard can use his performance to inspire courage in his allies, bolstering " +
            "them against fear and improving their combat abilities. To be affected, an ally must " +
            "be able to perceive the bard's performance. An affected ally receives a +1 morale " +
            "bonus on saving throws against charm and fear effects and a +1 competence bonus on " +
            "attack and weapon damage rolls.",
            1, "ATTACK", 1));

        // Level 2
        f.add(ClassFeatureDefinition.passive(
            "Versatile Performance",
            "At 2nd level, a bard can choose one type of Perform skill. He can use his bonus in " +
            "that skill in place of his bonus in associated skills. When substituting in this way, " +
            "the bard uses his total Perform skill bonus, including class skill bonus, in place of " +
            "his bonus in the associated skill, whether or not he has ranks in that skill or if it " +
            "is a class skill.",
            2));
        f.add(ClassFeatureDefinition.flatPassive(
            "Well-Versed",
            "At 2nd level, the bard becomes resistant to the bardic performance of others, and " +
            "to sonic effects in general, gaining a +4 bonus on saving throws made against bardic " +
            "performance, sonic, and language-dependent effects.",
            2, "ALL_SAVES", 4));

        // Level 3
        f.add(ClassFeatureDefinition.flatActive(
            "Inspire Competence",
            "A bard of 3rd level or higher can use his performance to help an ally succeed at a " +
            "task. The ally must be within 30 feet and able to see and hear the bard. The ally " +
            "gets a +2 competence bonus on skill checks with a particular skill as long as she " +
            "continues to hear the bard's performance.",
            3, "SKILL_CHECK", 2));

        // Level 5
        f.add(ClassFeatureDefinition.flatActive(
            "Inspire Courage +2",
            "At 5th level, the bard's inspire courage bonus increases to +2.",
            5, "ATTACK", 2));
        f.add(ClassFeatureDefinition.active(
            "Lore Master",
            "At 5th level, the bard becomes a master of lore and can take 10 on any Knowledge " +
            "skill check that he has ranks in. A bard can choose not to take 10 and can instead " +
            "roll normally. In addition, once per day, the bard can take 20 on any Knowledge " +
            "skill check as a standard action.",
            5));

        // Level 6
        f.add(ClassFeatureDefinition.active(
            "Suggestion",
            "A bard of 6th level or higher can use his performance to make a suggestion (as per " +
            "the spell) to a creature that he has already fascinated. Using this ability does not " +
            "disrupt the fascinate effect, but it does require a standard action to activate in " +
            "addition to the free action to maintain the bardic performance.",
            6));

        // Level 7
        f.add(ClassFeatureDefinition.flatActive(
            "Inspire Competence +3",
            "At 7th level, the inspire competence bonus increases to +3.",
            7, "SKILL_CHECK", 3));

        // Level 8
        f.add(ClassFeatureDefinition.active(
            "Dirge of Doom",
            "A bard of 8th level or higher can use his performance to foster a sense of growing " +
            "dread in his enemies, causing them to become shaken. To be affected, an enemy must " +
            "be within 30 feet and able to see and hear the bard's performance. The effect persists " +
            "for as long as the enemy is within 30 feet and the bard continues the performance.",
            8));

        // Level 9
        f.add(ClassFeatureDefinition.active(
            "Inspire Greatness",
            "A bard of 9th level or higher can use his performance to inspire greatness in himself " +
            "or a single willing ally within 30 feet, granting extra fighting capability. For " +
            "every three levels a bard attains beyond 9th, he can target one additional ally.",
            9));

        // Level 11
        f.add(ClassFeatureDefinition.flatActive(
            "Inspire Courage +3",
            "At 11th level, the bard's inspire courage bonus increases to +3.",
            11, "ATTACK", 3));
        f.add(ClassFeatureDefinition.flatActive(
            "Inspire Competence +4",
            "At 11th level, the inspire competence bonus increases to +4.",
            11, "SKILL_CHECK", 4));
        f.add(ClassFeatureDefinition.active(
            "Lore Master 2/day",
            "At 11th level, the bard can use Lore Master 2 times per day.",
            11));

        // Level 12
        f.add(ClassFeatureDefinition.active(
            "Soothing Performance",
            "A bard of 12th level or higher can use his performance to create an effect equivalent " +
            "to the mass cure serious wounds, using the bard's level as the caster level.",
            12));

        // Level 14
        f.add(ClassFeatureDefinition.active(
            "Frightening Tune",
            "A bard of 14th level or higher can use his performance to cause fear in his enemies. " +
            "To be affected, an enemy must be able to hear the bard perform and be within 30 feet. " +
            "Each affected enemy receives a Will save (DC 10 + 1/2 the bard's level + the bard's " +
            "Charisma modifier) to negate the effect.",
            14));

        // Level 15
        f.add(ClassFeatureDefinition.flatActive(
            "Inspire Competence +5",
            "At 15th level, the inspire competence bonus increases to +5.",
            15, "SKILL_CHECK", 5));
        f.add(ClassFeatureDefinition.active(
            "Inspire Heroics",
            "A bard of 15th level or higher can use his performance to inspire tremendous heroism " +
            "in himself or a single ally within 30 feet. For every three levels a bard attains " +
            "beyond 15th, he can inspire heroics in one additional creature.",
            15));

        // Level 17
        f.add(ClassFeatureDefinition.flatActive(
            "Inspire Courage +4",
            "At 17th level, the bard's inspire courage bonus increases to +4.",
            17, "ATTACK", 4));
        f.add(ClassFeatureDefinition.active(
            "Lore Master 3/day",
            "At 17th level, the bard can use Lore Master 3 times per day.",
            17));

        // Level 18
        f.add(ClassFeatureDefinition.active(
            "Mass Suggestion",
            "This ability functions just like suggestion, but allows a bard of 18th level or " +
            "higher to make a suggestion simultaneously to any number of creatures that he has " +
            "already fascinated.",
            18));

        // Level 19
        f.add(ClassFeatureDefinition.flatActive(
            "Inspire Competence +6",
            "At 19th level, the inspire competence bonus increases to +6.",
            19, "SKILL_CHECK", 6));

        // Level 20
        f.add(ClassFeatureDefinition.active(
            "Deadly Performance",
            "A bard of 20th level or higher can use his performance to cause a creature to die " +
            "from joy or sorrow. To be affected, the target must be able to see and hear the " +
            "bard perform for 1 full round and must be within 30 feet. The target receives a " +
            "Will save (DC 10 + 1/2 the bard's level + the bard's Charisma modifier) to negate " +
            "the effect.",
            20));

        return f;
    }

    // =========================================================================
    // MONK
    // =========================================================================

    private static List<ClassFeatureDefinition> buildMonk() {
        List<ClassFeatureDefinition> f = new ArrayList<>();

        // Level 1
        f.add(ClassFeatureDefinition.passive(
            "Bonus Feat",
            "At 1st level, 2nd level, and every 4 levels thereafter, a monk may select a bonus " +
            "feat. These feats must be taken from the following list: Catch Off-Guard, Combat " +
            "Reflexes, Deflect Arrows, Dodge, Improved Grapple, Scorpion Style, and Throw " +
            "Anything. At 6th level, the following feats are added to the list: Gorgon's Fist, " +
            "Improved Bull Rush, Improved Disarm, Improved Feint, Improved Trip, and Mobility.",
            1));
        f.add(ClassFeatureDefinition.active(
            "Flurry of Blows",
            "Starting at 1st level, a monk can make a flurry of blows as a full-attack action. " +
            "When doing so, he may make one additional attack, taking a -2 penalty on all of his " +
            "attack rolls, as if using the Two-Weapon Fighting feat. These attacks can be any " +
            "combination of unarmed strikes and attacks with a special monk weapon.",
            1));
        f.add(ClassFeatureDefinition.active(
            "Stunning Fist",
            "At 1st level, the monk gains Stunning Fist as a bonus feat, even if he does not " +
            "meet the prerequisites. At 4th level, and every 4 levels thereafter, the monk " +
            "gains the ability to apply a new condition to the target of his Stunning Fist.",
            1));
        f.add(ClassFeatureDefinition.passive(
            "Unarmed Strike (1d6)",
            "At 1st level, a monk gains Improved Unarmed Strike as a bonus feat. A monk's attacks " +
            "may be with fists, elbows, knees, and feet. This means that a monk may make unarmed " +
            "strikes with his hands full. Unarmed damage starts at 1d6 for a Medium monk.",
            1));

        // Level 2
        f.add(ClassFeatureDefinition.passive(
            "Bonus Feat",
            "At 2nd level, the monk gains another bonus feat.",
            2));
        f.add(ClassFeatureDefinition.passive(
            "Evasion",
            "At 2nd level or higher, if a monk makes a successful Reflex saving throw against an " +
            "attack that normally deals half damage on a successful save, he instead takes no " +
            "damage. Evasion can be used only if a monk is wearing light armor or no armor.",
            2));

        // Level 3
        f.add(ClassFeatureDefinition.flatPassive(
            "Fast Movement",
            "At 3rd level, a monk gains an enhancement bonus to his base speed. A monk's base " +
            "speed increase is +10 feet at 3rd level.",
            3, "SPEED", 10));
        f.add(ClassFeatureDefinition.passive(
            "Maneuver Training",
            "At 3rd level, a monk uses his monk level in place of his base attack bonus when " +
            "calculating his Combat Maneuver Bonus. Base attack bonuses granted from other classes " +
            "are unaffected and are added normally.",
            3));
        f.add(ClassFeatureDefinition.flatPassive(
            "Still Mind",
            "A monk of 3rd level or higher gains a +2 bonus on saving throws against enchantment " +
            "spells and effects.",
            3, "WILL_SAVE", 2));

        // Level 4
        f.add(ClassFeatureDefinition.active(
            "Ki Pool",
            "At 4th level, a monk gains a pool of ki points, supernatural energy he can use to " +
            "accomplish amazing feats. The number of points in a monk's ki pool is equal to 1/2 " +
            "his monk level + his Wisdom modifier. As long as he has at least 1 point in his ki " +
            "pool, he can make a ki strike. At 4th level, ki strike allows his unarmed attacks to " +
            "be treated as magic weapons for the purpose of overcoming damage reduction.",
            4));
        f.add(ClassFeatureDefinition.active(
            "Slow Fall",
            "At 4th level or higher, a monk within arm's reach of a wall can use it to slow his " +
            "descent. When first using this ability, the monk can reduce the total damage taken " +
            "from a fall by 20 feet. At each successive monk level, the total damage reduced " +
            "increases by 10 feet.",
            4));
        f.add(ClassFeatureDefinition.passive(
            "Unarmed Strike (1d8)",
            "At 4th level, the monk's unarmed strike damage increases to 1d8.",
            4));

        // Level 5
        f.add(ClassFeatureDefinition.active(
            "High Jump",
            "At 5th level, a monk adds his level to all Acrobatics checks made to jump, both for " +
            "vertical jumps and horizontal jumps. In addition, he always counts as having a running " +
            "start when making jump checks using Acrobatics.",
            5));
        f.add(ClassFeatureDefinition.passive(
            "Purity of Body",
            "At 5th level, a monk gains immunity to all diseases, including supernatural and " +
            "magical diseases.",
            5));

        // Level 6
        f.add(ClassFeatureDefinition.passive(
            "Bonus Feat",
            "At 6th level, the monk gains another bonus feat.",
            6));
        f.add(ClassFeatureDefinition.active(
            "Slow Fall 30 ft",
            "At 6th level, the monk's slow fall ability reduces damage by 30 feet.",
            6));

        // Level 7
        f.add(ClassFeatureDefinition.active(
            "Wholeness of Body",
            "At 7th level or higher, a monk can heal his own wounds as a standard action. He can " +
            "heal a number of hit points of damage equal to his monk level by using 2 points from " +
            "his ki pool.",
            7));
        f.add(ClassFeatureDefinition.passive(
            "Ki Pool (Magic)",
            "At 7th level, the ki strike ability allows the monk's unarmed attacks to be treated " +
            "as cold iron and silver for the purpose of overcoming damage reduction.",
            7));

        // Level 8
        f.add(ClassFeatureDefinition.passive(
            "Unarmed Strike (1d10)",
            "At 8th level, the monk's unarmed strike damage increases to 1d10.",
            8));
        f.add(ClassFeatureDefinition.active(
            "Slow Fall 40 ft",
            "At 8th level, the monk's slow fall ability reduces damage by 40 feet.",
            8));

        // Level 9
        f.add(ClassFeatureDefinition.passive(
            "Improved Evasion",
            "At 9th level, a monk's evasion ability improves. He still takes no damage on a " +
            "successful Reflex saving throw against attacks, but henceforth he takes only half " +
            "damage on a failed save.",
            9));

        // Level 10
        f.add(ClassFeatureDefinition.passive(
            "Bonus Feat",
            "At 10th level, the monk gains another bonus feat.",
            10));
        f.add(ClassFeatureDefinition.active(
            "Slow Fall 50 ft",
            "At 10th level, the monk's slow fall ability reduces damage by 50 feet.",
            10));
        f.add(ClassFeatureDefinition.passive(
            "Ki Pool (Lawful)",
            "At 10th level, the ki strike ability allows the monk's unarmed attacks to be treated " +
            "as lawful-aligned weapons for the purpose of overcoming damage reduction.",
            10));

        // Level 11
        f.add(ClassFeatureDefinition.passive(
            "Diamond Body",
            "At 11th level, a monk gains immunity to poisons of all kinds.",
            11));

        // Level 12
        f.add(ClassFeatureDefinition.active(
            "Abundant Step",
            "At 12th level or higher, a monk can slip magically between spaces, as if using the " +
            "spell dimension door. Using this ability is a move action that consumes 2 points from " +
            "his ki pool.",
            12));
        f.add(ClassFeatureDefinition.passive(
            "Unarmed Strike (2d6)",
            "At 12th level, the monk's unarmed strike damage increases to 2d6.",
            12));
        f.add(ClassFeatureDefinition.active(
            "Slow Fall 60 ft",
            "At 12th level, the monk's slow fall ability reduces damage by 60 feet.",
            12));

        // Level 13
        f.add(ClassFeatureDefinition.scalingPassive(
            "Diamond Soul",
            "At 13th level, a monk gains spell resistance equal to his current monk level + 10. " +
            "In order to affect the monk with a spell, a spellcaster must get a result on a " +
            "caster level check (1d20 + caster level) that equals or exceeds the monk's spell " +
            "resistance.",
            13, "SPELL_RESISTANCE", "level+10"));

        // Level 14
        f.add(ClassFeatureDefinition.passive(
            "Bonus Feat",
            "At 14th level, the monk gains another bonus feat.",
            14));
        f.add(ClassFeatureDefinition.active(
            "Slow Fall 70 ft",
            "At 14th level, the monk's slow fall ability reduces damage by 70 feet.",
            14));

        // Level 15
        f.add(ClassFeatureDefinition.active(
            "Quivering Palm",
            "Starting at 15th level, a monk can set up vibrations within the body of another " +
            "creature that can thereafter be fatal if the monk so desires. He can use this quivering " +
            "palm attack once per day, and he must announce his intent before making his attack " +
            "roll. On a successful hit, the quivering palm attack deals damage normally; in " +
            "addition, within the next number of days equal to his monk level, the monk can will " +
            "the target to die (a free action). The target receives a Fortitude saving throw (DC " +
            "10 + 1/2 the monk's level + the monk's Wisdom modifier) to negate the effect.",
            15));

        // Level 16
        f.add(ClassFeatureDefinition.passive(
            "Ki Pool (Adamantine)",
            "At 16th level, the ki strike ability allows the monk's unarmed attacks to be treated " +
            "as adamantine weapons for the purpose of overcoming damage reduction and bypassing " +
            "hardness.",
            16));
        f.add(ClassFeatureDefinition.passive(
            "Unarmed Strike (2d8)",
            "At 16th level, the monk's unarmed strike damage increases to 2d8.",
            16));
        f.add(ClassFeatureDefinition.active(
            "Slow Fall 80 ft",
            "At 16th level, the monk's slow fall ability reduces damage by 80 feet.",
            16));

        // Level 17
        f.add(ClassFeatureDefinition.passive(
            "Timeless Body",
            "At 17th level, a monk no longer takes penalties to his ability scores for aging and " +
            "cannot be magically aged. Any such penalties that he has already taken, however, " +
            "remain in place. Bonuses still accrue, and the monk still dies of old age when his " +
            "time is up.",
            17));
        f.add(ClassFeatureDefinition.passive(
            "Tongue of the Sun and Moon",
            "A monk of 17th level or higher can speak with any living creature.",
            17));

        // Level 18
        f.add(ClassFeatureDefinition.passive(
            "Bonus Feat",
            "At 18th level, the monk gains another bonus feat.",
            18));
        f.add(ClassFeatureDefinition.active(
            "Slow Fall 90 ft",
            "At 18th level, the monk's slow fall ability reduces damage by 90 feet.",
            18));

        // Level 19
        f.add(ClassFeatureDefinition.active(
            "Empty Body",
            "At 19th level, a monk gains the ability to assume an ethereal state for 1 minute as " +
            "though using the spell etherealness. Using this ability is a move action that consumes " +
            "3 points from his ki pool.",
            19));

        // Level 20
        f.add(ClassFeatureDefinition.flatPassive(
            "Perfect Self",
            "At 20th level, a monk becomes a magical creature. He is forevermore treated as an " +
            "outsider rather than as a humanoid (or whatever the monk's creature type was) for " +
            "the purpose of spells and magical effects. Additionally, the monk gains damage " +
            "reduction 10/chaotic, which allows him to ignore the first 10 points of damage from " +
            "any attack made by a nonchaotic weapon or by any natural attack made by a creature " +
            "that doesn't have similar damage reduction.",
            20, "DAMAGE_REDUCTION", 10));
        f.add(ClassFeatureDefinition.passive(
            "Unarmed Strike (2d10)",
            "At 20th level, the monk's unarmed strike damage increases to 2d10.",
            20));
        f.add(ClassFeatureDefinition.active(
            "Slow Fall (Any Distance)",
            "At 20th level, a monk can slow his fall from any height, taking no damage.",
            20));

        return f;
    }

    // =========================================================================
    // PALADIN
    // =========================================================================

    private static List<ClassFeatureDefinition> buildPaladin() {
        List<ClassFeatureDefinition> f = new ArrayList<>();

        // Level 1
        f.add(ClassFeatureDefinition.passive(
            "Aura of Good",
            "The power of a paladin's aura of good (see the detect good spell) is equal to her " +
            "paladin level.",
            1));
        f.add(ClassFeatureDefinition.active(
            "Detect Evil",
            "At will, a paladin can use detect evil, as the spell. A paladin can, as a move " +
            "action, concentrate on a single item or individual within 60 feet and determine if " +
            "it is evil.",
            1));
        f.add(ClassFeatureDefinition.flatActive(
            "Smite Evil",
            "Once per day, a paladin can call out to the powers of good to aid her in her struggle " +
            "against evil. As a swift action, the paladin chooses one target within sight to smite. " +
            "If this target is evil, the paladin adds her Charisma bonus (if any) to her attack " +
            "rolls and adds her paladin level to all damage rolls made against the target of her " +
            "smite. If the target of smite evil is an outsider with the evil subtype, an evil-aligned " +
            "dragon, or an undead creature, the bonus to damage on the first successful attack " +
            "increases to 2 points of damage per level the paladin possesses.",
            1, "ATTACK", 1));

        // Level 2
        f.add(ClassFeatureDefinition.flatPassive(
            "Divine Grace",
            "At 2nd level, a paladin gains a bonus equal to her Charisma bonus (if any) on all " +
            "saving throws.",
            2, "ALL_SAVES", 0));
        f.add(ClassFeatureDefinition.active(
            "Lay on Hands",
            "Beginning at 2nd level, a paladin can heal wounds (her own or those of others) by " +
            "touch. Each day she can use this ability a number of times equal to 1/2 her paladin " +
            "level plus her Charisma modifier. With one use of this ability, a paladin can heal " +
            "1d6 hit points of damage for every two paladin levels she possesses.",
            2));

        // Level 3
        f.add(ClassFeatureDefinition.flatPassive(
            "Aura of Courage",
            "At 3rd level, a paladin is immune to fear (magical or otherwise). Each ally within " +
            "10 feet of her gains a +4 morale bonus on saving throws against fear effects. This " +
            "ability functions only while the paladin is conscious, not if she is unconscious or " +
            "dead.",
            3, "FORTITUDE_SAVE", 4));
        f.add(ClassFeatureDefinition.passive(
            "Divine Health",
            "At 3rd level, a paladin is immune to all diseases, including supernatural and magical " +
            "diseases, including mummy rot.",
            3));
        f.add(ClassFeatureDefinition.active(
            "Mercy",
            "At 3rd level, and every three levels thereafter, a paladin can select one mercy. Each " +
            "mercy adds an effect to the paladin's lay on hands ability. Whenever the paladin uses " +
            "lay on hands to heal damage to one target, the target also receives the additional " +
            "effects from all of the mercies possessed by the paladin.",
            3));

        // Level 4
        f.add(ClassFeatureDefinition.active(
            "Channel Positive Energy",
            "When a paladin reaches 4th level, she gains the supernatural ability to channel " +
            "positive energy like a cleric. Using this ability consumes two uses of her lay on " +
            "hands ability. A paladin uses her level as her effective cleric level when channeling " +
            "positive energy. This is a Charisma-based ability.",
            4));
        f.add(ClassFeatureDefinition.flatActive(
            "Smite Evil 2/day",
            "At 4th level, and every three levels thereafter, the paladin can smite evil one " +
            "additional time per day. At 4th level, the paladin can smite evil twice per day.",
            4, "ATTACK", 1));
        f.add(ClassFeatureDefinition.passive(
            "Spellcasting",
            "Beginning at 4th level, a paladin gains the ability to cast a small number of divine " +
            "spells which are drawn from the paladin spell list. A paladin must choose and prepare " +
            "her spells in advance.",
            4));

        // Level 5
        f.add(ClassFeatureDefinition.active(
            "Divine Bond",
            "Upon reaching 5th level, a paladin forms a divine bond with her deity. This bond can " +
            "take one of two forms. The first is a bond with a mount. The second is a bond with " +
            "her weapon. With the weapon bond, the paladin can enhance her weapon as a standard " +
            "action by calling upon the aid of a celestial spirit for 1 minute per paladin level.",
            5));

        // Level 6
        f.add(ClassFeatureDefinition.active(
            "Mercy",
            "At 6th level, the paladin gains another mercy.",
            6));

        // Level 7
        f.add(ClassFeatureDefinition.flatActive(
            "Smite Evil 3/day",
            "At 7th level, the paladin can smite evil three times per day.",
            7, "ATTACK", 1));

        // Level 8
        f.add(ClassFeatureDefinition.flatPassive(
            "Aura of Resolve",
            "At 8th level, a paladin is immune to charm spells and spell-like abilities. Each " +
            "ally within 10 feet of her gains a +4 morale bonus on saving throws against charm " +
            "effects. This ability functions only while the paladin is conscious, not if she is " +
            "unconscious or dead.",
            8, "WILL_SAVE", 4));

        // Level 9
        f.add(ClassFeatureDefinition.active(
            "Mercy",
            "At 9th level, the paladin gains another mercy.",
            9));

        // Level 10
        f.add(ClassFeatureDefinition.flatActive(
            "Smite Evil 4/day",
            "At 10th level, the paladin can smite evil four times per day.",
            10, "ATTACK", 1));

        // Level 11
        f.add(ClassFeatureDefinition.active(
            "Aura of Justice",
            "At 11th level, a paladin can expend two uses of her smite evil ability to grant the " +
            "ability to smite evil to all allies within 10 feet, using her bonuses. Allies must " +
            "use this smite evil ability by the start of the paladin's next turn and the bonuses " +
            "last for 1 minute.",
            11));

        // Level 12
        f.add(ClassFeatureDefinition.active(
            "Mercy",
            "At 12th level, the paladin gains another mercy.",
            12));

        // Level 13
        f.add(ClassFeatureDefinition.flatActive(
            "Smite Evil 5/day",
            "At 13th level, the paladin can smite evil five times per day.",
            13, "ATTACK", 1));

        // Level 14
        f.add(ClassFeatureDefinition.passive(
            "Aura of Faith",
            "At 14th level, a paladin's weapons are treated as good-aligned for the purposes of " +
            "overcoming damage reduction. Any attack made against an enemy within 10 feet of her " +
            "is treated as good-aligned for the purposes of overcoming damage reduction.",
            14));

        // Level 15
        f.add(ClassFeatureDefinition.active(
            "Mercy",
            "At 15th level, the paladin gains another mercy.",
            15));

        // Level 16
        f.add(ClassFeatureDefinition.flatActive(
            "Smite Evil 6/day",
            "At 16th level, the paladin can smite evil six times per day.",
            16, "ATTACK", 1));

        // Level 17
        f.add(ClassFeatureDefinition.flatPassive(
            "Aura of Righteousness",
            "At 17th level, a paladin gains DR 5/evil and immunity to compulsion spells and " +
            "spell-like abilities. Each ally within 10 feet of her gains a +4 morale bonus on " +
            "saving throws against compulsion effects. This ability functions only while the " +
            "paladin is conscious, not if she is unconscious or dead.",
            17, "DAMAGE_REDUCTION", 5));

        // Level 18
        f.add(ClassFeatureDefinition.active(
            "Mercy",
            "At 18th level, the paladin gains another mercy.",
            18));

        // Level 19
        f.add(ClassFeatureDefinition.flatActive(
            "Smite Evil 7/day",
            "At 19th level, the paladin can smite evil seven times per day.",
            19, "ATTACK", 1));

        // Level 20
        f.add(ClassFeatureDefinition.flatPassive(
            "Holy Champion",
            "At 20th level, a paladin becomes a conduit for the power of her god. Her DR increases " +
            "to 10/evil. Whenever she uses smite evil and successfully strikes an evil outsider, " +
            "the outsider is also subject to a banishment, using her paladin level as the caster " +
            "level (her weapon and holy symbol automatically count as objects that the subject " +
            "hates). After the banishment effect and the damage from the attack is resolved, " +
            "the smite immediately ends. In addition, whenever she channels positive energy or " +
            "uses lay on hands to heal a creature, she heals the maximum possible amount.",
            20, "DAMAGE_REDUCTION", 10));  // DR 10/evil

        return f;
    }

    // =========================================================================
    // RANGER
    // =========================================================================

    private static List<ClassFeatureDefinition> buildRanger() {
        List<ClassFeatureDefinition> f = new ArrayList<>();

        // Level 1
        f.add(ClassFeatureDefinition.flatPassive(
            "Favored Enemy",
            "At 1st level, a ranger selects a creature type from the ranger favored enemies table. " +
            "He gains a +2 bonus on Bluff, Knowledge, Perception, Sense Motive, and Survival checks " +
            "against creatures of his selected type. Likewise, he gets a +2 bonus on weapon attack " +
            "and damage rolls against them. A ranger may make Knowledge skill checks untrained when " +
            "attempting to identify these creatures.",
            1, "ATTACK", 2));
        f.add(ClassFeatureDefinition.flatPassive(
            "Track",
            "A ranger adds half his level (minimum 1) to Survival skill checks made to follow " +
            "or identify tracks.",
            1, "SURVIVAL", 0));
        f.add(ClassFeatureDefinition.passive(
            "Wild Empathy",
            "A ranger can improve the attitude of an animal. This ability functions just like a " +
            "Diplomacy check made to improve the attitude of a person. The ranger rolls 1d20 and " +
            "adds his ranger level and his Charisma modifier to determine the wild empathy check " +
            "result.",
            1));

        // Level 2
        f.add(ClassFeatureDefinition.passive(
            "Combat Style Feat",
            "At 2nd level, a ranger must select one of two combat styles to pursue: Archery or " +
            "Two-Weapon Combat. The ranger's expertise manifests in the form of bonus feats at " +
            "2nd, 6th, 10th, 14th, and 18th level.",
            2));

        // Level 3
        f.add(ClassFeatureDefinition.passive(
            "Endurance",
            "A ranger gains Endurance as a bonus feat at 3rd level.",
            3));
        f.add(ClassFeatureDefinition.flatPassive(
            "Favored Terrain",
            "At 3rd level, a ranger may select a type of terrain from the Favored Terrains table. " +
            "The ranger gains a +2 bonus on initiative checks and Knowledge (geography), " +
            "Perception, Stealth, and Survival skill checks when he is in this terrain.",
            3, "INITIATIVE", 2));

        // Level 4
        f.add(ClassFeatureDefinition.active(
            "Hunter's Bond",
            "At 4th level, a ranger forms a bond with his hunting companions. This bond can take " +
            "one of two forms. The first is a bond with his companions, allowing him to spend a " +
            "move action to grant half his favored enemy bonus against a single target of the " +
            "appropriate type to all allies within 30 feet who can see or hear him. The second " +
            "option is to form a close bond with an animal companion.",
            4));
        f.add(ClassFeatureDefinition.passive(
            "Spellcasting",
            "Beginning at 4th level, a ranger gains the ability to cast a small number of divine " +
            "spells, which are drawn from the ranger spell list. A ranger must choose and prepare " +
            "his spells in advance.",
            4));

        // Level 5
        f.add(ClassFeatureDefinition.flatPassive(
            "Favored Enemy 2nd",
            "At 5th level and every five levels thereafter (10th, 15th, and 20th level), the " +
            "ranger may select an additional favored enemy. In addition, at each such interval, " +
            "the bonus against any one favored enemy (including the one just selected, if so " +
            "desired) increases by +2.",
            5, "ATTACK", 2));

        // Level 6
        f.add(ClassFeatureDefinition.passive(
            "Combat Style Feat",
            "At 6th level, the ranger gains another combat style feat.",
            6));

        // Level 7
        f.add(ClassFeatureDefinition.passive(
            "Woodland Stride",
            "Starting at 7th level, a ranger may move through any sort of undergrowth (such as " +
            "natural thorns, briars, overgrown areas, and similar terrain) at his normal speed " +
            "and without taking damage or suffering any other impairment.",
            7));

        // Level 8
        f.add(ClassFeatureDefinition.flatPassive(
            "Swift Tracker",
            "Beginning at 8th level, a ranger can move at his normal speed while using Survival " +
            "to follow tracks without taking the normal -5 penalty. He takes only a -10 penalty " +
            "(instead of the normal -20) when moving at up to twice normal speed while tracking.",
            8, "SWIFT_TRACKER", 0));
        f.add(ClassFeatureDefinition.flatPassive(
            "Favored Terrain 2nd",
            "At 8th level, the ranger selects a second favored terrain. In addition, at each " +
            "such interval, the skill bonus of any one previously selected terrain (including the " +
            "one just selected) increases by +2.",
            8, "INITIATIVE", 2));

        // Level 9
        f.add(ClassFeatureDefinition.passive(
            "Evasion",
            "At 9th level, a ranger can avoid even magical and unusual attacks with great agility. " +
            "If he makes a successful Reflex saving throw against an attack that normally deals " +
            "half damage on a successful save, he instead takes no damage.",
            9));

        // Level 10
        f.add(ClassFeatureDefinition.flatPassive(
            "Favored Enemy 3rd",
            "At 10th level, the ranger may select another favored enemy, and bonuses to previous " +
            "favored enemies increase by +2.",
            10, "ATTACK", 2));
        f.add(ClassFeatureDefinition.passive(
            "Combat Style Feat",
            "At 10th level, the ranger gains another combat style feat.",
            10));

        // Level 11
        f.add(ClassFeatureDefinition.active(
            "Quarry",
            "At 11th level, a ranger can, as a standard action, denote one target within his " +
            "line of sight as his quarry. Whenever he is following the tracks of his quarry, a " +
            "ranger can take 10 on his Survival skill checks while moving at normal speed, without " +
            "penalty. In addition, he receives a +2 insight bonus on attack rolls made against " +
            "his quarry, and all critical threats are automatically confirmed.",
            11));

        // Level 12
        f.add(ClassFeatureDefinition.passive(
            "Camouflage",
            "A ranger of 12th level or higher can use the Stealth skill to hide in any of his " +
            "favored terrains, even if the terrain doesn't grant cover or concealment.",
            12));

        // Level 13
        f.add(ClassFeatureDefinition.flatPassive(
            "Favored Terrain 3rd",
            "At 13th level, the ranger selects a third favored terrain. Bonuses to previous " +
            "terrains increase by +2.",
            13, "INITIATIVE", 2));

        // Level 14
        f.add(ClassFeatureDefinition.passive(
            "Combat Style Feat",
            "At 14th level, the ranger gains another combat style feat.",
            14));

        // Level 15
        f.add(ClassFeatureDefinition.flatPassive(
            "Favored Enemy 4th",
            "At 15th level, the ranger may select another favored enemy, and bonuses to previous " +
            "favored enemies increase by +2.",
            15, "ATTACK", 2));

        // Level 16
        f.add(ClassFeatureDefinition.passive(
            "Improved Evasion",
            "At 16th level, the ranger's evasion improves. He still takes no damage on a successful " +
            "Reflex saving throw, but henceforth he takes only half damage on a failed save.",
            16));

        // Level 17
        f.add(ClassFeatureDefinition.passive(
            "Hide in Plain Sight",
            "While in any of his favored terrains, a ranger of 17th level or higher can use the " +
            "Stealth skill even while being observed.",
            17));

        // Level 18
        f.add(ClassFeatureDefinition.flatPassive(
            "Favored Terrain 4th",
            "At 18th level, the ranger selects a fourth favored terrain. Bonuses to previous " +
            "terrains increase by +2.",
            18, "INITIATIVE", 2));
        f.add(ClassFeatureDefinition.passive(
            "Combat Style Feat",
            "At 18th level, the ranger gains another combat style feat.",
            18));

        // Level 19
        f.add(ClassFeatureDefinition.active(
            "Improved Quarry",
            "At 19th level, the ranger's quarry ability improves. He can now designate a quarry " +
            "as a free action, and can now take 20 while using Survival to track his quarry, " +
            "while moving at normal speed without penalty. The insight bonus on attack rolls " +
            "against his quarry increases to +4.",
            19));

        // Level 20
        f.add(ClassFeatureDefinition.flatPassive(
            "Favored Enemy 5th",
            "At 20th level, the ranger may select another favored enemy, and bonuses to all " +
            "previous favored enemies increase by +2.",
            20, "ATTACK", 2));
        f.add(ClassFeatureDefinition.passive(
            "Master Hunter",
            "A ranger of 20th level or higher that hits his favored enemy with a weapon attack " +
            "can, as a free action, make a Survival check to instantly kill that target. The DC " +
            "of this check is equal to 20 + the creature's CR. If the check succeeds, the creature " +
            "dies. The ranger can use this ability once per day against each favored enemy type, " +
            "but not against the same individual creature more than once per day.",
            20));

        return f;
    }

    // =========================================================================
    // DRUID
    // =========================================================================

    private static List<ClassFeatureDefinition> buildDruid() {
        List<ClassFeatureDefinition> f = new ArrayList<>();

        // Level 1
        f.add(ClassFeatureDefinition.passive(
            "Nature Bond",
            "At 1st level, a druid forms a bond with nature. This bond can take one of two forms. " +
            "The first is a close tie to the natural world, granting the druid one of the following " +
            "cleric domains: Air, Animal, Earth, Fire, Plant, Water, or Weather. Spells of the " +
            "chosen domain are in addition to the druid's spell list. The second option is to " +
            "form a close bond with an animal companion.",
            1));
        f.add(ClassFeatureDefinition.flatPassive(
            "Nature Sense",
            "A druid gains a +2 bonus on Knowledge (nature) and Survival checks.",
            1, "KNOWLEDGE_NATURE_SKILL", 2));
        f.add(ClassFeatureDefinition.passive(
            "Orisons",
            "Druids can prepare a number of orisons, or 0-level spells, each day. These spells " +
            "are cast like any other spell, but they are not expended when cast and may be used " +
            "again.",
            1));
        f.add(ClassFeatureDefinition.passive(
            "Wild Empathy",
            "A druid can improve the attitude of an animal. This ability functions just like a " +
            "Diplomacy check to improve the attitude of a person (see Using Skills). The druid " +
            "rolls 1d20 and adds her druid level and her Charisma modifier to determine the wild " +
            "empathy check result.",
            1));

        // Level 2
        f.add(ClassFeatureDefinition.passive(
            "Woodland Stride",
            "Starting at 2nd level, a druid may move through any sort of undergrowth (such as " +
            "natural thorns, briars, overgrown areas, and similar terrain) at her normal speed " +
            "and without taking damage or suffering any other impairment.",
            2));

        // Level 3
        f.add(ClassFeatureDefinition.passive(
            "Trackless Step",
            "Starting at 3rd level, a druid leaves no trail in natural surroundings and cannot " +
            "be tracked. She may choose to leave a trail if so desired.",
            3));

        // Level 4
        f.add(ClassFeatureDefinition.flatPassive(
            "Resist Nature's Lure",
            "Starting at 4th level, a druid gains a +4 bonus on saving throws against the " +
            "spell-like and supernatural abilities of fey. This bonus also applies to spells and " +
            "effects that utilize or target plants, such as blight, entangle, spike growth, " +
            "and warp wood.",
            4, "ALL_SAVES", 4));

        // Level 5
        f.add(ClassFeatureDefinition.active(
            "Wild Shape",
            "At 5th level, a druid gains the ability to turn herself into any Small or Medium " +
            "animal and back again once per day. Her options for new forms include all creatures " +
            "with the animal type. This ability functions like the beast shape I spell, except " +
            "as noted here. At 6th level, she can use wild shape twice per day, and at 7th level " +
            "three times per day. At 8th level, she can assume the form of a Large or Tiny animal " +
            "as beast shape II. At 9th level, she can assume elemental form once per day (as " +
            "elemental body I).",
            5));

        // Level 6
        f.add(ClassFeatureDefinition.active(
            "Wild Shape (2/day)",
            "At 6th level, the druid can use wild shape twice per day.",
            6));

        // Level 7
        f.add(ClassFeatureDefinition.active(
            "Wild Shape (3/day, Beast Shape II)",
            "At 7th level, the druid can use wild shape three times per day and can assume the " +
            "form of a Large or Tiny animal as beast shape II.",
            7));

        // Level 8
        f.add(ClassFeatureDefinition.active(
            "Wild Shape (4/day, Beast Shape III)",
            "At 8th level, the druid can use wild shape four times per day and can assume Large " +
            "forms using beast shape III.",
            8));

        // Level 9
        f.add(ClassFeatureDefinition.passive(
            "Venom Immunity",
            "At 9th level, a druid gains immunity to all poisons.",
            9));

        // Level 10
        f.add(ClassFeatureDefinition.active(
            "Wild Shape (5/day, Elemental Body I)",
            "At 10th level, the druid can use wild shape five times per day and can assume the " +
            "form of a Small or Medium elemental as elemental body I.",
            10));

        // Level 11
        f.add(ClassFeatureDefinition.active(
            "Wild Shape (6/day)",
            "At 11th level, the druid can use wild shape six times per day.",
            11));

        // Level 12
        f.add(ClassFeatureDefinition.active(
            "Wild Shape (7/day, Beast Shape IV, Plant Shape II)",
            "At 12th level, the druid can use wild shape seven times per day and can assume Huge " +
            "forms as beast shape IV, and plant forms as plant shape II.",
            12));

        // Level 13
        f.add(ClassFeatureDefinition.active(
            "A Thousand Faces",
            "At 13th level, a druid gains the ability to change her appearance at will, as if " +
            "using the alter self spell, but only while in her normal form.",
            13));

        // Level 14
        f.add(ClassFeatureDefinition.active(
            "Wild Shape (8/day, Elemental Body III)",
            "At 14th level, the druid can use wild shape eight times per day and can assume the " +
            "form of a Large elemental as elemental body III.",
            14));

        // Level 15
        f.add(ClassFeatureDefinition.passive(
            "Timeless Body",
            "After attaining 15th level, a druid no longer takes ability score penalties for " +
            "aging and cannot be magically aged. Any penalties she may have already incurred, " +
            "however, remain in place. Bonuses still accrue, and the druid still dies of old age " +
            "when her time is up.",
            15));

        // Level 16
        f.add(ClassFeatureDefinition.active(
            "Wild Shape (Unlimited)",
            "At 16th level, the druid can use wild shape an unlimited number of times per day.",
            16));

        return f;
    }
}
