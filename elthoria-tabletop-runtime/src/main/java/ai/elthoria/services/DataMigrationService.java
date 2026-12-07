package ai.elthoria.services;

import ai.elthoria.models.*;
import ai.elthoria.models.dto.*;
import ai.elthoria.models.items.Item;
import ai.elthoria.repositories.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.*;
import ai.elthoria.models.dto.*;
import ai.elthoria.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for comparing local data with remote instances and performing migrations.
 */
@Slf4j
@Service
public class DataMigrationService {

    @Autowired
    private RemoteInstanceService remoteInstanceService;

    @Autowired
    private DataMigrationRepository dataMigrationRepository;

    @Autowired
    private FeatRepository featRepository;

    @Autowired
    private SpellRepository spellRepository;

    @Autowired
    private RPGClassRepository rpgClassRepository;

    @Autowired
    private RaceRepository raceRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private CharacterRepository characterRepository;

    @Autowired

    private ClassFeatureRepository classFeatureRepository;

    @Autowired
    private BuffRepository buffRepository;

    @Autowired
    private ResourcePoolRepository resourcePoolRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Compare local data with remote instance data.
     * Backward compatible overload without game filtering.
     */
    public RemoteDiffResult compareWithRemote(RemoteInstance instance, boolean includeFeats,
                                              boolean includeSpells, boolean includeClasses,
                                              boolean includeRaces, boolean includeItems,
                                              boolean includeCharacters, boolean includeClassFeatures,
                                              boolean includeBuffs, boolean includeResourcePools) {
        return compareWithRemote(instance, includeFeats, includeSpells, includeClasses,
                includeRaces, includeItems, includeCharacters, includeClassFeatures,
                includeBuffs, includeResourcePools, null, null);
    }

    /**
     * Compare local data with remote instance data with optional game filtering.
     * @param localGameId If provided, only compare local characters from this game
     * @param remoteGameId If provided, only compare remote characters from this game
     */
    public RemoteDiffResult compareWithRemote(RemoteInstance instance, boolean includeFeats,
                                               boolean includeSpells, boolean includeClasses,
                                               boolean includeRaces, boolean includeItems,
                                               boolean includeCharacters, boolean includeClassFeatures,
                                               boolean includeBuffs, boolean includeResourcePools,
                                               Long localGameId, Long remoteGameId) {
        log.info("Starting comparison with remote instance: {}", instance.getBaseUrl());
        // Campaign entities have been removed; keep a bridge flag for legacy callers.
        final boolean includeCampaigns = false;

        RemoteDiffResult result = RemoteDiffResult.builder()
                .remoteInstanceUrl(instance.getBaseUrl())
                .remoteInstanceName(instance.getName())
                .build();

        RemoteDiffResult.DiffSummary summary = new RemoteDiffResult.DiffSummary();

        try {
            if (includeFeats) {
                List<Feat> localFeats = featRepository.findAll();
                List<Feat> remoteFeats = remoteInstanceService.fetchRemoteFeats(instance);

                // Convert to DTOs for serialization (avoid circular references)
                List<FeatDTO> localDTOs = localFeats.stream()
                        .map(f -> f.mapToDTO(true))
                        .collect(Collectors.toList());
                List<FeatDTO> remoteDTOs = remoteFeats.stream()
                        .map(f -> f.mapToDTO(true))
                        .collect(Collectors.toList());

                result.setFeats(compareEntities(localDTOs, remoteDTOs, "name", summary, "feats"));
            }

            if (includeSpells) {
                List<Spell> localSpells = spellRepository.findAll();
                List<Spell> remoteSpells = remoteInstanceService.fetchRemoteSpells(instance);

                // Convert to DTOs for serialization (avoid circular references)
                List<SpellDTO> localDTOs = localSpells.stream()
                        .map(s -> s.mapToDTO(true))
                        .collect(Collectors.toList());
                List<SpellDTO> remoteDTOs = remoteSpells.stream()
                        .map(s -> s.mapToDTO(true))
                        .collect(Collectors.toList());

                result.setSpells(compareEntities(localDTOs, remoteDTOs, "name", summary, "spells"));
            }

            if (includeClasses) {
                List<RPGClass> localClasses = rpgClassRepository.findAll();
                List<RPGClass> remoteClasses = remoteInstanceService.fetchRemoteClasses(instance);

                // Convert to DTOs for serialization (avoid circular reference with CharacterClass -> RPGCharacter)
                List<RPGClassDTO> localDTOs = localClasses.stream()
                        .map(c -> c.mapToDTO(true))
                        .collect(Collectors.toList());
                List<RPGClassDTO> remoteDTOs = remoteClasses.stream()
                        .map(c -> c.mapToDTO(true))
                        .collect(Collectors.toList());

                result.setClasses(compareEntities(localDTOs, remoteDTOs, "name", summary, "classes"));
            }

            if (includeRaces) {
                List<Race> localRaces = raceRepository.findAll();
                List<Race> remoteRaces = remoteInstanceService.fetchRemoteRaces(instance);

                // Convert to DTOs for serialization
                List<RaceDTO> localDTOs = localRaces.stream()
                        .map(r -> r.mapToDTO())
                        .collect(Collectors.toList());
                List<RaceDTO> remoteDTOs = remoteRaces.stream()
                        .map(r -> r.mapToDTO())
                        .collect(Collectors.toList());

                List<RemoteDiffResult.EntityDiff> raceDiffs = compareEntities(localDTOs, remoteDTOs, "name", summary, "races");
                log.info("Race comparison complete: {} local, {} remote, {} diffs created",
                         localRaces.size(), remoteRaces.size(), raceDiffs.size());
                result.setRaces(raceDiffs);
            }

            if (includeItems) {
                List<Item> localItems = itemRepository.findAll();
                List<Item> remoteItems = remoteInstanceService.fetchRemoteItems(instance);

                // Convert to DTOs for serialization (avoid circular references)
                List<ItemDTO> localDTOs = localItems.stream()
                        .map(i -> i.mapToDTO(true))
                        .collect(Collectors.toList());
                List<ItemDTO> remoteDTOs = remoteItems.stream()
                        .map(i -> i.mapToDTO(true))
                        .collect(Collectors.toList());

                result.setItems(compareEntities(localDTOs, remoteDTOs, "name", summary, "items"));
            }

            if (includeCharacters) {
                // Filter local characters by game if localGameId is provided
                List<RPGCharacter> localCharacters;
                if (localGameId != null) {
                    localCharacters = characterRepository.findAllByGameId(localGameId);
                    log.info("Filtering local characters by game ID {}: found {} characters", localGameId, localCharacters.size());
                } else {
                    localCharacters = characterRepository.findAll();
                    log.info("No local game filter - comparing all {} local characters", localCharacters.size());
                }

                List<RPGCharacter> remoteCharacters = remoteInstanceService.fetchRemoteCharacters(instance);

                // Filter remote characters by game if remoteGameId is provided
                if (remoteGameId != null) {
                    final Long filterGameId = remoteGameId;
                    int beforeFilter = remoteCharacters.size();
                    remoteCharacters = remoteCharacters.stream()
                            .filter(c -> c.getGame() != null && filterGameId.equals(c.getGame().getId()))
                            .collect(Collectors.toList());
                    log.info("Filtered remote characters by game ID {}: {} -> {} characters", remoteGameId, beforeFilter, remoteCharacters.size());
                } else {
                    log.info("No remote game filter - comparing all {} remote characters", remoteCharacters.size());
                }

                // Convert to DTOs for serialization
                List<RPGCharacterDTO> localDTOs = localCharacters.stream()
                        .map(c -> c.mapToDTO(true))
                        .collect(Collectors.toList());
                List<RPGCharacterDTO> remoteDTOs = remoteCharacters.stream()
                        .map(c -> c.mapToDTO(true))
                        .collect(Collectors.toList());

                List<RemoteDiffResult.EntityDiff> characterDiffs = compareEntities(localDTOs, remoteDTOs, "name", summary, "characters");
                log.info("Character comparison complete: {} local, {} remote, {} diffs created",
                         localCharacters.size(), remoteCharacters.size(), characterDiffs.size());
                result.setCharacters(characterDiffs);
            }

            // Campaigns are no longer supported; ensure the result has an empty list for callers that expect a value.
            result.setCampaigns(Collections.emptyList());

            if (includeClassFeatures) {
                List<ClassFeature> localClassFeatures = classFeatureRepository.findAll();
                List<ClassFeature> remoteClassFeatures = remoteInstanceService.fetchRemoteClassFeatures(instance);

                // Convert to DTOs for serialization
                List<ClassFeatureDTO> localDTOs = localClassFeatures.stream()
                        .map(cf -> cf.mapToDTO())
                        .collect(Collectors.toList());
                List<ClassFeatureDTO> remoteDTOs = remoteClassFeatures.stream()
                        .map(cf -> cf.mapToDTO())
                        .collect(Collectors.toList());

                result.setClassFeatures(compareEntities(localDTOs, remoteDTOs, "name", summary, "classFeatures"));
            }

            if (includeBuffs) {
                List<Buff> localBuffs = buffRepository.findAll();
                List<Buff> remoteBuffs = remoteInstanceService.fetchRemoteBuffs(instance);

                // Convert to DTOs for serialization
                List<BuffDTO> localDTOs = localBuffs.stream()
                        .map(b -> b.mapToDTO())
                        .collect(Collectors.toList());
                List<BuffDTO> remoteDTOs = remoteBuffs.stream()
                        .map(b -> b.mapToDTO())
                        .collect(Collectors.toList());

                result.setBuffs(compareEntities(localDTOs, remoteDTOs, "name", summary, "buffs"));
            }

            if (includeResourcePools) {
                List<ResourcePool> localResourcePools = resourcePoolRepository.findAll();
                List<ResourcePool> remoteResourcePools = remoteInstanceService.fetchRemoteResourcePools(instance);

                // Convert to DTOs for serialization (avoid circular references)
                List<ResourcePoolDTO> localDTOs = localResourcePools.stream()
                        .map(rp -> rp.mapToDTO(true))
                        .collect(Collectors.toList());
                List<ResourcePoolDTO> remoteDTOs = remoteResourcePools.stream()
                        .map(rp -> rp.mapToDTO(true))
                        .collect(Collectors.toList());

                result.setResourcePools(compareEntities(localDTOs, remoteDTOs, "name", summary, "resourcePools"));
            }

            result.setSummary(summary);

        } catch (Exception e) {
            log.error("Error comparing with remote instance", e);
            throw new RuntimeException("Failed to compare with remote instance: " + e.getMessage(), e);
        }

        return result;
    }

    /**
     * Generic method to compare lists of entities.
     */
    private <T> List<RemoteDiffResult.EntityDiff> compareEntities(List<T> localEntities, List<T> remoteEntities,
                                                                  String nameField, RemoteDiffResult.DiffSummary summary, String entityType) {
        List<RemoteDiffResult.EntityDiff> diffs = new ArrayList<>();

        try {
            // Create maps by name for easy lookup
            Map<String, T> localMap = new HashMap<>();
            Map<String, T> remoteMap = new HashMap<>();

            for (T entity : localEntities) {
                String name = getFieldValue(entity, nameField);
                if (name != null) {
                    localMap.put(name, entity);
                }
            }

            for (T entity : remoteEntities) {
                String name = getFieldValue(entity, nameField);
                if (name != null) {
                    remoteMap.put(name, entity);
                }
            }

            // Find entities only in local
            for (Map.Entry<String, T> entry : localMap.entrySet()) {
                if (!remoteMap.containsKey(entry.getKey())) {
                    diffs.add(createDiff(entry.getValue(), null, entry.getKey(), RemoteDiffResult.DiffType.ONLY_LOCAL));
                    incrementSummary(summary, entityType, "onlyLocal");
                }
            }

            // Find entities only in remote or different
            for (Map.Entry<String, T> entry : remoteMap.entrySet()) {
                String name = entry.getKey();
                T remoteEntity = entry.getValue();

                if (!localMap.containsKey(name)) {
                    diffs.add(createDiff(null, remoteEntity, name, RemoteDiffResult.DiffType.ONLY_REMOTE));
                    incrementSummary(summary, entityType, "onlyRemote");
                } else {
                    T localEntity = localMap.get(name);
                    RemoteDiffResult.EntityDiff diff = compareSingleEntity(localEntity, remoteEntity, name);
                    diffs.add(diff);

                    if (diff.getDiffType() == RemoteDiffResult.DiffType.DIFFERENT) {
                        incrementSummary(summary, entityType, "different");
                    } else {
                        incrementSummary(summary, entityType, "identical");
                    }
                }
            }

        } catch (Exception e) {
            log.error("Error comparing entities of type: " + entityType, e);
        }

        return diffs;
    }

    private <T> RemoteDiffResult.EntityDiff compareSingleEntity(T localEntity, T remoteEntity, String name) {
        try {
            String localJson = objectMapper.writeValueAsString(localEntity);
            String remoteJson = objectMapper.writeValueAsString(remoteEntity);

            JsonNode localNode = objectMapper.readTree(localJson);
            JsonNode remoteNode = objectMapper.readTree(remoteJson);

            List<RemoteDiffResult.FieldDiff> fieldDiffs = compareJsonNodes(localNode, remoteNode);

            // For characters, always mark same-named as DIFFERENT so user can choose to import
            // This allows importing a lower-level version of a character as a new character
            boolean isCharacterDTO = localEntity instanceof RPGCharacterDTO;
            RemoteDiffResult.DiffType diffType;
            if (isCharacterDTO) {
                // Characters with same name are always "different" to allow import as new
                diffType = RemoteDiffResult.DiffType.DIFFERENT;
                if (fieldDiffs.isEmpty()) {
                    // Add a synthetic diff to indicate same name but user may want to import
                    fieldDiffs.add(RemoteDiffResult.FieldDiff.builder()
                            .fieldName("_sameNameDifferentInstance")
                            .localValue("Local instance")
                            .remoteValue("Remote instance (may be different version)")
                            .build());
                }
            } else {
                diffType = fieldDiffs.isEmpty() ? RemoteDiffResult.DiffType.IDENTICAL : RemoteDiffResult.DiffType.DIFFERENT;
            }

            // DEBUG: Log character comparisons specifically
            if (isCharacterDTO) {
                log.info("=== CHARACTER COMPARISON ===");
                log.info("Name: " + name);
                log.info("Local ID: " + getIdValue(localEntity));
                log.info("Remote ID: " + getIdValue(remoteEntity));
                log.info("Field diffs found: " + fieldDiffs.size());
                log.info("Diff type: " + diffType);
                log.info("Local JSON fields: " + String.join(", ", getJsonFieldNames(localNode)));
                log.info("Remote JSON fields: " + String.join(", ", getJsonFieldNames(remoteNode)));
                if (!fieldDiffs.isEmpty()) {
                    log.info("Different fields:");
                    for (RemoteDiffResult.FieldDiff fd : fieldDiffs) {
                        log.info("  - " + fd.getFieldName() + ": local=" +
                                (fd.getLocalValue() != null ? fd.getLocalValue().substring(0, Math.min(100, fd.getLocalValue().length())) : "null") +
                                ", remote=" +
                                (fd.getRemoteValue() != null ? fd.getRemoteValue().substring(0, Math.min(100, fd.getRemoteValue().length())) : "null"));
                    }
                } else {
                    log.info("NO DIFFERENCES FOUND - Characters appear identical in JSON");
                    log.info("Local JSON sample: " + localJson.substring(0, Math.min(500, localJson.length())));
                    log.info("Remote JSON sample: " + remoteJson.substring(0, Math.min(500, remoteJson.length())));
                }
                log.info("===========================");
            }

            return RemoteDiffResult.EntityDiff.builder()
                    .entityName(name)
                    .localId(getIdValue(localEntity))
                    .remoteId(getIdValue(remoteEntity))
                    .diffType(diffType)
                    .localValue(localJson)
                    .remoteValue(remoteJson)
                    .fieldDiffs(fieldDiffs)
                    .build();

        } catch (Exception e) {
            log.error("Error comparing single entity: " + name, e);
            return createDiff(localEntity, remoteEntity, name, RemoteDiffResult.DiffType.DIFFERENT);
        }
    }

    private List<RemoteDiffResult.FieldDiff> compareJsonNodes(JsonNode localNode, JsonNode remoteNode) {
        List<RemoteDiffResult.FieldDiff> diffs = new ArrayList<>();
        Set<String> processedFields = new HashSet<>();

        // First pass: iterate over remote fields
        Iterator<String> remoteFieldNames = remoteNode.fieldNames();
        while (remoteFieldNames.hasNext()) {
            String fieldName = remoteFieldNames.next();

            // Skip id field at root level (nested IDs are handled by areNodesEqual)
            if ("id".equals(fieldName)) {
                continue;
            }

            processedFields.add(fieldName);
            JsonNode remoteValue = remoteNode.get(fieldName);
            JsonNode localValue = localNode.get(fieldName);

            // Use deep comparison that excludes IDs at all levels
            if (!areNodesEqual(localValue, remoteValue)) {
                diffs.add(RemoteDiffResult.FieldDiff.builder()
                        .fieldName(fieldName)
                        .localValue(localValue != null ? serializeNodeForDisplay(localValue) : null)
                        .remoteValue(serializeNodeForDisplay(remoteValue))
                        .build());
            }
        }

        // Second pass: check for fields that exist in local but not in remote
        Iterator<String> localFieldNames = localNode.fieldNames();
        while (localFieldNames.hasNext()) {
            String fieldName = localFieldNames.next();

            // Skip id field and already processed fields
            if ("id".equals(fieldName) || processedFields.contains(fieldName)) {
                continue;
            }

            JsonNode localValue = localNode.get(fieldName);

            // Only report if the local field has a non-null value
            if (localValue != null && !localValue.isNull()) {
                diffs.add(RemoteDiffResult.FieldDiff.builder()
                        .fieldName(fieldName)
                        .localValue(serializeNodeForDisplay(localValue))
                        .remoteValue(null)
                        .build());
            }
        }

        return diffs;
    }

    /**
     * Deep comparison of JSON nodes that handles nested objects and arrays properly.
     * Excludes 'id' fields at all levels since IDs differ between local and remote.
     */
    private boolean areNodesEqual(JsonNode node1, JsonNode node2) {
        // Handle null cases
        if (node1 == null && node2 == null) {
            return true;
        }
        if (node1 == null || node2 == null) {
            return false;
        }

        // Handle null nodes (JSON null values)
        if (node1.isNull() && node2.isNull()) {
            return true;
        }
        if (node1.isNull() || node2.isNull()) {
            return false;
        }

        // Different node types are not equal
        if (node1.getNodeType() != node2.getNodeType()) {
            return false;
        }

        // For arrays, compare element by element (order matters for now)
        if (node1.isArray()) {
            if (node1.size() != node2.size()) {
                return false;
            }
            for (int i = 0; i < node1.size(); i++) {
                if (!areNodesEqual(node1.get(i), node2.get(i))) {
                    return false;
                }
            }
            return true;
        }

        // For objects, compare field by field (excluding 'id' at all levels)
        if (node1.isObject()) {
            // Get all field names from both nodes
            Set<String> allFields = new HashSet<>();
            node1.fieldNames().forEachRemaining(allFields::add);
            node2.fieldNames().forEachRemaining(allFields::add);

            for (String fieldName : allFields) {
                // Skip 'id' fields at ALL levels, not just root
                if ("id".equals(fieldName)) {
                    continue;
                }

                JsonNode field1 = node1.get(fieldName);
                JsonNode field2 = node2.get(fieldName);

                if (!areNodesEqual(field1, field2)) {
                    return false;
                }
            }
            return true;
        }

        // For primitive values, use Jackson's built-in equals
        return node1.equals(node2);
    }

    /**
     * Serialize a JSON node for display in diff results.
     * Truncates very long values to keep response size manageable.
     */
    private String serializeNodeForDisplay(JsonNode node) {
        if (node == null) {
            return null;
        }

        String value = node.toString();

        // Truncate very long values (e.g., large arrays or nested objects)
        final int MAX_LENGTH = 500;
        if (value.length() > MAX_LENGTH) {
            return value.substring(0, MAX_LENGTH) + "... (truncated)";
        }

        return value;
    }

    private List<String> getJsonFieldNames(JsonNode node) {
        List<String> fieldNames = new ArrayList<>();
        Iterator<String> fields = node.fieldNames();
        while (fields.hasNext()) {
            fieldNames.add(fields.next());
        }
        return fieldNames;
    }

    private <T> RemoteDiffResult.EntityDiff createDiff(T localEntity, T remoteEntity, String name, RemoteDiffResult.DiffType diffType) {
        try {
            String localJson = null;
            String remoteJson = null;

            if (localEntity != null) {
                try {
                    localJson = objectMapper.writeValueAsString(localEntity);
                } catch (Exception e) {
                    log.error("Failed to serialize local entity '{}' of type {}: {}",
                             name, localEntity.getClass().getSimpleName(), e.getMessage());
                }
            }

            if (remoteEntity != null) {
                try {
                    remoteJson = objectMapper.writeValueAsString(remoteEntity);
                } catch (Exception e) {
                    log.error("Failed to serialize remote entity '{}' of type {}: {}",
                             name, remoteEntity.getClass().getSimpleName(), e.getMessage());
                }
            }

            return RemoteDiffResult.EntityDiff.builder()
                    .entityName(name)
                    .localId(localEntity != null ? getIdValue(localEntity) : null)
                    .remoteId(remoteEntity != null ? getIdValue(remoteEntity) : null)
                    .diffType(diffType)
                    .localValue(localJson)
                    .remoteValue(remoteJson)
                    .fieldDiffs(new ArrayList<>())
                    .build();
        } catch (Exception e) {
            log.error("Error creating diff for entity '{}': {}", name, e.getMessage(), e);
            return null;
        }
    }

    private <T> String getFieldValue(T entity, String fieldName) {
        try {
            String json = objectMapper.writeValueAsString(entity);
            JsonNode node = objectMapper.readTree(json);
            JsonNode field = node.get(fieldName);
            return field != null ? field.asText() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private <T> Long getIdValue(T entity) {
        try {
            String json = objectMapper.writeValueAsString(entity);
            JsonNode node = objectMapper.readTree(json);
            JsonNode idNode = node.get("id");
            return idNode != null ? idNode.asLong() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private void incrementSummary(RemoteDiffResult.DiffSummary summary, String entityType, String category) {
        try {
            String fieldName = entityType + category.substring(0, 1).toUpperCase() + category.substring(1);
            Field field = RemoteDiffResult.DiffSummary.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            int currentValue = field.getInt(summary);
            field.setInt(summary, currentValue + 1);
        } catch (Exception e) {
            log.error("Error incrementing summary for " + entityType + "." + category, e);
        }
    }

    /**
     * Filter EntityDiff list by selected IDs.
     * If selectedIds is null or empty, returns all diffs (backward compatible).
     * Otherwise, returns only diffs where remoteId is in selectedIds.
     */
    private List<RemoteDiffResult.EntityDiff> filterBySelectedIds(List<RemoteDiffResult.EntityDiff> diffs, List<Long> selectedIds) {
        if (selectedIds == null || selectedIds.isEmpty()) {
            return diffs;
        }

        return diffs.stream()
                .filter(diff -> diff.getRemoteId() != null && selectedIds.contains(diff.getRemoteId()))
                .collect(Collectors.toList());
    }

    /**
     * Migrate data from remote instance to local.
     */
    @Transactional
    public DataMigration migrateFromRemote(RemoteInstance instance, RemoteDiffResult diffResult,
                                            boolean migrateFeats, boolean migrateSpells,
                                            boolean migrateClasses, boolean migrateRaces,
                                            boolean migrateItems, boolean migrateCharacters,
                                            boolean migrateCampaigns, boolean migrateClassFeatures,
                                            boolean migrateBuffs, boolean migrateResourcePools,
                                            boolean overwriteExisting,
                                            boolean importDuplicateCharactersAsNew,
                                            List<Long> selectedFeatIds,
                                            List<Long> selectedSpellIds,
                                            List<Long> selectedClassIds,
                                            List<Long> selectedRaceIds,
                                            List<Long> selectedItemIds,
                                            List<Long> selectedCharacterIds,
                                            List<Long> selectedCampaignIds,
                                            List<Long> selectedClassFeatureIds,
                                            List<Long> selectedBuffIds,
                                            List<Long> selectedResourcePoolIds,
                                            Long targetGameId) {

        DataMigration migration = DataMigration.builder()
                .remoteInstance(instance)
                .remoteInstanceUrl(instance.getBaseUrl())
                .startedAt(LocalDateTime.now())
                .status(DataMigration.MigrationStatus.IN_PROGRESS)
                .build();

        migration = dataMigrationRepository.save(migration);

        try {
            if (migrateFeats && diffResult.getFeats() != null) {
                migration.setMigratedFeats(true);
                List<RemoteDiffResult.EntityDiff> featsToMigrate = filterBySelectedIds(diffResult.getFeats(), selectedFeatIds);
                migrateFeats(featsToMigrate, migration, overwriteExisting);
            }

            if (migrateSpells && diffResult.getSpells() != null) {
                migration.setMigratedSpells(true);
                List<RemoteDiffResult.EntityDiff> spellsToMigrate = filterBySelectedIds(diffResult.getSpells(), selectedSpellIds);
                migrateSpells(spellsToMigrate, migration, overwriteExisting);
            }

            if (migrateClasses && diffResult.getClasses() != null) {
                migration.setMigratedClasses(true);
                List<RemoteDiffResult.EntityDiff> classesToMigrate = filterBySelectedIds(diffResult.getClasses(), selectedClassIds);
                migrateClasses(classesToMigrate, migration, overwriteExisting);
            }

            if (migrateRaces && diffResult.getRaces() != null) {
                migration.setMigratedRaces(true);
                List<RemoteDiffResult.EntityDiff> racesToMigrate = filterBySelectedIds(diffResult.getRaces(), selectedRaceIds);
                migrateRaces(racesToMigrate, migration, overwriteExisting);
            }

            if (migrateItems && diffResult.getItems() != null) {
                migration.setMigratedItems(true);
                List<RemoteDiffResult.EntityDiff> itemsToMigrate = filterBySelectedIds(diffResult.getItems(), selectedItemIds);
                migrateItems(itemsToMigrate, migration, overwriteExisting);
            }

            if (migrateCharacters && diffResult.getCharacters() != null) {
                migration.setMigratedCharacters(true);
                List<RemoteDiffResult.EntityDiff> charactersToMigrate = filterBySelectedIds(diffResult.getCharacters(), selectedCharacterIds);
                migrateCharacters(charactersToMigrate, migration, overwriteExisting, importDuplicateCharactersAsNew, targetGameId);
            }

            if (migrateCampaigns && diffResult.getCampaigns() != null) {
                log.info("Campaign migration skipped (entity deprecated); marking all as skipped.");
                migration.setMigratedCampaigns(true);
                int skipped = diffResult.getCampaigns().size();
                migration.setCampaignsSkipped(migration.getCampaignsSkipped() + skipped);
            }

            if (migrateClassFeatures && diffResult.getClassFeatures() != null) {
                migration.setMigratedClassFeatures(true);
                List<RemoteDiffResult.EntityDiff> classFeaturesToMigrate = filterBySelectedIds(diffResult.getClassFeatures(), selectedClassFeatureIds);
                migrateClassFeatures(classFeaturesToMigrate, migration, overwriteExisting);
            }

            if (migrateBuffs && diffResult.getBuffs() != null) {
                migration.setMigratedBuffs(true);
                List<RemoteDiffResult.EntityDiff> buffsToMigrate = filterBySelectedIds(diffResult.getBuffs(), selectedBuffIds);
                migrateBuffs(buffsToMigrate, migration, overwriteExisting);
            }

            if (migrateResourcePools && diffResult.getResourcePools() != null) {
                migration.setMigratedResourcePools(true);
                List<RemoteDiffResult.EntityDiff> resourcePoolsToMigrate = filterBySelectedIds(diffResult.getResourcePools(), selectedResourcePoolIds);
                migrateResourcePools(resourcePoolsToMigrate, migration, overwriteExisting);
            }

            migration.setStatus(DataMigration.MigrationStatus.COMPLETED);
            migration.setCompletedAt(LocalDateTime.now());

        } catch (Exception e) {
            log.error("Migration failed", e);
            migration.setStatus(DataMigration.MigrationStatus.FAILED);
            migration.setErrorMessage(e.getMessage());
            migration.setCompletedAt(LocalDateTime.now());
        }

        return dataMigrationRepository.save(migration);
    }

    private void migrateFeats(List<RemoteDiffResult.EntityDiff> diffs, DataMigration migration, boolean overwriteExisting) {
        for (RemoteDiffResult.EntityDiff diff : diffs) {
            try {
                if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE ||
                    (diff.getDiffType() == RemoteDiffResult.DiffType.DIFFERENT && overwriteExisting)) {

                    // Deserialize to DTO to avoid Hibernate issues
                    FeatDTO remoteFeatDTO = objectMapper.readValue(diff.getRemoteValue(), FeatDTO.class);

                    // Skip feats with null or empty names
                    if (remoteFeatDTO.getName() == null || remoteFeatDTO.getName().trim().isEmpty()) {
                        log.warn("Skipping feat with null/empty name");
                        migration.setFeatsSkipped(migration.getFeatsSkipped() + 1);
                        continue;
                    }

                    if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE) {
                        // New feat - convert DTO to entity without IDs
                        Feat remoteFeat = remoteFeatDTO.mapToEntity(false);
                        featRepository.save(remoteFeat);
                        migration.setFeatsAdded(migration.getFeatsAdded() + 1);
                    } else {
                        // Existing feat - find the local one and update it
                        Optional<Feat> localFeatOpt = featRepository.findFirstByName(diff.getEntityName());
                        if (localFeatOpt.isPresent()) {
                            Feat remoteFeat = remoteFeatDTO.mapToEntity(false);
                            remoteFeat.setId(localFeatOpt.get().getId());
                            featRepository.save(remoteFeat);
                            migration.setFeatsUpdated(migration.getFeatsUpdated() + 1);
                        } else {
                            migration.setFeatsSkipped(migration.getFeatsSkipped() + 1);
                        }
                    }
                } else {
                    migration.setFeatsSkipped(migration.getFeatsSkipped() + 1);
                }
            } catch (Exception e) {
                log.error("Failed to migrate feat: " + diff.getEntityName(), e);
                migration.setFeatsSkipped(migration.getFeatsSkipped() + 1);
            }
        }
    }

    private void migrateSpells(List<RemoteDiffResult.EntityDiff> diffs, DataMigration migration, boolean overwriteExisting) {
        for (RemoteDiffResult.EntityDiff diff : diffs) {
            try {
                if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE ||
                    (diff.getDiffType() == RemoteDiffResult.DiffType.DIFFERENT && overwriteExisting)) {

                    // Deserialize to DTO to avoid Hibernate issues
                    SpellDTO remoteSpellDTO = objectMapper.readValue(diff.getRemoteValue(), SpellDTO.class);

                    if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE) {
                        // New spell - convert DTO to entity without IDs
                        Spell remoteSpell = remoteSpellDTO.mapToEntity(false);
                        spellRepository.save(remoteSpell);
                        migration.setSpellsAdded(migration.getSpellsAdded() + 1);
                    } else {
                        // Existing spell - find the local one and update it
                        Optional<Spell> localSpellOpt = spellRepository.findFirstByName(diff.getEntityName());
                        if (localSpellOpt.isPresent()) {
                            Spell remoteSpell = remoteSpellDTO.mapToEntity(false);
                            remoteSpell.setId(localSpellOpt.get().getId());
                            spellRepository.save(remoteSpell);
                            migration.setSpellsUpdated(migration.getSpellsUpdated() + 1);
                        } else {
                            migration.setSpellsSkipped(migration.getSpellsSkipped() + 1);
                        }
                    }
                } else {
                    migration.setSpellsSkipped(migration.getSpellsSkipped() + 1);
                }
            } catch (Exception e) {
                log.error("Failed to migrate spell: " + diff.getEntityName(), e);
                migration.setSpellsSkipped(migration.getSpellsSkipped() + 1);
            }
        }
    }

    private void migrateClasses(List<RemoteDiffResult.EntityDiff> diffs, DataMigration migration, boolean overwriteExisting) {
        for (RemoteDiffResult.EntityDiff diff : diffs) {
            try {
                if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE ||
                    (diff.getDiffType() == RemoteDiffResult.DiffType.DIFFERENT && overwriteExisting)) {

                    // Deserialize to DTO to avoid Hibernate issues
                    RPGClassDTO remoteClassDTO = objectMapper.readValue(diff.getRemoteValue(), RPGClassDTO.class);

                    // Skip classes with null or empty names
                    if (remoteClassDTO.getName() == null || remoteClassDTO.getName().trim().isEmpty()) {
                        log.warn("Skipping class with null/empty name");
                        migration.setClassesSkipped(migration.getClassesSkipped() + 1);
                        continue;
                    }

                    if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE) {
                        // New class - convert DTO to entity without IDs
                        RPGClass remoteClass = remoteClassDTO.mapToEntity(false);
                        rpgClassRepository.save(remoteClass);
                        migration.setClassesAdded(migration.getClassesAdded() + 1);
                    } else {
                        // Existing class - find the local one and update it
                        Optional<RPGClass> localClassOpt = rpgClassRepository.findFirstByName(diff.getEntityName());
                        if (localClassOpt.isPresent()) {
                            RPGClass remoteClass = remoteClassDTO.mapToEntity(false);
                            remoteClass.setId(localClassOpt.get().getId());
                            rpgClassRepository.save(remoteClass);
                            migration.setClassesUpdated(migration.getClassesUpdated() + 1);
                        } else {
                            migration.setClassesSkipped(migration.getClassesSkipped() + 1);
                        }
                    }
                } else {
                    migration.setClassesSkipped(migration.getClassesSkipped() + 1);
                }
            } catch (Exception e) {
                log.error("Failed to migrate class: " + diff.getEntityName(), e);
                migration.setClassesSkipped(migration.getClassesSkipped() + 1);
            }
        }
    }

    private void migrateRaces(List<RemoteDiffResult.EntityDiff> diffs, DataMigration migration, boolean overwriteExisting) {
        for (RemoteDiffResult.EntityDiff diff : diffs) {
            try {
                if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE ||
                    (diff.getDiffType() == RemoteDiffResult.DiffType.DIFFERENT && overwriteExisting)) {

                    // Deserialize to DTO to avoid Hibernate issues
                    RaceDTO remoteRaceDTO = objectMapper.readValue(diff.getRemoteValue(), RaceDTO.class);

                    // Skip races with null or empty names
                    if (remoteRaceDTO.getName() == null || remoteRaceDTO.getName().trim().isEmpty()) {
                        log.warn("Skipping race with null/empty name");
                        migration.setRacesSkipped(migration.getRacesSkipped() + 1);
                        continue;
                    }

                    if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE) {
                        // New race - convert DTO to entity without IDs
                        Race remoteRace = remoteRaceDTO.mapToEntity(false);
                        raceRepository.save(remoteRace);
                        migration.setRacesAdded(migration.getRacesAdded() + 1);
                    } else {
                        // Existing race - find the local one and update it
                        Optional<Race> localRaceOpt = raceRepository.findFirstByName(diff.getEntityName());
                        if (localRaceOpt.isPresent()) {
                            Race remoteRace = remoteRaceDTO.mapToEntity(false);
                            remoteRace.setId(localRaceOpt.get().getId());
                            raceRepository.save(remoteRace);
                            migration.setRacesUpdated(migration.getRacesUpdated() + 1);
                        } else {
                            migration.setRacesSkipped(migration.getRacesSkipped() + 1);
                        }
                    }
                } else {
                    migration.setRacesSkipped(migration.getRacesSkipped() + 1);
                }
            } catch (Exception e) {
                log.error("Failed to migrate race: " + diff.getEntityName(), e);
                migration.setRacesSkipped(migration.getRacesSkipped() + 1);
            }
        }
    }

    private void migrateItems(List<RemoteDiffResult.EntityDiff> diffs, DataMigration migration, boolean overwriteExisting) {
        for (RemoteDiffResult.EntityDiff diff : diffs) {
            try {
                if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE ||
                    (diff.getDiffType() == RemoteDiffResult.DiffType.DIFFERENT && overwriteExisting)) {

                    // Deserialize to DTO to avoid Hibernate issues
                    ItemDTO remoteItemDTO = objectMapper.readValue(diff.getRemoteValue(), ItemDTO.class);

                    // Skip items with null or empty names
                    if (remoteItemDTO.getName() == null || remoteItemDTO.getName().trim().isEmpty()) {
                        log.warn("Skipping item with null/empty name");
                        migration.setItemsSkipped(migration.getItemsSkipped() + 1);
                        continue;
                    }

                    if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE) {
                        // New item - convert DTO to entity without IDs
                        Item remoteItem = remoteItemDTO.mapToEntity(false);
                        // Resolve cross-references to races and classes
                        resolveBonusReferences(remoteItem, remoteItemDTO);
                        // Ensure proper cascade by calling updateReferences
                        remoteItem.updateReferences();
                        itemRepository.save(remoteItem);
                        migration.setItemsAdded(migration.getItemsAdded() + 1);
                    } else {
                        // Existing item - find the local one by name AND dtype to handle duplicate names
                        String dtype = remoteItemDTO.getDtype();
                        Optional<Item> localItemOpt = itemRepository.findByNameAndDtype(diff.getEntityName(), dtype);
                        if (localItemOpt.isPresent()) {
                            // Convert DTO to entity preserving local ID
                            Item remoteItem = remoteItemDTO.mapToEntity(false);
                            remoteItem.setId(localItemOpt.get().getId());
                            // Clear inventoryItems to avoid orphan removal error
                            // inventoryItems is local data (character inventories) and shouldn't be migrated
                            remoteItem.setInventoryItems(new HashSet<>());
                            // Resolve cross-references to races and classes
                            resolveBonusReferences(remoteItem, remoteItemDTO);
                            // Ensure proper cascade by calling updateReferences
                            remoteItem.updateReferences();
                            itemRepository.save(remoteItem);
                            migration.setItemsUpdated(migration.getItemsUpdated() + 1);
                        } else {
                            migration.setItemsSkipped(migration.getItemsSkipped() + 1);
                        }
                    }
                } else {
                    migration.setItemsSkipped(migration.getItemsSkipped() + 1);
                }
            } catch (Exception e) {
                log.error("Failed to migrate item: " + diff.getEntityName(), e);
                migration.setItemsSkipped(migration.getItemsSkipped() + 1);
            }
        }
    }

    /**
     * Resolves race and rpgClass references in item bonuses by looking them up from the local database.
     * This is necessary because UnifiedBonusDTO.mapToEntity() sets these to null to avoid stub entity issues.
     *
     * NOTE: This method intentionally does NOT resolve these references because it causes Hibernate
     * to try to persist detached entities. Instead, bonuses will have null race/rpgClass references.
     * If these references are needed, they should be resolved at query time or through a separate process.
     */
    private void resolveBonusReferences(Item item, ItemDTO itemDTO) {
        // Do nothing - leave race and rpgClass as null in bonuses
        // This avoids Hibernate trying to persist detached entities
    }

    private void migrateCharacters(List<RemoteDiffResult.EntityDiff> diffs, DataMigration migration, boolean overwriteExisting, boolean importDuplicatesAsNew, Long targetGameId) {
        // Get the target game - either specified by ID, or use default
        Game targetGame;
        if (targetGameId != null) {
            targetGame = gameRepository.findById(targetGameId).orElse(null);
            if (targetGame != null) {
                log.info("Using specified target game: {} (ID: {})", targetGame.getName(), targetGameId);
            } else {
                log.warn("Target game ID {} not found, falling back to default game", targetGameId);
                targetGame = getOrCreateDefaultGame();
            }
        } else {
            targetGame = getOrCreateDefaultGame();
            log.info("No target game specified, using default game: {}", targetGame != null ? targetGame.getName() : "null");
        }

        for (RemoteDiffResult.EntityDiff diff : diffs) {
            try {
                // Import if: new character, OR (different AND overwrite), OR (different AND importAsNew)
                boolean shouldImport = diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE ||
                    (diff.getDiffType() == RemoteDiffResult.DiffType.DIFFERENT && (overwriteExisting || importDuplicatesAsNew));

                if (shouldImport) {
                    // Deserialize to DTO first, then convert to entity
                    RPGCharacterDTO remoteCharacterDTO = objectMapper.readValue(diff.getRemoteValue(), RPGCharacterDTO.class);

                    if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE) {
                        // New character - convert without IDs so JPA creates new entities
                        RPGCharacter remoteCharacter = remoteCharacterDTO.mapToEntity(false);
                        // Set the target game so the character shows up in queries
                        remoteCharacter.setGame(targetGame);
                        // Resolve reference entities (Feat, RPGClass, Race, Spell, Buff) by looking them up by name
                        resolveCharacterReferences(remoteCharacter, remoteCharacterDTO);
                        remoteCharacter.repairRelationships();
                        characterRepository.save(remoteCharacter);
                        migration.setCharactersAdded(migration.getCharactersAdded() + 1);
                    } else if (diff.getDiffType() == RemoteDiffResult.DiffType.DIFFERENT && importDuplicatesAsNew) {
                        // Import as NEW character with modified name (don't overwrite existing)
                        RPGCharacter remoteCharacter = remoteCharacterDTO.mapToEntity(false);
                        // Add suffix to distinguish from existing character
                        String originalName = remoteCharacter.getName();
                        remoteCharacter.setName(originalName + " (Imported)");
                        // Set the target game so the character shows up in queries
                        remoteCharacter.setGame(targetGame);
                        // Resolve reference entities (Feat, RPGClass, Race, Spell, Buff) by looking them up by name
                        resolveCharacterReferences(remoteCharacter, remoteCharacterDTO);
                        remoteCharacter.repairRelationships();
                        characterRepository.save(remoteCharacter);
                        log.info("Imported duplicate character '{}' as new character '{}'", originalName, remoteCharacter.getName());
                        migration.setCharactersAdded(migration.getCharactersAdded() + 1);
                    } else {
                        // Existing character - find the local one and update it (overwriteExisting mode)
                        RPGCharacter localCharacter = characterRepository.findByName(diff.getEntityName());
                        if (localCharacter != null) {
                            RPGCharacter remoteCharacter = remoteCharacterDTO.mapToEntity(false);
                            remoteCharacter.setId(localCharacter.getId());
                            // Preserve the existing game assignment, or use target game if none
                            remoteCharacter.setGame(localCharacter.getGame() != null ? localCharacter.getGame() : targetGame);
                            // Resolve reference entities (Feat, RPGClass, Race, Spell, Buff) by looking them up by name
                            resolveCharacterReferences(remoteCharacter, remoteCharacterDTO);
                            remoteCharacter.repairRelationships();
                            characterRepository.save(remoteCharacter);
                            migration.setCharactersUpdated(migration.getCharactersUpdated() + 1);
                        } else {
                            migration.setCharactersSkipped(migration.getCharactersSkipped() + 1);
                        }
                    }
                } else {
                    migration.setCharactersSkipped(migration.getCharactersSkipped() + 1);
                }
            } catch (Exception e) {
                log.error("Failed to migrate character: " + diff.getEntityName(), e);
                migration.setCharactersSkipped(migration.getCharactersSkipped() + 1);
            }
        }
    }

    /**
     * Gets the default game, or creates one if none exists.
     * Returns the first game by most recent play date, or creates a "Default Game" if no games exist.
     */
    private Game getOrCreateDefaultGame() {
        List<Game> games = gameRepository.findAllByOrderByLastPlayedAtDesc();
        if (!games.isEmpty()) {
            return games.get(0);
        }

        // Create a default game if none exists
        Game defaultGame = Game.builder()
                .name("Default Game")
                .gameSystem("Pathfinder 1e")
                .build();
        return gameRepository.save(defaultGame);
    }

    /**
     * Prepares a character for migration by resetting IDs appropriately.
     * For new characters, all IDs are set to null.
     * For updates, the character ID is preserved but related entity IDs are cleared.
     */
    private void prepareCharacterForMigration(RPGCharacter character, Long localId) {
        character.setId(localId);

        // Clear stat block - let JPA recreate it
        if (character.getStatBlock() != null) {
            resetEntityId(character.getStatBlock());
            character.getStatBlock().setCharacter(character);

            // Clear ability IDs
            if (character.getStatBlock().getAbilities() != null) {
                character.getStatBlock().getAbilities().forEach(ability -> {
                    resetEntityId(ability);
                    ability.setStatBlock(character.getStatBlock());
                });
            }
        }

        // Clear inventory - use reflection for primitive long ID
        if (character.getInventory() != null) {
            resetEntityId(character.getInventory());
            character.getInventory().setCharacter(character);
        }

        // Clear character class IDs
        if (character.getCharacterClasses() != null) {
            character.getCharacterClasses().forEach(charClass -> {
                resetEntityId(charClass);
                charClass.setCharacter(character);
            });
        }

        // Clear character skill IDs
        if (character.getCharacterSkills() != null) {
            character.getCharacterSkills().forEach(skill -> {
                resetEntityId(skill);
                skill.setCharacter(character);
            });
        }

        // Clear character feat IDs
        if (character.getCharacterFeats() != null) {
            character.getCharacterFeats().forEach(feat -> {
                resetEntityId(feat);
                feat.setCharacter(character);
            });
        }

        // Clear prepared spells
        if (character.getPreparedSpells() != null) {
            character.getPreparedSpells().forEach(spell -> {
                resetEntityId(spell);
                spell.setCharacter(character);
            });
        }

        // Clear character buffs
        if (character.getCharacterBuffs() != null) {
            character.getCharacterBuffs().forEach(charBuff -> {
                resetEntityId(charBuff);
                charBuff.setCharacter(character);
            });
        }

        // Clear spellbooks and their spells per day
        if (character.getSpellBooks() != null) {
            character.getSpellBooks().forEach(spellbook -> {
                resetEntityId(spellbook);
                spellbook.setOwner(character);

                // Clear spells per day within the spellbook
                if (spellbook.getSpellsPerDay() != null) {
                    spellbook.getSpellsPerDay().forEach(spellPerDay -> {
                        resetEntityId(spellPerDay);
                        spellPerDay.setSpellBook(spellbook);
                    });
                }
            });
        }

        // Clear spell slot usages
        if (character.getSpellSlotUsages() != null) {
            character.getSpellSlotUsages().forEach(usage -> {
                resetEntityId(usage);
                usage.setCharacter(character);
            });
        }

        // Clear character spells (known spells)
        if (character.getCharacterSpells() != null) {
            character.getCharacterSpells().forEach(charSpell -> {
                resetEntityId(charSpell);
                charSpell.setCharacter(character);
            });
        }

        // Clear default settings
        if (character.getDefaultSettings() != null) {
            character.getDefaultSettings().forEach(setting -> {
                resetEntityId(setting);
                setting.setCharacter(character);
            });
        }

        // Clear rules snapshot - just reset ID, no back-reference to character
        if (character.getRulesSnapshot() != null) {
            resetEntityId(character.getRulesSnapshot());
        }

        // Note: Race, Campaign and other ManyToOne relationships should already exist in local DB
        // We keep those references as-is

        // Note: ResourcePoolUsage is NOT a collection on RPGCharacter - it's accessed via repository
        // These are migrated via the character JSON if the DTO includes them, but since
        // ResourcePool templates must exist locally first, migration may fail if pools don't match
    }

    /**
     * Resets the ID field of an entity to 0 using reflection.
     * This works for both primitive long and Long object IDs.
     */
    private void resetEntityId(Object entity) {
        try {
            Field idField = entity.getClass().getDeclaredField("id");
            idField.setAccessible(true);
            // For primitive long, set to 0 (JPA treats 0 as "not set")
            // For Long object, we could set to null, but 0 works for both
            if (idField.getType() == long.class) {
                idField.setLong(entity, 0L);
            } else if (idField.getType() == Long.class) {
                idField.set(entity, null);
            }
        } catch (Exception e) {
            log.warn("Could not reset ID for entity: " + entity.getClass().getSimpleName(), e);
        }
    }

    /**
     * Resolves reference entities (Feat, RPGClass, Race, Spell, Buff) by looking them up
     * in the local database by name. This is necessary because these are shared entities
     * that already exist - we can't create new ones during character migration.
     *
     * NOTE: This method extracts names FIRST, then does lookups to avoid Hibernate auto-flush
     * issues that occur when querying while there are pending transient entities.
     */
    private void resolveCharacterReferences(RPGCharacter character, RPGCharacterDTO dto) {
        // Resolve Race by name - get name from DTO to avoid touching entity
        if (dto.getRace() != null && dto.getRace().getName() != null) {
            raceRepository.findFirstByName(dto.getRace().getName())
                    .ifPresent(character::setRace);
        }

        // Resolve Feats by name in CharacterFeats
        if (dto.getCharacterFeats() != null && character.getCharacterFeats() != null) {
            // Build a map of feat names to local Feats
            var featNames = dto.getCharacterFeats().stream()
                    .filter(cf -> cf.getFeat() != null && cf.getFeat().getName() != null)
                    .map(cf -> cf.getFeat().getName())
                    .distinct()
                    .collect(Collectors.toList());

            var localFeats = new HashMap<String, ai.elthoria.models.Feat>();
            for (String name : featNames) {
                featRepository.findFirstByName(name).ifPresent(f -> localFeats.put(name, f));
            }

            // Now set the resolved feats on the character's CharacterFeats
            for (var charFeat : character.getCharacterFeats()) {
                if (charFeat.getFeat() != null && charFeat.getFeat().getName() != null) {
                    var localFeat = localFeats.get(charFeat.getFeat().getName());
                    if (localFeat != null) {
                        charFeat.setFeat(localFeat);
                    }
                }
            }
            // Remove any CharacterFeats where we couldn't resolve the Feat
            character.getCharacterFeats().removeIf(cf -> cf.getFeat() == null || cf.getFeat().getId() == 0);
        }

        // Resolve RPGClass by name in CharacterClasses
        if (dto.getCharacterClasses() != null && character.getCharacterClasses() != null) {
            var classNames = dto.getCharacterClasses().stream()
                    .filter(cc -> cc.getRpgClass() != null && cc.getRpgClass().getName() != null)
                    .map(cc -> cc.getRpgClass().getName())
                    .distinct()
                    .collect(Collectors.toList());

            var localClasses = new HashMap<String, ai.elthoria.models.RPGClass>();
            for (String name : classNames) {
                rpgClassRepository.findFirstByName(name).ifPresent(c -> localClasses.put(name, c));
            }

            for (var charClass : character.getCharacterClasses()) {
                if (charClass.getRpgClass() != null && charClass.getRpgClass().getName() != null) {
                    var localClass = localClasses.get(charClass.getRpgClass().getName());
                    if (localClass != null) {
                        charClass.setRpgClass(localClass);
                    }
                }
            }
            character.getCharacterClasses().removeIf(cc -> cc.getRpgClass() == null || cc.getRpgClass().getId() == 0);
        }

        // Resolve Spells by name in CharacterSpells
        if (dto.getCharacterSpells() != null && character.getCharacterSpells() != null) {
            var spellNames = dto.getCharacterSpells().stream()
                    .filter(cs -> cs.getSpell() != null && cs.getSpell().getName() != null)
                    .map(cs -> cs.getSpell().getName())
                    .distinct()
                    .collect(Collectors.toList());

            var localSpells = new HashMap<String, ai.elthoria.models.Spell>();
            for (String name : spellNames) {
                spellRepository.findFirstByName(name).ifPresent(s -> localSpells.put(name, s));
            }

            for (var charSpell : character.getCharacterSpells()) {
                if (charSpell.getSpell() != null && charSpell.getSpell().getName() != null) {
                    var localSpell = localSpells.get(charSpell.getSpell().getName());
                    // Always set the spell - either to resolved local spell or null if not found
                    charSpell.setSpell(localSpell);
                } else {
                    // Spell has no name, can't resolve - set to null for removal
                    charSpell.setSpell(null);
                }
            }
            // Remove any CharacterSpells where spell couldn't be resolved
            character.getCharacterSpells().removeIf(cs -> cs.getSpell() == null);
        }

        // Resolve Spells in PreparedSpells
        if (character.getPreparedSpells() != null) {
            var preparedSpellNames = character.getPreparedSpells().stream()
                    .filter(ps -> ps.getSpell() != null && ps.getSpell().getName() != null)
                    .map(ps -> ps.getSpell().getName())
                    .distinct()
                    .collect(Collectors.toList());

            var localPreparedSpells = new HashMap<String, ai.elthoria.models.Spell>();
            for (String name : preparedSpellNames) {
                spellRepository.findFirstByName(name).ifPresent(s -> localPreparedSpells.put(name, s));
            }

            for (var prepSpell : character.getPreparedSpells()) {
                if (prepSpell.getSpell() != null && prepSpell.getSpell().getName() != null) {
                    var localSpell = localPreparedSpells.get(prepSpell.getSpell().getName());
                    // Always set - either to resolved spell or null
                    prepSpell.setSpell(localSpell);
                } else {
                    prepSpell.setSpell(null);
                }
            }
            // Remove PreparedSpells where spell couldn't be resolved
            character.getPreparedSpells().removeIf(ps -> ps.getSpell() == null);
        }

        // Resolve Spells in SpellBooks (owned directly by character)
        if (character.getSpellBooks() != null) {
            for (var spellBook : character.getSpellBooks()) {
                resolveSpellsInSpellBook(spellBook);
            }
        }

        // Resolve Spells in CharacterClass SpellBooks (each class can have its own spellbook)
        if (character.getCharacterClasses() != null) {
            for (var charClass : character.getCharacterClasses()) {
                if (charClass.getSpellBook() != null) {
                    resolveSpellsInSpellBook(charClass.getSpellBook());
                }
            }
        }

        // Resolve Buffs by name in CharacterBuffs
        if (dto.getCharacterBuffs() != null && character.getCharacterBuffs() != null) {
            var buffNames = dto.getCharacterBuffs().stream()
                    .filter(cb -> cb.getBuff() != null && cb.getBuff().getName() != null)
                    .map(cb -> cb.getBuff().getName())
                    .distinct()
                    .collect(Collectors.toList());

            var localBuffs = new HashMap<String, ai.elthoria.models.Buff>();
            for (String name : buffNames) {
                buffRepository.findFirstByName(name).ifPresent(b -> localBuffs.put(name, b));
            }

            for (var charBuff : character.getCharacterBuffs()) {
                if (charBuff.getBuff() != null && charBuff.getBuff().getName() != null) {
                    var localBuff = localBuffs.get(charBuff.getBuff().getName());
                    if (localBuff != null) {
                        charBuff.setBuff(localBuff);
                    }
                }
            }
            character.getCharacterBuffs().removeIf(cb -> cb.getBuff() == null || cb.getBuff().getId() == 0);
        }
    }

    /**
     * Resolves transient Spell references in a SpellBook by looking up local spells by name.
     * Spells that cannot be found locally are removed from the spellbook.
     */
    private void resolveSpellsInSpellBook(SpellBook spellBook) {
        if (spellBook == null || spellBook.getSpells() == null || spellBook.getSpells().isEmpty()) {
            return;
        }

        var resolvedSpells = new LinkedHashSet<Spell>();
        for (var spell : spellBook.getSpells()) {
            if (spell != null && spell.getName() != null) {
                spellRepository.findFirstByName(spell.getName())
                        .ifPresent(resolvedSpells::add);
            }
        }
        // Replace all spells with resolved ones (removing any that couldn't be resolved)
        spellBook.getSpells().clear();
        spellBook.getSpells().addAll(resolvedSpells);
    }

    private void migrateCampaigns(List<RemoteDiffResult.EntityDiff> diffs, DataMigration migration, boolean overwriteExisting) {
        // Campaign entity has been removed; treat all campaign diffs as skipped to keep legacy counters consistent.
        int skipped = diffs == null ? 0 : diffs.size();
        migration.setCampaignsSkipped(migration.getCampaignsSkipped() + skipped);
    }

    private void migrateClassFeatures(List<RemoteDiffResult.EntityDiff> diffs, DataMigration migration, boolean overwriteExisting) {
        for (RemoteDiffResult.EntityDiff diff : diffs) {
            try {
                if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE ||
                    (diff.getDiffType() == RemoteDiffResult.DiffType.DIFFERENT && overwriteExisting)) {

                    // Deserialize to DTO to avoid Hibernate issues
                    ClassFeatureDTO remoteClassFeatureDTO = objectMapper.readValue(diff.getRemoteValue(), ClassFeatureDTO.class);

                    if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE) {
                        // New class feature - convert DTO to entity without IDs
                        ClassFeature remoteClassFeature = remoteClassFeatureDTO.mapToEntity(false);
                        classFeatureRepository.save(remoteClassFeature);
                        migration.setClassFeaturesAdded(migration.getClassFeaturesAdded() + 1);
                    } else {
                        // Existing class feature - find the local one and update it
                        Optional<ClassFeature> localClassFeatureOpt = classFeatureRepository.findFirstByName(diff.getEntityName());
                        if (localClassFeatureOpt.isPresent()) {
                            ClassFeature remoteClassFeature = remoteClassFeatureDTO.mapToEntity(false);
                            remoteClassFeature.setId(localClassFeatureOpt.get().getId());
                            classFeatureRepository.save(remoteClassFeature);
                            migration.setClassFeaturesUpdated(migration.getClassFeaturesUpdated() + 1);
                        } else {
                            migration.setClassFeaturesSkipped(migration.getClassFeaturesSkipped() + 1);
                        }
                    }
                } else {
                    migration.setClassFeaturesSkipped(migration.getClassFeaturesSkipped() + 1);
                }
            } catch (Exception e) {
                log.error("Failed to migrate class feature: " + diff.getEntityName(), e);
                migration.setClassFeaturesSkipped(migration.getClassFeaturesSkipped() + 1);
            }
        }
    }

    private void migrateBuffs(List<RemoteDiffResult.EntityDiff> diffs, DataMigration migration, boolean overwriteExisting) {
        for (RemoteDiffResult.EntityDiff diff : diffs) {
            try {
                if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE ||
                    (diff.getDiffType() == RemoteDiffResult.DiffType.DIFFERENT && overwriteExisting)) {

                    // Deserialize to DTO to avoid Hibernate issues
                    BuffDTO remoteBuffDTO = objectMapper.readValue(diff.getRemoteValue(), BuffDTO.class);

                    if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE) {
                        // New buff - convert DTO to entity without IDs
                        Buff remoteBuff = remoteBuffDTO.mapToEntity(false);
                        buffRepository.save(remoteBuff);
                        migration.setBuffsAdded(migration.getBuffsAdded() + 1);
                    } else {
                        // Existing buff - find the local one and update it
                        Optional<Buff> localBuffOpt = buffRepository.findFirstByName(diff.getEntityName());
                        if (localBuffOpt.isPresent()) {
                            Buff remoteBuff = remoteBuffDTO.mapToEntity(false);
                            remoteBuff.setId(localBuffOpt.get().getId());
                            buffRepository.save(remoteBuff);
                            migration.setBuffsUpdated(migration.getBuffsUpdated() + 1);
                        } else {
                            migration.setBuffsSkipped(migration.getBuffsSkipped() + 1);
                        }
                    }
                } else {
                    migration.setBuffsSkipped(migration.getBuffsSkipped() + 1);
                }
            } catch (Exception e) {
                log.error("Failed to migrate buff: " + diff.getEntityName(), e);
                migration.setBuffsSkipped(migration.getBuffsSkipped() + 1);
            }
        }
    }

    private void migrateResourcePools(List<RemoteDiffResult.EntityDiff> diffs, DataMigration migration, boolean overwriteExisting) {
        for (RemoteDiffResult.EntityDiff diff : diffs) {
            try {
                if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE ||
                    (diff.getDiffType() == RemoteDiffResult.DiffType.DIFFERENT && overwriteExisting)) {

                    ResourcePool remoteResourcePool = objectMapper.readValue(diff.getRemoteValue(), ResourcePool.class);

                    if (diff.getDiffType() == RemoteDiffResult.DiffType.ONLY_REMOTE) {
                        // New resource pool - reset ID and save
                        remoteResourcePool.setId(0L);
                        resourcePoolRepository.save(remoteResourcePool);
                        migration.setResourcePoolsAdded(migration.getResourcePoolsAdded() + 1);
                    } else {
                        // Existing resource pool - find the local one and update it
                        Optional<ResourcePool> localPoolOpt = resourcePoolRepository.findFirstByName(diff.getEntityName());
                        if (localPoolOpt.isPresent()) {
                            remoteResourcePool.setId(localPoolOpt.get().getId());
                            resourcePoolRepository.save(remoteResourcePool);
                            migration.setResourcePoolsUpdated(migration.getResourcePoolsUpdated() + 1);
                        } else {
                            migration.setResourcePoolsSkipped(migration.getResourcePoolsSkipped() + 1);
                        }
                    }
                } else {
                    migration.setResourcePoolsSkipped(migration.getResourcePoolsSkipped() + 1);
                }
            } catch (Exception e) {
                log.error("Failed to migrate resource pool: " + diff.getEntityName(), e);
                migration.setResourcePoolsSkipped(migration.getResourcePoolsSkipped() + 1);
            }
        }
    }

    public List<DataMigration> getMigrationHistory() {
        return dataMigrationRepository.findTop10ByOrderByStartedAtDesc();
    }

    public DataMigration getMigration(Long id) {
        return dataMigrationRepository.findById(id).orElse(null);
    }
}
