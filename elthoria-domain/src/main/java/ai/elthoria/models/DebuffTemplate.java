package ai.elthoria.models;

import java.util.function.Consumer;

/**
 * Pre-defined debuff templates for common Pathfinder conditions.
 * Each template configures a Buff with the appropriate penalties and effects.
 *
 * Usage:
 * <pre>
 * Buff shaken = DebuffTemplate.SHAKEN.createDebuff();
 * buffService.addBuffToCharacter(character, shaken);
 * </pre>
 */
public enum DebuffTemplate {

    // ===== Fear Conditions =====

    /**
     * Shaken: -2 penalty on attack rolls, saving throws, skill checks, and ability checks.
     */
    SHAKEN("Shaken",
            "A shaken character takes a -2 penalty on attack rolls, saving throws, skill checks, and ability checks.",
            BuffType.CONDITION,
            buff -> {
                buff.addPenalty(UnifiedBonusType.ATTACK, -2);
                buff.addPenalty(UnifiedBonusType.FORTITUDE_SAVE, -2);
                buff.addPenalty(UnifiedBonusType.REFLEX_SAVE, -2);
                buff.addPenalty(UnifiedBonusType.WILL_SAVE, -2);
                buff.addPenalty(UnifiedBonusType.SKILL_CHECK, -2);
                buff.addPenalty(UnifiedBonusType.ABILITY_CHECK, -2);
            }),

    /**
     * Frightened: As shaken, plus the creature flees if possible.
     */
    FRIGHTENED("Frightened",
            "A frightened creature flees from the source of its fear as best it can. Takes -2 penalty on attack rolls, saving throws, skill checks, and ability checks.",
            BuffType.CONDITION,
            buff -> {
                buff.addPenalty(UnifiedBonusType.ATTACK, -2);
                buff.addPenalty(UnifiedBonusType.FORTITUDE_SAVE, -2);
                buff.addPenalty(UnifiedBonusType.REFLEX_SAVE, -2);
                buff.addPenalty(UnifiedBonusType.WILL_SAVE, -2);
                buff.addPenalty(UnifiedBonusType.SKILL_CHECK, -2);
                buff.addPenalty(UnifiedBonusType.ABILITY_CHECK, -2);
            }),

    /**
     * Panicked: As frightened, but drops everything and runs at fastest speed.
     */
    PANICKED("Panicked",
            "A panicked creature must drop anything it holds and flee at top speed. Takes -2 penalty on all rolls. Cowers if cornered.",
            BuffType.CONDITION,
            buff -> {
                buff.addPenalty(UnifiedBonusType.ATTACK, -2);
                buff.addPenalty(UnifiedBonusType.FORTITUDE_SAVE, -2);
                buff.addPenalty(UnifiedBonusType.REFLEX_SAVE, -2);
                buff.addPenalty(UnifiedBonusType.WILL_SAVE, -2);
                buff.addPenalty(UnifiedBonusType.SKILL_CHECK, -2);
                buff.addPenalty(UnifiedBonusType.ABILITY_CHECK, -2);
            }),

    // ===== Fatigue/Exhaustion =====

    /**
     * Fatigued: -2 to Strength and Dexterity, cannot run or charge.
     */
    FATIGUED("Fatigued",
            "A fatigued character can neither run nor charge and takes a -2 penalty to Strength and Dexterity.",
            BuffType.CONDITION,
            buff -> {
                buff.addAbilityPenalty(AbilityType.STRENGTH, -2);
                buff.addAbilityPenalty(AbilityType.DEXTERITY, -2);
            }),

    /**
     * Exhausted: -6 to Strength and Dexterity, moves at half speed.
     */
    EXHAUSTED("Exhausted",
            "An exhausted character moves at half speed, cannot run or charge, and takes a -6 penalty to Strength and Dexterity.",
            BuffType.CONDITION,
            buff -> {
                buff.addAbilityPenalty(AbilityType.STRENGTH, -6);
                buff.addAbilityPenalty(AbilityType.DEXTERITY, -6);
            }),

    // ===== Illness Conditions =====

    /**
     * Sickened: -2 penalty on attack rolls, weapon damage, saving throws, skill checks, and ability checks.
     */
    SICKENED("Sickened",
            "A sickened character takes a -2 penalty on all attack rolls, weapon damage rolls, saving throws, skill checks, and ability checks.",
            BuffType.CONDITION,
            buff -> {
                buff.addPenalty(UnifiedBonusType.ATTACK, -2);
                buff.addPenalty(UnifiedBonusType.DAMAGE_BONUS, -2);
                buff.addPenalty(UnifiedBonusType.FORTITUDE_SAVE, -2);
                buff.addPenalty(UnifiedBonusType.REFLEX_SAVE, -2);
                buff.addPenalty(UnifiedBonusType.WILL_SAVE, -2);
                buff.addPenalty(UnifiedBonusType.SKILL_CHECK, -2);
                buff.addPenalty(UnifiedBonusType.ABILITY_CHECK, -2);
            }),

    /**
     * Nauseated: Can only take a single move action, no attacks, casting, or concentration.
     */
    NAUSEATED("Nauseated",
            "A nauseated creature is unable to attack, cast spells, concentrate, or do anything else requiring attention. Can only take a single move action per turn.",
            BuffType.CONDITION,
            buff -> {
                // Nauseated doesn't have numeric penalties - it's an action restriction
                // Adding a placeholder penalty for tracking purposes
                buff.addPenalty(UnifiedBonusType.ATTACK, -99); // Effectively can't attack
            }),

    // ===== Ability Damage/Drain =====

    /**
     * Strength Damage: -2 to Strength ability score.
     */
    STRENGTH_DAMAGE("Strength Damage (-2)",
            "You have taken 2 points of Strength damage.",
            BuffType.DEBUFF,
            buff -> buff.addAbilityPenalty(AbilityType.STRENGTH, -2)),

    /**
     * Dexterity Damage: -2 to Dexterity ability score.
     */
    DEXTERITY_DAMAGE("Dexterity Damage (-2)",
            "You have taken 2 points of Dexterity damage.",
            BuffType.DEBUFF,
            buff -> buff.addAbilityPenalty(AbilityType.DEXTERITY, -2)),

    /**
     * Constitution Damage: -2 to Constitution ability score.
     */
    CONSTITUTION_DAMAGE("Constitution Damage (-2)",
            "You have taken 2 points of Constitution damage.",
            BuffType.DEBUFF,
            buff -> buff.addAbilityPenalty(AbilityType.CONSTITUTION, -2)),

    /**
     * Intelligence Damage: -2 to Intelligence ability score.
     */
    INTELLIGENCE_DAMAGE("Intelligence Damage (-2)",
            "You have taken 2 points of Intelligence damage.",
            BuffType.DEBUFF,
            buff -> buff.addAbilityPenalty(AbilityType.INTELLIGENCE, -2)),

    /**
     * Wisdom Damage: -2 to Wisdom ability score.
     */
    WISDOM_DAMAGE("Wisdom Damage (-2)",
            "You have taken 2 points of Wisdom damage.",
            BuffType.DEBUFF,
            buff -> buff.addAbilityPenalty(AbilityType.WISDOM, -2)),

    /**
     * Charisma Damage: -2 to Charisma ability score.
     */
    CHARISMA_DAMAGE("Charisma Damage (-2)",
            "You have taken 2 points of Charisma damage.",
            BuffType.DEBUFF,
            buff -> buff.addAbilityPenalty(AbilityType.CHARISMA, -2)),

    // ===== Combat Conditions =====

    /**
     * Entangled: -2 attack, -4 Dex, half speed.
     */
    ENTANGLED("Entangled",
            "An entangled creature moves at half speed, cannot run or charge, and takes a -2 penalty on attack rolls and a -4 penalty to Dexterity.",
            BuffType.CONDITION,
            buff -> {
                buff.addPenalty(UnifiedBonusType.ATTACK, -2);
                buff.addAbilityPenalty(AbilityType.DEXTERITY, -4);
            }),

    /**
     * Grappled: -4 Dex, -2 attack (except to grapple/escape).
     */
    GRAPPLED("Grappled",
            "A grappled creature is restrained by another creature. Takes -4 penalty to Dexterity and -2 penalty on attack rolls.",
            BuffType.CONDITION,
            buff -> {
                buff.addAbilityPenalty(AbilityType.DEXTERITY, -4);
                buff.addPenalty(UnifiedBonusType.ATTACK, -2);
            }),

    /**
     * Pinned: -4 AC, loses Dex bonus to AC.
     */
    PINNED("Pinned",
            "A pinned creature is tightly bound and takes a -4 penalty to AC. Cannot move or take most actions.",
            BuffType.CONDITION,
            buff -> {
                buff.addPenalty(UnifiedBonusType.ARMOR_CLASS, -4);
                buff.addPenalty(UnifiedBonusType.DEX_AC_BONUS, -99); // Loses Dex to AC
            }),

    /**
     * Prone: -4 melee attack penalty, can't use ranged except crossbow.
     */
    PRONE("Prone",
            "A prone creature takes a -4 penalty on melee attack rolls. Gains +4 AC vs ranged attacks, -4 AC vs melee.",
            BuffType.CONDITION,
            buff -> buff.addPenalty(UnifiedBonusType.ATTACK, -4)),

    /**
     * Stunned: -2 AC, loses Dex bonus, drops items.
     */
    STUNNED("Stunned",
            "A stunned creature drops everything held, can't take actions, takes a -2 penalty to AC, and loses Dexterity bonus to AC.",
            BuffType.CONDITION,
            buff -> {
                buff.addPenalty(UnifiedBonusType.ARMOR_CLASS, -2);
                buff.addPenalty(UnifiedBonusType.DEX_AC_BONUS, -99); // Loses Dex to AC
            }),

    /**
     * Dazed: Cannot act, no penalty to AC.
     */
    DAZED("Dazed",
            "A dazed creature can take no actions but has no penalty to AC.",
            BuffType.CONDITION,
            buff -> {
                // Dazed is an action restriction, not a numeric penalty
            }),

    /**
     * Flat-footed: Loses Dex bonus to AC, can't use Uncanny Dodge.
     */
    FLAT_FOOTED("Flat-Footed",
            "A flat-footed creature has not yet acted in combat and loses Dexterity bonus to AC.",
            BuffType.CONDITION,
            buff -> buff.addPenalty(UnifiedBonusType.DEX_AC_BONUS, -99)),

    // ===== Sensory Conditions =====

    /**
     * Blinded: -2 AC, loses Dex bonus, -4 most Str/Dex skills, opponents get +2 attack.
     */
    BLINDED("Blinded",
            "A blinded creature takes a -2 penalty to AC, loses Dexterity bonus to AC, and takes a -4 penalty on most Strength and Dexterity-based skill checks.",
            BuffType.CONDITION,
            buff -> {
                buff.addPenalty(UnifiedBonusType.ARMOR_CLASS, -2);
                buff.addPenalty(UnifiedBonusType.DEX_AC_BONUS, -99);
                buff.addPenalty(UnifiedBonusType.SKILL_CHECK, AbilityType.STRENGTH, -4);
                buff.addPenalty(UnifiedBonusType.SKILL_CHECK, AbilityType.DEXTERITY, -4);
            }),

    /**
     * Deafened: -4 initiative, auto-fail Perception checks for hearing, 20% spell failure.
     */
    DEAFENED("Deafened",
            "A deafened character cannot hear, takes a -4 penalty to initiative, and has a 20% chance of spell failure.",
            BuffType.CONDITION,
            buff -> buff.addPenalty(UnifiedBonusType.INITIATIVE, -4)),

    // ===== Stealth/Invisibility Conditions =====

    /**
     * Invisible: Total concealment (50% miss chance). +2 attack bonus.
     * Breaks immediately upon attacking (use GREATER_INVISIBILITY for persistent).
     * DC 20 Perception to notice within 30ft. Moving: -20 Stealth. Stationary: +40 Stealth.
     */
    INVISIBLE("Invisible",
            "An invisible creature has total concealment (50% miss chance). Gains +2 to attack. DC 20 Perception to notice within 30ft. Invisibility breaks upon attacking.",
            BuffType.CONDITION,
            buff -> {
                buff.addEffect(UnifiedBonusType.ATTACK, 2); // +2 attack from invisibility
                // Note: 50% miss chance and stealth bonuses are handled by combat system, not as buff penalties
            }),

    /**
     * Greater Invisibility: As Invisible, but does not break on attack.
     * Total concealment (50% miss chance). +2 attack bonus.
     */
    GREATER_INVISIBILITY("Greater Invisibility",
            "As invisibility, but the creature remains invisible even when attacking. Total concealment (50% miss chance), +2 to attack.",
            BuffType.CONDITION,
            buff -> {
                buff.addEffect(UnifiedBonusType.ATTACK, 2); // +2 attack from invisibility
                // Note: 50% miss chance handled by combat system
            }),

    /**
     * Hiding: Using Stealth skill to remain undetected.
     * Stealth check result becomes DC for Perception checks to detect.
     */
    HIDING("Hiding",
            "Using the Stealth skill to remain hidden. Opposed by enemy Perception checks.",
            BuffType.CONDITION,
            buff -> {
                // Hiding doesn't have numeric penalties - detection is based on skill checks
            }),

    /**
     * Concealment 20%: Partial concealment from dim light, fog, etc.
     * 20% miss chance on attacks.
     */
    CONCEALED_20("Concealed (20%)",
            "Partial concealment from dim light, fog, or similar effects. 20% miss chance on attacks against this creature.",
            BuffType.CONDITION,
            buff -> {
                // Miss chance handled by combat system, not as buff penalty
            }),

    /**
     * Concealment 50%: Total concealment from darkness, deeper darkness, etc.
     * 50% miss chance on attacks. Attacker must guess correct square.
     */
    CONCEALED_50("Concealed (50%)",
            "Total concealment from darkness or similar effects. 50% miss chance on attacks. Must guess correct square to attack.",
            BuffType.CONDITION,
            buff -> {
                // Miss chance handled by combat system, not as buff penalty
            }),

    /**
     * Detected: Previously stealthed creature that has been noticed.
     * No longer hidden, but may still have concealment.
     */
    DETECTED("Detected",
            "A previously hidden creature that has been detected. The creature's location is known but they may still have concealment.",
            BuffType.CONDITION,
            buff -> {
                // Detected is a marker condition, no penalties
            }),

    // ===== Curse Examples =====

    /**
     * Bestow Curse (Attack): -4 penalty on attack rolls.
     */
    CURSED_ATTACK("Cursed (Attack)",
            "Bestow Curse effect: -4 penalty on attack rolls.",
            BuffType.CURSE,
            buff -> buff.addPenalty(UnifiedBonusType.ATTACK, -4)),

    /**
     * Bestow Curse (Saves): -4 penalty on saving throws.
     */
    CURSED_SAVES("Cursed (Saves)",
            "Bestow Curse effect: -4 penalty on saving throws.",
            BuffType.CURSE,
            buff -> {
                buff.addPenalty(UnifiedBonusType.FORTITUDE_SAVE, -4);
                buff.addPenalty(UnifiedBonusType.REFLEX_SAVE, -4);
                buff.addPenalty(UnifiedBonusType.WILL_SAVE, -4);
            }),

    /**
     * Bestow Curse (Ability): -6 penalty to one ability score.
     */
    CURSED_STRENGTH("Cursed (Strength)",
            "Bestow Curse effect: -6 penalty to Strength.",
            BuffType.CURSE,
            buff -> buff.addAbilityPenalty(AbilityType.STRENGTH, -6)),

    CURSED_DEXTERITY("Cursed (Dexterity)",
            "Bestow Curse effect: -6 penalty to Dexterity.",
            BuffType.CURSE,
            buff -> buff.addAbilityPenalty(AbilityType.DEXTERITY, -6)),

    CURSED_CONSTITUTION("Cursed (Constitution)",
            "Bestow Curse effect: -6 penalty to Constitution.",
            BuffType.CURSE,
            buff -> buff.addAbilityPenalty(AbilityType.CONSTITUTION, -6)),

    CURSED_INTELLIGENCE("Cursed (Intelligence)",
            "Bestow Curse effect: -6 penalty to Intelligence.",
            BuffType.CURSE,
            buff -> buff.addAbilityPenalty(AbilityType.INTELLIGENCE, -6)),

    CURSED_WISDOM("Cursed (Wisdom)",
            "Bestow Curse effect: -6 penalty to Wisdom.",
            BuffType.CURSE,
            buff -> buff.addAbilityPenalty(AbilityType.WISDOM, -6)),

    CURSED_CHARISMA("Cursed (Charisma)",
            "Bestow Curse effect: -6 penalty to Charisma.",
            BuffType.CURSE,
            buff -> buff.addAbilityPenalty(AbilityType.CHARISMA, -6)),

    // ===== Environmental =====

    /**
     * Slowed: Half speed, -1 attack, AC, Reflex.
     */
    SLOWED("Slowed",
            "A slowed creature moves at half speed and takes a -1 penalty on attack rolls, AC, and Reflex saves.",
            BuffType.CONDITION,
            buff -> {
                buff.addPenalty(UnifiedBonusType.ATTACK, -1);
                buff.addPenalty(UnifiedBonusType.ARMOR_CLASS, -1);
                buff.addPenalty(UnifiedBonusType.REFLEX_SAVE, -1);
            }),

    /**
     * Energy Drained (1 negative level): -1 to attacks, saves, skills, ability checks, and effective level.
     */
    NEGATIVE_LEVEL("Negative Level",
            "Each negative level gives a creature -1 on all ability checks, attack rolls, CMB, CMD, saving throws, and skill checks.",
            BuffType.CONDITION,
            buff -> {
                buff.addPenalty(UnifiedBonusType.ATTACK, -1);
                buff.addPenalty(UnifiedBonusType.FORTITUDE_SAVE, -1);
                buff.addPenalty(UnifiedBonusType.REFLEX_SAVE, -1);
                buff.addPenalty(UnifiedBonusType.WILL_SAVE, -1);
                buff.addPenalty(UnifiedBonusType.SKILL_CHECK, -1);
                buff.addPenalty(UnifiedBonusType.ABILITY_CHECK, -1);
                buff.addPenalty(UnifiedBonusType.CMB, -1);
                buff.addPenalty(UnifiedBonusType.CMD, -1);
            }),

    // ===== Missing PF1e Conditions =====

    /**
     * Staggered: Can only take a single move or standard action each round (not both, no full-round).
     * Automatically applied at exactly 0 HP.
     */
    STAGGERED("Staggered",
            "A staggered creature may take a single move action or standard action each round (but not both, nor can it take full-round actions). Can still take free, swift, and immediate actions.",
            BuffType.CONDITION,
            buff -> {
                // Action restriction - no numeric penalty; enforced by action economy tracker
            }),

    /**
     * Confused: Cannot act normally. Each round, roll d100:
     * 01-25: Act normally. 26-50: Do nothing but babble. 51-75: Deal 1d8+STR to self.
     * 76-100: Attack nearest creature.
     */
    CONFUSED("Confused",
            "A confused creature cannot act normally. Each round roll d100: 01-25 act normally, 26-50 do nothing, 51-75 deal 1d8+STR to self, 76-100 attack nearest creature. Cannot make AoO.",
            BuffType.CONDITION,
            buff -> {
                // Behavioral effect - no numeric penalty; resolved by combat system
            }),

    /**
     * Cowering: Frozen in fear. -2 AC, no Dex bonus to AC. Cannot take actions.
     */
    COWERING("Cowering",
            "The character is frozen in fear, loses Dex bonus, and takes a -2 penalty to AC. Can take no actions.",
            BuffType.CONDITION,
            buff -> {
                buff.addPenalty(UnifiedBonusType.ARMOR_CLASS, -2);
                buff.addPenalty(UnifiedBonusType.DEX_AC_BONUS, -99);
            }),

    /**
     * Helpless: Effectively has DEX of 0 (-5 modifier). Can be coup de graced.
     * Melee attackers get +4 to hit. Subject to coup de grace.
     */
    HELPLESS("Helpless",
            "A helpless character is paralyzed, held, bound, sleeping, unconscious, or otherwise at the mercy of opponents. Effectively DEX 0 (-5 modifier to AC). Melee attacks gain +4. Subject to coup de grace.",
            BuffType.CONDITION,
            buff -> {
                buff.addPenalty(UnifiedBonusType.DEX_AC_BONUS, -99);
                buff.addAbilityPenalty(AbilityType.DEXTERITY, -99);
            }),

    /**
     * Petrified: Turned to stone. Effectively a statue. Considered unconscious.
     * If broken while petrified, must be repaired before being restored to flesh.
     */
    PETRIFIED("Petrified",
            "A petrified character has been turned to stone and is considered unconscious. If the statue is broken or damaged, the body is similarly harmed when the creature is returned to normal.",
            BuffType.CONDITION,
            buff -> {
                // Treated as helpless; physical stats effectively meaningless while stone
                buff.addPenalty(UnifiedBonusType.DEX_AC_BONUS, -99);
            }),

    /**
     * Incorporeal: No physical body. Immune to non-magical, non-force attacks.
     * 50% miss chance on corporeal attacks (even magic). Can move through solid objects.
     */
    INCORPOREAL("Incorporeal",
            "An incorporeal creature has no physical body. Immune to all nonmagical attack forms. Has a 50% chance to ignore damage from corporeal magical attacks (except force effects). Can pass through solid objects.",
            BuffType.CONDITION,
            buff -> {
                // Defensive benefits - marker condition with miss chance handled by combat system
            }),

    /**
     * Paralyzed: Frozen, unable to move or act. Effective DEX and STR of 0.
     * Helpless. Flyers fall. Swimmers may drown.
     */
    PARALYZED("Paralyzed",
            "A paralyzed character is frozen in place and unable to move or act. Has effective Dexterity and Strength of 0 and is helpless. Can take purely mental actions. Flying creatures fall. Swimming creatures may drown.",
            BuffType.CONDITION,
            buff -> {
                buff.addAbilityPenalty(AbilityType.STRENGTH, -99);
                buff.addAbilityPenalty(AbilityType.DEXTERITY, -99);
                buff.addPenalty(UnifiedBonusType.DEX_AC_BONUS, -99);
            }),

    /**
     * Nauseated: Can only take a single move action per turn. Cannot attack, cast spells, concentrate,
     * or do anything else requiring attention.
     */
    NAUSEATED_FULL("Nauseated",
            "Creatures with the nauseated condition experience stomach distress. Nauseated creatures are unable to attack, cast spells, concentrate on spells, or do anything else requiring attention. Can only take a single move action per turn.",
            BuffType.CONDITION,
            buff -> {
                // Action restriction - enforced by action economy tracker
                // Represented mechanically as inability to attack
                buff.addPenalty(UnifiedBonusType.ATTACK, -99);
            }),

    /**
     * Ability Drained: Permanent ability score reduction (not ability damage).
     * Only restored by restoration spells.
     */
    ABILITY_DRAIN("Ability Drain",
            "Ability drain permanently reduces one or more ability scores. It can only be restored through restoration, greater restoration, or similar magic.",
            BuffType.CONDITION,
            buff -> {
                // Applied per-ability-type when used; base template is a marker
            });

    private final String name;
    private final String description;
    private final BuffType buffType;
    private final Consumer<Buff> configurator;

    DebuffTemplate(String name, String description, BuffType buffType, Consumer<Buff> configurator) {
        this.name = name;
        this.description = description;
        this.buffType = buffType;
        this.configurator = configurator;
    }

    /**
     * Creates a new Buff instance configured with this template's penalties.
     */
    public Buff createDebuff() {
        return createDebuff(0); // No duration by default
    }

    /**
     * Creates a new Buff instance configured with this template's penalties and specified duration.
     * @param duration The duration in rounds (0 = permanent until removed)
     */
    public Buff createDebuff(int duration) {
        Buff buff = Buff.builder()
                .name(this.name)
                .description(this.description)
                .buffType(this.buffType)
                .duration(duration)
                .build();

        // Apply the penalties
        configurator.accept(buff);

        return buff;
    }

    /**
     * Creates a new Buff with a custom name, using this template's effects.
     */
    public Buff createDebuff(String customName, int duration) {
        Buff buff = Buff.builder()
                .name(customName)
                .description(this.description)
                .buffType(this.buffType)
                .duration(duration)
                .build();

        configurator.accept(buff);
        return buff;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BuffType getBuffType() {
        return buffType;
    }
}
