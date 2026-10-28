package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents the differences between two rule snapshots or between a snapshot and live rules.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SnapshotDiff {

    private String sourceLabel;  // e.g., "Snapshot v1.0" or "Live Rules"
    private String targetLabel;  // e.g., "Snapshot v2.0" or "Live Rules"
    private LocalDateTime sourceTimestamp;
    private LocalDateTime targetTimestamp;

    @Builder.Default
    private List<RuleDiff> featChanges = new ArrayList<>();

    @Builder.Default
    private List<RuleDiff> spellChanges = new ArrayList<>();

    @Builder.Default
    private List<RuleDiff> classChanges = new ArrayList<>();

    @Builder.Default
    private List<RuleDiff> raceChanges = new ArrayList<>();

    @Builder.Default
    private List<RuleDiff> itemChanges = new ArrayList<>();

    /**
     * Gets total count of all changes.
     */
    public int getTotalChanges() {
        return featChanges.size() + spellChanges.size() + classChanges.size() +
               raceChanges.size() + itemChanges.size();
    }

    /**
     * Checks if there are any changes.
     */
    public boolean hasChanges() {
        return getTotalChanges() > 0;
    }

    /**
     * Represents a single rule change.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RuleDiff {

        private ChangeType changeType;
        private String ruleType;      // "feat", "spell", "class", "race", "item"
        private Long ruleId;           // ID in live rules
        private String ruleName;

        // For ADDED/REMOVED, only one side is present
        private String sourceValue;    // JSON or null
        private String targetValue;    // JSON or null

        @Builder.Default
        private List<FieldChange> fieldChanges = new ArrayList<>();

        /**
         * Gets a summary of the change.
         */
        public String getSummary() {
            switch (changeType) {
                case ADDED:
                    return String.format("Added %s: %s", ruleType, ruleName);
                case REMOVED:
                    return String.format("Removed %s: %s", ruleType, ruleName);
                case MODIFIED:
                    return String.format("Modified %s: %s (%d field%s changed)",
                                       ruleType, ruleName, fieldChanges.size(),
                                       fieldChanges.size() == 1 ? "" : "s");
                default:
                    return "";
            }
        }
    }

    /**
     * Represents a change to a specific field within a rule.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FieldChange {

        private String fieldName;
        private String oldValue;
        private String newValue;
        private FieldChangeType changeType;

        /**
         * Gets a human-readable summary.
         */
        public String getSummary() {
            switch (changeType) {
                case ADDED:
                    return String.format("%s: (added) %s", fieldName, newValue);
                case REMOVED:
                    return String.format("%s: %s (removed)", fieldName, oldValue);
                case MODIFIED:
                    return String.format("%s: %s → %s", fieldName, oldValue, newValue);
                default:
                    return "";
            }
        }
    }

    /**
     * Type of change to a rule.
     */
    public enum ChangeType {
        ADDED,      // Rule exists in target but not source
        REMOVED,    // Rule exists in source but not target
        MODIFIED    // Rule exists in both but has differences
    }

    /**
     * Type of change to a field.
     */
    public enum FieldChangeType {
        ADDED,      // Field exists in new but not old
        REMOVED,    // Field exists in old but not new
        MODIFIED    // Field exists in both but value changed
    }
}
