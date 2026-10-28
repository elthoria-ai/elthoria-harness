package ai.elthoria.models;

/**
 * Types of stealth challenges in the mini-game
 */
public enum ChallengeType {
    // Original stealth challenges
    STATIONARY_GUARD("Stationary Guard", SkillType.STEALTH, 10, 6),
    PATROLLING_GUARDS("Patrolling Guards", SkillType.STEALTH, 12, 6),
    LIT_AREA("Lit Area/Open Space", SkillType.STEALTH, 15, 0),
    COMPLEX_LOCK("Complex Lock/Trap", SkillType.DISABLE_DEVICE, 15, 6),
    INQUISITIVE_NPC("Inquisitive NPC/Civilian", SkillType.BLUFF, 10, 6),
    RANDOM_COMPLICATION("Random Complication", null, 0, 20),

    // Pickpocketing challenges
    PICKPOCKET_TARGET("Pickpocket Target", SkillType.SLEIGHT_OF_HAND, 15, 6),
    PICKPOCKET_DISTRACTED("Pickpocket Distracted Target", SkillType.SLEIGHT_OF_HAND, 10, 4),
    PLANT_ITEM("Plant Item on Target", SkillType.SLEIGHT_OF_HAND, 18, 6),

    // Crowd management challenges
    NAVIGATE_CROWD("Navigate Through Crowd", SkillType.STEALTH, 12, 4),
    BLEND_INTO_CROWD("Blend Into Crowd", SkillType.DISGUISE, 14, 6),
    CREATE_DISTRACTION("Create Distraction", SkillType.BLUFF, 12, 6),
    WORK_THE_CROWD("Work the Crowd", SkillType.DIPLOMACY, 15, 6),
    INCITE_CROWD("Incite the Crowd", SkillType.INTIMIDATE, 16, 8),
    CROWD_SURFING("Move Unnoticed in Dense Crowd", SkillType.ACROBATICS, 14, 6),

    // Patrol challenges (timed rotation mechanics)
    TIMED_PATROL("Timed Patrol Window", SkillType.STEALTH, 14, 4),
    PATROL_ROTATION("Avoid Patrol Rotation", SkillType.STEALTH, 16, 6),
    PATROL_OVERLAP("Navigate Patrol Overlap", SkillType.STEALTH, 18, 6),
    DISTRACT_PATROL("Distract Patrol Guards", SkillType.BLUFF, 14, 6),
    WAIT_FOR_OPENING("Wait for Patrol Gap", SkillType.PERCEPTION, 12, 4),
    RUSH_BEFORE_ROTATION("Rush Before Rotation", SkillType.ACROBATICS, 15, 6);

    private final String description;
    private final SkillType primarySkill;
    private final int baseDC;
    private final int diceRange; // For adding random 1d6 or 1d20

    ChallengeType(String description, SkillType primarySkill, int baseDC, int diceRange) {
        this.description = description;
        this.primarySkill = primarySkill;
        this.baseDC = baseDC;
        this.diceRange = diceRange;
    }

    public String getDescription() {
        return description;
    }

    public SkillType getPrimarySkill() {
        return primarySkill;
    }

    public int getBaseDC() {
        return baseDC;
    }

    public int getDiceRange() {
        return diceRange;
    }

    /**
     * Roll the oracle (d20) to determine challenge type (standard stealth)
     */
    public static ChallengeType rollOracle(int roll) {
        if (roll >= 1 && roll <= 4) {
            return STATIONARY_GUARD;
        } else if (roll >= 5 && roll <= 8) {
            return PATROLLING_GUARDS;
        } else if (roll >= 9 && roll <= 11) {
            return LIT_AREA;
        } else if (roll >= 12 && roll <= 14) {
            return COMPLEX_LOCK;
        } else if (roll >= 15 && roll <= 17) {
            return INQUISITIVE_NPC;
        } else {
            return RANDOM_COMPLICATION;
        }
    }

    /**
     * Roll the oracle for pickpocketing challenges
     */
    public static ChallengeType rollPickpocketOracle(int roll) {
        if (roll >= 1 && roll <= 8) {
            return PICKPOCKET_TARGET;
        } else if (roll >= 9 && roll <= 14) {
            return PICKPOCKET_DISTRACTED;
        } else if (roll >= 15 && roll <= 17) {
            return PLANT_ITEM;
        } else {
            return RANDOM_COMPLICATION;
        }
    }

    /**
     * Roll the oracle for crowd management challenges
     */
    public static ChallengeType rollCrowdOracle(int roll) {
        if (roll >= 1 && roll <= 4) {
            return NAVIGATE_CROWD;
        } else if (roll >= 5 && roll <= 8) {
            return BLEND_INTO_CROWD;
        } else if (roll >= 9 && roll <= 11) {
            return CREATE_DISTRACTION;
        } else if (roll >= 12 && roll <= 14) {
            return WORK_THE_CROWD;
        } else if (roll >= 15 && roll <= 17) {
            return INCITE_CROWD;
        } else if (roll >= 18 && roll <= 19) {
            return CROWD_SURFING;
        } else {
            return RANDOM_COMPLICATION;
        }
    }

    /**
     * Check if this is a pickpocket-related challenge
     */
    public boolean isPickpocketChallenge() {
        return this == PICKPOCKET_TARGET || this == PICKPOCKET_DISTRACTED || this == PLANT_ITEM;
    }

    /**
     * Check if this is a crowd-related challenge
     */
    public boolean isCrowdChallenge() {
        return this == NAVIGATE_CROWD || this == BLEND_INTO_CROWD ||
               this == CREATE_DISTRACTION || this == WORK_THE_CROWD ||
               this == INCITE_CROWD || this == CROWD_SURFING;
    }

    /**
     * Roll the oracle for patrol-based challenges
     */
    public static ChallengeType rollPatrolOracle(int roll) {
        if (roll >= 1 && roll <= 4) {
            return TIMED_PATROL;
        } else if (roll >= 5 && roll <= 8) {
            return PATROL_ROTATION;
        } else if (roll >= 9 && roll <= 11) {
            return PATROL_OVERLAP;
        } else if (roll >= 12 && roll <= 14) {
            return DISTRACT_PATROL;
        } else if (roll >= 15 && roll <= 17) {
            return WAIT_FOR_OPENING;
        } else if (roll >= 18 && roll <= 19) {
            return RUSH_BEFORE_ROTATION;
        } else {
            return RANDOM_COMPLICATION;
        }
    }

    /**
     * Check if this is a patrol-related challenge
     */
    public boolean isPatrolChallenge() {
        return this == PATROLLING_GUARDS || this == TIMED_PATROL ||
               this == PATROL_ROTATION || this == PATROL_OVERLAP ||
               this == DISTRACT_PATROL || this == WAIT_FOR_OPENING ||
               this == RUSH_BEFORE_ROTATION;
    }
}
