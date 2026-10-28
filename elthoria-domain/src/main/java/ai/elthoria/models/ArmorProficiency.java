package ai.elthoria.models;

/**
 * Represents different types of armor proficiencies in the game.
 */
public enum ArmorProficiency {
    LIGHT("Light Armor", 0),
    MEDIUM("Medium Armor", -2),
    HEAVY("Heavy Armor", -6),
    SHIELD("Shield", -1),
    TOWER_SHIELD("Tower Shield", -10);

    private final String name;
    private final int armorCheckPenalty;

    ArmorProficiency(String name, int armorCheckPenalty) {
        this.name = name;
        this.armorCheckPenalty = armorCheckPenalty;
    }

    public String getName() {
        return name;
    }

    public int getArmorCheckPenalty() {
        return armorCheckPenalty;
    }

    /**
     * Gets the non-proficiency penalty for this armor type.
     * @return The armor check penalty when not proficient
     */
    public int getNonProficientPenalty() {
        return armorCheckPenalty * 2;
    }

    /**
     * Checks if this proficiency covers another proficiency
     * @param other The other proficiency to check
     * @return true if this proficiency includes the other
     */
    public boolean covers(ArmorProficiency other) {
        if (this == other) return true;
        switch (this) {
            case HEAVY:
                return other == MEDIUM || other == LIGHT;
            case MEDIUM:
                return other == LIGHT;
            default:
                return false;
        }
    }
}