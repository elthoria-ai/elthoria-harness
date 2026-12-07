package ai.elthoria.datapopulator;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Base interface for data populators.
 * Implement this to create specific data population scenarios.
 */
public interface DataPopulator {

    /**
     * Get the name of this populator
     */
    String getName();

    /**
     * Get description of what this populator does
     */
    String getDescription();

    /**
     * Populate data into the database
     * @return PopulationResult with details of what was created
     */
    PopulationResult populate();

    /**
     * Clear data created by this populator
     */
    void clear();

    /**
     * Check if this populator has already been run
     */
    boolean isPopulated();

    /**
     * Result of a population operation
     */
    class PopulationResult {
        private final String populatorName;
        private final boolean success;
        private final String message;
        private final List<PopulatedEntity> entities;
        private final long durationMs;
        private final int processedCount;

        public PopulationResult(String populatorName, boolean success, String message,
                              List<PopulatedEntity> entities, long durationMs) {
            this(populatorName, success, message, entities, durationMs, entities != null ? entities.size() : 0);
        }

        public PopulationResult(String populatorName, boolean success, String message,
                              List<PopulatedEntity> entities, long durationMs, int processedCount) {
            this.populatorName = populatorName;
            this.success = success;
            this.message = message;
            this.entities = entities;
            this.durationMs = durationMs;
            this.processedCount = processedCount;
        }

        public String getPopulatorName() { return populatorName; }
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public List<PopulatedEntity> getEntities() { return entities; }
        public long getDurationMs() { return durationMs; }
        public int getProcessedCount() { return processedCount; }

        @Override
        public String toString() {
            return String.format("%s: %s - Processed %d entities in %dms",
                populatorName, message, processedCount, durationMs);
        }
    }

    /**
     * Information about a populated entity
     */
    class PopulatedEntity {
        private final String entityType;
        private final Long entityId;
        private final String entityName;
        private final String description;

        public PopulatedEntity(String entityType, Long entityId, String entityName, String description) {
            this.entityType = entityType;
            this.entityId = entityId;
            this.entityName = entityName;
            this.description = description;
        }

        // Original getters
        public String getEntityType() { return entityType; }
        public Long getEntityId() { return entityId; }
        public String getEntityName() { return entityName; }
        public String getDescription() { return description; }

        // Aliased getters for frontend compatibility
        @JsonProperty("name")
        public String getName() { return entityName; }

        @JsonProperty("id")
        public Long getId() { return entityId; }

        @JsonProperty("details")
        public String getDetails() { return description; }

        @Override
        public String toString() {
            return String.format("%s [%d]: %s - %s", entityType, entityId, entityName, description);
        }
    }
}
