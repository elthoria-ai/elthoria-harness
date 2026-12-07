package ai.elthoria.controllers;

import ai.elthoria.models.dto.RemoteDiffResult;
import ai.elthoria.services.RemoteInstanceService;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.DataMigration;
import ai.elthoria.models.RemoteInstance;
import ai.elthoria.services.DataMigrationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for data migration operations between Campaign Builder instances.
 */
@Slf4j
@RestController
@RequestMapping("/api/migration")
@CrossOrigin(origins = "*")
public class DataMigrationController {

    @Autowired
    private RemoteInstanceService remoteInstanceService;

    @Autowired
    private DataMigrationService dataMigrationService;

    // ==================== Remote Instance Management ====================

    @PostMapping("/remote-instances")
    public ResponseEntity<?> createRemoteInstance(@RequestBody RemoteInstance instance) {
        try {
            RemoteInstance created = remoteInstanceService.createRemoteInstance(instance);
            return ResponseEntity.ok(created);
        } catch (Exception e) {
            log.error("Error creating remote instance", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to create remote instance: " + e.getMessage());
        }
    }

    @PutMapping("/remote-instances/{id}")
    public ResponseEntity<?> updateRemoteInstance(@PathVariable Long id, @RequestBody RemoteInstance instance) {
        try {
            instance.setId(id);
            RemoteInstance updated = remoteInstanceService.updateRemoteInstance(instance);
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            log.error("Error updating remote instance", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to update remote instance: " + e.getMessage());
        }
    }

    @DeleteMapping("/remote-instances/{id}")
    public ResponseEntity<?> deleteRemoteInstance(@PathVariable Long id) {
        try {
            remoteInstanceService.deleteRemoteInstance(id);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error deleting remote instance", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to delete remote instance: " + e.getMessage());
        }
    }

    @GetMapping("/remote-instances")
    public ResponseEntity<?> getAllRemoteInstances() {
        try {
            List<RemoteInstance> instances = remoteInstanceService.getAllRemoteInstances();
            return ResponseEntity.ok(instances);
        } catch (Exception e) {
            log.error("Error fetching remote instances", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to fetch remote instances: " + e.getMessage());
        }
    }

    @GetMapping("/remote-instances/{id}")
    public ResponseEntity<?> getRemoteInstance(@PathVariable Long id) {
        try {
            RemoteInstance instance = remoteInstanceService.getRemoteInstance(id);
            if (instance == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(instance);
        } catch (Exception e) {
            log.error("Error fetching remote instance", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to fetch remote instance: " + e.getMessage());
        }
    }

    @GetMapping("/remote-instances/active")
    public ResponseEntity<?> getActiveRemoteInstances() {
        try {
            List<RemoteInstance> instances = remoteInstanceService.getActiveRemoteInstances();
            return ResponseEntity.ok(instances);
        } catch (Exception e) {
            log.error("Error fetching active remote instances", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to fetch active remote instances: " + e.getMessage());
        }
    }

    @PostMapping("/remote-instances/{id}/test-connection")
    public ResponseEntity<?> testConnection(@PathVariable Long id) {
        try {
            RemoteInstance instance = remoteInstanceService.getRemoteInstance(id);
            if (instance == null) {
                return ResponseEntity.notFound().build();
            }

            boolean success = remoteInstanceService.testConnection(instance);

            return ResponseEntity.ok(new ConnectionTestResult(success, instance.getLastConnectionStatus()));
        } catch (Exception e) {
            log.error("Error testing connection", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to test connection: " + e.getMessage());
        }
    }

    // ==================== Comparison Operations ====================

    @PostMapping("/compare/{instanceId}")
    public ResponseEntity<?> compareWithRemote(@PathVariable Long instanceId,
                                                 @RequestBody CompareRequest request) {
        try {
            RemoteInstance instance = remoteInstanceService.getRemoteInstance(instanceId);
            if (instance == null) {
                return ResponseEntity.notFound().build();
            }

            RemoteDiffResult result = dataMigrationService.compareWithRemote(
                    instance,
                    request.includeFeats,
                    request.includeSpells,
                    request.includeClasses,
                    request.includeRaces,
                    request.includeItems,
                    request.includeCharacters,
                    request.includeClassFeatures,
                    request.includeBuffs,
                    request.includeResourcePools,
                    request.localGameId,
                    request.remoteGameId
            );

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Error comparing with remote instance", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to compare with remote instance: " + e.getMessage());
        }
    }

    // ==================== Migration Operations ====================

    @PostMapping("/migrate/{instanceId}")
    public ResponseEntity<?> migrateFromRemote(@PathVariable Long instanceId,
                                                 @RequestBody MigrationRequest request) {
        try {
            RemoteInstance instance = remoteInstanceService.getRemoteInstance(instanceId);
            if (instance == null) {
                return ResponseEntity.notFound().build();
            }

            // First compare to get diff result (with game filtering)
            RemoteDiffResult diffResult = dataMigrationService.compareWithRemote(
                    instance,
                    request.migrateFeats,
                    request.migrateSpells,
                    request.migrateClasses,
                    request.migrateRaces,
                    request.migrateItems,
                    request.migrateCharacters,
                    request.migrateClassFeatures,
                    request.migrateBuffs,
                    request.migrateResourcePools,
                    request.localGameId,
                    request.remoteGameId
            );

            // Then perform migration
            DataMigration migration = dataMigrationService.migrateFromRemote(
                    instance,
                    diffResult,
                    request.migrateFeats,
                    request.migrateSpells,
                    request.migrateClasses,
                    request.migrateRaces,
                    request.migrateItems,
                    request.migrateCharacters,
                    request.migrateCampaigns,
                    request.migrateClassFeatures,
                    request.migrateBuffs,
                    request.migrateResourcePools,
                    request.overwriteExisting,
                    request.importDuplicateCharactersAsNew,
                    request.selectedFeatIds,
                    request.selectedSpellIds,
                    request.selectedClassIds,
                    request.selectedRaceIds,
                    request.selectedItemIds,
                    request.selectedCharacterIds,
                    request.selectedCampaignIds,
                    request.selectedClassFeatureIds,
                    request.selectedBuffIds,
                    request.selectedResourcePoolIds,
                    request.targetGameId
            );

            return ResponseEntity.ok(migration);
        } catch (Exception e) {
            log.error("Error migrating from remote instance", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to migrate from remote instance: " + e.getMessage());
        }
    }

    @GetMapping("/history")
    public ResponseEntity<?> getMigrationHistory() {
        try {
            List<DataMigration> history = dataMigrationService.getMigrationHistory();
            return ResponseEntity.ok(history);
        } catch (Exception e) {
            log.error("Error fetching migration history", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to fetch migration history: " + e.getMessage());
        }
    }

    @GetMapping("/history/{id}")
    public ResponseEntity<?> getMigration(@PathVariable Long id) {
        try {
            DataMigration migration = dataMigrationService.getMigration(id);
            if (migration == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(migration);
        } catch (Exception e) {
            log.error("Error fetching migration", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to fetch migration: " + e.getMessage());
        }
    }

    // ==================== Request/Response DTOs ====================

    public static class CompareRequest {
        public boolean includeFeats = true;
        public boolean includeSpells = true;
        public boolean includeClasses = true;
        public boolean includeRaces = true;
        public boolean includeItems = true;
        public boolean includeCharacters = true;
        public boolean includeCampaigns = true;
        public boolean includeClassFeatures = true;
        public boolean includeBuffs = true;
        public boolean includeResourcePools = true;
        public Long localGameId;  // Filter local characters by this game ID
        public Long remoteGameId; // Filter remote characters by this game ID
    }

    public static class MigrationRequest {
        public boolean migrateFeats = false;
        public boolean migrateSpells = false;
        public boolean migrateClasses = false;
        public boolean migrateRaces = false;
        public boolean migrateItems = false;
        public boolean migrateCharacters = false;
        public boolean migrateCampaigns = false;
        public boolean migrateClassFeatures = false;
        public boolean migrateBuffs = false;
        public boolean migrateResourcePools = false;
        public boolean overwriteExisting = false;
        public boolean importDuplicateCharactersAsNew = false;  // Import characters with same name as new (with suffix)
        public Long localGameId;  // Filter local characters by this game ID
        public Long remoteGameId; // Filter remote characters by this game ID
        public Long targetGameId; // Game to assign imported characters to

        // Selective migration - if provided, only these specific IDs will be migrated
        public List<Long> selectedFeatIds;
        public List<Long> selectedSpellIds;
        public List<Long> selectedClassIds;
        public List<Long> selectedRaceIds;
        public List<Long> selectedItemIds;
        public List<Long> selectedCharacterIds;
        public List<Long> selectedCampaignIds;
        public List<Long> selectedClassFeatureIds;
        public List<Long> selectedBuffIds;
        public List<Long> selectedResourcePoolIds;
    }

    public static class ConnectionTestResult {
        public boolean success;
        public String status;

        public ConnectionTestResult(boolean success, String status) {
            this.success = success;
            this.status = status;
        }
    }
}
