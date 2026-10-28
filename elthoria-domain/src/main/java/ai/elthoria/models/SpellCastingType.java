package ai.elthoria.models;

/**
 * Represents different types of spellcasting in the game.
 */
public enum SpellCastingType {
    ARCANE("Arcane", true, false),
    DIVINE("Divine", false, true),
    NONE("NONE", false, false),
    PSYCHIC("Psychic", true, false);


    private final String name;
    private final boolean arcaneSpellFailure;
    private final boolean divineComponentSubstitution;

    SpellCastingType(String name, boolean arcaneSpellFailure, boolean divineComponentSubstitution) {
        this.name = name;
        this.arcaneSpellFailure = arcaneSpellFailure;
        this.divineComponentSubstitution = divineComponentSubstitution;
    }

    public String getName() {
        return name;
    }

    /**
     * Checks if this type of spellcasting is affected by arcane spell failure.
     * @return true if affected by arcane spell failure
     */
    public boolean hasArcaneSpellFailure() {
        return arcaneSpellFailure;
    }

    /**
     * Checks if this type of spellcasting can use divine focus instead of material components.
     * @return true if divine focus substitution is allowed
     */
    public boolean allowsDivineFocusSubstitution() {
        return divineComponentSubstitution;
    }

    /**
     * Gets the applicable spell slots for this casting type
     * @param characterClass The class to check
     * @param level The level to check
     * @return Number of spell slots available
     */
    public int getSpellSlotsPerDay(String characterClass, int level) {
        // This would contain the spell slot progression tables for different classes
        // Simplified example:
        if (this == ARCANE && characterClass.equals("Wizard")) {
            return level + 1;
        } else if (this == DIVINE && characterClass.equals("Cleric")) {
            return level + 1;
        }
        return 0;
    }

    /**
     * Gets the highest spell level available for this casting type
     * @param characterClass The class to check
     * @param level The level to check
     * @return Highest available spell level
     */
    public int getHighestSpellLevel(String characterClass, int level) {
        // This would contain the spell level progression for different classes
        // Simplified example:
        return (level - 1) / 2;
    }
}