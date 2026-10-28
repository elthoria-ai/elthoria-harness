package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DTO for reporting the result of a mechanics migration operation.
 * Contains success status, counts of merged/migrated entities, and any error messages.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MigrationResult {

    private boolean success;
    private String message;

    // Counts of merged (deduplicated) entities
    private int spellsMerged;
    private int classesMerged;
    private int racesMerged;
    private int featsMerged;
    private int itemsMerged;
    private int buffsMerged;

    // Counts of migrated entities (game reference cleared)
    private int spellsMigrated;
    private int classesMigrated;
    private int racesMigrated;
    private int featsMigrated;
    private int itemsMigrated;
    private int buffsMigrated;

    // Counts of character references updated
    private int characterClassReferencesUpdated;
    private int characterSpellReferencesUpdated;
    private int characterFeatReferencesUpdated;
    private int characterBuffReferencesUpdated;
    private int characterRaceReferencesUpdated;
    private int inventoryItemReferencesUpdated;

    // Error details if any
    @Builder.Default
    private List<String> errors = new ArrayList<>();

    @Builder.Default
    private List<String> warnings = new ArrayList<>();

    // Timing information
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private long durationMillis;

    /**
     * Get total count of merged (deduplicated) entities
     */
    public int getTotalMerged() {
        return spellsMerged + classesMerged + racesMerged
            + featsMerged + itemsMerged + buffsMerged;
    }

    /**
     * Get total count of migrated entities
     */
    public int getTotalMigrated() {
        return spellsMigrated + classesMigrated + racesMigrated
            + featsMigrated + itemsMigrated + buffsMigrated;
    }

    /**
     * Get total count of character references updated
     */
    public int getTotalReferencesUpdated() {
        return characterClassReferencesUpdated + characterSpellReferencesUpdated
            + characterFeatReferencesUpdated + characterBuffReferencesUpdated
            + characterRaceReferencesUpdated + inventoryItemReferencesUpdated;
    }

    /**
     * Add an error message
     */
    public void addError(String error) {
        if (this.errors == null) {
            this.errors = new ArrayList<>();
        }
        this.errors.add(error);
    }

    /**
     * Add a warning message
     */
    public void addWarning(String warning) {
        if (this.warnings == null) {
            this.warnings = new ArrayList<>();
        }
        this.warnings.add(warning);
    }

    /**
     * Check if there were any errors
     */
    public boolean hasErrors() {
        return errors != null && !errors.isEmpty();
    }

    /**
     * Check if there were any warnings
     */
    public boolean hasWarnings() {
        return warnings != null && !warnings.isEmpty();
    }
}
