package ai.elthoria.datapopulator;

import ai.elthoria.models.Feat;
import ai.elthoria.repositories.FeatRepository;
import ai.elthoria.contenttooling.FeatLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.*;

/**
 * Populator for Feat data from the bundled CSV file.
 * Loads feats with full field mapping including type, prerequisites, and flags.
 * Supports merge modes: SKIP (skip existing), UPDATE (update existing), REPLACE (clear and reload).
 */
@Component
public class FeatPopulator extends BaseDataPopulator {

    private static final int BATCH_SIZE = 100;

    private final FeatRepository featRepository;
    private final FeatLoader featLoader;

    /** Current merge mode for population operations */
    private MergeMode mergeMode = MergeMode.SKIP;

    public FeatPopulator(FeatRepository featRepository, FeatLoader featLoader) {
        this.featRepository = featRepository;
        this.featLoader = featLoader;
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
        return "Feats";
    }

    @Override
    public String getDescription() {
        return "Pathfinder feats from bundled CSV (~2000 feats)";
    }

    @Override
    public boolean isPopulated() {
        return featRepository.count() > 0;
    }

    @Override
    public int getExistingCount() {
        return (int) featRepository.count();
    }

    @Override
    public void clear() {
        logger.info("Clearing all feats...");
        featRepository.deleteAll();
        featRepository.flush();
        logger.info("Cleared all feats");
    }

    @Override
    protected PopulationData doPopulateWithCount() {
        List<PopulatedEntity> populatedEntities = new ArrayList<>();
        int totalProcessed = 0;

        if (!featLoader.isResourceAvailable()) {
            logger.warn("Feat CSV resource is not available");
            return new PopulationData(populatedEntities, 0);
        }

        // Handle REPLACE mode - clear all first
        if (mergeMode == MergeMode.REPLACE) {
            logger.info("REPLACE mode: Clearing all existing feats before import...");
            clear();
        }

        try {
            logger.info("Loading feats from CSV (mode: {})...", mergeMode);
            List<Feat> feats = featLoader.load();
            logger.info("Loaded {} feats from CSV, beginning database operations...", feats.size());

            // First pass: Insert/update all feats without prerequisite links
            // (Prerequisites reference other feats by name, need all feats in DB first)
            Map<String, Feat> featsByName = new HashMap<>();
            int inserted = 0;
            int updated = 0;
            int skipped = 0;

            for (Feat csvFeat : feats) {
                Optional<Feat> existingOpt = featRepository.findFirstByName(csvFeat.getName());

                if (existingOpt.isPresent()) {
                    if (mergeMode == MergeMode.UPDATE) {
                        // Merge with existing feat
                        Feat existing = existingOpt.get();
                        mergeFeat(existing, csvFeat);
                        entityManager.merge(existing);
                        featsByName.put(csvFeat.getName(), existing);
                        updated++;
                    } else {
                        // SKIP mode
                        featsByName.put(csvFeat.getName(), existingOpt.get());
                        skipped++;
                        continue;
                    }
                } else {
                    // New feat - insert
                    // Clear prerequisite reference for first pass
                    csvFeat.setPrerequisiteFeat(null);
                    entityManager.persist(csvFeat);
                    featsByName.put(csvFeat.getName(), csvFeat);
                    inserted++;
                }

                // Batch flush and clear for memory management
                int processed = inserted + updated;
                if (processed % BATCH_SIZE == 0 && processed > 0) {
                    entityManager.flush();
                    entityManager.clear();
                    logger.debug("Processed {} feats so far ({} inserted, {} updated)...", processed, inserted, updated);
                }
            }

            // Final flush after first pass
            entityManager.flush();
            entityManager.clear();
            logger.info("First pass complete: {} inserted, {} updated, {} skipped", inserted, updated, skipped);

            // Second pass: Link prerequisite feats (for new or updated feats)
            int linkedCount = linkPrerequisites(feats, featsByName);
            logger.info("Second pass complete: {} prerequisite links established", linkedCount);

            totalProcessed = inserted + updated;

            // Build result summary
            String summary = buildSummary(inserted, updated, skipped, linkedCount);
            populatedEntities.add(createEntity(
                    "Feats",
                    (long) totalProcessed,
                    String.format("%d feats processed", totalProcessed),
                    summary
            ));

            logger.info(summary);

        } catch (IOException e) {
            logger.error("Failed to load feats from CSV: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to load feats: " + e.getMessage(), e);
        }

        return new PopulationData(populatedEntities, totalProcessed);
    }

    @Override
    protected List<PopulatedEntity> doPopulate() {
        return doPopulateWithCount().entities;
    }

    /**
     * Merge CSV feat data into an existing feat entity.
     * Preserves ID and user-added data (bonuses, enablements) while updating CSV fields.
     */
    private void mergeFeat(Feat existing, Feat csvFeat) {
        // Update basic fields from CSV
        existing.setType(csvFeat.getType());
        existing.setDescription(csvFeat.getDescription());
        existing.setPrerequisites(csvFeat.getPrerequisites());
        existing.setPrerequisiteFeats(csvFeat.getPrerequisiteFeats());
        existing.setBenefit(csvFeat.getBenefit());
        existing.setNormal(csvFeat.getNormal());
        existing.setSpecial(csvFeat.getSpecial());
        existing.setSource(csvFeat.getSource());
        existing.setFulltext(csvFeat.getFulltext());

        // Update all boolean flags
        existing.setTeamwork(csvFeat.isTeamwork());
        existing.setCritical(csvFeat.isCritical());
        existing.setGrit(csvFeat.isGrit());
        existing.setStyle(csvFeat.isStyle());
        existing.setPerformance(csvFeat.isPerformance());
        existing.setRacial(csvFeat.isRacial());
        existing.setCompanionFamiliar(csvFeat.isCompanionFamiliar());
        existing.setRaceName(csvFeat.getRaceName());
        existing.setNote(csvFeat.getNote());
        existing.setGoal(csvFeat.getGoal());
        existing.setCompletionBenefit(csvFeat.getCompletionBenefit());
        existing.setMultiples(csvFeat.isMultiples());
        existing.setSuggestedTraits(csvFeat.getSuggestedTraits());
        existing.setPrerequisiteSkills(csvFeat.getPrerequisiteSkills());
        existing.setPanache(csvFeat.isPanache());
        existing.setBetrayal(csvFeat.isBetrayal());
        existing.setTargeting(csvFeat.isTargeting());
        existing.setEsoteric(csvFeat.isEsoteric());
        existing.setStare(csvFeat.isStare());
        existing.setWeaponMastery(csvFeat.isWeaponMastery());
        existing.setItemMastery(csvFeat.isItemMastery());
        existing.setArmorMastery(csvFeat.isArmorMastery());
        existing.setShieldMastery(csvFeat.isShieldMastery());
        existing.setBloodHex(csvFeat.isBloodHex());
        existing.setTrick(csvFeat.isTrick());

        // Note: We intentionally preserve existing bonuses and enablements
        // as those may have been customized by the user
        // Prerequisite feat link will be handled in second pass
    }

    /**
     * Build a summary string for the population result.
     */
    private String buildSummary(int inserted, int updated, int skipped, int linkedCount) {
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
        sb.append(", ").append(linkedCount).append(" prerequisites linked");

        return sb.toString();
    }

    /**
     * Link prerequisite feats by parsing the prerequisite_feats text field.
     * This runs after all feats are in the database.
     *
     * @param feats Original feat list with prerequisite text
     * @param featsByName Map of feat name to persisted feat
     * @return Number of prerequisite links created
     */
    private int linkPrerequisites(List<Feat> feats, Map<String, Feat> featsByName) {
        int linkedCount = 0;

        for (Feat originalFeat : feats) {
            String prereqText = originalFeat.getPrerequisiteFeats();
            if (prereqText == null || prereqText.trim().isEmpty()) {
                continue;
            }

            // Get the persisted version of this feat
            Feat persistedFeat = featsByName.get(originalFeat.getName());
            if (persistedFeat == null) {
                continue;
            }

            // Try to find a referenced feat
            // Prerequisites can be comma-separated or semicolon-separated
            String[] prereqNames = prereqText.split("[,;]");
            for (String prereqName : prereqNames) {
                prereqName = prereqName.trim();
                if (prereqName.isEmpty()) continue;

                // Try exact match first
                Feat prereqFeat = featsByName.get(prereqName);

                // Try case-insensitive match
                if (prereqFeat == null) {
                    for (Map.Entry<String, Feat> entry : featsByName.entrySet()) {
                        if (entry.getKey().equalsIgnoreCase(prereqName)) {
                            prereqFeat = entry.getValue();
                            break;
                        }
                    }
                }

                if (prereqFeat != null && prereqFeat.getId() != persistedFeat.getId()) {
                    // Found a prerequisite - reload and link it
                    Optional<Feat> toUpdate = featRepository.findById(persistedFeat.getId());
                    if (toUpdate.isPresent()) {
                        Feat feat = toUpdate.get();
                        feat.setPrerequisiteFeat(prereqFeat);
                        featRepository.save(feat);
                        linkedCount++;
                        break; // Only link first prerequisite feat (others are in text form)
                    }
                }
            }
        }

        return linkedCount;
    }

    /**
     * Get the count of feats available in the CSV without loading all data.
     *
     * @return Number of feats in CSV, or -1 if unavailable
     */
    public int getAvailableFeatCount() {
        try {
            return featLoader.getFeatCount();
        } catch (IOException e) {
            logger.warn("Could not get feat count: {}", e.getMessage());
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
