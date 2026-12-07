package ai.elthoria.datapopulator;

import ai.elthoria.models.RPGClass;
import ai.elthoria.models.Spell;
import ai.elthoria.models.SpellComponent;
import ai.elthoria.models.SpellLevel;
import ai.elthoria.repositories.RPGClassRepository;
import ai.elthoria.repositories.SpellRepository;
import ai.elthoria.contenttooling.SpellLoader;
import ai.elthoria.contenttooling.csv.RPGClassResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.*;

/**
 * Populator for Spell data from the bundled CSV file.
 * Loads spells with full field mapping including school, components, and spell levels per class.
 * Supports merge modes: SKIP (skip existing), UPDATE (update existing), REPLACE (clear and reload).
 */
@Component
public class SpellPopulator extends BaseDataPopulator {

    private static final int BATCH_SIZE = 100;

    private final SpellRepository spellRepository;
    private final RPGClassRepository rpgClassRepository;
    private final SpellLoader spellLoader;

    /** Current merge mode for population operations */
    private MergeMode mergeMode = MergeMode.SKIP;

    public SpellPopulator(
            SpellRepository spellRepository,
            RPGClassRepository rpgClassRepository,
            SpellLoader spellLoader) {
        this.spellRepository = spellRepository;
        this.rpgClassRepository = rpgClassRepository;
        this.spellLoader = spellLoader;
    }

    /**
     * Set the merge mode for subsequent populate operations.
     * @param mode SKIP (default), UPDATE, or REPLACE
     */
    public void setMergeMode(MergeMode mode) {
        this.mergeMode = mode != null ? mode : MergeMode.SKIP;
    }

    /**
     * Get the current merge mode.
     */
    public MergeMode getMergeMode() {
        return mergeMode;
    }

    @Override
    public String getName() {
        return "Spells";
    }

    @Override
    public String getDescription() {
        return "Pathfinder spells from bundled CSV (~8000 spells)";
    }

    @Override
    public boolean isPopulated() {
        return spellRepository.count() > 0;
    }

    @Override
    public int getExistingCount() {
        return (int) spellRepository.count();
    }

    @Override
    public void clear() {
        logger.info("Clearing all spells...");
        spellRepository.deleteAll();
        spellRepository.flush();
        logger.info("Cleared all spells");
    }

    @Override
    protected PopulationData doPopulateWithCount() {
        List<PopulatedEntity> populatedEntities = new ArrayList<>();
        int totalProcessed = 0;

        if (!spellLoader.isResourceAvailable()) {
            logger.warn("Spell CSV resource is not available");
            return new PopulationData(populatedEntities, 0);
        }

        // Handle REPLACE mode - clear all first
        if (mergeMode == MergeMode.REPLACE) {
            logger.info("REPLACE mode: Clearing all existing spells before import...");
            clear();
        }

        try {
            // Load classes for spell level lookup
            // Use array wrapper to allow reassignment while keeping reference effectively final
            final Map<String, RPGClass>[] classCacheHolder = new Map[]{buildClassCache()};
            RPGClassResolver classResolver = name ->
                    Optional.ofNullable(classCacheHolder[0].get(normalizeClassName(name)));

            logger.info("Loading spells from CSV with {} classes cached (mode: {})...", classCacheHolder[0].size(), mergeMode);

            // Load spells with class relationships
            List<Spell> spells = spellLoader.loadWithClasses(classResolver);
            logger.info("Loaded {} spells from CSV, beginning database operations...", spells.size());

            int inserted = 0;
            int updated = 0;
            int skipped = 0;

            for (Spell csvSpell : spells) {
                Optional<Spell> existingOpt = spellRepository.findFirstByName(csvSpell.getName());

                if (existingOpt.isPresent()) {
                    if (mergeMode == MergeMode.UPDATE) {
                        // Merge with existing spell
                        Spell existing = existingOpt.get();
                        mergeSpell(existing, csvSpell);
                        entityManager.merge(existing);
                        updated++;
                    } else {
                        // SKIP mode (or REPLACE which cleared already)
                        skipped++;
                        continue;
                    }
                } else {
                    // New spell - insert
                    entityManager.persist(csvSpell);
                    inserted++;
                }

                // Batch flush and clear for memory management
                int processed = inserted + updated;
                if (processed % BATCH_SIZE == 0 && processed > 0) {
                    entityManager.flush();
                    entityManager.clear();
                    logger.debug("Processed {} spells so far ({} inserted, {} updated)...", processed, inserted, updated);

                    // Rebuild class cache after clear
                    classCacheHolder[0] = buildClassCache();
                }
            }

            // Final flush
            entityManager.flush();

            totalProcessed = inserted + updated;

            // Build result summary
            String summary = buildSummary(inserted, updated, skipped);
            populatedEntities.add(createEntity(
                    "Spells",
                    (long) totalProcessed,
                    String.format("%d spells processed", totalProcessed),
                    summary
            ));

            logger.info(summary);

        } catch (IOException e) {
            logger.error("Failed to load spells from CSV: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to load spells: " + e.getMessage(), e);
        }

        return new PopulationData(populatedEntities, totalProcessed);
    }

    @Override
    protected List<PopulatedEntity> doPopulate() {
        return doPopulateWithCount().entities;
    }

    /**
     * Merge CSV spell data into an existing spell entity.
     * Preserves ID and user-added data (bonuses, effects, save requirements) while updating CSV fields.
     */
    private void mergeSpell(Spell existing, Spell csvSpell) {
        // Update basic fields from CSV
        existing.setSchool(csvSpell.getSchool());
        existing.setSubschool(csvSpell.getSubschool());
        existing.setDescriptor(csvSpell.getDescriptor());
        existing.setCastingTime(csvSpell.getCastingTime());
        existing.setRange(csvSpell.getRange());
        existing.setTarget(csvSpell.getTarget());
        existing.setArea(csvSpell.getArea());
        existing.setEffect(csvSpell.getEffect());
        existing.setDuration(csvSpell.getDuration());
        existing.setSavingThrow(csvSpell.getSavingThrow());
        existing.setSpellResistance(csvSpell.getSpellResistance());
        existing.setDescription(csvSpell.getDescription());
        existing.setMaterialComponent(csvSpell.getMaterialComponent());
        existing.setFocus(csvSpell.getFocus());
        existing.setAtWill(csvSpell.isAtWill());
        existing.setConcentration(csvSpell.isConcentration());
        existing.setRitual(csvSpell.isRitual());
        existing.setHigherLevelDescription(csvSpell.getHigherLevelDescription());

        // Merge spell components - replace with CSV data
        if (csvSpell.getComponents() != null && !csvSpell.getComponents().isEmpty()) {
            // Clear existing components and add new ones
            existing.getComponents().clear();
            for (SpellComponent comp : csvSpell.getComponents()) {
                existing.addComponent(SpellComponent.builder()
                        .type(comp.getType())
                        .details(comp.getDetails())
                        .consumed(comp.isConsumed())
                        .cost(comp.getCost())
                        .build());
            }
        }

        // Merge spell levels - replace with CSV data
        if (csvSpell.getSpellLevels() != null && !csvSpell.getSpellLevels().isEmpty()) {
            existing.getSpellLevels().clear();
            for (SpellLevel level : csvSpell.getSpellLevels()) {
                existing.addSpellLevel(SpellLevel.builder()
                        .rpgClass(level.getRpgClass())
                        .level(level.getLevel())
                        .build());
            }
        }

        // Note: We intentionally preserve existing bonuses, effects, and save requirements
        // as those may have been customized by the user
    }

    /**
     * Build a summary string for the population result.
     */
    private String buildSummary(int inserted, int updated, int skipped) {
        StringBuilder sb = new StringBuilder();
        sb.append("Mode: ").append(mergeMode).append(". ");

        if (inserted > 0) {
            sb.append(inserted).append(" inserted");
        }
        if (updated > 0) {
            if (inserted > 0) sb.append(", ");
            sb.append(updated).append(" updated");
        }
        if (skipped > 0) {
            if (inserted > 0 || updated > 0) sb.append(", ");
            sb.append(skipped).append(" skipped");
        }

        return sb.toString();
    }

    /**
     * Build a cache of RPGClasses by name for efficient lookup.
     * Maps both exact names and normalized names (e.g., "Sorcerer" and "SORCERER").
     */
    private Map<String, RPGClass> buildClassCache() {
        Map<String, RPGClass> cache = new HashMap<>();

        List<RPGClass> allClasses = rpgClassRepository.findAll();
        for (RPGClass rpgClass : allClasses) {
            String name = rpgClass.getName();
            cache.put(name, rpgClass);
            cache.put(normalizeClassName(name), rpgClass);
        }

        // Also add common variations
        addClassVariations(cache);

        return cache;
    }

    /**
     * Normalize class name for consistent lookup.
     */
    private String normalizeClassName(String name) {
        if (name == null) return null;
        return name.trim().toLowerCase();
    }

    /**
     * Add common variations and aliases for class names.
     */
    private void addClassVariations(Map<String, RPGClass> cache) {
        // Map CSV abbreviations to full names
        Map<String, String> aliases = Map.of(
                "sor", "sorcerer",
                "wiz", "wizard",
                "sorc", "sorcerer"
        );

        for (Map.Entry<String, String> alias : aliases.entrySet()) {
            RPGClass rpgClass = cache.get(alias.getValue());
            if (rpgClass != null) {
                cache.put(alias.getKey(), rpgClass);
            }
        }
    }

    /**
     * Get the count of spells available in the CSV without loading all data.
     *
     * @return Number of spells in CSV, or -1 if unavailable
     */
    public int getAvailableSpellCount() {
        try {
            return spellLoader.getSpellCount();
        } catch (IOException e) {
            logger.warn("Could not get spell count: {}", e.getMessage());
            return -1;
        }
    }

    /**
     * Always return true so the import loop runs.
     * The actual SKIP/UPDATE logic is handled per-entity in doPopulateWithCount().
     * This prevents the early return in BaseDataPopulator.populate() from blocking imports
     * when partial data exists.
     */
    @Override
    protected boolean shouldOverwrite() {
        return true;
    }

    /**
     * Populate with a specific merge mode.
     * @param mode SKIP, UPDATE, or REPLACE
     * @return Population result
     */
    public PopulationResult populateWithMerge(MergeMode mode) {
        MergeMode previousMode = this.mergeMode;
        try {
            setMergeMode(mode);
            return populate();
        } finally {
            setMergeMode(previousMode);
        }
    }
}
