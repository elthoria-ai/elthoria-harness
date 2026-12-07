package ai.elthoria.datapopulator;

import ai.elthoria.models.items.*;
import ai.elthoria.models.items.*;
import ai.elthoria.repositories.ItemRepository;
import ai.elthoria.contenttooling.MagicItemLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.*;

/**
 * Populator for Magic Item data from the bundled CSV file.
 * Loads magic items (weapons, armor, shields, accessories) with full field mapping.
 * Supports merge modes: SKIP (skip existing), UPDATE (update existing), REPLACE (clear and reload).
 */
@Component
public class MagicItemPopulator extends BaseDataPopulator {

    private static final int BATCH_SIZE = 100;

    private final ItemRepository itemRepository;
    private final MagicItemLoader magicItemLoader;

    /** Current merge mode for population operations */
    private MergeMode mergeMode = MergeMode.SKIP;

    public MagicItemPopulator(ItemRepository itemRepository, MagicItemLoader magicItemLoader) {
        this.itemRepository = itemRepository;
        this.magicItemLoader = magicItemLoader;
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
        return "Magic Items";
    }

    @Override
    public String getDescription() {
        return "Pathfinder magic items from bundled CSV (~3000 items including weapons, armor, wondrous items)";
    }

    @Override
    public boolean isPopulated() {
        return itemRepository.count() > 0;
    }

    @Override
    public int getExistingCount() {
        return (int) itemRepository.count();
    }

    @Override
    public void clear() {
        logger.info("Clearing all items...");
        itemRepository.deleteAll();
        itemRepository.flush();
        logger.info("Cleared all items");
    }

    @Override
    protected PopulationData doPopulateWithCount() {
        List<PopulatedEntity> populatedEntities = new ArrayList<>();
        int totalProcessed = 0;

        if (!magicItemLoader.isResourceAvailable()) {
            logger.warn("Magic Item CSV resource is not available");
            return new PopulationData(populatedEntities, 0);
        }

        // Handle REPLACE mode - clear all first
        if (mergeMode == MergeMode.REPLACE) {
            logger.info("REPLACE mode: Clearing all existing magic items before import...");
            clear();
        }

        try {
            logger.info("Loading magic items from CSV (mode: {})...", mergeMode);
            List<Item> items = magicItemLoader.load();
            logger.info("Loaded {} magic items from CSV, beginning database operations...", items.size());

            int inserted = 0;
            int updated = 0;
            int skipped = 0;
            Map<String, Integer> typeDistribution = new LinkedHashMap<>();

            for (Item csvItem : items) {
                // Check if item already exists (by name)
                Optional<Item> existingOpt = itemRepository.findFirstByName(csvItem.getName());

                if (existingOpt.isPresent()) {
                    if (mergeMode == MergeMode.UPDATE) {
                        // Merge with existing item
                        Item existing = existingOpt.get();
                        mergeItem(existing, csvItem);
                        entityManager.merge(existing);
                        updated++;

                        // Track type distribution
                        String dtype = getItemType(existing);
                        typeDistribution.merge(dtype, 1, Integer::sum);
                    } else {
                        // SKIP mode
                        skipped++;
                        continue;
                    }
                } else {
                    // New item - insert
                    entityManager.persist(csvItem);
                    inserted++;

                    // Track type distribution
                    String dtype = getItemType(csvItem);
                    typeDistribution.merge(dtype, 1, Integer::sum);
                }

                // Batch flush and clear for memory management
                int processed = inserted + updated;
                if (processed % BATCH_SIZE == 0 && processed > 0) {
                    entityManager.flush();
                    entityManager.clear();
                    logger.debug("Processed {} items so far ({} inserted, {} updated)...", processed, inserted, updated);
                }
            }

            // Final flush
            entityManager.flush();

            totalProcessed = inserted + updated;

            // Build type distribution summary
            String typeSummary = buildTypeSummary(typeDistribution);

            // Build result summary
            String summary = buildSummary(inserted, updated, skipped, typeSummary);
            populatedEntities.add(createEntity(
                    "Magic Items",
                    (long) totalProcessed,
                    String.format("%d magic items processed", totalProcessed),
                    summary
            ));

            logger.info(summary);
            logger.info("Item type distribution: {}", typeDistribution);

        } catch (IOException e) {
            logger.error("Failed to load magic items from CSV: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to load magic items: " + e.getMessage(), e);
        }

        return new PopulationData(populatedEntities, totalProcessed);
    }

    @Override
    protected List<PopulatedEntity> doPopulate() {
        return doPopulateWithCount().entities;
    }

    /**
     * Merge CSV item data into an existing item entity.
     * Updates CSV fields while preserving the entity ID and user-added bonuses.
     */
    private void mergeItem(Item existing, Item csvItem) {
        // Update base item fields
        existing.setDescription(csvItem.getDescription());
        existing.setWeight(csvItem.getWeight());
        existing.setItemValue(csvItem.getItemValue());
        existing.setRarity(csvItem.getRarity());

        // Handle type-specific fields based on item subclass
        if (existing instanceof Weapon && csvItem instanceof Weapon) {
            mergeWeapon((Weapon) existing, (Weapon) csvItem);
        } else if (existing instanceof Armor && csvItem instanceof Armor) {
            mergeArmor((Armor) existing, (Armor) csvItem);
        } else if (existing instanceof Accessory && csvItem instanceof Accessory) {
            mergeAccessory((Accessory) existing, (Accessory) csvItem);
        }

        // Note: We intentionally preserve existing bonuses
        // as those may have been customized by the user
    }

    /**
     * Merge weapon-specific fields.
     */
    private void mergeWeapon(Weapon existing, Weapon csvWeapon) {
        existing.setDamageDice(csvWeapon.getDamageDice());
        existing.setDamageType(csvWeapon.getDamageType());
        existing.setCriticalRange(csvWeapon.getCriticalRange());
        existing.setCriticalMultiplier(csvWeapon.getCriticalMultiplier());
        existing.setWeaponType(csvWeapon.getWeaponType());
        existing.setRange(csvWeapon.getRange());
    }

    /**
     * Merge armor-specific fields.
     */
    private void mergeArmor(Armor existing, Armor csvArmor) {
        existing.setArmorBonus(csvArmor.getArmorBonus());
        existing.setMaxDexBonus(csvArmor.getMaxDexBonus());
        existing.setArmorCheckPenalty(csvArmor.getArmorCheckPenalty());
        existing.setArcaneSpellFailureChance(csvArmor.getArcaneSpellFailureChance());
        existing.setArmorType(csvArmor.getArmorType());
    }

    /**
     * Merge accessory-specific fields.
     */
    private void mergeAccessory(Accessory existing, Accessory csvAccessory) {
        existing.setAccessoryType(csvAccessory.getAccessoryType());
    }

    /**
     * Build a summary string for the population result.
     */
    private String buildSummary(int inserted, int updated, int skipped, String typeSummary) {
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
        sb.append(". ").append(typeSummary);

        return sb.toString();
    }

    /**
     * Get item type string for classification.
     */
    private String getItemType(Item item) {
        if (item instanceof Weapon) {
            return "Weapon";
        } else if (item instanceof Shield) {
            return "Shield";
        } else if (item instanceof Armor) {
            return "Armor";
        } else if (item instanceof Accessory) {
            return "Accessory";
        } else {
            return "Item";
        }
    }

    /**
     * Build a summary string of type distribution.
     */
    private String buildTypeSummary(Map<String, Integer> typeDistribution) {
        if (typeDistribution.isEmpty()) {
            return "No type data available";
        }

        StringBuilder sb = new StringBuilder("Types: ");
        boolean first = true;
        for (Map.Entry<String, Integer> entry : typeDistribution.entrySet()) {
            if (!first) {
                sb.append(", ");
            }
            sb.append(entry.getKey()).append(" (").append(entry.getValue()).append(")");
            first = false;
        }
        return sb.toString();
    }

    /**
     * Get the count of magic items available in the CSV without loading all data.
     *
     * @return Number of magic items in CSV, or -1 if unavailable
     */
    public int getAvailableMagicItemCount() {
        try {
            return magicItemLoader.getMagicItemCount();
        } catch (IOException e) {
            logger.warn("Could not get magic item count: {}", e.getMessage());
            return -1;
        }
    }

    /**
     * Populate only specific item types.
     *
     * @param includeWeapons Include weapon items
     * @param includeArmor Include armor items (excluding shields)
     * @param includeShields Include shield items
     * @param includeAccessories Include accessory/wondrous items
     * @return Population result
     */
    public PopulationResult populateByType(boolean includeWeapons, boolean includeArmor,
                                            boolean includeShields, boolean includeAccessories) {
        long startTime = System.currentTimeMillis();
        List<PopulatedEntity> entities = new ArrayList<>();

        try {
            List<Item> items = magicItemLoader.load();
            int count = 0;
            int skipped = 0;

            for (Item item : items) {
                // Filter by type
                if (item instanceof Weapon && !includeWeapons) continue;
                if (item instanceof Shield && !includeShields) continue;
                if (item instanceof Armor && !(item instanceof Shield) && !includeArmor) continue;
                if (item instanceof Accessory && !includeAccessories) continue;

                Optional<Item> existing = itemRepository.findFirstByName(item.getName());
                if (existing.isPresent()) {
                    skipped++;
                    continue;
                }

                entityManager.persist(item);
                count++;

                if (count % BATCH_SIZE == 0) {
                    entityManager.flush();
                    entityManager.clear();
                }
            }

            entityManager.flush();

            String typeFilter = buildTypeFilterString(includeWeapons, includeArmor, includeShields, includeAccessories);
            entities.add(createEntity(
                    "Magic Items",
                    (long) count,
                    String.format("%d items (%s)", count, typeFilter),
                    String.format("Imported %d items of types: %s", count, typeFilter)
            ));

            return new PopulationResult(
                    getName() + " (" + typeFilter + ")",
                    true,
                    String.format("Successfully imported %d items", count),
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

    private String buildTypeFilterString(boolean includeWeapons, boolean includeArmor,
                                          boolean includeShields, boolean includeAccessories) {
        List<String> types = new ArrayList<>();
        if (includeWeapons) types.add("Weapons");
        if (includeArmor) types.add("Armor");
        if (includeShields) types.add("Shields");
        if (includeAccessories) types.add("Accessories");
        return types.isEmpty() ? "None" : String.join(", ", types);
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
