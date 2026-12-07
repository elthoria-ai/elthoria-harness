package ai.elthoria.datapopulator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.util.ArrayList;
import java.util.List;

/**
 * Base implementation with common functionality for data populators
 */
public abstract class BaseDataPopulator implements DataPopulator {

    protected final Logger logger = LoggerFactory.getLogger(getClass());

    @PersistenceContext
    protected EntityManager entityManager;

    @Override
    public PopulationResult populate() {
        long startTime = System.currentTimeMillis();
        List<PopulatedEntity> entities = new ArrayList<>();
        int processedCount = 0;

        try {
            logger.info("Starting population: {}", getName());

            if (isPopulated() && !shouldOverwrite()) {
                logger.info("Data already populated, skipping: {}", getName());
                // Return the existing count when already populated
                processedCount = getExistingCount();
                return new PopulationResult(
                    getName(),
                    true,
                    String.format("Already populated (%d entities exist)", processedCount),
                    entities,
                    System.currentTimeMillis() - startTime,
                    processedCount
                );
            }

            PopulationData data = doPopulateWithCount();
            entities = data.entities;
            processedCount = data.processedCount;

            entityManager.flush();
            entityManager.clear();

            long duration = System.currentTimeMillis() - startTime;
            logger.info("Completed population: {} - Created {} entities in {}ms",
                getName(), processedCount, duration);

            return new PopulationResult(
                getName(),
                true,
                String.format("Successfully created %d entities", processedCount),
                entities,
                duration,
                processedCount
            );

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            logger.error("Failed to populate data: {}", getName(), e);

            // Clear the EntityManager to reset the Hibernate session state
            // This prevents cascading failures in subsequent populators
            try {
                entityManager.clear();
            } catch (Exception clearEx) {
                logger.warn("Failed to clear EntityManager after error: {}", clearEx.getMessage());
            }

            return new PopulationResult(
                getName(),
                false,
                "Error: " + e.getMessage(),
                entities,
                duration,
                processedCount
            );
        }
    }

    /**
     * Data returned from doPopulate including processed count
     */
    protected static class PopulationData {
        public final List<PopulatedEntity> entities;
        public final int processedCount;

        public PopulationData(List<PopulatedEntity> entities, int processedCount) {
            this.entities = entities;
            this.processedCount = processedCount;
        }
    }

    /**
     * Implement this to do the actual population with count.
     * Default implementation wraps doPopulate() for backward compatibility.
     */
    protected PopulationData doPopulateWithCount() {
        List<PopulatedEntity> entities = doPopulate();
        // Try to extract count from entities, or use list size
        int count = entities.isEmpty() ? 0 : extractCount(entities);
        return new PopulationData(entities, count);
    }

    /**
     * Extract actual processed count from entity summaries.
     * Override for custom extraction logic.
     */
    protected int extractCount(List<PopulatedEntity> entities) {
        // If there's a single summary entity, try to use its ID as the count
        if (entities.size() == 1 && entities.get(0).getEntityId() != null) {
            return entities.get(0).getEntityId().intValue();
        }
        return entities.size();
    }

    /**
     * Get count of existing entities for this populator.
     * Override to provide accurate count.
     */
    public int getExistingCount() {
        return 0;
    }

    /**
     * Implement this to do the actual population
     */
    protected abstract List<PopulatedEntity> doPopulate();

    /**
     * Override to change whether existing data should be overwritten
     */
    protected boolean shouldOverwrite() {
        return false;
    }

    /**
     * Helper to create PopulatedEntity
     */
    protected PopulatedEntity createEntity(String type, Long id, String name, String description) {
        return new PopulatedEntity(type, id, name, description);
    }

    /**
     * Helper to persist and return entity with ID
     */
    protected <T> T persistEntity(T entity) {
        entityManager.persist(entity);
        entityManager.flush();
        return entity;
    }
}
