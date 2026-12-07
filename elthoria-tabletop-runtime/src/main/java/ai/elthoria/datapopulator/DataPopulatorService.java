package ai.elthoria.datapopulator;

import ai.elthoria.repositories.CombatSessionRepository;
import ai.elthoria.repositories.InventoryItemRepository;
import ai.elthoria.repositories.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Service to manage and orchestrate all data populators.
 * Handles population of game data from bundled CSV files:
 * - Classes and Races (core rules)
 * - Spells (~8000)
 * - Feats (~2000)
 * - Monsters/NPCs (~6000)
 * - Magic Items (~3000)
 * - Buffs (common buff effects for testing)
 * - Games (game/act/scene structure for testing)
 * - Characters (test characters)
 * - Parties (character groupings for testing)
 */
@Service
@RequiredArgsConstructor
public class DataPopulatorService {

    private Map<String, DataPopulator> populators;

    // All populators injected via @RequiredArgsConstructor
    private final RPGClassPopulator classPopulator;
    private final RacePopulator racePopulator;
    private final CharacterPopulator characterPopulator;
    // CSV-based populators that also support merge mode
    private final SpellPopulator spellPopulator;
    private final FeatPopulator featPopulator;
    private final NPCPopulator npcPopulator;
    private final MagicItemPopulator magicItemPopulator;
    private final BuffPopulator buffPopulator;
    private final GamePopulator gamePopulator;
    private final PartyPopulator partyPopulator;
    private final CombatSessionRepository combatSessionRepository;
    private final InventoryItemRepository inventoryItemRepository;
    private final InventoryRepository inventoryRepository;

    @PostConstruct
    private void init() {
        this.populators = new LinkedHashMap<>();

        // Order matters! Dependencies must be populated first:
        // 1. Classes - needed for spell levels and characters
        // 2. Races - needed for characters
        // 3. Spells - can reference classes
        // 4. Feats - standalone, can reference other feats
        // 5. NPCs/Monsters - standalone
        // 6. Magic Items - standalone
        // 7. Buffs - standalone, used for testing buff toggle
        // 8. Games - standalone, creates game/act/scene structure
        // 9. Characters - needs classes, races
        // 10. Parties - needs characters (must be last)

        populators.put("classes", classPopulator);
        populators.put("races", racePopulator);
        populators.put("spells", spellPopulator);
        populators.put("feats", featPopulator);
        populators.put("monsters", npcPopulator);
        populators.put("items", magicItemPopulator);
        populators.put("buffs", buffPopulator);
        populators.put("games", gamePopulator);
        populators.put("characters", characterPopulator);
        populators.put("parties", partyPopulator);
    }

    /**
     * Returns the number of registered populators.
     * Tests that assert on populate-all result count should use this so the
     * assertion stays correct when new populators are added.
     * Current populators: classes, races, spells, feats, monsters, items, buffs, games, characters, parties (10).
     */
    public int populatorCount() {
        return populators.size();
    }

    /**
     * Get all available populators
     */
    public List<DataPopulatorInfo> getAvailablePopulators() {
        return populators.entrySet().stream()
            .map(e -> new DataPopulatorInfo(
                e.getKey(),
                e.getValue().getName(),
                e.getValue().getDescription(),
                e.getValue().isPopulated()
            ))
            .collect(Collectors.toList());
    }

    /**
     * Populate specific populator by key
     */
    @Transactional
    public DataPopulator.PopulationResult populate(String key) {
        DataPopulator populator = populators.get(key);
        if (populator == null) {
            throw new IllegalArgumentException("Unknown populator: " + key);
        }
        return populator.populate();
    }

    /**
     * Populate all populators in order
     */
    @Transactional
    public List<DataPopulator.PopulationResult> populateAll() {
        List<DataPopulator.PopulationResult> results = new ArrayList<>();

        for (Map.Entry<String, DataPopulator> entry : populators.entrySet()) {
            DataPopulator.PopulationResult result = entry.getValue().populate();
            results.add(result);

            if (!result.isSuccess()) {
                // Stop on first failure
                break;
            }
        }

        return results;
    }

    /**
     * Populate standard game rules data (classes and races only).
     * This is the minimal data needed for character creation.
     */
    @Transactional
    public List<DataPopulator.PopulationResult> populateGameData() {
        List<DataPopulator.PopulationResult> results = new ArrayList<>();

        results.add(populate("classes"));
        results.add(populate("races"));

        return results;
    }

    /**
     * Populate all rules reference data (classes, races, spells, feats).
     * Does not include monsters or magic items.
     */
    @Transactional
    public List<DataPopulator.PopulationResult> populateRulesData() {
        List<DataPopulator.PopulationResult> results = new ArrayList<>();

        results.add(populate("classes"));
        results.add(populate("races"));
        results.add(populate("spells"));
        results.add(populate("feats"));

        return results;
    }

    /**
     * Populate all CSV-based game data (spells, feats, monsters, items).
     * Excludes classes, races, and characters (which are programmatically defined).
     */
    @Transactional
    public List<DataPopulator.PopulationResult> populateCsvData() {
        List<DataPopulator.PopulationResult> results = new ArrayList<>();

        results.add(populate("spells"));
        results.add(populate("feats"));
        results.add(populate("monsters"));
        results.add(populate("items"));

        return results;
    }

    /**
     * Populate everything needed for running a game:
     * - Classes and races (for characters)
     * - Spells and feats (for character options)
     * - Monsters (for encounters)
     * - Magic items (for treasure)
     */
    @Transactional
    public List<DataPopulator.PopulationResult> populateFullGame() {
        List<DataPopulator.PopulationResult> results = new ArrayList<>();

        // Core rules first
        results.add(populate("classes"));
        results.add(populate("races"));

        // Character options
        results.add(populate("spells"));
        results.add(populate("feats"));

        // Game content
        results.add(populate("monsters"));
        results.add(populate("items"));

        return results;
    }

    /**
     * Populate test scenario (everything including test characters)
     */
    @Transactional
    public List<DataPopulator.PopulationResult> populateTestScenario() {
        return populateAll();
    }

    /**
     * Populate only unit test data (buffs, games, characters, parties).
     * Requires classes and races to be populated first.
     */
    @Transactional
    public List<DataPopulator.PopulationResult> populateUnitTestData() {
        List<DataPopulator.PopulationResult> results = new ArrayList<>();

        // Core rules first (needed for characters)
        results.add(populate("classes"));
        results.add(populate("races"));

        // Test-specific data
        results.add(populate("buffs"));
        results.add(populate("games"));
        results.add(populate("characters"));
        results.add(populate("parties"));

        return results;
    }

    /**
     * Populate buffs for buff toggle testing
     */
    @Transactional
    public DataPopulator.PopulationResult populateBuffs() {
        return populate("buffs");
    }

    /**
     * Populate games with acts and scenes
     */
    @Transactional
    public DataPopulator.PopulationResult populateGames() {
        return populate("games");
    }

    /**
     * Populate parties (requires characters first)
     */
    @Transactional
    public DataPopulator.PopulationResult populateParties() {
        return populate("parties");
    }

    /**
     * Check if unit test data is populated
     */
    public boolean isUnitTestDataPopulated() {
        return isPopulated("buffs") && isPopulated("games") &&
               isPopulated("characters") && isPopulated("parties");
    }

    /**
     * Clear unit test data (preserves CSV data like spells, feats, monsters, items)
     */
    @Transactional
    public void clearUnitTestData() {
        // Combat sessions reference games but are not seeded by a populator.
        clearCombatSessions();
        // Clear in reverse dependency order
        if (populators.containsKey("parties")) populators.get("parties").clear();
        if (populators.containsKey("characters")) populators.get("characters").clear();
        if (populators.containsKey("games")) populators.get("games").clear();
        if (populators.containsKey("buffs")) populators.get("buffs").clear();
    }

    /**
     * Clear specific populator
     */
    @Transactional
    public void clear(String key) {
        DataPopulator populator = populators.get(key);
        if (populator == null) {
            throw new IllegalArgumentException("Unknown populator: " + key);
        }
        populator.clear();
    }

    /**
     * Clear all data (in reverse order)
     */
    @Transactional
    public void clearAll() {
        clearCombatSessions();
        List<String> keys = new ArrayList<>(populators.keySet());
        Collections.reverse(keys);

        for (String key : keys) {
            if ("items".equals(key)) {
                clearInventories();
            }
            populators.get(key).clear();
        }
    }

    private void clearCombatSessions() {
        combatSessionRepository.deleteAll();
        combatSessionRepository.flush();
    }

    private void clearInventories() {
        inventoryItemRepository.deleteAll();
        inventoryItemRepository.flush();
        inventoryRepository.deleteAll();
        inventoryRepository.flush();
    }

    /**
     * Clear only CSV-based data (preserves classes, races, characters)
     */
    @Transactional
    public void clearCsvData() {
        // Clear in reverse dependency order
        if (populators.containsKey("items")) populators.get("items").clear();
        if (populators.containsKey("monsters")) populators.get("monsters").clear();
        if (populators.containsKey("feats")) populators.get("feats").clear();
        if (populators.containsKey("spells")) populators.get("spells").clear();
    }

    /**
     * Check if specific populator has been run
     */
    public boolean isPopulated(String key) {
        DataPopulator populator = populators.get(key);
        if (populator == null) {
            throw new IllegalArgumentException("Unknown populator: " + key);
        }
        return populator.isPopulated();
    }

    /**
     * Check if all populators have been run
     */
    public boolean isAllPopulated() {
        return populators.values().stream()
            .allMatch(DataPopulator::isPopulated);
    }

    /**
     * Check if all rules data (classes, races, spells, feats) is populated
     */
    public boolean isRulesDataPopulated() {
        return isPopulated("classes") && isPopulated("races") &&
               isPopulated("spells") && isPopulated("feats");
    }

    /**
     * Check if all CSV-based data is populated
     */
    public boolean isCsvDataPopulated() {
        return isPopulated("spells") && isPopulated("feats") &&
               isPopulated("monsters") && isPopulated("items");
    }

    /**
     * Get population summary statistics
     */
    public Map<String, Boolean> getPopulationStatus() {
        Map<String, Boolean> status = new LinkedHashMap<>();
        for (Map.Entry<String, DataPopulator> entry : populators.entrySet()) {
            status.put(entry.getKey(), entry.getValue().isPopulated());
        }
        return status;
    }

    // ==================== Merge Mode Support ====================

    /**
     * Set the merge mode for all CSV-based populators.
     * @param mode SKIP, UPDATE, or REPLACE
     */
    public void setMergeMode(MergeMode mode) {
        spellPopulator.setMergeMode(mode);
        featPopulator.setMergeMode(mode);
        npcPopulator.setMergeMode(mode);
        magicItemPopulator.setMergeMode(mode);
    }

    /**
     * Get the current merge mode (from spell populator as representative).
     */
    public MergeMode getMergeMode() {
        return spellPopulator.getMergeMode();
    }

    /**
     * Populate specific populator with a specific merge mode.
     * @param key Populator key (spells, feats, monsters, items)
     * @param mode SKIP, UPDATE, or REPLACE
     * @return Population result
     */
    @Transactional
    public DataPopulator.PopulationResult populateWithMerge(String key, MergeMode mode) {
        switch (key) {
            case "spells":
                return spellPopulator.populateWithMerge(mode);
            case "feats":
                return featPopulator.populateWithMerge(mode);
            case "monsters":
                return npcPopulator.populateWithMerge(mode);
            case "items":
                return magicItemPopulator.populateWithMerge(mode);
            default:
                // Non-CSV populators don't support merge mode, use regular populate
                return populate(key);
        }
    }

    /**
     * Populate all CSV-based data with a specific merge mode.
     * @param mode SKIP, UPDATE, or REPLACE
     * @return List of population results
     */
    @Transactional
    public List<DataPopulator.PopulationResult> populateCsvDataWithMerge(MergeMode mode) {
        List<DataPopulator.PopulationResult> results = new ArrayList<>();

        results.add(spellPopulator.populateWithMerge(mode));
        results.add(featPopulator.populateWithMerge(mode));
        results.add(npcPopulator.populateWithMerge(mode));
        results.add(magicItemPopulator.populateWithMerge(mode));

        return results;
    }

    /**
     * Populate all rules data with a specific merge mode.
     * Classes and races use regular populate (no merge support),
     * spells and feats use specified merge mode.
     * @param mode SKIP, UPDATE, or REPLACE
     * @return List of population results
     */
    @Transactional
    public List<DataPopulator.PopulationResult> populateRulesDataWithMerge(MergeMode mode) {
        List<DataPopulator.PopulationResult> results = new ArrayList<>();

        // Classes and races don't support merge mode
        results.add(populate("classes"));
        results.add(populate("races"));

        // Spells and feats support merge mode
        results.add(spellPopulator.populateWithMerge(mode));
        results.add(featPopulator.populateWithMerge(mode));

        return results;
    }

    /**
     * Populate full game data with a specific merge mode for CSV data.
     * @param mode SKIP, UPDATE, or REPLACE for CSV-based data
     * @return List of population results
     */
    @Transactional
    public List<DataPopulator.PopulationResult> populateFullGameWithMerge(MergeMode mode) {
        List<DataPopulator.PopulationResult> results = new ArrayList<>();

        // Core rules first (no merge support)
        results.add(populate("classes"));
        results.add(populate("races"));

        // Character options (merge supported)
        results.add(spellPopulator.populateWithMerge(mode));
        results.add(featPopulator.populateWithMerge(mode));

        // Game content (merge supported)
        results.add(npcPopulator.populateWithMerge(mode));
        results.add(magicItemPopulator.populateWithMerge(mode));

        return results;
    }

    /**
     * Update existing CSV data from fresh CSV files.
     * Equivalent to populateCsvDataWithMerge(UPDATE).
     * @return List of population results
     */
    @Transactional
    public List<DataPopulator.PopulationResult> updateCsvData() {
        return populateCsvDataWithMerge(MergeMode.UPDATE);
    }

    /**
     * Replace all CSV data with fresh data from CSV files.
     * WARNING: This clears all existing CSV data first!
     * Equivalent to populateCsvDataWithMerge(REPLACE).
     * @return List of population results
     */
    @Transactional
    public List<DataPopulator.PopulationResult> replaceCsvData() {
        return populateCsvDataWithMerge(MergeMode.REPLACE);
    }

    /**
     * Get CSV stats showing available counts vs loaded counts.
     * This helps users understand what data is available to load.
     */
    public Map<String, Object> getCsvStats() {
        Map<String, Object> stats = new LinkedHashMap<>();

        // Spells
        stats.put("spells", buildDataTypeStats(
            "Spells",
            "spell_full - Updated 31Mar2020.csv",
            spellPopulator.getAvailableSpellCount(),
            spellPopulator.getExistingCount()
        ));

        // Feats
        stats.put("feats", buildDataTypeStats(
            "Feats",
            "Feats - Updated 19Jan2020.csv",
            featPopulator.getAvailableFeatCount(),
            featPopulator.getExistingCount()
        ));

        // Monsters
        stats.put("monsters", buildDataTypeStats(
            "Monsters/NPCs",
            "monster_stat_blocks_full - Updated 19Jan2020.csv",
            npcPopulator.getAvailableMonsterCount(),
            npcPopulator.getExistingCount()
        ));

        // Items
        stats.put("items", buildDataTypeStats(
            "Magic Items",
            "magic_items_full - Updated 19Jan2020.csv",
            magicItemPopulator.getAvailableMagicItemCount(),
            magicItemPopulator.getExistingCount()
        ));

        return stats;
    }

    /**
     * Build detailed stats for a data type including CSV info, DB count, and difference.
     */
    private Map<String, Object> buildDataTypeStats(String name, String csvFileName, int csvCount, int dbCount) {
        Map<String, Object> typeStats = new LinkedHashMap<>();
        typeStats.put("name", name);
        typeStats.put("csvFileName", csvFileName);
        typeStats.put("availableInCsv", csvCount);
        typeStats.put("loadedInDb", dbCount);
        typeStats.put("isPopulated", dbCount > 0);
        typeStats.put("csvAvailable", csvCount > 0);

        // Calculate difference - how many are missing from DB
        int difference = csvCount > 0 ? csvCount - dbCount : 0;
        typeStats.put("missingFromDb", Math.max(0, difference));
        typeStats.put("percentLoaded", csvCount > 0 ? Math.round((dbCount * 100.0) / csvCount) : 0);

        // Status string
        String status;
        if (csvCount <= 0) {
            status = "CSV_UNAVAILABLE";
        } else if (dbCount == 0) {
            status = "NOT_LOADED";
        } else if (dbCount >= csvCount) {
            status = "FULLY_LOADED";
        } else {
            status = "PARTIALLY_LOADED";
        }
        typeStats.put("status", status);

        return typeStats;
    }

    /**
     * Info about a populator
     */
    public static class DataPopulatorInfo {
        private final String key;
        private final String name;
        private final String description;
        private final boolean populated;

        public DataPopulatorInfo(String key, String name, String description, boolean populated) {
            this.key = key;
            this.name = name;
            this.description = description;
            this.populated = populated;
        }

        public String getKey() { return key; }
        public String getName() { return name; }
        public String getDescription() { return description; }
        public boolean isPopulated() { return populated; }
    }
}
