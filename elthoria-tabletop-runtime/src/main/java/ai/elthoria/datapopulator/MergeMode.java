package ai.elthoria.datapopulator;

/**
 * Defines how populators handle existing data during import.
 */
public enum MergeMode {
    /**
     * Skip entities that already exist (by name).
     * New entities are inserted, existing entities are unchanged.
     * This is the default behavior.
     */
    SKIP,

    /**
     * Update entities that already exist with new data from CSV.
     * New entities are inserted, existing entities are updated.
     * User-customized data (like manually added bonuses) is preserved.
     */
    UPDATE,

    /**
     * Clear all existing entities and reload from CSV.
     * This is a complete replacement - all existing data is deleted first.
     * Use with caution as this removes any user customizations.
     */
    REPLACE
}
