package ai.elthoria.grid.generation;

/**
 * Enum representing different purposes a room can serve in a dungeon.
 * Used to guide content generation and difficulty placement.
 */
public enum RoomPurpose {
    // Core purposes
    ENTRANCE("Entrance", "The starting point of the dungeon", 0.0),
    EXIT("Exit", "The final destination or exit point", 1.0),
    BOSS("Boss Room", "Contains the main antagonist or final challenge", 0.9),
    MINI_BOSS("Mini-Boss Room", "Contains a significant but not final challenge", 0.7),
    
    // Combat purposes
    COMBAT_STANDARD("Combat Room", "Standard combat encounter", 0.5),
    COMBAT_HARD("Hard Combat", "Difficult combat encounter", 0.6),
    COMBAT_HORDE("Horde Room", "Many weaker enemies", 0.5),
    COMBAT_ELITE("Elite Combat", "Few powerful enemies", 0.6),
    
    // Puzzle and trap purposes
    PUZZLE("Puzzle Room", "Contains a puzzle to solve", 0.4),
    TRAP_ROOM("Trap Room", "Heavily trapped area", 0.5),
    PUZZLE_COMBAT("Puzzle Combat", "Combines puzzle-solving with combat", 0.6),
    
    // Treasure and reward purposes
    TREASURE("Treasure Room", "Contains significant loot", 0.6),
    SECRET("Secret Room", "Hidden room with rewards", 0.5),
    VAULT("Vault", "Heavily guarded treasure storage", 0.8),
    
    // Utility purposes
    REST_AREA("Rest Area", "Safe area for recuperation", 0.3),
    CHECKPOINT("Checkpoint", "Save or respawn point", 0.4),
    SHOP("Shop", "Merchant or trading post", 0.3),
    SHRINE("Shrine", "Healing or blessing location", 0.4),
    
    // Story purposes
    STORY("Story Room", "Important narrative content", 0.5),
    LORE("Lore Room", "Contains backstory or world-building", 0.4),
    NPC_ENCOUNTER("NPC Encounter", "Important NPC interaction", 0.4),
    
    // Environmental purposes
    HAZARD("Environmental Hazard", "Natural dangers", 0.5),
    OBSTACLE("Obstacle Course", "Physical challenges", 0.4),
    MAZE("Maze", "Confusing layout", 0.5),
    
    // Special purposes
    HUB("Hub Room", "Central connecting area", 0.5),
    TRANSITION("Transition", "Connects different areas", 0.3),
    EMPTY("Empty Room", "Seemingly empty, builds tension", 0.3),
    AMBUSH("Ambush Room", "Enemies appear after entry", 0.6),
    PRISON("Prison", "Contains captives or prisoners", 0.4),
    LABORATORY("Laboratory", "Experimentation or crafting area", 0.5),
    RITUAL("Ritual Chamber", "Magical or religious ceremonies", 0.7),
    LIBRARY("Library", "Knowledge and information", 0.4),
    ARMORY("Armory", "Weapons and equipment", 0.5),
    THRONE_ROOM("Throne Room", "Seat of power", 0.8);
    
    private final String displayName;
    private final String description;
    private final double defaultProgress;  // 0.0 = early, 1.0 = late
    
    RoomPurpose(String displayName, String description, double defaultProgress) {
        this.displayName = displayName;
        this.description = description;
        this.defaultProgress = defaultProgress;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public String getDescription() {
        return description;
    }
    
    public double getDefaultProgress() {
        return defaultProgress;
    }
    
    /**
     * Checks if this purpose typically contains combat
     */
    public boolean hasCombat() {
        switch (this) {
            case COMBAT_STANDARD:
            case COMBAT_HARD:
            case COMBAT_HORDE:
            case COMBAT_ELITE:
            case BOSS:
            case MINI_BOSS:
            case PUZZLE_COMBAT:
            case VAULT:
            case AMBUSH:
            case THRONE_ROOM:
                return true;
            default:
                return false;
        }
    }
    
    /**
     * Checks if this purpose typically contains treasure
     */
    public boolean hasTreasure() {
        switch (this) {
            case TREASURE:
            case SECRET:
            case VAULT:
            case BOSS:
            case MINI_BOSS:
            case ARMORY:
            case THRONE_ROOM:
                return true;
            default:
                return false;
        }
    }
    
    /**
     * Checks if this purpose is typically safe
     */
    public boolean isSafe() {
        switch (this) {
            case REST_AREA:
            case CHECKPOINT:
            case SHOP:
            case SHRINE:
            case ENTRANCE:
                return true;
            default:
                return false;
        }
    }
    
    /**
     * Gets suggested difficulty modifier for this purpose
     */
    public double getDifficultyModifier() {
        switch (this) {
            case BOSS:
                return 2.0;
            case MINI_BOSS:
            case VAULT:
            case THRONE_ROOM:
                return 1.5;
            case COMBAT_HARD:
            case COMBAT_ELITE:
            case RITUAL:
                return 1.3;
            case COMBAT_STANDARD:
            case PUZZLE_COMBAT:
            case AMBUSH:
                return 1.0;
            case COMBAT_HORDE:
                return 0.8;
            case REST_AREA:
            case SHOP:
            case ENTRANCE:
                return 0.0;
            default:
                return 0.5;
        }
    }
}
