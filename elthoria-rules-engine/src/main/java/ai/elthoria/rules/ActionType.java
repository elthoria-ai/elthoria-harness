package ai.elthoria.rules;

/**
 * PF1e action types for action economy tracking.
 */
public enum ActionType {
    STANDARD("Standard Action", "Attack, cast most spells, use special ability"),
    MOVE("Move Action", "Move up to speed, draw weapon, stand up"),
    FULL_ROUND("Full-Round Action", "Full attack, charge, withdraw, run"),
    SWIFT("Swift Action", "One per turn: quickened spell, some class abilities"),
    IMMEDIATE("Immediate Action", "Like swift but can be used off-turn; uses swift next turn"),
    FREE("Free Action", "Speak, drop item, cease concentration"),
    NOT_AN_ACTION("Not an Action", "5-foot step, delay, some special abilities");

    private final String displayName;
    private final String description;

    ActionType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }
}
