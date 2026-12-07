package ai.elthoria.datapopulator;

import ai.elthoria.models.npc.NPC;
import ai.elthoria.repositories.NPCRepository;
import ai.elthoria.contenttooling.MonsterLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.*;

/**
 * Populator for NPC/Monster data from the bundled CSV file.
 * Loads monsters with full stat block mapping including defense, offense, and statistics.
 * Supports merge modes: SKIP (skip existing), UPDATE (update existing), REPLACE (clear and reload).
 */
@Component
public class NPCPopulator extends BaseDataPopulator {

    private static final int BATCH_SIZE = 100;

    private final NPCRepository npcRepository;
    private final MonsterLoader monsterLoader;

    /** Current merge mode for population operations */
    private MergeMode mergeMode = MergeMode.SKIP;

    public NPCPopulator(NPCRepository npcRepository, MonsterLoader monsterLoader) {
        this.npcRepository = npcRepository;
        this.monsterLoader = monsterLoader;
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
        return "Monsters/NPCs";
    }

    @Override
    public String getDescription() {
        return "Pathfinder monsters and NPCs from bundled CSV (~6000 monsters)";
    }

    @Override
    public boolean isPopulated() {
        return npcRepository.count() > 0;
    }

    @Override
    public int getExistingCount() {
        return (int) npcRepository.count();
    }

    @Override
    public void clear() {
        logger.info("Clearing all NPCs/monsters...");
        // Entity-by-entity deletion lets Hibernate remove the NPC element
        // collections before their parent rows. deleteAllInBatch bypasses that
        // lifecycle and violates the npc_* collection foreign keys.
        npcRepository.deleteAll();
        npcRepository.flush();
        logger.info("Cleared all NPCs/monsters");
    }

    @Override
    protected PopulationData doPopulateWithCount() {
        List<PopulatedEntity> populatedEntities = new ArrayList<>();
        int totalProcessed = 0;

        if (!monsterLoader.isResourceAvailable()) {
            logger.warn("Monster CSV resource is not available");
            return new PopulationData(populatedEntities, 0);
        }

        // Handle REPLACE mode - clear all first
        if (mergeMode == MergeMode.REPLACE) {
            logger.info("REPLACE mode: Clearing all existing monsters before import...");
            clear();
        }

        try {
            logger.info("Loading monsters from CSV (mode: {})...", mergeMode);
            List<NPC> monsters = monsterLoader.load();
            logger.info("Loaded {} monsters from CSV, beginning database operations...", monsters.size());

            int inserted = 0;
            int updated = 0;
            int skipped = 0;
            Map<String, Integer> crDistribution = new TreeMap<>();

            for (NPC csvNpc : monsters) {
                // Check if monster already exists (by name) - use findFirstByName to handle duplicates
                Optional<NPC> existingOpt = npcRepository.findFirstByName(csvNpc.getName());

                if (existingOpt.isPresent()) {
                    if (mergeMode == MergeMode.UPDATE) {
                        // Merge with existing NPC
                        NPC existing = existingOpt.get();
                        mergeNpc(existing, csvNpc);
                        entityManager.merge(existing);
                        updated++;

                        // Track CR distribution
                        String cr = existing.getChallengeRating() != null ? existing.getChallengeRating() : "unknown";
                        crDistribution.merge(cr, 1, Integer::sum);
                    } else {
                        // SKIP mode
                        skipped++;
                        continue;
                    }
                } else {
                    // New NPC - insert
                    entityManager.persist(csvNpc);
                    inserted++;

                    // Track CR distribution for summary
                    String cr = csvNpc.getChallengeRating() != null ? csvNpc.getChallengeRating() : "unknown";
                    crDistribution.merge(cr, 1, Integer::sum);
                }

                // Batch flush and clear for memory management
                int processed = inserted + updated;
                if (processed % BATCH_SIZE == 0 && processed > 0) {
                    entityManager.flush();
                    entityManager.clear();
                    logger.debug("Processed {} monsters so far ({} inserted, {} updated)...", processed, inserted, updated);
                }
            }

            // Final flush
            entityManager.flush();

            totalProcessed = inserted + updated;

            // Build CR distribution summary (top 10)
            String crSummary = buildCRSummary(crDistribution);

            // Build result summary
            String summary = buildSummary(inserted, updated, skipped, crSummary);
            populatedEntities.add(createEntity(
                    "Monsters/NPCs",
                    (long) totalProcessed,
                    String.format("%d monsters processed", totalProcessed),
                    summary
            ));

            logger.info(summary);
            logger.info("CR distribution: {}", crDistribution);

        } catch (IOException e) {
            logger.error("Failed to load monsters from CSV: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to load monsters: " + e.getMessage(), e);
        }

        return new PopulationData(populatedEntities, totalProcessed);
    }

    @Override
    protected List<PopulatedEntity> doPopulate() {
        return doPopulateWithCount().entities;
    }

    /**
     * Merge CSV NPC data into an existing NPC entity.
     * Updates all CSV fields while preserving the entity ID.
     */
    private void mergeNpc(NPC existing, NPC csvNpc) {
        // Update basic fields from CSV
        existing.setType(csvNpc.getType());
        existing.setChallengeRating(csvNpc.getChallengeRating());
        existing.setXp(csvNpc.getXp());
        existing.setSize(csvNpc.getSize());
        existing.setAlignment(csvNpc.getAlignment());
        existing.setCreatureType(csvNpc.getCreatureType());
        existing.setInitiativeModifier(csvNpc.getInitiativeModifier());
        existing.setSkillDescriptions(csvNpc.getSkillDescriptions());
        existing.setMonsterClass(csvNpc.getMonsterClass());
        existing.setMonsterSource(csvNpc.getMonsterSource());
        existing.setSubType(csvNpc.getSubType());
        existing.setRace(csvNpc.getRace());
        existing.setBloodline(csvNpc.getBloodline());
        existing.setBeforeCombat(csvNpc.getBeforeCombat());
        existing.setDuringCombat(csvNpc.getDuringCombat());
        existing.setMorale(csvNpc.getMorale());
        existing.setEnvironment(csvNpc.getEnvironment());
        existing.setOrganization(csvNpc.getOrganization());
        existing.setTreasure(csvNpc.getTreasure());
        existing.setSpecialAbilities(csvNpc.getSpecialAbilities());
        existing.setDescriptionVisual(csvNpc.getDescriptionVisual());
        existing.setProhibitedSchools(csvNpc.getProhibitedSchools());
        existing.setVulnerability(csvNpc.getVulnerability());
        existing.setNote(csvNpc.getNote());
        existing.setBaseStatistics(csvNpc.getBaseStatistics());
        existing.setExtractsPrepared(csvNpc.getExtractsPrepared());
        existing.setAgeCategory(csvNpc.getAgeCategory());
        existing.setMystery(csvNpc.getMystery());
        existing.setClassArchetypes(csvNpc.getClassArchetypes());
        existing.setPatron(csvNpc.getPatron());
        existing.setCompanionFamiliarLink(csvNpc.getCompanionFamiliarLink());
        existing.setFocusedSchool(csvNpc.getFocusedSchool());
        existing.setTraits(csvNpc.getTraits());
        existing.setAlternateNameForm(csvNpc.getAlternateNameForm());
        existing.setThassilonianSpecialization(csvNpc.getThassilonianSpecialization());
        existing.setVariant(csvNpc.getVariant());
        existing.setPsychicMagic(csvNpc.getPsychicMagic());
        existing.setKineticistWildTalents(csvNpc.getKineticistWildTalents());
        existing.setPsychicDiscipline(csvNpc.getPsychicDiscipline());
        existing.setMagicResistance(csvNpc.getMagicResistance());

        // Update boolean flags
        existing.setTemplate(csvNpc.isTemplate());
        existing.setCharacterFlag(csvNpc.isCharacterFlag());
        existing.setCompanionFlag(csvNpc.isCompanionFlag());
        existing.setUniqueMonster(csvNpc.isUniqueMonster());
        existing.setMythic(csvNpc.isMythic());

        // Update movement types
        existing.setFly(csvNpc.getFly());
        existing.setClimb(csvNpc.getClimb());
        existing.setBurrow(csvNpc.getBurrow());
        existing.setSwim(csvNpc.getSwim());
        existing.setLand(csvNpc.getLand());

        // Update embedded objects
        existing.setDefense(csvNpc.getDefense());
        existing.setOffense(csvNpc.getOffense());
        existing.setStatistics(csvNpc.getStatistics());

        // Update collections
        if (csvNpc.getLanguages() != null) {
            existing.getLanguages().clear();
            existing.getLanguages().addAll(csvNpc.getLanguages());
        }
        if (csvNpc.getCombatGear() != null) {
            existing.getCombatGear().clear();
            existing.getCombatGear().addAll(csvNpc.getCombatGear());
        }
        if (csvNpc.getOtherGear() != null) {
            existing.getOtherGear().clear();
            existing.getOtherGear().addAll(csvNpc.getOtherGear());
        }
    }

    /**
     * Build a summary string for the population result.
     */
    private String buildSummary(int inserted, int updated, int skipped, String crSummary) {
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
        sb.append(". ").append(crSummary);

        return sb.toString();
    }

    /**
     * Build a summary string of CR distribution.
     */
    private String buildCRSummary(Map<String, Integer> crDistribution) {
        if (crDistribution.isEmpty()) {
            return "No CR data available";
        }

        // Sort by count descending
        List<Map.Entry<String, Integer>> sorted = crDistribution.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(5)
                .toList();

        StringBuilder sb = new StringBuilder("Top CRs: ");
        for (int i = 0; i < sorted.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append("CR ").append(sorted.get(i).getKey())
                    .append(" (").append(sorted.get(i).getValue()).append(")");
        }
        return sb.toString();
    }

    /**
     * Get the count of monsters available in the CSV without loading all data.
     *
     * @return Number of monsters in CSV, or -1 if unavailable
     */
    public int getAvailableMonsterCount() {
        try {
            return monsterLoader.getMonsterCount();
        } catch (IOException e) {
            logger.warn("Could not get monster count: {}", e.getMessage());
            return -1;
        }
    }

    /**
     * Populate monsters filtered by CR range.
     * Useful for populating only lower-level or higher-level monsters.
     *
     * @param minCR Minimum CR (inclusive), e.g., "1/4", "1", "5"
     * @param maxCR Maximum CR (inclusive), e.g., "5", "10", "20"
     * @return Population result
     */
    public PopulationResult populateByCRRange(String minCR, String maxCR) {
        long startTime = System.currentTimeMillis();
        List<PopulatedEntity> entities = new ArrayList<>();

        try {
            List<NPC> monsters = monsterLoader.load();
            double minCRValue = parseCRToDouble(minCR);
            double maxCRValue = parseCRToDouble(maxCR);

            int count = 0;
            int skipped = 0;

            for (NPC npc : monsters) {
                double npcCR = parseCRToDouble(npc.getChallengeRating());
                if (npcCR < minCRValue || npcCR > maxCRValue) {
                    continue;
                }

                if (npcRepository.existsByName(npc.getName())) {
                    skipped++;
                    continue;
                }

                entityManager.persist(npc);
                count++;

                if (count % BATCH_SIZE == 0) {
                    entityManager.flush();
                    entityManager.clear();
                }
            }

            entityManager.flush();

            entities.add(createEntity(
                    "Monsters/NPCs",
                    (long) count,
                    String.format("%d monsters (CR %s-%s)", count, minCR, maxCR),
                    String.format("Imported %d monsters with CR %s to %s", count, minCR, maxCR)
            ));

            return new PopulationResult(
                    getName() + " (CR " + minCR + "-" + maxCR + ")",
                    true,
                    String.format("Successfully imported %d monsters", count),
                    entities,
                    System.currentTimeMillis() - startTime
            );

        } catch (IOException e) {
            return new PopulationResult(
                    getName(),
                    false,
                    "Error: " + e.getMessage(),
                    entities,
                    System.currentTimeMillis() - startTime
            );
        }
    }

    /**
     * Parse CR string to double for comparison.
     * Handles fractional CRs like "1/4", "1/2", etc.
     */
    private double parseCRToDouble(String cr) {
        if (cr == null || cr.trim().isEmpty()) {
            return 0.0;
        }
        cr = cr.trim();

        // Handle fractional CRs
        if (cr.contains("/")) {
            String[] parts = cr.split("/");
            if (parts.length == 2) {
                try {
                    double numerator = Double.parseDouble(parts[0]);
                    double denominator = Double.parseDouble(parts[1]);
                    return denominator != 0 ? numerator / denominator : 0.0;
                } catch (NumberFormatException e) {
                    return 0.0;
                }
            }
        }

        try {
            return Double.parseDouble(cr);
        } catch (NumberFormatException e) {
            return 0.0;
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
