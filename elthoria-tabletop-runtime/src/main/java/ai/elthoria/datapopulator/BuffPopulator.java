package ai.elthoria.datapopulator;

import ai.elthoria.models.AbilityType;
import ai.elthoria.models.Buff;
import ai.elthoria.models.UnifiedBonusType;
import ai.elthoria.repositories.BuffRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Populates common Pathfinder-style buffs for testing.
 *
 * TWEAK THIS FILE TO:
 * - Add custom buffs
 * - Modify buff effects and durations
 * - Create scenario-specific buffs
 */
@Component
@Transactional
public class BuffPopulator extends BaseDataPopulator {

    @Autowired
    private BuffRepository buffRepository;

    @Override
    public String getName() {
        return "Buffs";
    }

    @Override
    public String getDescription() {
        return "Populates common buffs for testing (Bull's Strength, Haste, Bless, etc.)";
    }

    @Override
    public boolean isPopulated() {
        return buffRepository.count() >= getBuffDefinitions().size();
    }

    @Override
    public int getExistingCount() {
        return (int) buffRepository.count();
    }

    @Override
    public void clear() {
        logger.info("Clearing buffs");
        buffRepository.deleteAll();
        entityManager.flush();
    }

    @Override
    protected List<PopulatedEntity> doPopulate() {
        List<PopulatedEntity> entities = new ArrayList<>();

        for (BuffDefinition def : getBuffDefinitions()) {
            try {
                Buff buff = createBuff(def);
                buff = persistEntity(buff);

                entities.add(createEntity(
                    "Buff",
                    buff.getId(),
                    buff.getName(),
                    String.format("Duration: %d rounds, Effects: %d",
                        def.duration, def.effects.size())
                ));

                logger.info("Created buff: {} ({} effects, {} rounds)",
                    buff.getName(), buff.getEffects().size(), buff.getDuration());
            } catch (Exception e) {
                logger.error("Failed to create buff: {}", def.name, e);
            }
        }

        return entities;
    }

    private Buff createBuff(BuffDefinition def) {
        Buff buff = Buff.builder()
            .name(def.name)
            .description(def.description)
            .duration(def.duration)
            .build();

        // Add all effects
        for (BuffEffect effect : def.effects) {
            if (effect.targetType != null) {
                buff.addEffect(effect.bonusType, effect.targetType, effect.value);
            } else if (effect.deriveAttackBonusFromBaseAttackAt >= 0) {
                buff.addEffect(effect.bonusType, effect.value, effect.deriveAttackBonusFromBaseAttackAt);
            } else {
                buff.addEffect(effect.bonusType, effect.abilityType, effect.value);
            }
        }

        buff.updateRelationships();
        return buff;
    }

    /**
     * ==========================================
     * TWEAK THIS METHOD TO ADD/MODIFY BUFFS
     * ==========================================
     */
    private List<BuffDefinition> getBuffDefinitions() {
        List<BuffDefinition> buffs = new ArrayList<>();

        // =====================
        // ABILITY SCORE BUFFS
        // =====================

        // Bull's Strength - +4 Enhancement to Strength
        buffs.add(new BuffDefinition(
            "Bull's Strength",
            "The subject becomes stronger. The spell grants a +4 enhancement bonus to Strength.",
            10, // 1 min/level at CL 3
            List.of(new BuffEffect(UnifiedBonusType.ENHANCEMENT, AbilityType.STRENGTH, 4))
        ));

        // Cat's Grace - +4 Enhancement to Dexterity
        buffs.add(new BuffDefinition(
            "Cat's Grace",
            "The subject becomes more agile. The spell grants a +4 enhancement bonus to Dexterity.",
            10,
            List.of(new BuffEffect(UnifiedBonusType.ENHANCEMENT, AbilityType.DEXTERITY, 4))
        ));

        // Bear's Endurance - +4 Enhancement to Constitution
        buffs.add(new BuffDefinition(
            "Bear's Endurance",
            "The subject becomes healthier. The spell grants a +4 enhancement bonus to Constitution.",
            10,
            List.of(new BuffEffect(UnifiedBonusType.ENHANCEMENT, AbilityType.CONSTITUTION, 4))
        ));

        // Fox's Cunning - +4 Enhancement to Intelligence
        buffs.add(new BuffDefinition(
            "Fox's Cunning",
            "The subject becomes smarter. The spell grants a +4 enhancement bonus to Intelligence.",
            10,
            List.of(new BuffEffect(UnifiedBonusType.ENHANCEMENT, AbilityType.INTELLIGENCE, 4))
        ));

        // Owl's Wisdom - +4 Enhancement to Wisdom
        buffs.add(new BuffDefinition(
            "Owl's Wisdom",
            "The subject becomes wiser. The spell grants a +4 enhancement bonus to Wisdom.",
            10,
            List.of(new BuffEffect(UnifiedBonusType.ENHANCEMENT, AbilityType.WISDOM, 4))
        ));

        // Eagle's Splendor - +4 Enhancement to Charisma
        buffs.add(new BuffDefinition(
            "Eagle's Splendor",
            "The subject becomes more charismatic. The spell grants a +4 enhancement bonus to Charisma.",
            10,
            List.of(new BuffEffect(UnifiedBonusType.ENHANCEMENT, AbilityType.CHARISMA, 4))
        ));

        // =====================
        // COMBAT BUFFS
        // =====================

        // Bless - +1 Morale to attack rolls and saves vs fear
        buffs.add(new BuffDefinition(
            "Bless",
            "Bless fills your allies with courage. Each ally gains a +1 morale bonus on attack rolls and on saving throws against fear effects.",
            10,
            List.of(
                new BuffEffect(UnifiedBonusType.MORALE, UnifiedBonusType.ATTACK, 1),
                new BuffEffect(UnifiedBonusType.MORALE, UnifiedBonusType.ALL_SAVES, 1)
            )
        ));

        // Prayer - +1 Luck to attack, damage, saves, and skills
        buffs.add(new BuffDefinition(
            "Prayer",
            "You bring special favor upon yourself and your allies while bringing disfavor to your enemies.",
            7, // 1 round/level at CL 7
            List.of(
                new BuffEffect(UnifiedBonusType.LUCK, UnifiedBonusType.ATTACK, 1),
                new BuffEffect(UnifiedBonusType.LUCK, UnifiedBonusType.DAMAGE_BONUS, 1),
                new BuffEffect(UnifiedBonusType.LUCK, UnifiedBonusType.ALL_SAVES, 1),
                new BuffEffect(UnifiedBonusType.LUCK, UnifiedBonusType.SKILL_CHECK, 1)
            )
        ));

        // Heroism - +2 Morale to attack, saves, and skills
        buffs.add(new BuffDefinition(
            "Heroism",
            "This spell imbues a single creature with great bravery and morale in battle.",
            100, // 10 min/level at CL 10
            List.of(
                new BuffEffect(UnifiedBonusType.MORALE, UnifiedBonusType.ATTACK, 2),
                new BuffEffect(UnifiedBonusType.MORALE, UnifiedBonusType.ALL_SAVES, 2),
                new BuffEffect(UnifiedBonusType.MORALE, UnifiedBonusType.SKILL_CHECK, 2)
            )
        ));

        // Greater Heroism - +4 Morale to attack, saves, and skills, plus temp HP
        buffs.add(new BuffDefinition(
            "Greater Heroism",
            "This spell functions like heroism, except the creature gains a +4 morale bonus and immunity to fear.",
            100,
            List.of(
                new BuffEffect(UnifiedBonusType.MORALE, UnifiedBonusType.ATTACK, 4),
                new BuffEffect(UnifiedBonusType.MORALE, UnifiedBonusType.ALL_SAVES, 4),
                new BuffEffect(UnifiedBonusType.MORALE, UnifiedBonusType.SKILL_CHECK, 4)
            )
        ));

        // Haste - +1 attack, +1 AC, +1 Reflex, +30 speed, +1 extra attack at highest BAB
        buffs.add(new BuffDefinition(
            "Haste",
            "The transmuted creatures move and act more quickly than normal.",
            7, // 1 round/level
            List.of(
                new BuffEffect(UnifiedBonusType.DODGE, UnifiedBonusType.ARMOR_CLASS, 1),
                new BuffEffect(UnifiedBonusType.ATTACK, 1),
                new BuffEffect(UnifiedBonusType.REFLEX_SAVE, 1),
                new BuffEffect(UnifiedBonusType.ENHANCEMENT, UnifiedBonusType.SPEED, 30),
                new BuffEffect(UnifiedBonusType.ADDITIONAL_MAIN_HAND_ATTACK, 1, 0)
            )
        ));

        // Divine Favor - +1 to +3 Luck bonus to attack and damage (scaling)
        buffs.add(new BuffDefinition(
            "Divine Favor",
            "Calling upon the strength and wisdom of a deity, you gain a +1 luck bonus on attack and weapon damage rolls for every three caster levels you have.",
            10, // 1 minute
            List.of(
                new BuffEffect(UnifiedBonusType.LUCK, UnifiedBonusType.ATTACK, 2),
                new BuffEffect(UnifiedBonusType.LUCK, UnifiedBonusType.DAMAGE_BONUS, 2)
            )
        ));

        // Divine Power - +1 attack per 4 levels, +6 Str, temp HP
        buffs.add(new BuffDefinition(
            "Divine Power",
            "Calling upon the divine power of your patron, you imbue yourself with strength and skill in combat.",
            7, // 1 round/level
            List.of(
                new BuffEffect(UnifiedBonusType.ENHANCEMENT, AbilityType.STRENGTH, 6),
                new BuffEffect(UnifiedBonusType.LUCK, UnifiedBonusType.ATTACK, 1),
                new BuffEffect(UnifiedBonusType.HIT_POINTS, 12)
            )
        ));

        // =====================
        // DEFENSIVE BUFFS
        // =====================

        // Shield of Faith - +2 to +5 Deflection to AC
        buffs.add(new BuffDefinition(
            "Shield of Faith",
            "This spell creates a shimmering, magical field around the target that averts and deflects attacks.",
            10, // 1 minute/level
            List.of(new BuffEffect(UnifiedBonusType.DEFLECTION, UnifiedBonusType.ARMOR_CLASS, 3))
        ));

        // Mage Armor - +4 Armor bonus to AC
        buffs.add(new BuffDefinition(
            "Mage Armor",
            "An invisible but tangible field of force surrounds the subject, providing a +4 armor bonus to AC.",
            600, // 1 hour/level
            List.of(new BuffEffect(UnifiedBonusType.ARMOR, UnifiedBonusType.ARMOR_CLASS, 4))
        ));

        // Barkskin - +2 to +5 Enhancement to Natural Armor
        buffs.add(new BuffDefinition(
            "Barkskin",
            "Barkskin toughens a creature's skin. The enhancement bonus increases by 1 for every three caster levels above 3rd.",
            100, // 10 min/level
            List.of(new BuffEffect(UnifiedBonusType.ENHANCEMENT, UnifiedBonusType.NATURAL, 3))
        ));

        // Protection from Evil - +2 Deflection AC, +2 Resistance saves vs evil
        buffs.add(new BuffDefinition(
            "Protection from Evil",
            "This spell wards a creature from attacks by evil creatures.",
            10, // 1 min/level
            List.of(
                new BuffEffect(UnifiedBonusType.DEFLECTION, UnifiedBonusType.ARMOR_CLASS, 2),
                new BuffEffect(UnifiedBonusType.MORALE, UnifiedBonusType.ALL_SAVES, 2)
            )
        ));

        // Stoneskin - DR 10/adamantine
        buffs.add(new BuffDefinition(
            "Stoneskin",
            "The subject gains damage reduction 10/adamantine.",
            100, // 10 min/level or until discharged
            List.of(new BuffEffect(UnifiedBonusType.DAMAGE_REDUCTION, 10))
        ));

        // =====================
        // SAVING THROW BUFFS
        // =====================

        // Resistance - +1 Resistance to all saves
        buffs.add(new BuffDefinition(
            "Resistance",
            "You imbue the subject with magical energy that protects it from harm.",
            10, // 1 minute
            List.of(new BuffEffect(UnifiedBonusType.INSIGHT, UnifiedBonusType.ALL_SAVES, 1))
        ));

        // Cloak of Resistance +1
        buffs.add(new BuffDefinition(
            "Cloak of Resistance +1",
            "A magical cloak that grants resistance to all saving throws.",
            -1, // Permanent (equipment)
            List.of(new BuffEffect(UnifiedBonusType.INSIGHT, UnifiedBonusType.ALL_SAVES, 1))
        ));

        // Cloak of Resistance +2
        buffs.add(new BuffDefinition(
            "Cloak of Resistance +2",
            "A magical cloak that grants resistance to all saving throws.",
            -1, // Permanent (equipment)
            List.of(new BuffEffect(UnifiedBonusType.INSIGHT, UnifiedBonusType.ALL_SAVES, 2))
        ));

        // Cloak of Resistance +3
        buffs.add(new BuffDefinition(
            "Cloak of Resistance +3",
            "A magical cloak that grants resistance to all saving throws.",
            -1, // Permanent (equipment)
            List.of(new BuffEffect(UnifiedBonusType.INSIGHT, UnifiedBonusType.ALL_SAVES, 3))
        ));

        // =====================
        // RAGE AND MORALE
        // =====================

        // Rage (Barbarian) - +4 Morale Str/Con, +2 Will, -2 AC
        buffs.add(new BuffDefinition(
            "Rage",
            "A barbarian's rage grants bonuses to Strength and Constitution but imposes a penalty to AC.",
            10, // Varies based on Con
            List.of(
                new BuffEffect(UnifiedBonusType.MORALE, AbilityType.STRENGTH, 4),
                new BuffEffect(UnifiedBonusType.MORALE, AbilityType.CONSTITUTION, 4),
                new BuffEffect(UnifiedBonusType.MORALE, UnifiedBonusType.WILL_SAVE, 2)
            )
        ));

        // Greater Rage - +6 Morale Str/Con, +3 Will
        buffs.add(new BuffDefinition(
            "Greater Rage",
            "A barbarian's greater rage provides even more powerful bonuses.",
            10,
            List.of(
                new BuffEffect(UnifiedBonusType.MORALE, AbilityType.STRENGTH, 6),
                new BuffEffect(UnifiedBonusType.MORALE, AbilityType.CONSTITUTION, 6),
                new BuffEffect(UnifiedBonusType.MORALE, UnifiedBonusType.WILL_SAVE, 3)
            )
        ));

        // Inspire Courage +2 (Bard)
        buffs.add(new BuffDefinition(
            "Inspire Courage +2",
            "A bard's inspire courage grants a competence bonus on attack rolls and a morale bonus on saving throws against charm and fear effects.",
            -1, // Lasts as long as bard performs
            List.of(
                new BuffEffect(UnifiedBonusType.COMPETENCE, UnifiedBonusType.ATTACK, 2),
                new BuffEffect(UnifiedBonusType.COMPETENCE, UnifiedBonusType.DAMAGE_BONUS, 2),
                new BuffEffect(UnifiedBonusType.MORALE, UnifiedBonusType.ALL_SAVES, 2)
            )
        ));

        // =====================
        // DEBUFFS / PENALTIES
        // =====================

        // Slow
        buffs.add(new BuffDefinition(
            "Slow",
            "An affected creature moves and attacks at a drastically slowed rate.",
            7, // 1 round/level
            List.of(
                new BuffEffect(UnifiedBonusType.PENALTY, UnifiedBonusType.ATTACK, -1),
                new BuffEffect(UnifiedBonusType.PENALTY, UnifiedBonusType.ARMOR_CLASS, -1),
                new BuffEffect(UnifiedBonusType.PENALTY, UnifiedBonusType.REFLEX_SAVE, -1)
            )
        ));

        // Shaken
        buffs.add(new BuffDefinition(
            "Shaken",
            "A shaken character takes a -2 penalty on attack rolls, saving throws, skill checks, and ability checks.",
            10,
            List.of(
                new BuffEffect(UnifiedBonusType.PENALTY, UnifiedBonusType.ATTACK, -2),
                new BuffEffect(UnifiedBonusType.PENALTY, UnifiedBonusType.ALL_SAVES, -2),
                new BuffEffect(UnifiedBonusType.PENALTY, UnifiedBonusType.SKILL_CHECK, -2)
            )
        ));

        // Sickened
        buffs.add(new BuffDefinition(
            "Sickened",
            "A sickened character takes a -2 penalty on all attack rolls, weapon damage rolls, saving throws, skill checks, and ability checks.",
            10,
            List.of(
                new BuffEffect(UnifiedBonusType.PENALTY, UnifiedBonusType.ATTACK, -2),
                new BuffEffect(UnifiedBonusType.PENALTY, UnifiedBonusType.DAMAGE_BONUS, -2),
                new BuffEffect(UnifiedBonusType.PENALTY, UnifiedBonusType.ALL_SAVES, -2),
                new BuffEffect(UnifiedBonusType.PENALTY, UnifiedBonusType.SKILL_CHECK, -2)
            )
        ));

        // Fatigued
        buffs.add(new BuffDefinition(
            "Fatigued",
            "A fatigued character can neither run nor charge and takes a -2 penalty to Strength and Dexterity.",
            -1, // Until rest
            List.of(
                new BuffEffect(UnifiedBonusType.PENALTY, AbilityType.STRENGTH, -2),
                new BuffEffect(UnifiedBonusType.PENALTY, AbilityType.DEXTERITY, -2)
            )
        ));

        // Exhausted
        buffs.add(new BuffDefinition(
            "Exhausted",
            "An exhausted character moves at half speed and takes a -6 penalty to Strength and Dexterity.",
            -1, // Until rest
            List.of(
                new BuffEffect(UnifiedBonusType.PENALTY, AbilityType.STRENGTH, -6),
                new BuffEffect(UnifiedBonusType.PENALTY, AbilityType.DEXTERITY, -6)
            )
        ));

        return buffs;
    }

    /**
     * Inner class to define buff properties
     */
    private static class BuffDefinition {
        final String name;
        final String description;
        final int duration;
        final List<BuffEffect> effects;

        BuffDefinition(String name, String description, int duration, List<BuffEffect> effects) {
            this.name = name;
            this.description = description;
            this.duration = duration;
            this.effects = effects;
        }
    }

    /**
     * Inner class to define buff effects
     */
    private static class BuffEffect {
        final UnifiedBonusType bonusType;
        final AbilityType abilityType;
        final UnifiedBonusType targetType;
        final int value;
        final int deriveAttackBonusFromBaseAttackAt;

        // Effect targeting a specific stat type (like ATTACK, ARMOR_CLASS)
        BuffEffect(UnifiedBonusType bonusType, UnifiedBonusType targetType, int value) {
            this.bonusType = bonusType;
            this.targetType = targetType;
            this.abilityType = null;
            this.value = value;
            this.deriveAttackBonusFromBaseAttackAt = -1;
        }

        // Effect targeting an ability score
        BuffEffect(UnifiedBonusType bonusType, AbilityType abilityType, int value) {
            this.bonusType = bonusType;
            this.abilityType = abilityType;
            this.targetType = null;
            this.value = value;
            this.deriveAttackBonusFromBaseAttackAt = -1;
        }

        // Simple effect with just a value
        BuffEffect(UnifiedBonusType bonusType, int value) {
            this.bonusType = bonusType;
            this.abilityType = null;
            this.targetType = null;
            this.value = value;
            this.deriveAttackBonusFromBaseAttackAt = -1;
        }

        // Effect with deriveAttackBonusFromBaseAttackAt (e.g., extra attack at highest BAB)
        BuffEffect(UnifiedBonusType bonusType, int value, int deriveAttackBonusFromBaseAttackAt) {
            this.bonusType = bonusType;
            this.abilityType = null;
            this.targetType = null;
            this.value = value;
            this.deriveAttackBonusFromBaseAttackAt = deriveAttackBonusFromBaseAttackAt;
        }
    }
}
