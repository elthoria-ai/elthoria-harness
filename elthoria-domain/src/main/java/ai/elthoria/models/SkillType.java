package ai.elthoria.models;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents all skills available in the game system.
 */


public enum SkillType {
    ACROBATICS("Acrobatics", AbilityType.DEXTERITY, true, true),
    APPRAISE("Appraise", AbilityType.INTELLIGENCE, false, true),
    BLUFF("Bluff", AbilityType.CHARISMA, false, true),
    CLIMB("Climb", AbilityType.STRENGTH, true, true),
    CRAFT("Craft", AbilityType.INTELLIGENCE, false, true),
    DIPLOMACY("Diplomacy", AbilityType.CHARISMA, false, true),
    DISABLE_DEVICE("Disable Device", AbilityType.DEXTERITY, true, false),
    DISGUISE("Disguise", AbilityType.CHARISMA, false, true),
    ESCAPE_ARTIST("Escape Artist", AbilityType.DEXTERITY, true, true),
    FLY("Fly", AbilityType.DEXTERITY, true, true),
    HANDLE_ANIMAL("Handle Animal", AbilityType.CHARISMA, false, false),
    HEAL("Heal", AbilityType.WISDOM, false, true),
    INTIMIDATE("Intimidate", AbilityType.CHARISMA, false, true),
    KNOWLEDGE_ARCANA("Knowledge (Arcana)", AbilityType.INTELLIGENCE, false, false),
    KNOWLEDGE_DUNGEONEERING("Knowledge (Dungeoneering)", AbilityType.INTELLIGENCE, false, false),
    KNOWLEDGE_ENGINEERING("Knowledge (Engineering)", AbilityType.INTELLIGENCE, false, false),
    KNOWLEDGE_GEOGRAPHY("Knowledge (Geography)", AbilityType.INTELLIGENCE, false, false),
    KNOWLEDGE_HISTORY("Knowledge (History)", AbilityType.INTELLIGENCE, false, false),
    KNOWLEDGE_LOCAL("Knowledge (Local)", AbilityType.INTELLIGENCE, false, false),
    KNOWLEDGE_NATURE("Knowledge (Nature)", AbilityType.INTELLIGENCE, false, false),
    KNOWLEDGE_NOBILITY("Knowledge (Nobility)", AbilityType.INTELLIGENCE, false, false),
    KNOWLEDGE_PLANES("Knowledge (Planes)", AbilityType.INTELLIGENCE, false, false),
    KNOWLEDGE_RELIGION("Knowledge (Religion)", AbilityType.INTELLIGENCE, false, false),
    LINGUISTICS("Linguistics", AbilityType.INTELLIGENCE, false, false),
    PERCEPTION("Perception", AbilityType.WISDOM, false, true),
    PERFORM("Perform", AbilityType.CHARISMA, false, true),
    PROFESSION("Profession", AbilityType.WISDOM, false, false),
    RIDE("Ride", AbilityType.DEXTERITY, true, true),
    SENSE_MOTIVE("Sense Motive", AbilityType.WISDOM, false, true),
    SLEIGHT_OF_HAND("Sleight of Hand", AbilityType.DEXTERITY, true, false),
    SPELLCRAFT("Spellcraft", AbilityType.INTELLIGENCE, false, false),
    STEALTH("Stealth", AbilityType.DEXTERITY, true, true),
    SURVIVAL("Survival", AbilityType.WISDOM, false, true),
    SWIM("Swim", AbilityType.STRENGTH, true, true),
    USE_MAGIC_DEVICE("Use Magic Device", AbilityType.CHARISMA, false, false);

    private final String name;
    private final AbilityType keyAbility;
    private final boolean armorCheckPenalty;
    private final boolean usableUntrained;

    SkillType(String name, AbilityType keyAbility, boolean armorCheckPenalty, boolean usableUntrained) {
        this.name = name;
        this.keyAbility = keyAbility;
        this.armorCheckPenalty = armorCheckPenalty;
        this.usableUntrained = usableUntrained;
    }

    public String getName() {
        return name;
    }

    public AbilityType getKeyAbility() {
        return keyAbility;
    }

    public boolean hasArmorCheckPenalty() {
        return armorCheckPenalty;
    }

    public boolean isUsableUntrained() {
        return usableUntrained;
    }

    /**
     * Checks if this is a Knowledge skill
     * @return true if this is a Knowledge skill
     */
    public boolean isKnowledgeSkill() {
        return name.startsWith("Knowledge");
    }

    /**
     * Gets the DC for a specific check difficulty
     * @param difficulty The difficulty level
     * @return The DC for the check
     */
    public int getDC(CheckDifficulty difficulty) {
        switch (difficulty) {
            case VERY_EASY:
                return 5;
            case EASY:
                return 10;
            case AVERAGE:
                return 15;
            case CHALLENGING:
                return 20;
            case HARD:
                return 25;
            case VERY_HARD:
                return 30;
            case NEARLY_IMPOSSIBLE:
                return 40;
            default:
                return 10;
        }
    }

    /**
     * Gets synergy bonuses with other skills
     * @return List of skills that provide synergy bonuses
     */
    public List<SkillType> getSynergySkills() {
        List<SkillType> synergies = new ArrayList<>();
        switch (this) {
            case KNOWLEDGE_ARCANA:
                synergies.add(SPELLCRAFT);
                break;
            case KNOWLEDGE_DUNGEONEERING:
                synergies.add(SURVIVAL);
                break;
            case KNOWLEDGE_GEOGRAPHY:
                synergies.add(SURVIVAL);
                break;
            case KNOWLEDGE_NATURE:
                synergies.add(SURVIVAL);
                break;
            // Add more synergies as needed
        }
        return synergies;
    }

    /**
     * Check difficulty levels for skill checks
     */
    public enum CheckDifficulty {
        VERY_EASY,
        EASY,
        AVERAGE,
        CHALLENGING,
        HARD,
        VERY_HARD,
        NEARLY_IMPOSSIBLE
    }

    /**
     * Calculates the total bonus for a skill check
     * @param ranks Number of ranks in the skill
     * @param abilityMod Key ability modifier
     * @param classSkill Whether this is a class skill
     * @param miscBonus Any miscellaneous bonuses
     * @param armorPenalty Armor check penalty if applicable
     * @return Total bonus for the skill check
     */
    public int calculateBonus(int ranks, int abilityMod, boolean classSkill,
                              int miscBonus, int armorPenalty) {
        int total = ranks + abilityMod + miscBonus;

        // Add class skill bonus if has at least 1 rank
        if (classSkill && ranks > 0) {
            total += 3;
        }

        // Apply armor check penalty if applicable
        if (armorCheckPenalty) {
            total += armorPenalty;
        }

        return total;
    }
}