package ai.elthoria.controllers;

import ai.elthoria.datapopulator.BonusAutoPopulatorService;
import ai.elthoria.datapopulator.DataPopulator;
import ai.elthoria.datapopulator.DataPopulatorService;
import ai.elthoria.datapopulator.MergeMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST controller for triggering data population.
 *
 * Basic Endpoints:
 * - GET  /api/data-populator/list                    - List all available populators
 * - POST /api/data-populator/populate/{key}          - Run specific populator
 * - POST /api/data-populator/populate-all            - Run all populators
 * - POST /api/data-populator/populate-game-data      - Populate just classes & races
 * - POST /api/data-populator/clear/{key}             - Clear specific populator
 * - POST /api/data-populator/clear-all               - Clear all data
 *
 * Merge Mode Endpoints (for CSV data: spells, feats, monsters, items):
 * - GET  /api/data-populator/merge-mode              - Get current merge mode
 * - PUT  /api/data-populator/merge-mode/{mode}       - Set merge mode (SKIP, UPDATE, REPLACE)
 * - POST /api/data-populator/populate/{key}/merge/{mode} - Populate with specific merge mode
 * - POST /api/data-populator/populate-csv/merge/{mode}   - Populate all CSV data with merge mode
 * - POST /api/data-populator/populate-rules/merge/{mode} - Populate rules data with merge mode
 * - POST /api/data-populator/populate-full/merge/{mode}  - Populate full game with merge mode
 * - POST /api/data-populator/update-csv              - Update CSV data (shorthand for UPDATE mode)
 * - POST /api/data-populator/replace-csv             - Replace CSV data (shorthand for REPLACE mode)
 */
@RestController
@RequestMapping("/api/data-populator")
@CrossOrigin(origins = "*")
public class DataPopulatorController {

    private static final Logger logger = LoggerFactory.getLogger(DataPopulatorController.class);

    @Autowired
    private DataPopulatorService populatorService;

    @Autowired
    private BonusAutoPopulatorService bonusAutoPopulatorService;

    // ==================== Bonus Auto-Population Endpoints ====================

    /**
     * Auto-populate bonuses for all feats by parsing benefit text.
     * Skips feats that already have bonuses.
     */
    @PostMapping("/populate-feat-bonuses")
    public ResponseEntity<Map<String, Object>> populateFeatBonuses() {
        logger.info("Auto-populating feat bonuses from benefit text");

        try {
            Map<String, Object> result = bonusAutoPopulatorService.populateFeatBonuses();
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Failed to populate feat bonuses", e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    /**
     * Auto-populate bonuses for all spells by parsing description text.
     * Skips spells that already have bonuses.
     */
    @PostMapping("/populate-spell-bonuses")
    public ResponseEntity<Map<String, Object>> populateSpellBonuses() {
        logger.info("Auto-populating spell bonuses from description text");

        try {
            Map<String, Object> result = bonusAutoPopulatorService.populateSpellBonuses();
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Failed to populate spell bonuses", e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    /**
     * Auto-populate bonuses for both feats and spells.
     */
    @PostMapping("/populate-all-bonuses")
    public ResponseEntity<Map<String, Object>> populateAllBonuses() {
        logger.info("Auto-populating all bonuses (feats + spells)");

        try {
            Map<String, Object> result = bonusAutoPopulatorService.populateAll();
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Failed to populate bonuses", e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    /**
     * Populate stat override bonuses for feats (e.g., "use CHA instead of DEX for initiative").
     * This adds override bonuses to feats that may already have regular bonuses.
     */
    @PostMapping("/populate-override-bonuses")
    public ResponseEntity<Map<String, Object>> populateOverrideBonuses() {
        logger.info("Auto-populating stat override bonuses for feats");

        try {
            Map<String, Object> result = bonusAutoPopulatorService.populateOverrideBonuses();
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Failed to populate override bonuses", e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    /**
     * Populate conditional/scaling bonuses for feats (BAB-scaling, first-attack-only,
     * penalty trade-offs, extra attacks).
     */
    @PostMapping("/populate-conditional-bonuses")
    public ResponseEntity<Map<String, Object>> populateConditionalBonuses() {
        logger.info("Auto-populating conditional/scaling bonuses for feats");

        try {
            Map<String, Object> result = bonusAutoPopulatorService.populateConditionalBonuses();
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Failed to populate conditional bonuses", e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    /**
     * Get counts of available data in CSV files vs what's loaded in database.
     * This helps users understand what data is available to load.
     */
    @GetMapping("/csv-stats")
    public ResponseEntity<Map<String, Object>> getCsvStats() {
        logger.info("Getting CSV stats");

        try {
            Map<String, Object> stats = populatorService.getCsvStats();
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            logger.error("Failed to get CSV stats", e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    /**
     * List all available populators with their status
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> listPopulators() {
        logger.info("Listing data populators");

        List<DataPopulatorService.DataPopulatorInfo> populators =
            populatorService.getAvailablePopulators();

        Map<String, Object> response = new HashMap<>();
        response.put("populators", populators);
        response.put("allPopulated", populatorService.isAllPopulated());

        return ResponseEntity.ok(response);
    }

    /**
     * Populate specific populator by key
     *
     * Available keys:
     * - classes: RPG classes (Fighter, Rogue, Wizard, etc.)
     * - races: Fantasy races (Human, Elf, Dwarf, etc.)
     * - campaigns: Test campaigns
     * - characters: Test characters
     */
    @PostMapping("/populate/{key}")
    public ResponseEntity<Map<String, Object>> populate(@PathVariable String key) {
        logger.info("Populating: {}", key);

        try {
            DataPopulator.PopulationResult result = populatorService.populate(key);

            Map<String, Object> response = new HashMap<>();
            response.put("success", result.isSuccess());
            response.put("message", result.getMessage());
            response.put("populator", result.getPopulatorName());
            response.put("entitiesProcessed", result.getProcessedCount());
            response.put("durationMs", result.getDurationMs());
            response.put("entities", result.getEntities());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Failed to populate: {}", key, e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    /**
     * Populate all data in correct order
     */
    @PostMapping("/populate-all")
    public ResponseEntity<Map<String, Object>> populateAll() {
        logger.info("Populating all data");

        try {
            List<DataPopulator.PopulationResult> results = populatorService.populateAll();

            int totalEntities = results.stream()
                .mapToInt(DataPopulator.PopulationResult::getProcessedCount)
                .sum();

            long totalDuration = results.stream()
                .mapToLong(DataPopulator.PopulationResult::getDurationMs)
                .sum();

            boolean allSuccess = results.stream()
                .allMatch(DataPopulator.PopulationResult::isSuccess);

            Map<String, Object> response = new HashMap<>();
            response.put("success", allSuccess);
            response.put("message", String.format("Populated %d entities in %dms", totalEntities, totalDuration));
            response.put("results", results);
            response.put("totalEntities", totalEntities);
            response.put("totalDurationMs", totalDuration);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Failed to populate all data", e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    /**
     * Populate just game data (classes and races)
     * Useful for setting up without test characters
     */
    @PostMapping("/populate-game-data")
    public ResponseEntity<Map<String, Object>> populateGameData() {
        logger.info("Populating game data (classes and races)");

        try {
            List<DataPopulator.PopulationResult> results = populatorService.populateGameData();

            int totalEntities = results.stream()
                .mapToInt(DataPopulator.PopulationResult::getProcessedCount)
                .sum();

            long totalDuration = results.stream()
                .mapToLong(DataPopulator.PopulationResult::getDurationMs)
                .sum();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", String.format("Populated %d entities in %dms", totalEntities, totalDuration));
            response.put("results", results);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Failed to populate game data", e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    /**
     * Clear specific populator's data
     */
    @PostMapping("/clear/{key}")
    public ResponseEntity<Map<String, Object>> clear(@PathVariable String key) {
        logger.info("Clearing data: {}", key);

        try {
            populatorService.clear(key);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Cleared: " + key
            ));
        } catch (Exception e) {
            logger.error("Failed to clear: {}", key, e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    /**
     * Clear all data
     * WARNING: This deletes all populated data!
     */
    @PostMapping("/clear-all")
    @Transactional
    public ResponseEntity<Map<String, Object>> clearAll() {
        logger.warn("Clearing ALL data - this will delete everything!");

        try {
            populatorService.clearAll();

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "All data cleared"
            ));
        } catch (Exception e) {
            logger.error("Failed to clear all data", e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    // ==================== Merge Mode Endpoints ====================

    /**
     * Get the current merge mode for CSV-based populators
     */
    @GetMapping("/merge-mode")
    public ResponseEntity<Map<String, Object>> getMergeMode() {
        MergeMode mode = populatorService.getMergeMode();
        return ResponseEntity.ok(Map.of(
            "mergeMode", mode.name(),
            "description", getMergeModeDescription(mode)
        ));
    }

    /**
     * Set the merge mode for CSV-based populators
     * @param mode SKIP, UPDATE, or REPLACE
     */
    @PutMapping("/merge-mode/{mode}")
    public ResponseEntity<Map<String, Object>> setMergeMode(@PathVariable String mode) {
        try {
            MergeMode mergeMode = MergeMode.valueOf(mode.toUpperCase());
            populatorService.setMergeMode(mergeMode);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "mergeMode", mergeMode.name(),
                "description", getMergeModeDescription(mergeMode)
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Invalid merge mode: " + mode + ". Valid values: SKIP, UPDATE, REPLACE"
            ));
        }
    }

    /**
     * Populate specific populator with a specific merge mode.
     * Only works for CSV-based populators: spells, feats, monsters, items.
     */
    @PostMapping("/populate/{key}/merge/{mode}")
    public ResponseEntity<Map<String, Object>> populateWithMerge(
            @PathVariable String key,
            @PathVariable String mode) {
        logger.info("Populating {} with merge mode: {}", key, mode);

        try {
            MergeMode mergeMode = MergeMode.valueOf(mode.toUpperCase());
            DataPopulator.PopulationResult result = populatorService.populateWithMerge(key, mergeMode);

            return buildPopulationResponse(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Invalid merge mode: " + mode + ". Valid values: SKIP, UPDATE, REPLACE"
            ));
        } catch (Exception e) {
            logger.error("Failed to populate {} with merge mode {}", key, mode, e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    /**
     * Populate all CSV-based data with a specific merge mode.
     * Includes: spells, feats, monsters, items
     */
    @PostMapping("/populate-csv/merge/{mode}")
    public ResponseEntity<Map<String, Object>> populateCsvWithMerge(@PathVariable String mode) {
        logger.info("Populating all CSV data with merge mode: {}", mode);

        try {
            MergeMode mergeMode = MergeMode.valueOf(mode.toUpperCase());
            List<DataPopulator.PopulationResult> results = populatorService.populateCsvDataWithMerge(mergeMode);

            return buildBatchPopulationResponse(results, "CSV data");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Invalid merge mode: " + mode + ". Valid values: SKIP, UPDATE, REPLACE"
            ));
        } catch (Exception e) {
            logger.error("Failed to populate CSV data with merge mode {}", mode, e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    /**
     * Populate all rules data (classes, races, spells, feats) with merge mode for CSV data.
     */
    @PostMapping("/populate-rules/merge/{mode}")
    public ResponseEntity<Map<String, Object>> populateRulesWithMerge(@PathVariable String mode) {
        logger.info("Populating rules data with merge mode: {}", mode);

        try {
            MergeMode mergeMode = MergeMode.valueOf(mode.toUpperCase());
            List<DataPopulator.PopulationResult> results = populatorService.populateRulesDataWithMerge(mergeMode);

            return buildBatchPopulationResponse(results, "rules data");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Invalid merge mode: " + mode + ". Valid values: SKIP, UPDATE, REPLACE"
            ));
        } catch (Exception e) {
            logger.error("Failed to populate rules data with merge mode {}", mode, e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    /**
     * Populate full game data with merge mode for CSV data.
     * Includes: classes, races, spells, feats, monsters, items
     */
    @PostMapping("/populate-full/merge/{mode}")
    public ResponseEntity<Map<String, Object>> populateFullWithMerge(@PathVariable String mode) {
        logger.info("Populating full game data with merge mode: {}", mode);

        try {
            MergeMode mergeMode = MergeMode.valueOf(mode.toUpperCase());
            List<DataPopulator.PopulationResult> results = populatorService.populateFullGameWithMerge(mergeMode);

            return buildBatchPopulationResponse(results, "full game");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Invalid merge mode: " + mode + ". Valid values: SKIP, UPDATE, REPLACE"
            ));
        } catch (Exception e) {
            logger.error("Failed to populate full game with merge mode {}", mode, e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    /**
     * Update existing CSV data from fresh CSV files.
     * Updates existing entities while preserving user customizations (bonuses, etc.)
     */
    @PostMapping("/update-csv")
    public ResponseEntity<Map<String, Object>> updateCsv() {
        logger.info("Updating CSV data (UPDATE mode)");

        try {
            List<DataPopulator.PopulationResult> results = populatorService.updateCsvData();
            return buildBatchPopulationResponse(results, "CSV update");
        } catch (Exception e) {
            logger.error("Failed to update CSV data", e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    /**
     * Replace all CSV data with fresh data from CSV files.
     * WARNING: This clears all existing CSV data first, removing user customizations!
     */
    @PostMapping("/replace-csv")
    public ResponseEntity<Map<String, Object>> replaceCsv() {
        logger.warn("Replacing CSV data (REPLACE mode) - this will clear existing data!");

        try {
            List<DataPopulator.PopulationResult> results = populatorService.replaceCsvData();
            return buildBatchPopulationResponse(results, "CSV replace");
        } catch (Exception e) {
            logger.error("Failed to replace CSV data", e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    /**
     * Clear only CSV-based data (spells, feats, monsters, items).
     * Preserves classes, races, and characters.
     */
    @PostMapping("/clear-csv")
    @Transactional
    public ResponseEntity<Map<String, Object>> clearCsv() {
        logger.warn("Clearing CSV data (spells, feats, monsters, items)");

        try {
            populatorService.clearCsvData();

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "CSV data cleared (spells, feats, monsters, items)"
            ));
        } catch (Exception e) {
            logger.error("Failed to clear CSV data", e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error: " + e.getMessage()
            ));
        }
    }

    // ==================== Helper Methods ====================

    /**
     * Build response for a single population result
     */
    private ResponseEntity<Map<String, Object>> buildPopulationResponse(DataPopulator.PopulationResult result) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", result.isSuccess());
        response.put("message", result.getMessage());
        response.put("populator", result.getPopulatorName());
        response.put("entitiesProcessed", result.getProcessedCount());
        response.put("durationMs", result.getDurationMs());
        response.put("entities", result.getEntities());

        return ResponseEntity.ok(response);
    }

    /**
     * Build response for batch population results
     */
    private ResponseEntity<Map<String, Object>> buildBatchPopulationResponse(
            List<DataPopulator.PopulationResult> results, String operationType) {

        int totalEntities = results.stream()
            .mapToInt(DataPopulator.PopulationResult::getProcessedCount)
            .sum();

        long totalDuration = results.stream()
            .mapToLong(DataPopulator.PopulationResult::getDurationMs)
            .sum();

        boolean allSuccess = results.stream()
            .allMatch(DataPopulator.PopulationResult::isSuccess);

        Map<String, Object> response = new HashMap<>();
        response.put("success", allSuccess);
        response.put("message", String.format("%s: Processed %d entities in %dms",
            operationType, totalEntities, totalDuration));
        response.put("results", results);
        response.put("totalEntities", totalEntities);
        response.put("totalDurationMs", totalDuration);

        return ResponseEntity.ok(response);
    }

    /**
     * Get human-readable description for merge mode
     */
    private String getMergeModeDescription(MergeMode mode) {
        switch (mode) {
            case SKIP:
                return "Skip existing entities, only insert new ones";
            case UPDATE:
                return "Update existing entities with CSV data, preserve user customizations";
            case REPLACE:
                return "Clear all data and reload from CSV (removes user customizations)";
            default:
                return "Unknown mode";
        }
    }
}
