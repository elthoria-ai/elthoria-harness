package ai.elthoria.models;

/**
 * Status of a stealth mini-game
 */
public enum GameStatus {
    IN_PROGRESS("In Progress"),
    SUCCESS("Success - Objective Reached"),
    DETECTED("Detected - Alert Level Reached Maximum"),
    ABANDONED("Abandoned");

    private final String description;

    GameStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
