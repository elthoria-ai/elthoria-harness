package ai.elthoria.datapopulator;

import ai.elthoria.models.BaseAttackBonusProgression;
import ai.elthoria.models.Dice;
import ai.elthoria.models.Dice.DiceType;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.items.SavingThrowProgression;
import ai.elthoria.repositories.RPGClassRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Populates standard RPG classes.
 *
 * TWEAK THIS FILE TO:
 * - Add more classes
 * - Modify class stats (hit dice, BAB progression)
 * - Change class descriptions
 * - Add custom classes for your campaign
 */
@Component
@Transactional
public class RPGClassPopulator extends BaseDataPopulator {

    @Autowired
    private RPGClassRepository classRepository;

    @Override
    public String getName() {
        return "RPG Classes";
    }

    @Override
    public String getDescription() {
        return "Populates standard Pathfinder-style character classes";
    }

    @Override
    public boolean isPopulated() {
        return classRepository.count() >= getClassDefinitions().size();
    }

    @Override
    public int getExistingCount() {
        return (int) classRepository.count();
    }

    @Override
    public void clear() {
        logger.info("Clearing RPG classes");
        classRepository.deleteAll();
        entityManager.flush();
    }

    @Override
    protected List<PopulatedEntity> doPopulate() {
        List<PopulatedEntity> entities = new ArrayList<>();

        for (ClassDefinition def : getClassDefinitions()) {
            // Check if class already exists
            if (classRepository.findFirstByName(def.name).isPresent()) {
                logger.info("Class already exists, skipping: {}", def.name);
                continue;
            }

            // Convert hitDie int to DiceType
            DiceType diceType = DiceType.valueOf("D" + def.hitDie);

            // Convert BAB progression double to enum
            BaseAttackBonusProgression babProg;
            if (def.babProgression >= 1.0) {
                babProg = BaseAttackBonusProgression.FULL;
            } else if (def.babProgression >= 0.75) {
                babProg = BaseAttackBonusProgression.MEDIUM;
            } else {
                babProg = BaseAttackBonusProgression.POOR;
            }

            RPGClass rpgClass = RPGClass.builder()
                .name(def.name)
                .description(def.description)
                .hitDice(Dice.builder().number(1).type(diceType).build())
                .baseAttackBonusProgression(babProg)
                .skillPointsPerLevel(def.skillPointsPerLevel)
                .fortitudeSaveProgression(def.fortSave)
                .reflexSaveProgression(def.refSave)
                .willSaveProgression(def.willSave)
                .build();

            rpgClass = persistEntity(rpgClass);

            entities.add(createEntity(
                "RPGClass",
                rpgClass.getId(),
                rpgClass.getName(),
                String.format("d%d HD, %.2f BAB, %d skill points",
                    def.hitDie, def.babProgression, def.skillPointsPerLevel)
            ));

            logger.info("Created class: {} (d{} HD, {:.2f} BAB)",
                rpgClass.getName(), def.hitDie, def.babProgression);
        }

        return entities;
    }

    /**
     * ==========================================
     * TWEAK THIS METHOD TO ADD/MODIFY CLASSES
     * ==========================================
     */
    private List<ClassDefinition> getClassDefinitions() {
        List<ClassDefinition> classes = new ArrayList<>();

        // MARTIAL CLASSES - Full BAB (1.0)
        // Pathfinder 1e saving throw progressions from Core Rulebook
        classes.add(new ClassDefinition(
            "Fighter",
            "Master of martial combat, skilled with all weapons and armor",
            10,  // d10 hit die
            1.0, // Full BAB progression
            2,   // 2 + INT skill points per level
            SavingThrowProgression.GOOD,  // Fort: GOOD
            SavingThrowProgression.POOR,  // Ref: POOR
            SavingThrowProgression.POOR   // Will: POOR
        ));

        classes.add(new ClassDefinition(
            "Barbarian",
            "Fierce warrior who can enter a rage to gain bonuses to combat",
            12,  // d12 hit die
            1.0, // Full BAB
            4,   // 4 + INT skill points
            SavingThrowProgression.GOOD,  // Fort: GOOD
            SavingThrowProgression.POOR,  // Ref: POOR
            SavingThrowProgression.POOR   // Will: POOR
        ));

        classes.add(new ClassDefinition(
            "Paladin",
            "Holy warrior who fights for justice and righteousness",
            10,  // d10 hit die
            1.0, // Full BAB
            2,   // 2 + INT skill points
            SavingThrowProgression.GOOD,  // Fort: GOOD
            SavingThrowProgression.POOR,  // Ref: POOR
            SavingThrowProgression.GOOD   // Will: GOOD
        ));

        classes.add(new ClassDefinition(
            "Ranger",
            "Skilled tracker and hunter, favored enemy specialist",
            10,  // d10 hit die
            1.0, // Full BAB
            6,   // 6 + INT skill points
            SavingThrowProgression.GOOD,  // Fort: GOOD
            SavingThrowProgression.GOOD,  // Ref: GOOD
            SavingThrowProgression.POOR   // Will: POOR
        ));

        // PARTIAL BAB CLASSES (0.75)
        classes.add(new ClassDefinition(
            "Rogue",
            "Master of stealth, traps, and sneak attacks",
            8,   // d8 hit die
            0.75, // 3/4 BAB
            8,   // 8 + INT skill points (most skilled class)
            SavingThrowProgression.POOR,  // Fort: POOR
            SavingThrowProgression.GOOD,  // Ref: GOOD
            SavingThrowProgression.POOR   // Will: POOR
        ));

        classes.add(new ClassDefinition(
            "Cleric",
            "Divine spellcaster who channels the power of their deity",
            8,   // d8 hit die
            0.75, // 3/4 BAB
            2,   // 2 + INT skill points
            SavingThrowProgression.GOOD,  // Fort: GOOD
            SavingThrowProgression.POOR,  // Ref: POOR
            SavingThrowProgression.GOOD   // Will: GOOD
        ));

        classes.add(new ClassDefinition(
            "Druid",
            "Divine spellcaster with power over nature and animals",
            8,   // d8 hit die
            0.75, // 3/4 BAB
            4,   // 4 + INT skill points
            SavingThrowProgression.GOOD,  // Fort: GOOD
            SavingThrowProgression.POOR,  // Ref: POOR
            SavingThrowProgression.GOOD   // Will: GOOD
        ));

        classes.add(new ClassDefinition(
            "Monk",
            "Master of unarmed combat and mystical ki energy",
            8,   // d8 hit die
            0.75, // 3/4 BAB
            4,   // 4 + INT skill points
            SavingThrowProgression.GOOD,  // Fort: GOOD (all three GOOD for Monk!)
            SavingThrowProgression.GOOD,  // Ref: GOOD
            SavingThrowProgression.GOOD   // Will: GOOD
        ));

        classes.add(new ClassDefinition(
            "Bard",
            "Versatile performer who uses music to cast spells and inspire allies",
            8,   // d8 hit die
            0.75, // 3/4 BAB
            6,   // 6 + INT skill points
            SavingThrowProgression.POOR,  // Fort: POOR
            SavingThrowProgression.GOOD,  // Ref: GOOD
            SavingThrowProgression.GOOD   // Will: GOOD
        ));

        // LOW BAB CASTERS (0.5)
        classes.add(new ClassDefinition(
            "Wizard",
            "Arcane spellcaster who studies magic through books and research",
            6,   // d6 hit die
            0.5, // 1/2 BAB
            2,   // 2 + INT skill points
            SavingThrowProgression.POOR,  // Fort: POOR
            SavingThrowProgression.POOR,  // Ref: POOR
            SavingThrowProgression.GOOD   // Will: GOOD
        ));

        classes.add(new ClassDefinition(
            "Sorcerer",
            "Arcane spellcaster with innate magical abilities",
            6,   // d6 hit die
            0.5, // 1/2 BAB
            2,   // 2 + INT skill points
            SavingThrowProgression.POOR,  // Fort: POOR
            SavingThrowProgression.POOR,  // Ref: POOR
            SavingThrowProgression.GOOD   // Will: GOOD
        ));

        // UNCOMMENT TO ADD MORE CLASSES
        /*
        classes.add(new ClassDefinition(
            "Warlock",
            "Arcane caster who gains power through a pact with an otherworldly patron",
            8,   // d8 hit die
            0.75, // 3/4 BAB
            2,   // 2 + INT skill points
            SavingThrowProgression.POOR,  // Fort: POOR
            SavingThrowProgression.POOR,  // Ref: POOR
            SavingThrowProgression.GOOD   // Will: GOOD
        ));

        classes.add(new ClassDefinition(
            "Artificer",
            "Master of magical item creation and constructs",
            8,   // d8 hit die
            0.75, // 3/4 BAB
            4,   // 4 + INT skill points
            SavingThrowProgression.GOOD,  // Fort: GOOD
            SavingThrowProgression.POOR,  // Ref: POOR
            SavingThrowProgression.GOOD   // Will: GOOD
        ));
        */

        return classes;
    }

    /**
     * Inner class to define class properties
     * Makes it easy to add new classes
     */
    private static class ClassDefinition {
        final String name;
        final String description;
        final int hitDie;
        final double babProgression;
        final int skillPointsPerLevel;
        final SavingThrowProgression fortSave;
        final SavingThrowProgression refSave;
        final SavingThrowProgression willSave;

        ClassDefinition(String name, String description, int hitDie,
                       double babProgression, int skillPointsPerLevel,
                       SavingThrowProgression fortSave, SavingThrowProgression refSave,
                       SavingThrowProgression willSave) {
            this.name = name;
            this.description = description;
            this.hitDie = hitDie;
            this.babProgression = babProgression;
            this.skillPointsPerLevel = skillPointsPerLevel;
            this.fortSave = fortSave;
            this.refSave = refSave;
            this.willSave = willSave;
        }
    }
}
