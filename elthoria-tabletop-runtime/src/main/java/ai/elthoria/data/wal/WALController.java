package ai.elthoria.data.wal;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.Query;
import java.nio.file.Path;
import java.util.*;

/**
 * REST API for Write-Ahead Log management, recovery, and undo operations.
 *
 * Endpoints:
 * - GET  /api/wal/stats - Get WAL statistics
 * - POST /api/wal/checkpoint - Force write a checkpoint
 * - POST /api/wal/rotate - Force rotate current WAL file
 * - POST /api/wal/compress - Compress old WAL files
 * - POST /api/wal/archive - Create WAL archive
 * - GET  /api/wal/verify - Verify integrity of all WAL files
 * - POST /api/wal/replay - Replay WAL to reconstruct database
 * - POST /api/wal/export - Export WAL to text file
 * - GET  /api/wal/browse - Browse WAL entries with filtering and pagination
 * - GET  /api/wal/recent - Get recent entries for undo
 * - POST /api/wal/undo/{sequenceNumber} - Undo a specific operation
 * - POST /api/wal/restore/{sequenceNumber} - Restore a specific WAL entry
 */
@Slf4j
@RestController
@RequestMapping("/api/wal")
@CrossOrigin(origins = "*")
public class WALController {

    @Autowired
    private WriteAheadLogService walService;

    @Autowired
    private WALRecoveryService recoveryService;

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * Get current WAL statistics
     */
    @GetMapping("/stats")
    public ResponseEntity<?> getStats() {
        log.info("API: GET /api/wal/stats");
        WriteAheadLogService.WALStats stats = walService.getStats();
        return ResponseEntity.ok(stats);
    }

    /**
     * Check if WAL is enabled
     */
    @GetMapping("/status")
    public ResponseEntity<?> getStatus() {
        return ResponseEntity.ok(Map.of(
            "enabled", walService.isEnabled(),
            "currentSequence", walService.getCurrentSequence()
        ));
    }

    /**
     * Force write a checkpoint marker
     */
    @PostMapping("/checkpoint")
    public ResponseEntity<?> writeCheckpoint(@RequestBody(required = false) Map<String, String> request) {
        String notes = request != null ? request.get("notes") : "Manual checkpoint via API";
        log.info("API: POST /api/wal/checkpoint - notes={}", notes);

        walService.writeCheckpoint(notes);

        return ResponseEntity.ok(Map.of("success", true, "message", "Checkpoint written successfully"));
    }

    /**
     * Force rotate the current WAL file
     */
    @PostMapping("/rotate")
    public ResponseEntity<?> rotateWalFile() {
        log.info("API: POST /api/wal/rotate");

        walService.rotateWalFile();

        return ResponseEntity.ok(Map.of("success", true, "message", "WAL file rotated successfully"));
    }

    /**
     * Compress old WAL files
     */
    @PostMapping("/compress")
    public ResponseEntity<?> compressOldFiles() {
        log.info("API: POST /api/wal/compress");

        walService.compressOldWalFiles();

        return ResponseEntity.ok(Map.of("success", true, "message", "Old WAL files compression started"));
    }

    /**
     * Create a consolidated archive of all compressed WAL files
     */
    @PostMapping("/archive")
    public ResponseEntity<?> createArchive() {
        log.info("API: POST /api/wal/archive");

        try {
            Path archivePath = walService.createArchive();
            if (archivePath == null) {
                return ResponseEntity.ok(Map.of("success", false, "message", "No compressed WAL files to archive"));
            }
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "WAL archive created successfully",
                "archiveName", archivePath.getFileName().toString()
            ));
        } catch (Exception e) {
            log.error("Failed to create WAL archive", e);
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "Archive creation failed: " + e.getMessage()));
        }
    }

    /**
     * Verify integrity of all WAL files
     */
    @GetMapping("/verify")
    public ResponseEntity<?> verifyIntegrity() {
        log.info("API: GET /api/wal/verify");

        WALRecoveryService.WALVerificationResult result = recoveryService.verifyWalIntegrity();

        return ResponseEntity.ok(result);
    }

    /**
     * Replay WAL to reconstruct database
     *
     * WARNING: With dryRun=false, this can modify the database!
     */
    @PostMapping("/replay")
    public ResponseEntity<?> replayWal(@RequestBody(required = false) Map<String, Boolean> request) {
        boolean dryRun = request == null || request.getOrDefault("dryRun", true);

        log.warn("API: POST /api/wal/replay - dryRun={}", dryRun);

        if (!dryRun) {
            log.warn("CAUTION: Replaying WAL may modify database data!");
        }

        WALRecoveryService.WALReplayResult result = recoveryService.replayWal(dryRun);

        return ResponseEntity.ok(result);
    }

    /**
     * Export WAL to human-readable text file
     */
    @PostMapping("/export")
    public ResponseEntity<?> exportWal(@RequestBody Map<String, String> request) {
        String outputPath = request.get("outputPath");
        if (outputPath == null || outputPath.isBlank()) {
            outputPath = "./data/wal-export-" + System.currentTimeMillis() + ".txt";
        }

        log.info("API: POST /api/wal/export - outputPath={}", outputPath);

        try {
            recoveryService.exportWalToText(outputPath);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "WAL exported successfully",
                "outputPath", outputPath
            ));
        } catch (Exception e) {
            log.error("Failed to export WAL", e);
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "Export failed: " + e.getMessage()));
        }
    }

    /**
     * Browse WAL entries with filtering and pagination
     */
    @GetMapping("/browse")
    public ResponseEntity<?> browseWal(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String operationType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int pageSize) {

        log.info("API: GET /api/wal/browse - entityType={}, operationType={}, page={}, pageSize={}",
                entityType, operationType, page, pageSize);

        try {
            WALRecoveryService.BrowseResult result = recoveryService.browseWalEntries(entityType, operationType, page, pageSize);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Failed to browse WAL entries", e);
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "Browse failed: " + e.getMessage()));
        }
    }

    /**
     * Get recent WAL entries for undo operations
     */
    @GetMapping("/recent")
    public ResponseEntity<?> getRecentEntries(@RequestParam(defaultValue = "20") int limit) {
        log.info("API: GET /api/wal/recent - limit={}", limit);

        List<WALEntry> entries = recoveryService.getRecentEntries(limit);
        return ResponseEntity.ok(Map.of(
            "entries", entries,
            "count", entries.size()
        ));
    }

    /**
     * Undo a specific WAL entry by sequence number
     * This restores the entity to its previous state
     */
    @PostMapping("/undo/{sequenceNumber}")
    public ResponseEntity<?> undoEntry(@PathVariable long sequenceNumber) {
        log.warn("API: POST /api/wal/undo/{} - Attempting to undo operation", sequenceNumber);

        try {
            WALRecoveryService.UndoResult result = recoveryService.undoEntry(sequenceNumber);
            if (result.success) {
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", result.message,
                    "sequenceNumber", sequenceNumber
                ));
            } else {
                return ResponseEntity.status(400).body(Map.of(
                    "success", false,
                    "message", result.message,
                    "sequenceNumber", sequenceNumber
                ));
            }
        } catch (Exception e) {
            log.error("Failed to undo WAL entry {}", sequenceNumber, e);
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "Undo failed: " + e.getMessage()));
        }
    }

    /**
     * Restore a specific WAL entry by sequence number
     * This replays the operation as it was recorded
     */
    @PostMapping("/restore/{sequenceNumber}")
    public ResponseEntity<?> restoreEntry(@PathVariable long sequenceNumber) {
        log.warn("API: POST /api/wal/restore/{} - Attempting to restore WAL entry", sequenceNumber);

        try {
            boolean success = recoveryService.restoreSingleEntry(sequenceNumber);
            if (success) {
                return ResponseEntity.ok(Map.of("success", true, "message", "Entry restored successfully"));
            } else {
                return ResponseEntity.status(404).body(Map.of("success", false, "message", "Entry not found or restore failed"));
            }
        } catch (Exception e) {
            log.error("Failed to restore WAL entry {}", sequenceNumber, e);
            return ResponseEntity.status(500).body(Map.of("success", false, "message", "Restore failed: " + e.getMessage()));
        }
    }

    /**
     * Get recovery status — counts of all recovered entities and orphaned FK references
     */
    @GetMapping("/recovery-status")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getRecoveryStatus() {
        Map<String, Object> status = new LinkedHashMap<>();

        status.put("games", entityManager.createQuery("SELECT COUNT(g) FROM Game g", Long.class).getSingleResult());
        status.put("characters", entityManager.createQuery("SELECT COUNT(c) FROM RPGCharacter c", Long.class).getSingleResult());
        status.put("charactersWithGame", entityManager.createQuery("SELECT COUNT(c) FROM RPGCharacter c WHERE c.game IS NOT NULL", Long.class).getSingleResult());
        status.put("charactersNoGame", entityManager.createQuery("SELECT COUNT(c) FROM RPGCharacter c WHERE c.game IS NULL", Long.class).getSingleResult());
        status.put("charactersWithRace", entityManager.createQuery("SELECT COUNT(c) FROM RPGCharacter c WHERE c.race IS NOT NULL", Long.class).getSingleResult());
        status.put("charactersNoRace", entityManager.createQuery("SELECT COUNT(c) FROM RPGCharacter c WHERE c.race IS NULL", Long.class).getSingleResult());
        status.put("races", entityManager.createQuery("SELECT COUNT(r) FROM Race r", Long.class).getSingleResult());
        status.put("classes", entityManager.createQuery("SELECT COUNT(c) FROM RPGClass c", Long.class).getSingleResult());
        status.put("feats", entityManager.createQuery("SELECT COUNT(f) FROM Feat f", Long.class).getSingleResult());
        status.put("spells", entityManager.createQuery("SELECT COUNT(s) FROM Spell s", Long.class).getSingleResult());
        status.put("buffs", entityManager.createQuery("SELECT COUNT(b) FROM Buff b", Long.class).getSingleResult());
        status.put("items", entityManager.createQuery("SELECT COUNT(i) FROM Item i", Long.class).getSingleResult());
        status.put("characterClasses", entityManager.createQuery("SELECT COUNT(cc) FROM CharacterClass cc", Long.class).getSingleResult());
        status.put("characterFeats", entityManager.createQuery("SELECT COUNT(cf) FROM CharacterFeat cf", Long.class).getSingleResult());
        status.put("characterBuffs", entityManager.createQuery("SELECT COUNT(cb) FROM CharacterBuff cb", Long.class).getSingleResult());
        status.put("spellBooks", entityManager.createQuery("SELECT COUNT(sb) FROM SpellBook sb", Long.class).getSingleResult());
        status.put("unifiedBonuses", entityManager.createQuery("SELECT COUNT(ub) FROM UnifiedBonus ub", Long.class).getSingleResult());
        status.put("unifiedBonusApplications", entityManager.createQuery("SELECT COUNT(uba) FROM UnifiedBonusApplication uba", Long.class).getSingleResult());
        status.put("acts", entityManager.createQuery("SELECT COUNT(a) FROM Act a", Long.class).getSingleResult());
        status.put("scenes", entityManager.createQuery("SELECT COUNT(s) FROM Scene s", Long.class).getSingleResult());
        status.put("combatSessions", entityManager.createQuery("SELECT COUNT(cs) FROM CombatSession cs", Long.class).getSingleResult());

        // Character details
        @SuppressWarnings("unchecked")
        List<Object[]> charList = entityManager.createQuery(
            "SELECT c.id, c.name, c.game.id, c.race.id FROM RPGCharacter c ORDER BY c.id"
        ).getResultList();
        List<Map<String, Object>> chars = new ArrayList<>();
        for (Object[] row : charList) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", row[0]);
            m.put("name", row[1]);
            m.put("gameId", row[2]);
            m.put("raceId", row[3]);
            chars.add(m);
        }
        status.put("characterDetails", chars);

        return ResponseEntity.ok(status);
    }

    /**
     * Comprehensive reconstruction of ALL character relationships from WAL data.
     * This uses the full serialized object graph in each WAL entry to rebuild
     * stat blocks, inventories, classes, feats, buffs, skills, spellbooks, etc.
     * References (Race, RPGClass, Feat, Buff, Spell) are resolved by name lookup.
     */
    @PostMapping("/reconstruct")
    public ResponseEntity<?> reconstructRelationships() {
        log.warn("API: POST /api/wal/reconstruct - Starting comprehensive relationship reconstruction");

        try {
            WALRecoveryService.ReconstructionResult result = recoveryService.reconstructAllRelationships();
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Reconstruction failed", e);
            return ResponseEntity.status(500).body(Map.of(
                "success", false,
                "message", "Reconstruction failed: " + e.getMessage()
            ));
        }
    }

    /**
     * Fix null FK columns on recovered entities.
     * Assigns orphaned characters to a specified game.
     */
    @PostMapping("/fix-fks")
    @Transactional
    public ResponseEntity<?> fixForeignKeys(@RequestBody(required = false) Map<String, Object> request) {
        Long defaultGameId = request != null && request.containsKey("defaultGameId")
                ? ((Number) request.get("defaultGameId")).longValue() : 1L;

        Map<String, Object> results = new LinkedHashMap<>();

        // Fix characters with null game_id
        int charsFixed = entityManager.createQuery(
            "UPDATE RPGCharacter c SET c.game = (SELECT g FROM Game g WHERE g.id = :gameId) WHERE c.game IS NULL"
        ).setParameter("gameId", defaultGameId).executeUpdate();
        results.put("charactersGameFixed", charsFixed);

        // Fix characters with null race_id — try to find race by name from WAL data
        // For now, just report how many are missing
        long charsNoRace = entityManager.createQuery(
            "SELECT COUNT(c) FROM RPGCharacter c WHERE c.race IS NULL", Long.class
        ).getSingleResult();
        results.put("charactersStillNoRace", charsNoRace);

        // Fix spells with null game_id
        int spellsFixed = entityManager.createQuery(
            "UPDATE Spell s SET s.game = (SELECT g FROM Game g WHERE g.id = :gameId) WHERE s.game IS NULL"
        ).setParameter("gameId", defaultGameId).executeUpdate();
        results.put("spellsGameFixed", spellsFixed);

        // Fix buffs with null game_id
        int buffsFixed = entityManager.createQuery(
            "UPDATE Buff b SET b.game = (SELECT g FROM Game g WHERE g.id = :gameId) WHERE b.game IS NULL"
        ).setParameter("gameId", defaultGameId).executeUpdate();
        results.put("buffsGameFixed", buffsFixed);

        // Fix items with null game_id
        int itemsFixed = entityManager.createQuery(
            "UPDATE Item i SET i.game = (SELECT g FROM Game g WHERE g.id = :gameId) WHERE i.game IS NULL"
        ).setParameter("gameId", defaultGameId).executeUpdate();
        results.put("itemsGameFixed", itemsFixed);

        // Fix RPGClass with null game_id
        int classesFixed = entityManager.createQuery(
            "UPDATE RPGClass c SET c.game = (SELECT g FROM Game g WHERE g.id = :gameId) WHERE c.game IS NULL"
        ).setParameter("gameId", defaultGameId).executeUpdate();
        results.put("classesGameFixed", classesFixed);

        // Fix Race with null game_id
        int racesFixed = entityManager.createQuery(
            "UPDATE Race r SET r.game = (SELECT g FROM Game g WHERE g.id = :gameId) WHERE r.game IS NULL"
        ).setParameter("gameId", defaultGameId).executeUpdate();
        results.put("racesGameFixed", racesFixed);

        results.put("defaultGameId", defaultGameId);

        // Fix broken FK references (id=0 pointing to non-existent entities)
        // Use native SQL since JPQL can't handle this kind of orphan FK cleanup
        // Table names must match exactly (H2 is case-sensitive):
        //   RPGCharacter -> "characters", Inventory -> "Inventory" (no @Table),
        //   StatBlock -> "stat_blocks", Race -> "Race" (no @Table, PK = race_id),
        //   RulesSnapshot -> "rules_snapshot"
        Query nativeQuery;

        // Fix broken FK references (id=0 pointing to non-existent entities)
        // Use unquoted table names so H2 resolves case-insensitively
        Query nativeFixQuery;

        // Fix inventory_id pointing to non-existent Inventory
        nativeFixQuery = entityManager.createNativeQuery(
            "UPDATE CHARACTERS SET INVENTORY_ID = NULL WHERE INVENTORY_ID IS NOT NULL AND INVENTORY_ID NOT IN (SELECT ID FROM INVENTORY)");
        int inventoryFixed = nativeFixQuery.executeUpdate();
        results.put("brokenInventoryFKsFixed", inventoryFixed);

        // Fix stat_block_id pointing to non-existent StatBlock
        nativeFixQuery = entityManager.createNativeQuery(
            "UPDATE CHARACTERS SET STAT_BLOCK_ID = NULL WHERE STAT_BLOCK_ID IS NOT NULL AND STAT_BLOCK_ID NOT IN (SELECT ID FROM STAT_BLOCKS)");
        int statBlockFixed = nativeFixQuery.executeUpdate();
        results.put("brokenStatBlockFKsFixed", statBlockFixed);

        // Fix race_id pointing to non-existent Race
        nativeFixQuery = entityManager.createNativeQuery(
            "UPDATE CHARACTERS SET RACE_ID = NULL WHERE RACE_ID IS NOT NULL AND RACE_ID NOT IN (SELECT RACE_ID FROM RACE)");
        int raceIdFixed = nativeFixQuery.executeUpdate();
        results.put("brokenRaceFKsFixed", raceIdFixed);

        // Fix rules_snapshot_id pointing to non-existent RulesSnapshot
        nativeFixQuery = entityManager.createNativeQuery(
            "UPDATE CHARACTERS SET RULES_SNAPSHOT_ID = NULL WHERE RULES_SNAPSHOT_ID IS NOT NULL AND RULES_SNAPSHOT_ID NOT IN (SELECT ID FROM RULES_SNAPSHOT)");
        int rulesFixed = nativeFixQuery.executeUpdate();
        results.put("brokenRulesSnapshotFKsFixed", rulesFixed);

        return ResponseEntity.ok(results);
    }

    /**
     * Restore characters from a backup H2 database file.
     * Reads backup data via JDBC and uses ORM/services for proper reconstruction.
     *
     * @param backupPath path to backup .mv.db file (without .mv.db extension)
     *                   defaults to ./main-campaign-backups/dbdump3
     */
    @PostMapping("/restore-from-backup")
    public ResponseEntity<?> restoreFromBackup(
            @RequestParam(defaultValue = "./main-campaign-backups/dbdump3") String backupPath) {
        log.info("API: POST /api/wal/restore-from-backup?backupPath={}", backupPath);
        WALRecoveryService.ReconstructionResult result = recoveryService.restoreFromBackup(backupPath);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("totalCharacters", result.totalCharacters);
        response.put("restored", result.reconstructed);
        response.put("failed", result.failed);
        response.put("errors", result.errors);
        return ResponseEntity.ok(response);
    }

    /**
     * Create a game and bind specified characters to it.
     * Uses native SQL for direct, reliable game creation and character binding.
     *
     * @param gameName name of the game to create
     * @param characterNames comma-separated list of character names to bind (binds ALL if empty)
     */
    @PostMapping("/bind-game")
    public ResponseEntity<?> createGameAndBindCharacters(
            @RequestParam String gameName,
            @RequestParam(required = false) String characterNames) {
        log.info("API: POST /api/wal/bind-game?gameName={}&characterNames={}", gameName, characterNames);
        Map<String, Object> response = new LinkedHashMap<>();

        try {
            // Create the game
            entityManager.createNativeQuery(
                "INSERT INTO GAME (NAME, DESCRIPTION, GAME_SYSTEM, CREATED_AT) VALUES (?, ?, ?, NOW())")
                .setParameter(1, gameName)
                .setParameter(2, "Restored campaign: " + gameName)
                .setParameter(3, "Pathfinder 1e")
                .executeUpdate();

            // Get the new game ID
            Object gameIdObj = entityManager.createNativeQuery(
                "SELECT ID FROM GAME WHERE NAME = ? ORDER BY ID DESC LIMIT 1")
                .setParameter(1, gameName)
                .getSingleResult();
            long gameId = ((Number) gameIdObj).longValue();
            response.put("gameId", gameId);
            response.put("gameName", gameName);

            // Bind characters
            int bound;
            if (characterNames != null && !characterNames.trim().isEmpty()) {
                String[] names = characterNames.split(",");
                bound = 0;
                for (String name : names) {
                    String trimmed = name.trim();
                    int updated = entityManager.createNativeQuery(
                        "UPDATE CHARACTERS SET GAME_ID = ? WHERE NAME = ? AND (GAME_ID IS NULL OR GAME_ID = 0)")
                        .setParameter(1, gameId)
                        .setParameter(2, trimmed)
                        .executeUpdate();
                    bound += updated;
                    if (updated > 0) {
                        log.info("Bound character '{}' to game '{}'", trimmed, gameName);
                    } else {
                        log.warn("Character '{}' not found or already bound to a game", trimmed);
                    }
                }
            } else {
                // Bind ALL unbound characters
                bound = entityManager.createNativeQuery(
                    "UPDATE CHARACTERS SET GAME_ID = ? WHERE GAME_ID IS NULL OR GAME_ID = 0")
                    .setParameter(1, gameId)
                    .executeUpdate();
            }
            response.put("charactersBound", bound);

            // List bound characters
            @SuppressWarnings("unchecked")
            List<Object[]> boundChars = entityManager.createNativeQuery(
                "SELECT ID, NAME FROM CHARACTERS WHERE GAME_ID = ? ORDER BY ID")
                .setParameter(1, gameId)
                .getResultList();
            List<String> charList = new ArrayList<>();
            for (Object[] row : boundChars) {
                charList.add(row[0] + ": " + row[1]);
            }
            response.put("boundCharacters", charList);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to create game and bind characters", e);
            response.put("error", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}
