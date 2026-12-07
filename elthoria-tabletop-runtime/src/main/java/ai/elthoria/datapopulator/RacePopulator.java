package ai.elthoria.datapopulator;

import ai.elthoria.models.AbilityType;
import ai.elthoria.models.BonusSourceType;
import ai.elthoria.models.Race;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.UnifiedBonusType;
import ai.elthoria.repositories.RaceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Populates standard fantasy races.
 *
 * TWEAK THIS FILE TO:
 * - Add custom races
 * - Modify ability bonuses
 * - Change speed/size
 * - Add racial traits
 */
@Component
@Transactional
public class RacePopulator extends BaseDataPopulator {

    @Autowired
    private RaceRepository raceRepository;

    @Override
    public String getName() {
        return "Races";
    }

    @Override
    public String getDescription() {
        return "Populates standard fantasy races (Human, Elf, Dwarf, etc.)";
    }

    @Override
    public boolean isPopulated() {
        return raceRepository.count() >= getRaceDefinitions().size();
    }

    @Override
    public int getExistingCount() {
        return (int) raceRepository.count();
    }

    @Override
    public void clear() {
        logger.info("Clearing races");
        raceRepository.deleteAll();
        entityManager.flush();
    }

    @Override
    protected List<PopulatedEntity> doPopulate() {
        List<PopulatedEntity> entities = new ArrayList<>();

        for (RaceDefinition def : getRaceDefinitions()) {
            // Check if race already exists
            Race existing = raceRepository.findFirstByName(def.name).orElse(null);
            if (existing != null) {
                // A row with no description is a bare stub (e.g. a minimal test or
                // import fixture) — heal its core fields with canonical data instead
                // of leaving it half-initialized. Fully-described races are untouched.
                if (existing.getDescription() == null || existing.getDescription().isBlank()) {
                    existing.setDescription(def.description);
                    existing.setSpeed(def.baseSpeed);
                    existing.setBonusSkillPointsPerLevel(def.bonusSkillPointsPerLevel);
                    existing = persistEntity(existing);
                    entities.add(createEntity(
                        "Race",
                        existing.getId(),
                        existing.getName(),
                        String.format("healed stub: %s, %dft speed, %s",
                            def.size, def.baseSpeed, formatAbilityBonuses(def))
                    ));
                    logger.info("Race existed as stub, healed core fields: {}", def.name);
                } else {
                    logger.info("Race already exists, skipping: {}", def.name);
                }
                continue;
            }

            Race race = Race.builder()
                .name(def.name)
                .description(def.description)
                .speed(def.baseSpeed)
                .bonusSkillPointsPerLevel(def.bonusSkillPointsPerLevel)
                .build();

            // Add ability bonuses using the unified bonus system
            if (def.strBonus != 0) race.addAbilityBonus(AbilityType.STRENGTH, def.strBonus);
            if (def.dexBonus != 0) race.addAbilityBonus(AbilityType.DEXTERITY, def.dexBonus);
            if (def.conBonus != 0) race.addAbilityBonus(AbilityType.CONSTITUTION, def.conBonus);
            if (def.intBonus != 0) race.addAbilityBonus(AbilityType.INTELLIGENCE, def.intBonus);
            if (def.wisBonus != 0) race.addAbilityBonus(AbilityType.WISDOM, def.wisBonus);
            if (def.chaBonus != 0) race.addAbilityBonus(AbilityType.CHARISMA, def.chaBonus);

            // Add PF1e SRD racial traits (special abilities + mechanical bonuses)
            addRacialTraits(race, def.name);

            race = persistEntity(race);

            entities.add(createEntity(
                "Race",
                race.getId(),
                race.getName(),
                String.format("%s, %dft speed, %s",
                    def.size, def.baseSpeed, formatAbilityBonuses(def))
            ));

            logger.info("Created race: {} ({}, {}ft)",
                race.getName(), def.size, def.baseSpeed);
        }

        return entities;
    }

    private String formatAbilityBonuses(RaceDefinition def) {
        List<String> bonuses = new ArrayList<>();
        if (def.strBonus != 0) bonuses.add(String.format("STR %+d", def.strBonus));
        if (def.dexBonus != 0) bonuses.add(String.format("DEX %+d", def.dexBonus));
        if (def.conBonus != 0) bonuses.add(String.format("CON %+d", def.conBonus));
        if (def.intBonus != 0) bonuses.add(String.format("INT %+d", def.intBonus));
        if (def.wisBonus != 0) bonuses.add(String.format("WIS %+d", def.wisBonus));
        if (def.chaBonus != 0) bonuses.add(String.format("CHA %+d", def.chaBonus));
        return bonuses.isEmpty() ? "no bonuses" : String.join(", ", bonuses);
    }

    /**
     * ==========================================
     * TWEAK THIS METHOD TO ADD/MODIFY RACES
     * ==========================================
     */
    private List<RaceDefinition> getRaceDefinitions() {
        List<RaceDefinition> races = new ArrayList<>();

        // HUMAN - Versatile, bonus to any stat, +1 skill point per level
        races.add(new RaceDefinition(
            "Human",
            "Versatile and ambitious race, bonus feat and skill points",
            "MEDIUM",
            30,  // 30ft base speed
            1,   // +1 bonus skill point per level
            0, 0, 0, 0, 0, 0  // No fixed ability bonuses (player chooses +2 to one)
        ));

        // ELF - Dexterous and intelligent
        races.add(new RaceDefinition(
            "Elf",
            "Graceful and long-lived, skilled with magic and bows",
            "MEDIUM",
            30,
            0, 2, -2, 2, 0, 0  // +2 DEX, +2 INT, -2 CON
        ));

        // DWARF - Tough and wise
        races.add(new RaceDefinition(
            "Dwarf",
            "Sturdy mountain dweller, resistant to poison and magic",
            "MEDIUM",
            20,  // Slower but not reduced by armor/encumbrance
            0, 0, 2, 0, 2, -2  // +2 CON, +2 WIS, -2 CHA
        ));

        // HALFLING - Dexterous and charismatic
        races.add(new RaceDefinition(
            "Halfling",
            "Small and lucky, skilled at stealth and staying unnoticed",
            "SMALL",
            20,
            0, 2, 0, 0, 0, 2  // +2 DEX, +2 CHA
        ));

        // GNOME - Clever tinkers
        races.add(new RaceDefinition(
            "Gnome",
            "Small tinkerers with strong defensive magic",
            "SMALL",
            20,
            -2, 0, 2, 0, 0, 2  // -2 STR, +2 CON, +2 CHA
        ));

        // HALF-ELF - Versatile like humans but with elven grace
        races.add(new RaceDefinition(
            "Half-Elf",
            "Combination of human versatility and elven grace",
            "MEDIUM",
            30,
            0, 0, 0, 0, 0, 0  // +2 to any one ability score (player choice)
        ));

        // HALF-ORC - Strong and intimidating
        races.add(new RaceDefinition(
            "Half-Orc",
            "Tough warriors with orcish strength and human cunning",
            "MEDIUM",
            30,
            2, 0, 0, 0, 0, 0  // +2 STR (and player chooses +2 to another)
        ));

        // UNCOMMENT TO ADD MORE RACES
        /*
        // DRAGONBORN - Powerful dragon-blooded humanoids
        races.add(new RaceDefinition(
            "Dragonborn",
            "Proud dragon-descended warriors with breath weapons",
            "MEDIUM",
            30,
            2, 0, 0, 0, 0, 1  // +2 STR, +1 CHA
        ));

        // TIEFLING - Infernal heritage
        races.add(new RaceDefinition(
            "Tiefling",
            "Descendants of infernal bloodlines with innate magic",
            "MEDIUM",
            30,
            0, 0, 0, 1, 0, 2  // +1 INT, +2 CHA
        ));

        // GOBLIN - Small and sneaky
        races.add(new RaceDefinition(
            "Goblin",
            "Small, quick creatures with a talent for mischief",
            "SMALL",
            30,  // Goblins are surprisingly fast
            -2, 4, 0, 0, 0, -2  // +4 DEX, -2 STR, -2 CHA
        ));

        // CATFOLK - Agile feline humanoids
        races.add(new RaceDefinition(
            "Catfolk",
            "Agile and curious feline humanoids",
            "MEDIUM",
            30,
            0, 2, 0, 0, 0, 2  // +2 DEX, +2 CHA
        ));
        */

        return races;
    }

    // ==========================================
    // RACIAL TRAITS — PF1e SRD
    // ==========================================

    /**
     * Adds all PF1e SRD racial traits for the given race.
     * Called after ability score bonuses are set, before persist.
     */
    private void addRacialTraits(Race race, String raceName) {
        switch (raceName) {
            case "Human":
                addHumanTraits(race);
                break;
            case "Elf":
                addElfTraits(race);
                break;
            case "Dwarf":
                addDwarfTraits(race);
                break;
            case "Halfling":
                addHalflingTraits(race);
                break;
            case "Gnome":
                addGnomeTraits(race);
                break;
            case "Half-Elf":
                addHalfElfTraits(race);
                break;
            case "Half-Orc":
                addHalfOrcTraits(race);
                break;
            default:
                logger.debug("No predefined racial traits for race: {}", raceName);
                break;
        }
    }

    /** Creates and attaches a mechanical UnifiedBonus to the race. */
    private void addRacialBonus(Race race, UnifiedBonusType bonusType, int amount) {
        UnifiedBonus bonus = new UnifiedBonus();
        bonus.setBonusType(bonusType);
        bonus.setAmount(amount);
        bonus.setSource(BonusSourceType.RACE_FEATURE);
        bonus.setRace(race);
        race.getBonuses().add(bonus);
    }

    private void addHumanTraits(Race race) {
        race.addSpecialAbility("Bonus Feat",
            "Humans select one extra feat at 1st level.");
        race.addSpecialAbility("Skilled",
            "Humans gain 1 additional skill rank at each level (already reflected in bonusSkillPointsPerLevel).");
    }

    private void addElfTraits(Race race) {
        race.addSpecialAbility("Low-Light Vision",
            "Elves can see twice as far as humans in conditions of dim light.");
        race.addSpecialAbility("Elven Immunities",
            "+2 racial bonus on saving throws against enchantment spells and effects. Elves are immune to magic sleep effects.");
        race.addSpecialAbility("Keen Senses",
            "+2 racial bonus on Perception checks.");
        race.addSpecialAbility("Weapon Familiarity",
            "Elves are proficient with longbows (including composite longbows), longswords, rapiers, and shortbows (including composite shortbows), and treat any weapon with the word 'elven' in its name as a martial weapon.");
        race.addSpecialAbility("Elven Magic",
            "+2 racial bonus on caster level checks made to overcome spell resistance. +2 racial bonus on Spellcraft checks made to identify the properties of magic items.");

        // Keen Senses: +2 Perception
        addRacialBonus(race, UnifiedBonusType.PERCEPTION_SKILL, 2);
    }

    private void addDwarfTraits(Race race) {
        race.addSpecialAbility("Darkvision",
            "Dwarves can see perfectly in the dark up to 60 feet.");
        race.addSpecialAbility("Defensive Training",
            "+4 dodge bonus to AC against monsters of the giant subtype.");
        race.addSpecialAbility("Greed",
            "+2 racial bonus on Appraise checks made to determine the price of nonmagical goods that contain precious metals or gemstones.");
        race.addSpecialAbility("Hatred",
            "+1 racial bonus on attack rolls against humanoid creatures of the orc and goblinoid subtypes.");
        race.addSpecialAbility("Hardy",
            "+2 racial bonus on saving throws against poison, spells, and spell-like abilities.");
        race.addSpecialAbility("Stability",
            "+4 racial bonus to their Combat Maneuver Defense when resisting a bull rush or trip attempt while standing on the ground.");
        race.addSpecialAbility("Stonecunning",
            "+2 bonus on Perception checks to notice unusual stonework. A dwarf who merely comes within 10 feet of unusual stonework can make a Perception check as if actively searching.");
        race.addSpecialAbility("Weapon Familiarity",
            "Dwarves are proficient with battleaxes, heavy picks, and warhammers, and treat any weapon with the word 'dwarven' in its name as a martial weapon.");
        race.addSpecialAbility("Slow and Steady",
            "Dwarves have a base speed of 20 feet, but their speed is never modified by armor or encumbrance.");

        // Hardy: +2 to all saving throws (simplified from vs poison/spells/SLAs)
        addRacialBonus(race, UnifiedBonusType.ALL_SAVES, 2);
    }

    private void addHalflingTraits(Race race) {
        race.addSpecialAbility("Fearless",
            "+2 racial bonus on all saving throws against fear effects.");
        race.addSpecialAbility("Halfling Luck",
            "+1 racial bonus on all saving throws.");
        race.addSpecialAbility("Keen Senses",
            "+2 racial bonus on Perception checks.");
        race.addSpecialAbility("Sure-Footed",
            "+2 racial bonus on Acrobatics and Climb checks.");
        race.addSpecialAbility("Weapon Familiarity",
            "Halflings are proficient with slings and treat any weapon with the word 'halfling' in its name as a martial weapon.");
        race.addSpecialAbility("Small",
            "Halflings are Small creatures and gain a +1 size bonus to their AC, a +1 size bonus on attack rolls, a -1 penalty on combat maneuver checks and to their CMD, and a +4 size bonus on Stealth checks.");

        // Halfling Luck: +1 to all saves
        addRacialBonus(race, UnifiedBonusType.ALL_SAVES, 1);
        // Keen Senses: +2 Perception
        addRacialBonus(race, UnifiedBonusType.PERCEPTION_SKILL, 2);
        // Sure-Footed: +2 Acrobatics
        addRacialBonus(race, UnifiedBonusType.ACROBATICS_SKILL, 2);
        // Sure-Footed: +2 Climb
        addRacialBonus(race, UnifiedBonusType.CLIMB_SKILL, 2);
        // Small size: +4 Stealth
        addRacialBonus(race, UnifiedBonusType.STEALTH_SKILL, 4);
    }

    private void addGnomeTraits(Race race) {
        race.addSpecialAbility("Low-Light Vision",
            "Gnomes can see twice as far as humans in conditions of dim light.");
        race.addSpecialAbility("Defensive Training",
            "+4 dodge bonus to AC against monsters of the giant subtype.");
        race.addSpecialAbility("Gnome Magic",
            "Add +1 to the DC of any saving throws against illusion spells cast by gnomes. Gnomes with a Charisma of 11 or higher gain the following spell-like abilities: 1/day — dancing lights, ghost sound, prestidigitation, and speak with animals.");
        race.addSpecialAbility("Hatred",
            "+1 racial bonus on attack rolls against humanoid creatures of the reptilian and goblinoid subtypes.");
        race.addSpecialAbility("Keen Senses",
            "+2 racial bonus on Perception checks.");
        race.addSpecialAbility("Obsessive",
            "+2 racial bonus on a Craft or Profession skill of the gnome's choice (chosen at character creation).");
        race.addSpecialAbility("Weapon Familiarity",
            "Gnomes treat any weapon with the word 'gnome' in its name as a martial weapon.");
        race.addSpecialAbility("Small",
            "Gnomes are Small creatures and gain a +1 size bonus to their AC, a +1 size bonus on attack rolls, a -1 penalty on combat maneuver checks and to their CMD, and a +4 size bonus on Stealth checks.");

        // Keen Senses: +2 Perception
        addRacialBonus(race, UnifiedBonusType.PERCEPTION_SKILL, 2);
        // Small size: +4 Stealth
        addRacialBonus(race, UnifiedBonusType.STEALTH_SKILL, 4);
    }

    private void addHalfElfTraits(Race race) {
        race.addSpecialAbility("Low-Light Vision",
            "Half-elves can see twice as far as humans in conditions of dim light.");
        race.addSpecialAbility("Adaptability",
            "Half-elves receive Skill Focus as a bonus feat at 1st level.");
        race.addSpecialAbility("Elf Blood",
            "Half-elves count as both elves and humans for any effect related to race.");
        race.addSpecialAbility("Elven Immunities",
            "+2 racial bonus on saving throws against enchantment spells and effects. Half-elves are immune to magic sleep effects.");
        race.addSpecialAbility("Keen Senses",
            "+2 racial bonus on Perception checks.");
        race.addSpecialAbility("Multitalented",
            "Half-elves choose two favored classes at 1st level and gain +1 hit point or +1 skill point whenever they take a level in either one of those classes.");

        // Keen Senses: +2 Perception
        addRacialBonus(race, UnifiedBonusType.PERCEPTION_SKILL, 2);
    }

    private void addHalfOrcTraits(Race race) {
        race.addSpecialAbility("Darkvision",
            "Half-orcs can see in the dark up to 60 feet.");
        race.addSpecialAbility("Intimidating",
            "+2 racial bonus on Intimidate checks.");
        race.addSpecialAbility("Orc Blood",
            "Half-orcs count as both humans and orcs for any effect related to race.");
        race.addSpecialAbility("Orc Ferocity",
            "Once per day, when a half-orc is brought below 0 hit points but not killed, he can fight on for 1 more round as if disabled. At the end of his next turn, unless brought to above 0 hit points, he immediately falls unconscious and begins dying.");
        race.addSpecialAbility("Weapon Familiarity",
            "Half-orcs are proficient with greataxes and falchions and treat any weapon with the word 'orc' in its name as a martial weapon.");

        // Intimidating: +2 Intimidate
        addRacialBonus(race, UnifiedBonusType.INTIMIDATE_SKILL, 2);
    }

    /**
     * Inner class to define race properties
     */
    private static class RaceDefinition {
        final String name;
        final String description;
        final String size;
        final int baseSpeed;
        final int bonusSkillPointsPerLevel;
        final int strBonus;
        final int dexBonus;
        final int conBonus;
        final int intBonus;
        final int wisBonus;
        final int chaBonus;

        RaceDefinition(String name, String description, String size, int baseSpeed,
                      int strBonus, int dexBonus, int conBonus,
                      int intBonus, int wisBonus, int chaBonus) {
            this(name, description, size, baseSpeed, 0,
                 strBonus, dexBonus, conBonus, intBonus, wisBonus, chaBonus);
        }

        RaceDefinition(String name, String description, String size, int baseSpeed,
                      int bonusSkillPointsPerLevel,
                      int strBonus, int dexBonus, int conBonus,
                      int intBonus, int wisBonus, int chaBonus) {
            this.name = name;
            this.description = description;
            this.size = size;
            this.baseSpeed = baseSpeed;
            this.bonusSkillPointsPerLevel = bonusSkillPointsPerLevel;
            this.strBonus = strBonus;
            this.dexBonus = dexBonus;
            this.conBonus = conBonus;
            this.intBonus = intBonus;
            this.wisBonus = wisBonus;
            this.chaBonus = chaBonus;
        }
    }
}
