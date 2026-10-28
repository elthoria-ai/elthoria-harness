package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for reporting the current status of game-scoped mechanics migration.
 * Shows how many entities of each type still need to be migrated to global scope.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MigrationStatusReport {

    private long spellsToMigrate;
    private long classesToMigrate;
    private long racesToMigrate;
    private long featsToMigrate;
    private long itemsToMigrate;
    private long buffsToMigrate;

    // Counts of already-global mechanics
    private long globalSpells;
    private long globalClasses;
    private long globalRaces;
    private long globalFeats;
    private long globalItems;
    private long globalBuffs;

    /**
     * Get total count of mechanics that still need migration
     */
    public long getTotalToMigrate() {
        return spellsToMigrate + classesToMigrate + racesToMigrate
            + featsToMigrate + itemsToMigrate + buffsToMigrate;
    }

    /**
     * Get total count of mechanics already global
     */
    public long getTotalGlobal() {
        return globalSpells + globalClasses + globalRaces
            + globalFeats + globalItems + globalBuffs;
    }

    /**
     * Check if migration is still needed
     */
    public boolean isMigrationNeeded() {
        return getTotalToMigrate() > 0;
    }

    /**
     * Check if migration is complete (all mechanics are global)
     */
    public boolean isMigrationComplete() {
        return getTotalToMigrate() == 0;
    }
}
