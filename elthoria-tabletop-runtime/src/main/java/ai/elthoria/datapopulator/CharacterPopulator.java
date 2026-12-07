package ai.elthoria.datapopulator;

import ai.elthoria.models.*;
import ai.elthoria.models.*;
import ai.elthoria.models.items.Inventory;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.RPGClassRepository;
import ai.elthoria.repositories.RaceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Populates test characters.
 *
 * TWEAK THIS FILE TO:
 * - Create different character archetypes
 * - Modify ability scores
 * - Change levels and classes
 * - Add equipment and items
 * - Create NPCs for your campaign
 */
@Component
@Transactional
public class CharacterPopulator extends BaseDataPopulator {

    @Autowired
    private CharacterRepository characterRepository;

    @Autowired
    private RPGClassRepository classRepository;

    @Autowired
    private RaceRepository raceRepository;

    @Override
    public String getName() {
        return "Test Characters";
    }

    @Override
    public String getDescription() {
        return "Populates test characters for various archetypes";
    }

    @Override
    public boolean isPopulated() {
        return characterRepository.count() >= getCharacterDefinitions().size();
    }

    @Override
    public void clear() {
        logger.info("Clearing test characters");
        characterRepository.deleteAll();
        entityManager.flush();
    }

    @Override
    protected List<PopulatedEntity> doPopulate() {
        List<PopulatedEntity> entities = new ArrayList<>();

        for (CharacterDefinition def : getCharacterDefinitions()) {
            try {
                RPGCharacter character = createCharacter(def);
                character = persistEntity(character);

                entities.add(createEntity(
                    "RPGCharacter",
                    character.getId(),
                    character.getName(),
                    String.format("Level %d %s %s",
                        def.level, def.raceName, def.className)
                ));

                logger.info("Created character: {} (Lvl {} {} {})",
                    character.getName(), def.level, def.raceName, def.className);
            } catch (Exception e) {
                logger.error("Failed to create character: {}", def.name, e);
            }
        }

        return entities;
    }

    private RPGCharacter createCharacter(CharacterDefinition def) {
        // Find class and race
        RPGClass rpgClass = classRepository.findFirstByName(def.className)
            .orElseThrow(() -> new RuntimeException("Class not found: " + def.className));

        Race race = raceRepository.findFirstByName(def.raceName)
            .orElseThrow(() -> new RuntimeException("Race not found: " + def.raceName));

        // Create stat block with abilities
        StatBlock statBlock = StatBlock.builder()
            .abilities(createAbilities(def))
            .baseSpeed(race.getSpeed())
            .build();

        // Create character
        RPGCharacter character = RPGCharacter.builder()
            .name(def.name)
            .description(def.description)
            .race(race)
            .statBlock(statBlock)
            .inventory(Inventory.builder().build())
            .alignment(def.alignment)
            .xp(calculateXPForLevel(def.level))
            .build();

        // Set up bidirectional relationships
        statBlock.setCharacter(character);
        statBlock.getAbilities().forEach(ability -> ability.setStatBlock(statBlock));

        // Add class
        CharacterClass characterClass = CharacterClass.builder()
            .rpgClass(rpgClass)
            .level(def.level)
            .character(character)
            .build();

        character.getCharacterClasses().add(characterClass);

        return character;
    }

    private List<Ability> createAbilities(CharacterDefinition def) {
        return List.of(
            Ability.builder().type(AbilityType.STRENGTH).baseScore(def.str).build(),
            Ability.builder().type(AbilityType.DEXTERITY).baseScore(def.dex).build(),
            Ability.builder().type(AbilityType.CONSTITUTION).baseScore(def.con).build(),
            Ability.builder().type(AbilityType.INTELLIGENCE).baseScore(def.intel).build(),
            Ability.builder().type(AbilityType.WISDOM).baseScore(def.wis).build(),
            Ability.builder().type(AbilityType.CHARISMA).baseScore(def.cha).build()
        );
    }

    private int calculateXPForLevel(int level) {
        // Pathfinder fast progression XP table
        int[] xpTable = {0, 0, 2000, 5000, 9000, 15000, 23000, 35000, 51000,
                        75000, 105000, 155000, 220000, 315000, 445000, 635000,
                        890000, 1300000, 1800000, 2550000, 3600000};
        return level < xpTable.length ? xpTable[level] : xpTable[xpTable.length - 1];
    }

    /**
     * ==========================================
     * TWEAK THIS METHOD TO ADD/MODIFY CHARACTERS
     * ==========================================
     */
    private List<CharacterDefinition> getCharacterDefinitions() {
        List<CharacterDefinition> characters = new ArrayList<>();

        // FIGHTER - Sword and Board Tank
        characters.add(new CharacterDefinition(
            "Thorgrim Ironheart",
            "Stalwart defender with sword and shield",
            "Fighter",
            "Dwarf",
            5,  // Level
            18, 14, 16, 10, 12, 8,  // STR, DEX, CON, INT, WIS, CHA
            Alignment.LAWFUL_GOOD
        ));

        // FIGHTER - Two-Handed Damage Dealer
        characters.add(new CharacterDefinition(
            "Kragar the Breaker",
            "Barbarian warrior wielding a massive greataxe",
            "Barbarian",
            "Half-Orc",
            5,
            20, 14, 16, 8, 12, 10,
            Alignment.CHAOTIC_NEUTRAL
        ));

        // ROGUE - Skill Monkey
        characters.add(new CharacterDefinition(
            "Sneaky Pete",
            "Master thief and trapfinder extraordinaire",
            "Rogue",
            "Halfling",
            5,
            10, 20, 14, 14, 12, 14,
            Alignment.CHAOTIC_GOOD
        ));

        // WIZARD - Blaster Caster
        characters.add(new CharacterDefinition(
            "Gandorf the Grey",
            "Powerful wizard specializing in evocation magic",
            "Wizard",
            "Human",
            5,
            8, 14, 14, 20, 12, 10,
            Alignment.NEUTRAL_GOOD
        ));

        // WIZARD - Controller
        characters.add(new CharacterDefinition(
            "Elara Moonwhisper",
            "Elven wizard who specializes in illusion and enchantment",
            "Wizard",
            "Elf",
            5,
            8, 16, 12, 20, 14, 12,
            Alignment.CHAOTIC_GOOD
        ));

        // CLERIC - Healer and Buffer
        characters.add(new CharacterDefinition(
            "Sister Mary Benevolent",
            "Devoted cleric of the healing goddess",
            "Cleric",
            "Human",
            5,
            14, 10, 14, 10, 20, 14,
            Alignment.LAWFUL_GOOD
        ));

        // CLERIC - Battle Cleric
        characters.add(new CharacterDefinition(
            "Brother Thadeus",
            "War cleric who smites evil with hammer and holy power",
            "Cleric",
            "Dwarf",
            5,
            18, 10, 16, 10, 18, 8,
            Alignment.LAWFUL_GOOD
        ));

        // RANGER - Archer
        characters.add(new CharacterDefinition(
            "Alaara Swiftarrow",
            "Elven archer and tracker, defender of the forest",
            "Ranger",
            "Elf",
            5,
            14, 20, 14, 12, 16, 10,
            Alignment.NEUTRAL_GOOD
        ));

        // PALADIN - Tank and Smiter
        characters.add(new CharacterDefinition(
            "Sir Galahad",
            "Noble paladin sworn to defend the innocent",
            "Paladin",
            "Human",
            5,
            18, 12, 14, 10, 14, 16,
            Alignment.LAWFUL_GOOD
        ));

        // BARD - Support and Face
        characters.add(new CharacterDefinition(
            "Finnegan Goldentongue",
            "Charismatic bard whose music inspires and deceives",
            "Bard",
            "Half-Elf",
            5,
            10, 16, 12, 14, 12, 20,
            Alignment.CHAOTIC_GOOD
        ));

        // MONK - Unarmed Combat Specialist
        characters.add(new CharacterDefinition(
            "Li Wei",
            "Disciplined monk master of unarmed combat",
            "Monk",
            "Human",
            5,
            14, 18, 14, 12, 18, 10,
            Alignment.LAWFUL_NEUTRAL
        ));

        // DRUID - Shapeshifter
        characters.add(new CharacterDefinition(
            "Oakenheart",
            "Druid who can transform into various beasts",
            "Druid",
            "Human",
            5,
            12, 14, 14, 12, 20, 10,
            Alignment.NEUTRAL
        ));

        // SORCERER - Charisma Caster
        characters.add(new CharacterDefinition(
            "Seraphina Flameheart",
            "Sorcerer with draconic bloodline, master of fire magic",
            "Sorcerer",
            "Human",
            5,
            8, 16, 14, 12, 10, 20,
            Alignment.CHAOTIC_NEUTRAL
        ));

        // LOW LEVEL CHARACTERS FOR TESTING
        characters.add(new CharacterDefinition(
            "Bob the Fighter",
            "Level 1 test fighter",
            "Fighter",
            "Human",
            1,
            16, 14, 14, 10, 12, 10,
            Alignment.NEUTRAL
        ));

        characters.add(new CharacterDefinition(
            "Alice the Wizard",
            "Level 1 test wizard",
            "Wizard",
            "Human",
            1,
            8, 14, 14, 18, 12, 10,
            Alignment.NEUTRAL
        ));

        // UNCOMMENT TO ADD MORE CHARACTERS
        /*
        // HIGH LEVEL EPIC CHARACTER
        characters.add(new CharacterDefinition(
            "Archmage Maximus",
            "Legendary wizard of immense power",
            "Wizard",
            "Elf",
            20,
            10, 18, 16, 26, 16, 14,
            Alignment.NEUTRAL_GOOD
        ));

        // EVIL NPC
        characters.add(new CharacterDefinition(
            "Lord Shadowbane",
            "Dark knight seeking power",
            "Fighter",
            "Human",
            10,
            20, 14, 18, 12, 10, 16,
            Alignment.LAWFUL_EVIL
        ));
        */

        return characters;
    }

    /**
     * Inner class to define character properties
     */
    private static class CharacterDefinition {
        final String name;
        final String description;
        final String className;
        final String raceName;
        final int level;
        final int str, dex, con, intel, wis, cha;
        final Alignment alignment;

        CharacterDefinition(String name, String description, String className, String raceName,
                          int level, int str, int dex, int con, int intel, int wis, int cha,
                          Alignment alignment) {
            this.name = name;
            this.description = description;
            this.className = className;
            this.raceName = raceName;
            this.level = level;
            this.str = str;
            this.dex = dex;
            this.con = con;
            this.intel = intel;
            this.wis = wis;
            this.cha = cha;
            this.alignment = alignment;
        }
    }
}
