package ai.elthoria.controllers;

import ai.elthoria.models.RulesSnapshot;
import ai.elthoria.models.SnapshotDiff;
import ai.elthoria.services.RulesSnapshotService;
import ai.elthoria.services.SnapshotDiffService;
import ai.elthoria.services.SnapshotUpdateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST controller for managing rules snapshots.
 * Snapshots provide version isolation for characters.
 */
@RestController
@RequestMapping("/api/snapshots")
@CrossOrigin(origins = "*")
public class RulesSnapshotController {

    @Autowired
    private RulesSnapshotService snapshotService;

    @Autowired
    private SnapshotDiffService diffService;

    @Autowired
    private SnapshotUpdateService updateService;

    /**
     * Creates a new snapshot from current live rules.
     *
     * @param request Contains name, version, and description
     * @return The created snapshot
     */
    @PostMapping("/create")
    public ResponseEntity<?> createSnapshot(@RequestBody CreateSnapshotRequest request) {
        try {
            RulesSnapshot snapshot = snapshotService.createSnapshot(
                    request.getName(),
                    request.getVersion(),
                    request.getDescription()
            );

            return ResponseEntity.ok(snapshot);
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to create snapshot: " + e.getMessage());
        }
    }

    /**
     * Lists all snapshots.
     *
     * @return List of snapshots
     */
    @GetMapping("/list")
    public ResponseEntity<List<RulesSnapshot>> listSnapshots() {
        return ResponseEntity.ok(snapshotService.listSnapshots());
    }

    /**
     * Gets a specific snapshot.
     *
     * @param id Snapshot ID
     * @return The snapshot
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getSnapshot(@PathVariable Long id) {
        return snapshotService.getSnapshot(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Gets the currently active snapshot.
     *
     * @return The active snapshot or 404
     */
    @GetMapping("/active")
    public ResponseEntity<?> getActiveSnapshot() {
        return snapshotService.getActiveSnapshot()
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Sets a snapshot as active.
     *
     * @param id Snapshot ID
     * @return Success message
     */
    @PostMapping("/{id}/activate")
    public ResponseEntity<String> activateSnapshot(@PathVariable Long id) {
        try {
            snapshotService.setActiveSnapshot(id);
            return ResponseEntity.ok("Snapshot activated successfully");
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to activate snapshot: " + e.getMessage());
        }
    }

    /**
     * Deletes a snapshot.
     *
     * @param id Snapshot ID
     * @return Success message
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteSnapshot(@PathVariable Long id) {
        try {
            snapshotService.deleteSnapshot(id);
            return ResponseEntity.ok("Snapshot deleted successfully");
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to delete snapshot: " + e.getMessage());
        }
    }

    /**
     * Gets statistics about a snapshot.
     *
     * @param id Snapshot ID
     * @return Statistics (feat count, spell count, etc.)
     */
    @GetMapping("/{id}/stats")
    public ResponseEntity<?> getSnapshotStats(@PathVariable Long id) {
        return snapshotService.getSnapshot(id)
                .map(snapshot -> {
                    Map<String, Object> stats = new HashMap<>();
                    stats.put("id", snapshot.getId());
                    stats.put("name", snapshot.getName());
                    stats.put("version", snapshot.getVersion());
                    stats.put("createdAt", snapshot.getCreatedAt());
                    stats.put("isActive", snapshot.isActive());
                    stats.put("featCount", snapshot.getFeats().size());
                    stats.put("spellCount", snapshot.getSpells().size());
                    stats.put("classCount", snapshot.getClasses().size());
                    stats.put("raceCount", snapshot.getRaces().size());
                    stats.put("itemCount", snapshot.getItems().size());
                    return ResponseEntity.ok(stats);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Compares two snapshots and returns the differences.
     *
     * @param sourceId Source snapshot ID
     * @param targetId Target snapshot ID
     * @return Diff showing changes from source to target
     */
    @GetMapping("/diff/{sourceId}/to/{targetId}")
    public ResponseEntity<?> compareSnapshots(@PathVariable Long sourceId, @PathVariable Long targetId) {
        try {
            SnapshotDiff diff = diffService.compareSnapshots(sourceId, targetId);
            return ResponseEntity.ok(diff);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to compare snapshots: " + e.getMessage());
        }
    }

    /**
     * Compares a snapshot to current live rules.
     *
     * @param id Snapshot ID
     * @return Diff showing changes from snapshot to live rules
     */
    @GetMapping("/{id}/diff-to-live")
    public ResponseEntity<?> compareSnapshotToLive(@PathVariable Long id) {
        try {
            SnapshotDiff diff = diffService.compareSnapshotToLive(id);
            return ResponseEntity.ok(diff);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to compare snapshot to live rules: " + e.getMessage());
        }
    }

    /**
     * Compares current live rules to a snapshot.
     *
     * @param id Snapshot ID
     * @return Diff showing changes from live rules to snapshot
     */
    @GetMapping("/live/diff-to/{id}")
    public ResponseEntity<?> compareLiveToSnapshot(@PathVariable Long id) {
        try {
            SnapshotDiff diff = diffService.compareLiveToSnapshot(id);
            return ResponseEntity.ok(diff);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to compare live rules to snapshot: " + e.getMessage());
        }
    }

    /**
     * Gets a summary of changes between a snapshot and live rules.
     *
     * @param id Snapshot ID
     * @return Summary statistics of changes
     */
    @GetMapping("/{id}/diff-summary")
    public ResponseEntity<?> getDiffSummary(@PathVariable Long id) {
        try {
            SnapshotDiff diff = diffService.compareSnapshotToLive(id);

            Map<String, Object> summary = new HashMap<>();
            summary.put("snapshotId", id);
            summary.put("totalChanges", diff.getTotalChanges());
            summary.put("hasChanges", diff.hasChanges());
            summary.put("featChanges", diff.getFeatChanges().size());
            summary.put("spellChanges", diff.getSpellChanges().size());
            summary.put("classChanges", diff.getClassChanges().size());
            summary.put("raceChanges", diff.getRaceChanges().size());
            summary.put("itemChanges", diff.getItemChanges().size());

            // Count by type
            Map<String, Integer> changesByType = new HashMap<>();
            changesByType.put("added", countChangesByType(diff, SnapshotDiff.ChangeType.ADDED));
            changesByType.put("removed", countChangesByType(diff, SnapshotDiff.ChangeType.REMOVED));
            changesByType.put("modified", countChangesByType(diff, SnapshotDiff.ChangeType.MODIFIED));
            summary.put("changesByType", changesByType);

            return ResponseEntity.ok(summary);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to get diff summary: " + e.getMessage());
        }
    }

    /**
     * Helper method to count changes by type.
     */
    private int countChangesByType(SnapshotDiff diff, SnapshotDiff.ChangeType type) {
        int count = 0;
        count += diff.getFeatChanges().stream().filter(c -> c.getChangeType() == type).count();
        count += diff.getSpellChanges().stream().filter(c -> c.getChangeType() == type).count();
        count += diff.getClassChanges().stream().filter(c -> c.getChangeType() == type).count();
        count += diff.getRaceChanges().stream().filter(c -> c.getChangeType() == type).count();
        count += diff.getItemChanges().stream().filter(c -> c.getChangeType() == type).count();
        return count;
    }

    /**
     * Applies changes from a snapshot to live rules.
     * WARNING: This is DESTRUCTIVE and will modify live rules.
     *
     * @param id Snapshot ID
     * @param request Update options
     * @return Update report
     */
    @PostMapping("/{id}/apply-to-live")
    public ResponseEntity<?> applySnapshotToLive(@PathVariable Long id,
                                                   @RequestBody(required = false) UpdateOptionsRequest request) {
        try {
            SnapshotUpdateService.UpdateOptions options = request != null
                    ? request.toUpdateOptions()
                    : SnapshotUpdateService.UpdateOptions.builder().build();

            SnapshotUpdateService.UpdateReport report = updateService.applySnapshotToLive(id, options);

            Map<String, Object> response = new HashMap<>();
            response.put("success", !report.hasFailures());
            response.put("successCount", report.getSuccessCount());
            response.put("failureCount", report.getFailureCount());
            response.put("results", report.getResults());

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to apply snapshot: " + e.getMessage());
        }
    }

    /**
     * Reverts live rules to exactly match a snapshot.
     * WARNING: This is VERY DESTRUCTIVE - it replaces ALL live rules.
     *
     * @param id Snapshot ID
     * @return Update report
     */
    @PostMapping("/{id}/revert-to")
    public ResponseEntity<?> revertToSnapshot(@PathVariable Long id) {
        try {
            SnapshotUpdateService.UpdateReport report = updateService.revertToSnapshot(id);

            Map<String, Object> response = new HashMap<>();
            response.put("success", !report.hasFailures());
            response.put("successCount", report.getSuccessCount());
            response.put("failureCount", report.getFailureCount());
            response.put("results", report.getResults());

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to revert to snapshot: " + e.getMessage());
        }
    }

    /**
     * Creates a merged snapshot combining a base snapshot with current live rules.
     *
     * @param id Base snapshot ID
     * @param request Merge request with name and version
     * @return The newly created merged snapshot
     */
    @PostMapping("/{id}/merge-with-live")
    public ResponseEntity<?> createMergedSnapshot(@PathVariable Long id,
                                                    @RequestBody MergeSnapshotRequest request) {
        try {
            RulesSnapshot mergedSnapshot = updateService.createMergedSnapshot(
                    id,
                    request.getName(),
                    request.getVersion()
            );

            return ResponseEntity.ok(mergedSnapshot);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to create merged snapshot: " + e.getMessage());
        }
    }

    /**
     * Request body for creating snapshots.
     */
    public static class CreateSnapshotRequest {
        private String name;
        private String version;
        private String description;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getVersion() {
            return version;
        }

        public void setVersion(String version) {
            this.version = version;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }
    }

    /**
     * Request body for update options.
     */
    public static class UpdateOptionsRequest {
        private boolean applyFeats = true;
        private boolean applySpells = true;
        private boolean applyClasses = true;
        private boolean applyRaces = true;
        private boolean applyItems = true;

        public SnapshotUpdateService.UpdateOptions toUpdateOptions() {
            return SnapshotUpdateService.UpdateOptions.builder()
                    .applyFeats(applyFeats)
                    .applySpells(applySpells)
                    .applyClasses(applyClasses)
                    .applyRaces(applyRaces)
                    .applyItems(applyItems)
                    .build();
        }

        public boolean isApplyFeats() {
            return applyFeats;
        }

        public void setApplyFeats(boolean applyFeats) {
            this.applyFeats = applyFeats;
        }

        public boolean isApplySpells() {
            return applySpells;
        }

        public void setApplySpells(boolean applySpells) {
            this.applySpells = applySpells;
        }

        public boolean isApplyClasses() {
            return applyClasses;
        }

        public void setApplyClasses(boolean applyClasses) {
            this.applyClasses = applyClasses;
        }

        public boolean isApplyRaces() {
            return applyRaces;
        }

        public void setApplyRaces(boolean applyRaces) {
            this.applyRaces = applyRaces;
        }

        public boolean isApplyItems() {
            return applyItems;
        }

        public void setApplyItems(boolean applyItems) {
            this.applyItems = applyItems;
        }
    }

    /**
     * Request body for merging snapshots.
     */
    public static class MergeSnapshotRequest {
        private String name;
        private String version;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getVersion() {
            return version;
        }

        public void setVersion(String version) {
            this.version = version;
        }
    }
}
