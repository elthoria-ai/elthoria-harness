package ai.elthoria.grid.themes;

/**
 * Archetypes for quest structures and patterns
 */
public enum QuestArchetype {
    // Linear quests
    SIMPLE_FETCH("Simple Fetch", QuestStructure.LINEAR, QuestComplexity.SIMPLE,
                 "Retrieve a specific item and return it"),
    ASSASSINATION("Assassination", QuestStructure.LINEAR, QuestComplexity.SIMPLE,
                  "Eliminate a specific target"),
    DELIVERY("Delivery", QuestStructure.LINEAR, QuestComplexity.SIMPLE,
             "Transport an item from point A to point B"),
    
    // Multi-step linear quests
    INVESTIGATION("Investigation", QuestStructure.LINEAR, QuestComplexity.MODERATE,
                  "Gather clues to solve a mystery"),
    RESCUE_MISSION("Rescue Mission", QuestStructure.LINEAR, QuestComplexity.MODERATE,
                   "Find and free a captive, then escort them to safety"),
    ARTIFACT_RECOVERY("Artifact Recovery", QuestStructure.LINEAR, QuestComplexity.MODERATE,
                      "Locate pieces or clues, then retrieve the artifact"),
    
    // Branching quests
    MORAL_CHOICE("Moral Choice", QuestStructure.BRANCHING, QuestComplexity.MODERATE,
                 "Make decisions that affect the outcome"),
    FACTION_CONFLICT("Faction Conflict", QuestStructure.BRANCHING, QuestComplexity.COMPLEX,
                     "Choose sides in a conflict between groups"),
    MYSTERY("Mystery", QuestStructure.BRANCHING, QuestComplexity.COMPLEX,
            "Investigate with multiple possible suspects and outcomes"),
    
    // Repeatable quests
    BOUNTY_HUNTING("Bounty Hunting", QuestStructure.REPEATABLE, QuestComplexity.SIMPLE,
                   "Hunt down marked targets for rewards"),
    COLLECTION("Collection", QuestStructure.REPEATABLE, QuestComplexity.SIMPLE,
               "Gather multiple instances of specific items"),
    PATROL("Patrol", QuestStructure.REPEATABLE, QuestComplexity.SIMPLE,
           "Clear areas of threats regularly"),
    
    // Time-limited quests
    DEFENSE("Defense", QuestStructure.TIME_LIMITED, QuestComplexity.MODERATE,
            "Hold a position against waves of enemies"),
    ESCAPE("Escape", QuestStructure.TIME_LIMITED, QuestComplexity.MODERATE,
           "Reach the exit before time runs out"),
    DEFUSAL("Defusal", QuestStructure.TIME_LIMITED, QuestComplexity.COMPLEX,
            "Prevent a catastrophe before it occurs"),
    
    // Multi-stage quests
    EPIC_JOURNEY("Epic Journey", QuestStructure.MULTI_STAGE, QuestComplexity.COMPLEX,
                 "Complete multiple major objectives in sequence"),
    RISE_TO_POWER("Rise to Power", QuestStructure.MULTI_STAGE, QuestComplexity.COMPLEX,
                  "Gain influence and authority through multiple challenges"),
    CORRUPTION_CLEANSING("Corruption Cleansing", QuestStructure.MULTI_STAGE, QuestComplexity.COMPLEX,
                         "Purify multiple corrupted areas or artifacts");
    
    private final String displayName;
    private final QuestStructure structure;
    private final QuestComplexity complexity;
    private final String description;
    
    QuestArchetype(String displayName, QuestStructure structure, QuestComplexity complexity, String description) {
        this.displayName = displayName;
        this.structure = structure;
        this.complexity = complexity;
        this.description = description;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public QuestStructure getStructure() {
        return structure;
    }
    
    public QuestComplexity getComplexity() {
        return complexity;
    }
    
    public String getDescription() {
        return description;
    }
    
    public enum QuestStructure {
        LINEAR,         // One path to completion
        BRANCHING,      // Multiple paths with different outcomes
        REPEATABLE,     // Can be done multiple times
        TIME_LIMITED,   // Must be completed within time constraint
        MULTI_STAGE     // Multiple sequential major objectives
    }
    
    public enum QuestComplexity {
        SIMPLE(1),      // 1-2 objectives
        MODERATE(3),    // 3-4 objectives
        COMPLEX(5);     // 5+ objectives
        
        private final int baseObjectives;
        
        QuestComplexity(int baseObjectives) {
            this.baseObjectives = baseObjectives;
        }
        
        public int getBaseObjectives() {
            return baseObjectives;
        }
    }
}
