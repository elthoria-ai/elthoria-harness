package ai.elthoria.models;

/**
 * Game modes for the stealth mini-game
 */
public enum StealthGameMode {
    STANDARD("Standard Stealth", "Classic stealth challenges - sneak past guards, pick locks, avoid detection"),
    PICKPOCKET("Pickpocketing", "Focus on stealing items from NPCs and planting evidence"),
    CROWD_MANAGEMENT("Crowd Management", "Navigate and manipulate crowds to achieve objectives"),
    PATROL("Patrol (Timed)", "Race against time! Evade rotating patrols within a time limit. Guards become more alert with each rotation."),
    MIXED("Mixed Mode", "Combination of stealth, pickpocketing, and crowd challenges");

    private final String displayName;
    private final String description;

    StealthGameMode(String displayName, String description) {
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
