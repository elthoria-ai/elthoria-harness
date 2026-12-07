package ai.elthoria.controllers;

import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.dto.MigrationResult;
import ai.elthoria.models.dto.MigrationStatusReport;
import ai.elthoria.services.MechanicsMigrationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for mechanics migration operations.
 *
 * Provides endpoints for:
 * - Checking migration status
 * - Executing migration from game-scoped to global mechanics
 * - Rolling back migration (partial)
 */
@RestController
@RequestMapping("/api/mechanics-migration")
@CrossOrigin(origins = "*")
@Slf4j
public class MechanicsMigrationController {

    @Autowired
    private MechanicsMigrationService migrationService;

    /**
     * Get current migration status including counts of
     * game-scoped and global mechanics.
     */
    @GetMapping("/status")
    public ResponseEntity<MigrationStatusReport> getStatus() {
        log.info("Getting migration status");
        MigrationStatusReport status = migrationService.getMigrationStatus();
        return ResponseEntity.ok(status);
    }

    /**
     * Check if migration is complete.
     * Returns true if all mechanics are global (no game references).
     */
    @GetMapping("/complete")
    public ResponseEntity<Boolean> isMigrationComplete() {
        boolean complete = migrationService.isMigrationComplete();
        log.info("Migration complete check: {}", complete);
        return ResponseEntity.ok(complete);
    }

    /**
     * Execute migration to global mechanics.
     *
     * This operation:
     * 1. Deduplicates mechanics by name (keeps lowest ID)
     * 2. Updates character references to point to kept mechanics
     * 3. Deletes duplicate mechanics
     * 4. Clears game references from all remaining mechanics
     *
     * The operation is transactional and will rollback on any error.
     */
    @PostMapping("/execute")
    public ResponseEntity<MigrationResult> executeMigration() {
        log.info("Executing mechanics migration");
        MigrationResult result = migrationService.migrateToGlobalMechanics();

        if (result.isSuccess()) {
            log.info("Migration completed successfully: {}", result.getMessage());
            return ResponseEntity.ok(result);
        } else {
            log.error("Migration failed: {}", result.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * Rollback migration by re-associating global mechanics with a specific game.
     *
     * NOTE: This is a partial rollback. Deleted duplicates cannot be restored.
     * For full rollback, restore from database backup taken before migration.
     *
     * @param gameId The ID of the game to associate mechanics with
     */
    @PostMapping("/rollback/{gameId}")
    public ResponseEntity<MigrationResult> rollbackMigration(@PathVariable Long gameId) {
        log.info("Rolling back migration to game ID: {}", gameId);
        MigrationResult result = migrationService.rollbackMigration(gameId);

        if (result.isSuccess()) {
            log.info("Rollback completed: {}", result.getMessage());
            return ResponseEntity.ok(result);
        } else {
            log.error("Rollback failed: {}", result.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }
}
