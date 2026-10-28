package ai.elthoria.grid.themes;

/**
 * Complications that can be added to quests to increase difficulty and interest
 */
public enum QuestComplication {
    // Time-based complications
    TIME_PRESSURE("Time Pressure", "Quest must be completed within a time limit"),
    TICKING_CLOCK("Ticking Clock", "Situation worsens over time if not addressed"),
    DEADLINE("Deadline", "Severe consequences if not completed by deadline"),
    
    // Social complications
    BETRAYAL("Betrayal", "An ally turns against the party"),
    DECEPTION("Deception", "Things are not as they appear"),
    MORAL_DILEMMA("Moral Dilemma", "Requires difficult ethical choice"),
    COMPETING_PARTY("Competing Party", "Rivals also pursuing the same goal"),
    
    // Mechanical complications
    STEALTH_REQUIRED("Stealth Required", "Must avoid detection"),
    NO_KILLING("No Killing", "Must complete without lethal force"),
    ESCORT_PROTECTION("Escort Protection", "Must keep NPC alive"),
    LIMITED_RESOURCES("Limited Resources", "Restricted equipment or supplies"),
    
    // Environmental complications
    HAZARDOUS_TERRAIN("Hazardous Terrain", "Dangerous environmental obstacles"),
    CURSED_LOCATION("Cursed Location", "Area has harmful supernatural effects"),
    COLLAPSING_STRUCTURE("Collapsing Structure", "Location is unstable and deteriorating"),
    
    // Enemy complications
    REINFORCEMENTS("Reinforcements", "Enemies call for backup"),
    ELITE_GUARDS("Elite Guards", "Unusually powerful defenders"),
    ALARM_SYSTEM("Alarm System", "Getting caught triggers full alert"),
    
    // Mystery complications
    FALSE_LEADS("False Leads", "Misleading clues complicate investigation"),
    HIDDEN_IDENTITY("Hidden Identity", "Target's true nature is concealed"),
    MULTIPLE_SUSPECTS("Multiple Suspects", "Several possible culprits"),
    
    // Magical complications
    ANTI_MAGIC_ZONE("Anti-Magic Zone", "Magic is suppressed or unreliable"),
    CURSE("Curse", "Party members are afflicted"),
    ILLUSIONS("Illusions", "Reality is distorted by magic"),
    
    // None
    NONE("None", "No special complications");
    
    private final String displayName;
    private final String description;
    
    QuestComplication(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public String getDescription() {
        return description;
    }
}
