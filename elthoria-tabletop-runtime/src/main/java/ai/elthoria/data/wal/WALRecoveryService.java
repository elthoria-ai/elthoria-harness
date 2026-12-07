package ai.elthoria.data.wal;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.ReplicationMode;
import org.hibernate.Session;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.support.Repositories;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.PostConstruct;
import javax.persistence.Column;
import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.PersistenceContext;
import javax.persistence.Table;
import java.io.*;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.nio.file.*;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.zip.GZIPInputStream;

/**
 * Service for recovering database from Write-Ahead Log files and supporting undo operations.
 *
 * This service can:
 * - Replay WAL entries to reconstruct the database state
 * - Verify WAL integrity
 * - Undo recent operations using stored previous state
 * - Export WAL to human-readable format
 */
@Slf4j
@Service
public class WALRecoveryService {

    private static final String WAL_DIR = "./data/wal";

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private WriteAheadLogService walService;

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private final ObjectMapper objectMapper;

    // Cache of recent entries for quick undo (last 100 entries)
    private final LinkedList<WALEntry> undoCache = new LinkedList<>();
    private static final int UNDO_CACHE_SIZE = 100;

    // Lazily-initialized repository map: entity class name -> repository
    private volatile Map<String, CrudRepository<Object, Long>> repoMap;
    private volatile Repositories springRepos;

    public WALRecoveryService() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    /**
     * Initialize repository mappings eagerly after Spring context is ready.
     * Maps entity class simple names to their repository beans.
     */
    @PostConstruct
    @SuppressWarnings("unchecked")
    public void initRepositoryMap() {
        repoMap = new HashMap<>();
        try {
            springRepos = new Repositories(applicationContext);
        } catch (Exception e) {
            log.warn("Could not initialize Repositories helper: {}", e.getMessage());
        }

        // Strategy 1: Use Spring Data Repositories helper
        if (springRepos != null) {
            try {
                // Iterate over all managed entity classes
                for (Class<?> domainClass : springRepos) {
                    try {
                        Optional<Object> repoOpt = springRepos.getRepositoryFor(domainClass);
                        if (repoOpt.isPresent() && repoOpt.get() instanceof CrudRepository) {
                            String simpleName = domainClass.getSimpleName();
                            repoMap.put(simpleName, (CrudRepository<Object, Long>) repoOpt.get());
                            log.debug("Mapped repository for entity: {}", simpleName);
                        }
                    } catch (Exception e) {
                        log.debug("Failed to map repository for {}: {}", domainClass.getSimpleName(), e.getMessage());
                    }
                }
            } catch (Exception e) {
                log.warn("Error iterating Repositories: {}", e.getMessage());
            }
        }

        // Strategy 2: Fallback — scan all CrudRepository beans and extract entity type from generics
        Map<String, CrudRepository> allRepos = applicationContext.getBeansOfType(CrudRepository.class);
        for (Map.Entry<String, CrudRepository> entry : allRepos.entrySet()) {
            try {
                Class<?> entityClass = extractEntityClass(entry.getValue());
                if (entityClass != null) {
                    String simpleName = entityClass.getSimpleName();
                    if (!repoMap.containsKey(simpleName)) {
                        repoMap.put(simpleName, (CrudRepository<Object, Long>) entry.getValue());
                        log.debug("Mapped repository for entity (fallback): {} -> {}", simpleName, entry.getKey());
                    }
                }
            } catch (Exception e) {
                log.debug("Failed to extract entity class from repo bean {}: {}", entry.getKey(), e.getMessage());
            }
        }

        log.info("WAL Recovery initialized with {} entity->repository mappings: {}",
                repoMap.size(), repoMap.keySet());
    }

    /**
     * Extract the entity class from a repository bean by inspecting its generic type parameters.
     */
    private Class<?> extractEntityClass(Object repo) {
        for (Class<?> iface : repo.getClass().getInterfaces()) {
            for (Type genericIface : repo.getClass().getGenericInterfaces()) {
                if (genericIface instanceof ParameterizedType) {
                    ParameterizedType pt = (ParameterizedType) genericIface;
                    Type[] typeArgs = pt.getActualTypeArguments();
                    if (typeArgs.length > 0 && typeArgs[0] instanceof Class) {
                        return (Class<?>) typeArgs[0];
                    }
                }
            }
        }

        // Also check superclass generic interfaces (Spring proxies)
        Class<?> clazz = repo.getClass();
        while (clazz != null && clazz != Object.class) {
            for (Type genericIface : clazz.getGenericInterfaces()) {
                if (genericIface instanceof ParameterizedType) {
                    ParameterizedType pt = (ParameterizedType) genericIface;
                    if (CrudRepository.class.isAssignableFrom((Class<?>) pt.getRawType())) {
                        Type[] typeArgs = pt.getActualTypeArguments();
                        if (typeArgs.length > 0 && typeArgs[0] instanceof Class) {
                            return (Class<?>) typeArgs[0];
                        }
                    }
                }
            }
            clazz = clazz.getSuperclass();
        }

        return null;
    }

    /**
     * Verify integrity of all WAL files
     */
    public WALVerificationResult verifyWalIntegrity() {
        log.info("Starting WAL integrity verification");

        int totalEntries = 0;
        int corruptedEntries = 0;
        List<String> errors = new ArrayList<>();

        try {
            List<Path> walFiles = getWalFiles();

            for (Path walFile : walFiles) {
                try (BufferedReader reader = openWalFile(walFile)) {
                    String line;
                    int lineNumber = 0;

                    while ((line = reader.readLine()) != null) {
                        lineNumber++;
                        totalEntries++;

                        try {
                            WALEntry entry = objectMapper.readValue(line, WALEntry.class);

                            if (!entry.verifyChecksum()) {
                                corruptedEntries++;
                                String error = String.format("%s:%d - Checksum mismatch for sequence %d",
                                        walFile.getFileName(), lineNumber, entry.getSequenceNumber());
                                errors.add(error);
                                log.warn(error);
                            }

                        } catch (Exception e) {
                            corruptedEntries++;
                            String error = String.format("%s:%d - Failed to parse: %s",
                                    walFile.getFileName(), lineNumber, e.getMessage());
                            errors.add(error);
                            log.warn(error);
                        }
                    }

                } catch (Exception e) {
                    String error = String.format("Failed to read WAL file %s: %s",
                            walFile.getFileName(), e.getMessage());
                    errors.add(error);
                    log.error(error, e);
                }
            }

        } catch (Exception e) {
            log.error("Error verifying WAL integrity", e);
            errors.add("Fatal error: " + e.getMessage());
        }

        log.info("WAL integrity verification complete: total={}, corrupted={}", totalEntries, corruptedEntries);

        return new WALVerificationResult(totalEntries, corruptedEntries, errors);
    }

    /**
     * Replay WAL to reconstruct database using two-phase approach:
     *
     * Phase 1: Scan all WAL files, deduplicate — keep only the LATEST entry per (entityType, entityId).
     *          This collapses hundreds of thousands of entries down to unique entity states.
     *
     * Phase 2: Group by entity type, replay in dependency order (parents before children).
     *          Uses Session.replicate(OVERWRITE) to preserve original IDs.
     *          Each batch runs in its own transaction so failures don't roll back everything.
     *
     * WARNING: With dryRun=false, this will modify the database!
     */
    public WALReplayResult replayWal(boolean dryRun) {
        log.warn("Starting WAL replay: dryRun={}", dryRun);

        int totalEntries = 0;
        int failedReplays = 0;
        List<String> errors = new ArrayList<>();

        // ── Phase 1: Scan & Deduplicate ──────────────────────────────────────
        // Key = "entityType:entityId", Value = latest WALEntry
        Map<String, WALEntry> latestState = new LinkedHashMap<>();
        Set<String> deletedEntities = new HashSet<>();

        try {
            List<Path> walFiles = getWalFiles();
            log.info("Phase 1: Scanning {} WAL files for deduplication", walFiles.size());

            for (Path walFile : walFiles) {
                try (BufferedReader reader = openWalFile(walFile)) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        totalEntries++;
                        try {
                            WALEntry entry = objectMapper.readValue(line, WALEntry.class);

                            if (!entry.verifyChecksum()) {
                                failedReplays++;
                                continue;
                            }
                            if (entry.getOperationType() == WALOperationType.CHECKPOINT ||
                                entry.getOperationType() == WALOperationType.ROTATION_MARKER) {
                                continue;
                            }

                            String entityType = normalizeEntityType(entry.getEntityType());
                            Long entityId = entry.getEntityId();
                            if (entityType == null || entityId == null) continue;

                            String key = entityType + ":" + entityId;

                            if (entry.getOperationType() == WALOperationType.DELETE) {
                                deletedEntities.add(key);
                                latestState.remove(key);
                            } else {
                                deletedEntities.remove(key);
                                latestState.put(key, entry);
                            }

                        } catch (Exception e) {
                            failedReplays++;
                            if (errors.size() < 100) {
                                errors.add("Parse error: " + truncate(e.getMessage(), 200));
                            }
                        }

                        if (totalEntries % 100000 == 0) {
                            log.info("Phase 1: Scanned {} entries, {} unique entities so far",
                                    totalEntries, latestState.size());
                        }
                    }
                } catch (Exception e) {
                    errors.add("Failed to read WAL file " + walFile.getFileName() + ": " + e.getMessage());
                    log.error("Failed to read WAL file {}: {}", walFile.getFileName(), e.getMessage());
                }
            }

        } catch (Exception e) {
            log.error("Fatal error during WAL scan", e);
            errors.add("Fatal error: " + e.getMessage());
            return new WALReplayResult(totalEntries, 0, failedReplays, errors, dryRun);
        }

        log.info("Phase 1 complete: {} total entries -> {} unique entities ({} deleted)",
                totalEntries, latestState.size(), deletedEntities.size());

        if (dryRun) {
            Map<String, Integer> typeCounts = new HashMap<>();
            for (WALEntry entry : latestState.values()) {
                typeCounts.merge(normalizeEntityType(entry.getEntityType()), 1, Integer::sum);
            }
            log.info("Dry run — entities by type: {}", typeCounts);
            return new WALReplayResult(totalEntries, latestState.size(), failedReplays, errors, true);
        }

        // ── Phase 2: Group by type, replay in dependency order ───────────────
        TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);
        txTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        // Disable FK constraints during replay — we handle ordering, but some cross-references
        // may still be unresolvable (e.g., circular references). Re-enable after replay.
        try {
            txTemplate.executeWithoutResult(status -> {
                entityManager.createNativeQuery("SET REFERENTIAL_INTEGRITY FALSE").executeUpdate();
            });
            log.info("Disabled referential integrity for replay");
        } catch (Exception e) {
            log.warn("Could not disable referential integrity: {}", e.getMessage());
        }

        // Group entries by normalized entity type
        Map<String, List<WALEntry>> byType = new LinkedHashMap<>();
        for (WALEntry entry : latestState.values()) {
            String type = normalizeEntityType(entry.getEntityType());
            byType.computeIfAbsent(type, k -> new ArrayList<>()).add(entry);
        }

        // Define replay order: parent/root entities first, then children/join entities last.
        // Entities not in this list go in the middle (default priority).
        List<String> replayOrder = List.of(
            // Tier 1: Root entities (no FK dependencies)
            "Game", "User", "RPGSystem", "DefaultSetting", "AgentProvider", "RemoteInstance",
            "PromptTemplate", "CustomTheme", "CustomIcon",
            // Tier 2: Core domain entities
            "RPGClass", "Race", "MagicSystem",
            "Spell", "Feat", "Buff", "Item", "Weapon", "Armor", "Accessory",
            // Tier 3: Class/race features
            "ClassFeature", "ClassFeatAvailability", "LevelFeatGrant",
            // Tier 4: Campaign structure
            "Campaign", "Act", "Scene", "JournalEntry",
            "Region", "Location", "PointOfInterest",
            "Pantheon", "God", "Religion", "FactionOrganization", "HistoricalEvent",
            // Tier 5: Characters (depend on Race, RPGClass)
            "RPGCharacter", "StatBlock", "Ability", "Inventory",
            // Tier 6: Character details (depend on RPGCharacter)
            "CharacterClass", "CharacterSkill", "CharacterFeat", "CharacterBuff",
            "SpellBook", "CharacterSpell", "PreparedSpell", "SpellsPerDay", "SpellSlotUsage",
            "InventoryItem", "WeaponAttack", "HitDice", "Modifier",
            // Tier 7: Bonus system
            "UnifiedBonus", "UnifiedBonusApplication",
            // Tier 8: Game session data
            "HexMap", "HexLocation", "HexCampaignMapEntity",
            "SavedGrid", "SavedMap",
            "Grid", "Party", "CharacterGroup",
            "NPC", "NPCEncounter", "NPCEncounterEntry",
            "CombatSession", "CombatSessionEntity",
            // Tier 9: Comms & content
            "Note", "ChatSession", "ChatMessage", "ChatFolder", "ChatFolderFile", "ChatAction",
            "Conversation", "ConversationMessage", "ConversationReply", "Thread",
            "ContentAsset", "PlotElement", "ResourcePool", "ResourcePoolUsage",
            "BuffLoadout", "GenerationJob", "DataMigration", "AttackResult",
            // Tier 10: Snapshots
            "RulesSnapshot", "SnapshotClass", "SnapshotRace", "SnapshotFeat",
            "SnapshotItem", "SnapshotSpell",
            // Tier 11: Misc
            "InitiativeTracker", "InitiativeEntry",
            "TableRoller", "TableRollerEntry",
            "StealthMiniGame", "FateChartOutcome",
            "CharacterProfilePicture"
        );

        // Build ordered list: known types in order, then any unknown types at the end
        List<String> orderedTypes = new ArrayList<>();
        for (String type : replayOrder) {
            if (byType.containsKey(type)) {
                orderedTypes.add(type);
            }
        }
        for (String type : byType.keySet()) {
            if (!orderedTypes.contains(type)) {
                orderedTypes.add(type);
            }
        }

        log.info("Phase 2: Replaying {} unique entities across {} types in dependency order",
                latestState.size(), orderedTypes.size());

        int successfulReplays = 0;
        int BATCH_SIZE = 200;

        for (String entityType : orderedTypes) {
            List<WALEntry> entries = byType.get(entityType);
            if (entries == null || entries.isEmpty()) continue;

            log.info("Phase 2: Replaying {} {} entities", entries.size(), entityType);
            int typeSuccess = 0;
            int typeFail = 0;

            // Process in batches with separate transactions
            for (int i = 0; i < entries.size(); i += BATCH_SIZE) {
                int batchEnd = Math.min(i + BATCH_SIZE, entries.size());
                List<WALEntry> batch = entries.subList(i, batchEnd);
                String batchEntityType = entityType;

                try {
                    int[] result = {0, 0}; // [success, fail]
                    txTemplate.executeWithoutResult(status -> {
                        Session session = entityManager.unwrap(Session.class);
                        session.doWork(connection -> {
                            for (WALEntry entry : batch) {
                                try {
                                    replayEntityNative(connection, entry, batchEntityType);
                                    result[0]++;
                                } catch (SQLException sqle) {
                                    result[1]++;
                                    if (errors.size() < 200) {
                                        Throwable root = sqle;
                                        while (root.getCause() != null) root = root.getCause();
                                        errors.add(String.format("%s id=%d: %s",
                                                batchEntityType, entry.getEntityId(),
                                                truncate(root.getMessage(), 150)));
                                    }
                                } catch (Exception e) {
                                    result[1]++;
                                    if (errors.size() < 200) {
                                        Throwable root = e;
                                        while (root.getCause() != null) root = root.getCause();
                                        errors.add(String.format("%s id=%d: %s",
                                                batchEntityType, entry.getEntityId(),
                                                truncate(root.getMessage(), 150)));
                                    }
                                }
                            }
                        });
                    });
                    typeSuccess += result[0];
                    typeFail += result[1];
                } catch (Exception e) {
                    // Entire batch transaction failed — fall back to per-entity
                    log.warn("Batch failed for {} [{}-{}], falling back to per-entity: {}",
                            entityType, i, batchEnd, truncate(e.getMessage(), 200));
                    for (WALEntry entry : batch) {
                        try {
                            txTemplate.executeWithoutResult(status -> {
                                Session session = entityManager.unwrap(Session.class);
                                session.doWork(connection -> {
                                    replayEntityNative(connection, entry, batchEntityType);
                                });
                            });
                            typeSuccess++;
                        } catch (Exception perEntityEx) {
                            typeFail++;
                            if (errors.size() < 200) {
                                Throwable root = perEntityEx;
                                while (root.getCause() != null) root = root.getCause();
                                errors.add(String.format("%s id=%d: %s",
                                        entityType, entry.getEntityId(),
                                        truncate(root.getMessage(), 150)));
                            }
                        }
                    }
                }
            }

            successfulReplays += typeSuccess;
            failedReplays += typeFail;
            log.info("Phase 2: {} complete — {} success, {} failed", entityType, typeSuccess, typeFail);
        }

        // Re-enable FK constraints
        try {
            txTemplate.executeWithoutResult(status -> {
                entityManager.createNativeQuery("SET REFERENTIAL_INTEGRITY TRUE").executeUpdate();
            });
            log.info("Re-enabled referential integrity after replay");
        } catch (Exception e) {
            log.warn("Could not re-enable referential integrity: {}", e.getMessage());
        }

        log.info("WAL replay complete: {} WAL entries -> {} unique entities, {} successful, {} failed",
                totalEntries, latestState.size(), successfulReplays, failedReplays);

        return new WALReplayResult(totalEntries, successfulReplays, failedReplays, errors, false);
    }

    /**
     * Strip Hibernate proxy suffixes from entity type names.
     * "StatBlock$HibernateProxy$QJmJ54Kt" -> "StatBlock"
     */
    private String normalizeEntityType(String entityType) {
        if (entityType == null) return null;
        int dollarIdx = entityType.indexOf('$');
        return dollarIdx > 0 ? entityType.substring(0, dollarIdx) : entityType;
    }

    private String truncate(String s, int max) {
        if (s == null) return "null";
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }

    /**
     * Undo a specific WAL entry by sequence number
     * This restores the previous state of the entity
     */
    @Transactional
    public UndoResult undoEntry(long sequenceNumber) {
        log.info("Attempting to undo WAL entry: sequence={}", sequenceNumber);

        try {
            // Find the entry
            WALEntry entry = findEntryBySequence(sequenceNumber);
            if (entry == null) {
                return new UndoResult(false, "Entry not found: " + sequenceNumber, null);
            }

            // Check if we have previous state for undo
            if (entry.getPreviousData() == null && entry.getOperationType() != WALOperationType.INSERT) {
                return new UndoResult(false, "No previous state available for undo", entry);
            }

            // Perform the undo based on operation type
            switch (entry.getOperationType()) {
                case INSERT:
                    // Undo INSERT = DELETE the entity
                    return undoInsert(entry);

                case UPDATE:
                    // Undo UPDATE = restore previous state
                    return undoUpdate(entry);

                case DELETE:
                    // Undo DELETE = restore the entity
                    return undoDelete(entry);

                default:
                    return new UndoResult(false, "Cannot undo operation type: " + entry.getOperationType(), entry);
            }

        } catch (Exception e) {
            log.error("Failed to undo entry: sequence={}", sequenceNumber, e);
            return new UndoResult(false, "Undo failed: " + e.getMessage(), null);
        }
    }

    /**
     * Get recent WAL entries for undo operations
     */
    public List<WALEntry> getRecentEntries(int limit) {
        List<WALEntry> entries = new ArrayList<>();

        try {
            List<Path> walFiles = getWalFiles();
            // Process in reverse order (newest first)
            Collections.reverse(walFiles);

            for (Path walFile : walFiles) {
                if (entries.size() >= limit) break;

                try (BufferedReader reader = openWalFile(walFile)) {
                    List<WALEntry> fileEntries = new ArrayList<>();
                    String line;

                    while ((line = reader.readLine()) != null) {
                        try {
                            WALEntry entry = objectMapper.readValue(line, WALEntry.class);
                            // Only include actual data operations (not checkpoints/rotations)
                            if (entry.getOperationType() != WALOperationType.CHECKPOINT &&
                                entry.getOperationType() != WALOperationType.ROTATION_MARKER) {
                                fileEntries.add(entry);
                            }
                        } catch (Exception ignored) {}
                    }

                    // Add entries in reverse order (newest first)
                    Collections.reverse(fileEntries);
                    for (WALEntry entry : fileEntries) {
                        if (entries.size() >= limit) break;
                        entries.add(entry);
                    }
                }
            }

        } catch (Exception e) {
            log.error("Failed to get recent entries", e);
        }

        return entries;
    }

    /**
     * Browse WAL entries with filtering and pagination
     */
    public BrowseResult browseWalEntries(String entityType, String operationType,
                                         int page, int pageSize) throws IOException {
        List<Path> walFiles = getWalFilesForBrowsing();

        log.info("Scanning {} WAL files", walFiles.size());

        List<WALEntry> relevantEntries = new ArrayList<>();
        int totalMatchingCount = 0;
        int targetStart = page * pageSize;
        int targetEnd = targetStart + pageSize;

        for (Path walFile : walFiles) {
            if (relevantEntries.size() >= pageSize && totalMatchingCount > targetEnd) {
                break;
            }

            try (BufferedReader reader = openWalFile(walFile)) {
                String line;
                List<WALEntry> fileEntries = new ArrayList<>();

                while ((line = reader.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;

                    try {
                        WALEntry entry = objectMapper.readValue(line, WALEntry.class);

                        if (entityType != null && !entityType.isEmpty() &&
                            !entry.getEntityType().equalsIgnoreCase(entityType)) {
                            continue;
                        }

                        if (operationType != null && !operationType.isEmpty() &&
                            !entry.getOperationType().name().equalsIgnoreCase(operationType)) {
                            continue;
                        }

                        fileEntries.add(entry);

                    } catch (Exception e) {
                        log.debug("Failed to parse WAL entry: {}", e.getMessage());
                    }
                }

                fileEntries.sort(Comparator.comparing(WALEntry::getSequenceNumber).reversed());
                totalMatchingCount += fileEntries.size();

                for (WALEntry entry : fileEntries) {
                    if (relevantEntries.size() < targetEnd) {
                        relevantEntries.add(entry);
                    }
                }

            } catch (Exception e) {
                log.error("Failed to read WAL file {}: {}", walFile.getFileName(), e.getMessage());
            }
        }

        relevantEntries.sort(Comparator.comparing(WALEntry::getSequenceNumber).reversed());

        int start = Math.min(targetStart, relevantEntries.size());
        int end = Math.min(targetEnd, relevantEntries.size());
        List<WALEntry> pageEntries = start < relevantEntries.size() ?
                relevantEntries.subList(start, end) : Collections.emptyList();

        return new BrowseResult(pageEntries, page, pageSize, totalMatchingCount);
    }

    /**
     * Export WAL to human-readable format
     */
    public void exportWalToText(String outputPath) throws IOException {
        log.info("Exporting WAL to text file: {}", outputPath);

        try (PrintWriter writer = new PrintWriter(new FileWriter(outputPath))) {
            List<Path> walFiles = getWalFiles();

            for (Path walFile : walFiles) {
                writer.println("=".repeat(80));
                writer.println("WAL File: " + walFile.getFileName());
                writer.println("=".repeat(80));

                try (BufferedReader reader = openWalFile(walFile)) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        try {
                            WALEntry entry = objectMapper.readValue(line, WALEntry.class);
                            writer.println(formatEntry(entry));
                        } catch (Exception e) {
                            writer.println("ERROR: Failed to parse entry: " + e.getMessage());
                        }
                    }
                }
            }
        }

        log.info("WAL export complete");
    }

    /**
     * Restore a single WAL entry by sequence number
     */
    @Transactional
    public boolean restoreSingleEntry(long sequenceNumber) throws IOException {
        log.info("Attempting to restore WAL entry: sequence={}", sequenceNumber);

        WALEntry entry = findEntryBySequence(sequenceNumber);
        if (entry == null) {
            log.warn("WAL entry not found: sequence={}", sequenceNumber);
            return false;
        }

        try {
            replayEntry(entry, normalizeEntityType(entry.getEntityType()));
            log.info("Successfully restored WAL entry: sequence={}, type={}, entityType={}",
                    sequenceNumber, entry.getOperationType(), entry.getEntityType());
            return true;
        } catch (Exception e) {
            log.error("Failed to restore WAL entry: sequence={}", sequenceNumber, e);
            return false;
        }
    }

    // ========== Private Helper Methods ==========

    private List<Path> getWalFiles() throws IOException {
        Path walDirectory = Paths.get(WAL_DIR);
        if (!Files.exists(walDirectory)) {
            return Collections.emptyList();
        }

        return Files.list(walDirectory)
                .filter(path -> path.toString().endsWith(".wal") ||
                              path.toString().endsWith(".wal.gz"))
                .sorted()
                .collect(Collectors.toList());
    }

    private List<Path> getWalFilesForBrowsing() throws IOException {
        List<Path> walFiles = new ArrayList<>();

        Path currentWal = Paths.get(WAL_DIR, "current.wal");
        if (Files.exists(currentWal)) {
            walFiles.add(currentWal);
        }

        Path walDirectory = Paths.get(WAL_DIR);
        if (Files.exists(walDirectory)) {
            List<Path> compressed = Files.list(walDirectory)
                    .filter(path -> path.toString().endsWith(".wal.gz"))
                    .sorted(Comparator.comparing(Path::getFileName).reversed())
                    .collect(Collectors.toList());
            walFiles.addAll(compressed);
        }

        return walFiles;
    }

    private BufferedReader openWalFile(Path path) throws IOException {
        if (path.toString().endsWith(".gz")) {
            return new BufferedReader(new InputStreamReader(
                    new GZIPInputStream(new FileInputStream(path.toFile()))));
        } else {
            return Files.newBufferedReader(path);
        }
    }

    private WALEntry findEntryBySequence(long sequenceNumber) throws IOException {
        List<Path> walFiles = getWalFiles();

        for (Path walFile : walFiles) {
            try (BufferedReader reader = openWalFile(walFile)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    try {
                        WALEntry entry = objectMapper.readValue(line, WALEntry.class);
                        if (entry.getSequenceNumber() == sequenceNumber) {
                            return entry;
                        }
                    } catch (Exception ignored) {}
                }
            }
        }

        return null;
    }

    /**
     * Replay a single WAL entry using Hibernate Session.replicate().
     *
     * replicate() is designed exactly for this use case: persisting entities with
     * their original IDs, bypassing the IDENTITY generator. ReplicationMode.OVERWRITE
     * will INSERT if the entity doesn't exist, or UPDATE if it does.
     */
    private void replayEntry(WALEntry entry, String normalizedEntityType) throws Exception {
        String entityData = entry.getEntityData();
        if (entityData == null) return;

        Class<?> entityClass = findEntityClass(normalizedEntityType);
        if (entityClass == null) {
            log.warn("Unknown entity type: {}", normalizedEntityType);
            return;
        }

        Object entity = objectMapper.readValue(entityData, entityClass);
        Session session = entityManager.unwrap(Session.class);
        session.replicate(entity, ReplicationMode.OVERWRITE);
    }

    private UndoResult undoInsert(WALEntry entry) {
        try {
            CrudRepository<Object, Long> repository = findRepository(entry.getEntityType());
            if (repository == null) {
                return new UndoResult(false, "Repository not found", entry);
            }

            if (entry.getEntityId() != null) {
                repository.deleteById(entry.getEntityId());
                log.info("Undid INSERT by deleting entity: type={}, id={}",
                        entry.getEntityType(), entry.getEntityId());
                return new UndoResult(true, "Entity deleted (undo INSERT)", entry);
            }

            return new UndoResult(false, "No entity ID for undo", entry);

        } catch (Exception e) {
            return new UndoResult(false, "Undo INSERT failed: " + e.getMessage(), entry);
        }
    }

    private UndoResult undoUpdate(WALEntry entry) {
        try {
            if (entry.getPreviousData() == null) {
                return new UndoResult(false, "No previous state available", entry);
            }

            Class<?> entityClass = findEntityClass(entry.getEntityType());
            CrudRepository<Object, Long> repository = findRepository(entry.getEntityType());

            if (entityClass == null || repository == null) {
                return new UndoResult(false, "Entity class or repository not found", entry);
            }

            Object previousEntity = objectMapper.readValue(entry.getPreviousData(), entityClass);
            repository.save(previousEntity);

            log.info("Undid UPDATE by restoring previous state: type={}, id={}",
                    entry.getEntityType(), entry.getEntityId());
            return new UndoResult(true, "Previous state restored (undo UPDATE)", entry);

        } catch (Exception e) {
            return new UndoResult(false, "Undo UPDATE failed: " + e.getMessage(), entry);
        }
    }

    private UndoResult undoDelete(WALEntry entry) {
        try {
            if (entry.getPreviousData() == null) {
                return new UndoResult(false, "No entity data available for restore", entry);
            }

            Class<?> entityClass = findEntityClass(entry.getEntityType());
            CrudRepository<Object, Long> repository = findRepository(entry.getEntityType());

            if (entityClass == null || repository == null) {
                return new UndoResult(false, "Entity class or repository not found", entry);
            }

            Object entity = objectMapper.readValue(entry.getPreviousData(), entityClass);
            repository.save(entity);

            log.info("Undid DELETE by restoring entity: type={}, id={}",
                    entry.getEntityType(), entry.getEntityId());
            return new UndoResult(true, "Entity restored (undo DELETE)", entry);

        } catch (Exception e) {
            return new UndoResult(false, "Undo DELETE failed: " + e.getMessage(), entry);
        }
    }

    @SuppressWarnings("unchecked")
    private CrudRepository<Object, Long> findRepository(String entityType) {
        if (repoMap == null) {
            initRepositoryMap();
        }
        return repoMap.get(entityType);
    }

    private static final String[] MODEL_PACKAGES = {
        "ai.elthoria.models.",
        "ai.elthoria.models.npc.",
        "ai.elthoria.models.items.",
        "ai.elthoria.models.hp.",
        "ai.elthoria.models.spells.",
        "ai.elthoria.models.bonusapplication.",
        "ai.elthoria.models.initiative.",
        "ai.elthoria.models.csv.",
        "ai.elthoria.roller.",
        "ai.elthoria.models.dto."
    };

    private Class<?> findEntityClass(String entityType) {
        for (String pkg : MODEL_PACKAGES) {
            try {
                return Class.forName(pkg + entityType);
            } catch (ClassNotFoundException e) {
                // try next package
            }
        }
        log.debug("Entity class not found in any package: {}", entityType);
        return null;
    }

    // Cache: entity class name -> table name
    private final Map<String, String> tableNameCache = new HashMap<>();
    // Cache: table name -> ordered list of column names
    private final Map<String, List<String>> tableColumnsCache = new HashMap<>();

    /**
     * Get the table name for an entity class using JPA/Hibernate metadata.
     */
    private String getTableNameForEntity(Class<?> entityClass) {
        return tableNameCache.computeIfAbsent(entityClass.getSimpleName(), k -> {
            // Try @Table annotation first — use exact case as Hibernate does
            Table tableAnn = entityClass.getAnnotation(Table.class);
            if (tableAnn != null && !tableAnn.name().isEmpty()) {
                return tableAnn.name();
            }
            // Fallback: derive from class name (CamelCase -> snake_case, lowercase)
            return entityClass.getSimpleName()
                    .replaceAll("([a-z])([A-Z])", "$1_$2")
                    .toLowerCase();
        });
    }

    /**
     * Get column names for a table by querying H2 database metadata.
     */
    private List<String> getTableColumns(Connection connection, String tableName) {
        return tableColumnsCache.computeIfAbsent(tableName, k -> {
            List<String> columns = new ArrayList<>();
            try {
                // Try exact case first, then uppercase, then lowercase
                for (String nameVariant : new String[]{tableName, tableName.toUpperCase(), tableName.toLowerCase()}) {
                    ResultSet rs = connection.getMetaData().getColumns(null, "PUBLIC", nameVariant, null);
                    while (rs.next()) {
                        columns.add(rs.getString("COLUMN_NAME"));
                    }
                    rs.close();
                    if (!columns.isEmpty()) break;
                }
            } catch (Exception e) {
                log.warn("Failed to get columns for table {}: {}", tableName, e.getMessage());
            }
            return columns;
        });
    }

    /**
     * Replay a single WAL entry using native JDBC MERGE INTO with explicit ID.
     * This bypasses Hibernate's IDENTITY generator to preserve original IDs.
     *
     * Approach:
     * 1. Deserialize WAL JSON into the entity object
     * 2. Get table name from @Table annotation
     * 3. Get column metadata from DatabaseMetaData
     * 4. For each column, use reflection to find the matching field value
     * 5. Execute MERGE INTO with explicit ID
     */
    private void replayEntityNative(Connection connection, WALEntry entry, String entityType) throws SQLException {
        try {
            String entityData = entry.getEntityData();
            if (entityData == null || entityData.isEmpty()) {
                throw new SQLException("No entity data for " + entityType + " id=" + entry.getEntityId());
            }

            String normalizedType = normalizeEntityType(entry.getEntityType());
            Class<?> entityClass = findEntityClass(normalizedType);
            if (entityClass == null) {
                throw new SQLException("Unknown entity class: " + normalizedType);
            }

            // Deserialize to entity to get all field values
            Object entity = objectMapper.readValue(entityData, entityClass);

            String tableName = getTableNameForEntity(entityClass);
            List<String> columns = getTableColumns(connection, tableName);

            if (columns.isEmpty()) {
                throw new SQLException("No columns found for table " + tableName);
            }

            // Find the actual primary key column name from @Id + @Column annotations
            String pkColumnName = getPrimaryKeyColumnName(entityClass);

            // Build MERGE INTO statement with correct PK column
            StringBuilder sql = new StringBuilder("MERGE INTO ").append(tableName).append(" (");
            StringBuilder placeholders = new StringBuilder();
            for (int i = 0; i < columns.size(); i++) {
                if (i > 0) {
                    sql.append(", ");
                    placeholders.append(", ");
                }
                sql.append(columns.get(i));
                placeholders.append("?");
            }
            sql.append(") KEY(").append(pkColumnName).append(") VALUES (").append(placeholders).append(")");

            try (PreparedStatement ps = connection.prepareStatement(sql.toString())) {
                for (int i = 0; i < columns.size(); i++) {
                    String column = columns.get(i);
                    Object value;
                    // CRITICAL: Use entry.getEntityId() for PK column, not the deserialized entity's id
                    // WAL JSON often has "id":0 but the WAL entry header has the correct entityId
                    if (column.equalsIgnoreCase(pkColumnName)) {
                        value = entry.getEntityId();
                    } else {
                        value = getFieldValueForColumn(entity, entityClass, column);
                    }
                    if (value == null) {
                        ps.setNull(i + 1, Types.NULL);
                    } else if (value instanceof LocalDateTime) {
                        ps.setTimestamp(i + 1, Timestamp.valueOf((LocalDateTime) value));
                    } else if (value instanceof LocalDate) {
                        ps.setDate(i + 1, Date.valueOf((LocalDate) value));
                    } else if (value instanceof Enum) {
                        ps.setString(i + 1, ((Enum<?>) value).name());
                    } else if (value instanceof Boolean) {
                        ps.setBoolean(i + 1, (Boolean) value);
                    } else if (value instanceof Integer) {
                        ps.setInt(i + 1, (Integer) value);
                    } else if (value instanceof Long) {
                        ps.setLong(i + 1, (Long) value);
                    } else if (value instanceof Double) {
                        ps.setDouble(i + 1, (Double) value);
                    } else if (value instanceof Float) {
                        ps.setFloat(i + 1, (Float) value);
                    } else if (value instanceof String) {
                        ps.setString(i + 1, (String) value);
                    } else {
                        // For complex types, try to serialize as JSON string
                        ps.setString(i + 1, objectMapper.writeValueAsString(value));
                    }
                }
                ps.executeUpdate();
            }
        } catch (SQLException sqle) {
            throw sqle;
        } catch (Exception e) {
            throw new SQLException("Replay error for " + entityType + " id=" + entry.getEntityId() + ": " + e.getMessage(), e);
        }
    }

    /**
     * Get a field value from an entity for a given database column name.
     * Handles @Column(name=...) annotation mapping and camelCase conversion.
     */
    private Object getFieldValueForColumn(Object entity, Class<?> entityClass, String columnName) {
        // Walk up the class hierarchy
        Class<?> clazz = entityClass;
        while (clazz != null && clazz != Object.class) {
            for (Field field : clazz.getDeclaredFields()) {
                // Check @Column annotation
                Column colAnn = field.getAnnotation(Column.class);
                if (colAnn != null && colAnn.name().equalsIgnoreCase(columnName)) {
                    return getFieldValue(entity, field);
                }

                // Check @JoinColumn annotation (FK columns)
                JoinColumn joinAnn = field.getAnnotation(JoinColumn.class);
                if (joinAnn != null && joinAnn.name().equalsIgnoreCase(columnName)) {
                    // For join columns, get the ID of the related entity
                    Object relatedEntity = getFieldValue(entity, field);
                    if (relatedEntity == null) return null;
                    return getIdFromEntity(relatedEntity);
                }

                // Check if column matches field name via camelCase -> SNAKE_CASE conversion
                String derived = field.getName()
                        .replaceAll("([a-z])([A-Z])", "$1_$2")
                        .toUpperCase();
                if (derived.equalsIgnoreCase(columnName)) {
                    return getFieldValue(entity, field);
                }

                // Direct match (case-insensitive)
                if (field.getName().equalsIgnoreCase(columnName)) {
                    return getFieldValue(entity, field);
                }
            }
            clazz = clazz.getSuperclass();
        }

        // Column not mapped to any field — that's OK, return null
        return null;
    }

    private Object getFieldValue(Object entity, Field field) {
        try {
            field.setAccessible(true);
            return field.get(entity);
        } catch (Exception e) {
            return null;
        }
    }

    private Long getIdFromEntity(Object entity) {
        try {
            Field idField = findIdField(entity.getClass());
            if (idField != null) {
                idField.setAccessible(true);
                Object id = idField.get(entity);
                if (id instanceof Long) return (Long) id;
                if (id instanceof Number) return ((Number) id).longValue();
            }
        } catch (Exception ignored) {}
        return null;
    }

    // Cache: entity class name -> PK column name
    private final Map<String, String> pkColumnCache = new HashMap<>();

    /**
     * Get the actual database column name for the @Id field.
     * Checks @Column(name=...) on the @Id field, defaults to "ID".
     */
    private String getPrimaryKeyColumnName(Class<?> entityClass) {
        return pkColumnCache.computeIfAbsent(entityClass.getSimpleName(), k -> {
            Field idField = findIdField(entityClass);
            if (idField != null) {
                Column colAnn = idField.getAnnotation(Column.class);
                if (colAnn != null && !colAnn.name().isEmpty()) {
                    return colAnn.name();
                }
            }
            return "id";
        });
    }

    private Field findIdField(Class<?> clazz) {
        while (clazz != null && clazz != Object.class) {
            for (Field field : clazz.getDeclaredFields()) {
                if (field.isAnnotationPresent(Id.class)) {
                    return field;
                }
            }
            clazz = clazz.getSuperclass();
        }
        return null;
    }

    private String formatEntry(WALEntry entry) {
        return String.format("[%d] %s %s %s id=%s (thread=%s)%s",
                entry.getSequenceNumber(),
                entry.getTimestamp(),
                entry.getOperationType(),
                entry.getEntityType(),
                entry.getEntityId(),
                entry.getThreadName(),
                entry.getNotes() != null ? " - " + entry.getNotes() : "");
    }

    // ========== Result Classes ==========

    public static class WALVerificationResult {
        public final int totalEntries;
        public final int corruptedEntries;
        public final List<String> errors;
        public final boolean isValid;

        public WALVerificationResult(int totalEntries, int corruptedEntries, List<String> errors) {
            this.totalEntries = totalEntries;
            this.corruptedEntries = corruptedEntries;
            this.errors = errors;
            this.isValid = corruptedEntries == 0;
        }
    }

    public static class WALReplayResult {
        public final int totalEntries;
        public final int successfulReplays;
        public final int failedReplays;
        public final List<String> errors;
        public final boolean dryRun;

        public WALReplayResult(int totalEntries, int successfulReplays, int failedReplays,
                              List<String> errors, boolean dryRun) {
            this.totalEntries = totalEntries;
            this.successfulReplays = successfulReplays;
            this.failedReplays = failedReplays;
            this.errors = errors;
            this.dryRun = dryRun;
        }
    }

    public static class UndoResult {
        public final boolean success;
        public final String message;
        public final WALEntry entry;

        public UndoResult(boolean success, String message, WALEntry entry) {
            this.success = success;
            this.message = message;
            this.entry = entry;
        }
    }

    public static class BrowseResult {
        public final List<WALEntry> entries;
        public final int page;
        public final int pageSize;
        public final long totalEntries;
        public final int totalPages;

        public BrowseResult(List<WALEntry> entries, int page, int pageSize, long totalEntries) {
            this.entries = entries;
            this.page = page;
            this.pageSize = pageSize;
            this.totalEntries = totalEntries;
            this.totalPages = (int) Math.ceil((double) totalEntries / pageSize);
        }
    }

    // ── Comprehensive Relationship Reconstruction ────────────────────────────

    /**
     * Result of comprehensive reconstruction
     */
    public static class ReconstructionResult {
        public int totalCharacters;
        public int reconstructed;
        public int failed;
        public int skippedNoWalData;
        public Map<String, Integer> otherEntitiesFixed = new LinkedHashMap<>();
        public List<String> errors = new ArrayList<>();
    }

    /**
     * Comprehensive reconstruction of ALL relationships from WAL data.
     *
     * For each character in the database:
     * 1. Finds the latest WAL entry containing the full serialized object graph
     * 2. Clears all broken child entities (stat blocks, inventory, classes, feats, etc.)
     * 3. Rebuilds everything from the WAL data using proper ORM/service patterns
     * 4. Resolves @ManyToOne references (Race, RPGClass, Feat, Buff, Spell) by name lookup
     * 5. Saves through CharacterService.updateCharacter() for proper relationship wiring
     */
    public ReconstructionResult reconstructAllRelationships() {
        ReconstructionResult result = new ReconstructionResult();

        // Get services/repos from ApplicationContext (avoid circular injection)
        ai.elthoria.services.CharacterService characterService =
                applicationContext.getBean(ai.elthoria.services.CharacterService.class);
        ai.elthoria.repositories.CharacterRepository characterRepository =
                applicationContext.getBean(ai.elthoria.repositories.CharacterRepository.class);
        ai.elthoria.repositories.RaceRepository raceRepository =
                applicationContext.getBean(ai.elthoria.repositories.RaceRepository.class);
        ai.elthoria.repositories.RPGClassRepository rpgClassRepository =
                applicationContext.getBean(ai.elthoria.repositories.RPGClassRepository.class);
        ai.elthoria.repositories.FeatRepository featRepository =
                applicationContext.getBean(ai.elthoria.repositories.FeatRepository.class);
        ai.elthoria.repositories.BuffRepository buffRepository =
                applicationContext.getBean(ai.elthoria.repositories.BuffRepository.class);
        ai.elthoria.repositories.SpellRepository spellRepository =
                applicationContext.getBean(ai.elthoria.repositories.SpellRepository.class);
        ai.elthoria.repositories.ItemRepository itemRepository =
                applicationContext.getBean(ai.elthoria.repositories.ItemRepository.class);
        ai.elthoria.repositories.GameRepository gameRepository =
                applicationContext.getBean(ai.elthoria.repositories.GameRepository.class);
        ai.elthoria.repositories.StatBlockRepository statBlockRepository =
                applicationContext.getBean(ai.elthoria.repositories.StatBlockRepository.class);
        ai.elthoria.repositories.InventoryRepository inventoryRepository =
                applicationContext.getBean(ai.elthoria.repositories.InventoryRepository.class);

        // ── Phase 1: Scan WAL for latest character states ──────────────────
        log.info("Reconstruction Phase 1: Scanning WAL for latest character states...");
        Map<Long, WALEntry> latestCharacterEntries = new LinkedHashMap<>();

        try {
            List<Path> walFiles = getWalFiles();
            for (Path walFile : walFiles) {
                try (BufferedReader reader = openWalFile(walFile)) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        try {
                            WALEntry entry = objectMapper.readValue(line, WALEntry.class);
                            String entityType = normalizeEntityType(entry.getEntityType());
                            if ("RPGCharacter".equals(entityType) &&
                                entry.getOperationType() != WALOperationType.DELETE &&
                                entry.getEntityData() != null && !entry.getEntityData().isEmpty()) {
                                latestCharacterEntries.put(entry.getEntityId(), entry);
                            }
                        } catch (Exception e) {
                            // skip unparseable
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("Failed to scan WAL files", e);
            result.errors.add("WAL scan failed: " + e.getMessage());
            return result;
        }

        log.info("Found {} character WAL entries", latestCharacterEntries.size());

        // ── Phase 2: Truncate ALL broken child entity tables ───────────────
        // The WAL replay inserted flat rows with broken FKs — wipe them all
        // so reconstruction can create fresh properly-linked entities.
        log.info("Reconstruction Phase 2: Truncating broken child entity tables...");
        TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);
        txTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        txTemplate.executeWithoutResult(status -> {
            String[] truncateOrder = {
                // Deepest children first
                "DELETE FROM MODIFIERS",
                "DELETE FROM DEFAULT_SETTINGS",
                "DELETE FROM SPELLS_PER_DAY",
                "DELETE FROM SPELLBOOK_SPELL",
                "DELETE FROM SPELL_SLOTS_USED",
                "DELETE FROM PREPARED_SPELLS_USED",
                "DELETE FROM PREPARED_SPELLS",
                "DELETE FROM SPELL_SLOT_USAGE",
                "DELETE FROM CHARACTER_FEATS",
                "DELETE FROM CHARACTER_BUFFS",
                "DELETE FROM CHARACTER_SPELL",
                "DELETE FROM CHARACTER_SKILLS",
                "DELETE FROM CHARACTER_PROFILE_PICTURES",
                "DELETE FROM INVENTORY_ITEM",
                "DELETE FROM UNIFIED_BONUS_APPLICATIONS",
                "DELETE FROM UNIFIED_BONUSES",
                "DELETE FROM ABILITIES",
                "DELETE FROM HIT_DICE",
                // Null out FKs on character_classes before deleting spellbooks
                "UPDATE CHARACTER_CLASSES SET SPELL_BOOK_ID = NULL",
                "DELETE FROM SPELL_BOOK",
                "DELETE FROM CHARACTER_CLASSES",
                // Null out FKs on characters
                "UPDATE CHARACTERS SET STAT_BLOCK_ID = NULL, INVENTORY_ID = NULL",
                "DELETE FROM STAT_BLOCKS",
                "DELETE FROM INVENTORY"
            };
            for (String sql : truncateOrder) {
                try {
                    int count = entityManager.createNativeQuery(sql).executeUpdate();
                    log.info("  {} -> {} rows", sql.substring(0, Math.min(sql.length(), 50)), count);
                } catch (Exception e) {
                    log.warn("  {} -> FAILED: {}", sql, e.getMessage());
                }
            }
            entityManager.flush();
        });

        // ── Phase 3: Get all character IDs ─────────────────────────────────
        List<Long> characterIds = new ArrayList<>();
        txTemplate.executeWithoutResult(status -> {
            List<?> rows = entityManager.createNativeQuery("SELECT ID FROM CHARACTERS ORDER BY ID").getResultList();
            for (Object row : rows) {
                characterIds.add(((Number) row).longValue());
            }
        });

        result.totalCharacters = characterIds.size();
        log.info("Reconstruction Phase 3: Processing {} characters...", characterIds.size());

        for (Long charId : characterIds) {
            WALEntry walEntry = latestCharacterEntries.get(charId);
            if (walEntry == null) {
                result.skippedNoWalData++;
                continue;
            }

            try {
                txTemplate.executeWithoutResult(status -> {
                    try {
                        reconstructSingleCharacter(charId, walEntry,
                                characterService, characterRepository,
                                raceRepository, rpgClassRepository, featRepository,
                                buffRepository, spellRepository, itemRepository,
                                gameRepository, statBlockRepository, inventoryRepository);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
                result.reconstructed++;
                if (result.reconstructed % 10 == 0) {
                    log.info("Reconstructed {}/{} characters", result.reconstructed, result.totalCharacters);
                }
            } catch (Exception e) {
                result.failed++;
                String msg = charId + ": " + getRootCauseMessage(e);
                result.errors.add(msg);
                log.warn("Failed to reconstruct character {}: {}", charId, msg);
            }
        }

        log.info("Reconstruction complete: {}/{} characters reconstructed, {} failed, {} skipped",
                result.reconstructed, result.totalCharacters, result.failed, result.skippedNoWalData);

        return result;
    }

    private String getRootCauseMessage(Throwable t) {
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) root = root.getCause();
        return root.getMessage() != null ? truncate(root.getMessage(), 200) : root.getClass().getSimpleName();
    }

    /**
     * Reconstruct a single character's relationships from WAL data.
     */
    private void reconstructSingleCharacter(
            Long charId, WALEntry walEntry,
            ai.elthoria.services.CharacterService characterService,
            ai.elthoria.repositories.CharacterRepository characterRepository,
            ai.elthoria.repositories.RaceRepository raceRepository,
            ai.elthoria.repositories.RPGClassRepository rpgClassRepository,
            ai.elthoria.repositories.FeatRepository featRepository,
            ai.elthoria.repositories.BuffRepository buffRepository,
            ai.elthoria.repositories.SpellRepository spellRepository,
            ai.elthoria.repositories.ItemRepository itemRepository,
            ai.elthoria.repositories.GameRepository gameRepository,
            ai.elthoria.repositories.StatBlockRepository statBlockRepository,
            ai.elthoria.repositories.InventoryRepository inventoryRepository) throws Exception {

        // 1. Deserialize the full character from WAL JSON
        ai.elthoria.models.RPGCharacter walChar = objectMapper.readValue(
                walEntry.getEntityData(), ai.elthoria.models.RPGCharacter.class);

        // 2. Load the bare character from DB (children already truncated globally in Phase 2)
        entityManager.clear(); // clear stale Hibernate session
        ai.elthoria.models.RPGCharacter dbChar = characterRepository.findById(charId).orElse(null);
        if (dbChar == null) return;

        // 4. Resolve Race by name
        if (walChar.getRace() != null && walChar.getRace().getName() != null) {
            raceRepository.findFirstByName(walChar.getRace().getName()).ifPresent(dbChar::setRace);
        }

        // 5. Resolve Game — keep the game already assigned, or try to find from WAL
        // (game is already set from fix-fks, keep it)

        // 6. Reconstruct StatBlock with Abilities and HitDice
        if (walChar.getStatBlock() != null) {
            ai.elthoria.models.StatBlock walSb = walChar.getStatBlock();
            ai.elthoria.models.StatBlock newSb = ai.elthoria.models.StatBlock.builder()
                    .hitPoints(walSb.getHitPoints())
                    .fortitudeSave(walSb.getFortitudeSave())
                    .reflexSave(walSb.getReflexSave())
                    .willSave(walSb.getWillSave())
                    .baseSpeed(walSb.getBaseSpeed())
                    .speed(walSb.getSpeed())
                    .size(walSb.getSize())
                    .type(walSb.getType())
                    .alignment(walSb.getAlignment())
                    .armorClass(walSb.getArmorClass())
                    .build();

            // Abilities
            if (walSb.getAbilities() != null) {
                List<ai.elthoria.models.Ability> abilities = new ArrayList<>();
                for (ai.elthoria.models.Ability walAbility : walSb.getAbilities()) {
                    ai.elthoria.models.Ability newAbility = ai.elthoria.models.Ability.builder()
                            .type(walAbility.getType())
                            .baseScore(walAbility.getBaseScore())
                            .totalScore(walAbility.getTotalScore())
                            .build();
                    newAbility.setStatBlock(newSb);
                    abilities.add(newAbility);
                }
                newSb.setAbilities(abilities);
            }

            // HitDice
            if (walSb.getHitDice() != null) {
                List<ai.elthoria.models.HitDice> hitDice = new ArrayList<>();
                for (ai.elthoria.models.HitDice walHd : walSb.getHitDice()) {
                    ai.elthoria.models.HitDice newHd = ai.elthoria.models.HitDice.builder()
                            .amount(walHd.getAmount())
                            .dice(walHd.getDice())
                            .build();
                    newHd.setStatBlock(newSb);
                    hitDice.add(newHd);
                }
                newSb.setHitDice(hitDice);
            }

            // BonusApplications
            if (walSb.getBonusApplications() != null) {
                Set<ai.elthoria.models.bonusapplication.UnifiedBonusApplication> apps = new HashSet<>();
                for (ai.elthoria.models.bonusapplication.UnifiedBonusApplication walApp : walSb.getBonusApplications()) {
                    if (walApp.getUnifiedBonus() != null) {
                        ai.elthoria.models.bonusapplication.UnifiedBonusApplication newApp =
                                ai.elthoria.models.bonusapplication.UnifiedBonusApplication.builder()
                                        .active(walApp.isActive())
                                        .temporary(walApp.isTemporary())
                                        .build();
                        // The bonus itself — create a fresh copy
                        ai.elthoria.models.UnifiedBonus walBonus = walApp.getUnifiedBonus();
                        ai.elthoria.models.UnifiedBonus newBonus = ai.elthoria.models.UnifiedBonus.builder()
                                .bonusType(walBonus.getBonusType())
                                .amount(walBonus.getAmount())
                                .source(walBonus.getSource())
                                .directAbilityType(walBonus.getDirectAbilityType())
                                .abilityReferenceType(walBonus.getAbilityReferenceType())
                                .penaltyAbilityType(walBonus.getPenaltyAbilityType())
                                .penalty(walBonus.getPenalty())
                                .penaltyApplicableToAll(walBonus.isPenaltyApplicableToAll())
                                .penaltyType(walBonus.getPenaltyType())
                                .maxDexBonus(walBonus.getMaxDexBonus())
                                .deriveAttackBonusFromBaseAttackAt(walBonus.getDeriveAttackBonusFromBaseAttackAt())
                                .multiplyBonus(walBonus.getMultiplyBonus())
                                .divideBonus(walBonus.getDivideBonus())
                                .addBonus(walBonus.getAddBonus())
                                .subtractBonus(walBonus.getSubtractBonus())
                                .sourceId(walBonus.getSourceId())
                                .globalPenalty(walBonus.getGlobalPenalty())
                                .minLevelApplied(walBonus.getMinLevelApplied())
                                .applyEveryNLevels(walBonus.getApplyEveryNLevels())
                                .build();
                        newApp.setUnifiedBonus(newBonus);
                        newApp.setStatBlock(newSb);
                        apps.add(newApp);
                    }
                }
                newSb.setBonusApplications(apps);
            }

            newSb.setCharacter(dbChar);
            statBlockRepository.save(newSb);
            dbChar.setStatBlock(newSb);
        }

        // 7. Reconstruct Inventory
        ai.elthoria.models.items.Inventory newInv = new ai.elthoria.models.items.Inventory();
        if (walChar.getInventory() != null && walChar.getInventory().getItems() != null) {
            Set<ai.elthoria.models.items.InventoryItem> items = new HashSet<>();
            for (ai.elthoria.models.items.InventoryItem walItem : walChar.getInventory().getItems()) {
                if (walItem.getItem() != null && walItem.getItem().getName() != null) {
                    Optional<ai.elthoria.models.items.Item> realItemOpt = itemRepository.findFirstByName(walItem.getItem().getName());
                    if (realItemOpt.isPresent()) {
                        ai.elthoria.models.items.Item realItem = realItemOpt.get();
                        ai.elthoria.models.items.InventoryItem newII = ai.elthoria.models.items.InventoryItem.builder()
                                .item(realItem)
                                .quantity(walItem.getQuantity())
                                .equipped(walItem.isEquipped())
                                .build();
                        newII.setInventory(newInv);
                        items.add(newII);
                    }
                }
            }
            newInv.setItems(items);
        }
        inventoryRepository.save(newInv);
        dbChar.setInventory(newInv);

        // 8. Reconstruct CharacterClasses with SpellBooks
        Set<ai.elthoria.models.CharacterClass> newClasses = new HashSet<>();
        Set<ai.elthoria.models.SpellBook> newSpellBooks = new HashSet<>();
        if (walChar.getCharacterClasses() != null) {
            for (ai.elthoria.models.CharacterClass walCc : walChar.getCharacterClasses()) {
                if (walCc.getRpgClass() != null && walCc.getRpgClass().getName() != null) {
                    Optional<ai.elthoria.models.RPGClass> realClassOpt = rpgClassRepository.findFirstByName(
                            walCc.getRpgClass().getName());
                    if (realClassOpt.isPresent()) {
                        ai.elthoria.models.RPGClass realClass = realClassOpt.get();
                        ai.elthoria.models.CharacterClass newCc = ai.elthoria.models.CharacterClass.builder()
                                .rpgClass(realClass)
                                .character(dbChar)
                                .level(walCc.getLevel())
                                .favoredClass(walCc.isFavoredClass())
                                .favoredClassSkillPoints(walCc.getFavoredClassSkillPoints())
                                .build();

                        // SpellBook
                        if (walCc.getSpellBook() != null) {
                            ai.elthoria.models.SpellBook walSb2 = walCc.getSpellBook();
                            ai.elthoria.models.SpellBook newSb2 = new ai.elthoria.models.SpellBook();
                            newSb2.setName(walSb2.getName() != null ? walSb2.getName() : realClass.getName() + " Spellbook");
                            newSb2.setOwner(dbChar);
                            newSb2.setCharacterClass(newCc);
                            // SpellBook has no rpgClass field — class info is on CharacterClass

                            // Spells — resolve by name
                            if (walSb2.getSpells() != null) {
                                Set<ai.elthoria.models.Spell> realSpells = new HashSet<>();
                                for (ai.elthoria.models.Spell walSpell : walSb2.getSpells()) {
                                    if (walSpell.getName() != null) {
                                        spellRepository.findFirstByName(walSpell.getName())
                                                .ifPresent(realSpells::add);
                                    }
                                }
                                newSb2.setSpells(realSpells);
                            }

                            // SpellsPerDay
                            if (walSb2.getSpellsPerDay() != null) {
                                Set<ai.elthoria.models.SpellsPerDay> newSpds = new HashSet<>();
                                for (ai.elthoria.models.SpellsPerDay walSpd : walSb2.getSpellsPerDay()) {
                                    ai.elthoria.models.SpellsPerDay newSpd =
                                            new ai.elthoria.models.SpellsPerDay();
                                    newSpd.setSpellLevel(walSpd.getSpellLevel());
                                    newSpd.setSpellsPerDay(walSpd.getSpellsPerDay());
                                    newSpd.setSpellBook(newSb2);
                                    newSpds.add(newSpd);
                                }
                                newSb2.setSpellsPerDay(newSpds);
                            }

                            newCc.setSpellBook(newSb2);
                            newSpellBooks.add(newSb2);
                        }

                        newClasses.add(newCc);
                    }
                }
            }
        }
        dbChar.getCharacterClasses().clear();
        dbChar.getCharacterClasses().addAll(newClasses);
        dbChar.getSpellBooks().clear();
        dbChar.getSpellBooks().addAll(newSpellBooks);

        // 9. Reconstruct CharacterFeats
        Set<ai.elthoria.models.CharacterFeat> newFeats = new HashSet<>();
        if (walChar.getCharacterFeats() != null) {
            for (ai.elthoria.models.CharacterFeat walCf : walChar.getCharacterFeats()) {
                if (walCf.getFeat() != null && walCf.getFeat().getName() != null) {
                    Optional<ai.elthoria.models.Feat> realFeatOpt = featRepository.findFirstByName(walCf.getFeat().getName());
                    if (realFeatOpt.isPresent()) {
                        ai.elthoria.models.Feat realFeat = realFeatOpt.get();
                        ai.elthoria.models.CharacterFeat newCf = ai.elthoria.models.CharacterFeat.builder()
                                .feat(realFeat)
                                .character(dbChar)
                                .enabled(walCf.isEnabled())
                                .build();
                        newFeats.add(newCf);
                    }
                }
            }
        }
        dbChar.getCharacterFeats().clear();
        dbChar.getCharacterFeats().addAll(newFeats);

        // 10. Reconstruct CharacterBuffs
        Set<ai.elthoria.models.CharacterBuff> newBuffs = new HashSet<>();
        if (walChar.getCharacterBuffs() != null) {
            for (ai.elthoria.models.CharacterBuff walCb : walChar.getCharacterBuffs()) {
                if (walCb.getBuff() != null && walCb.getBuff().getName() != null) {
                    Optional<ai.elthoria.models.Buff> realBuffOpt = buffRepository.findFirstByName(walCb.getBuff().getName());
                    if (realBuffOpt.isPresent()) {
                        ai.elthoria.models.Buff realBuff = realBuffOpt.get();
                        ai.elthoria.models.CharacterBuff newCb = ai.elthoria.models.CharacterBuff.builder()
                                .buff(realBuff)
                                .character(dbChar)
                                .enabled(walCb.isEnabled())
                                .build();
                        newBuffs.add(newCb);
                    }
                }
            }
        }
        dbChar.getCharacterBuffs().clear();
        dbChar.getCharacterBuffs().addAll(newBuffs);

        // 11. Reconstruct CharacterSkills
        Set<ai.elthoria.models.CharacterSkill> newSkills = new HashSet<>();
        if (walChar.getCharacterSkills() != null) {
            for (ai.elthoria.models.CharacterSkill walCs : walChar.getCharacterSkills()) {
                ai.elthoria.models.CharacterSkill newCs = ai.elthoria.models.CharacterSkill.builder()
                        .skillType(walCs.getSkillType())
                        .ranks(walCs.getRanks())
                        .character(dbChar)
                        .notes(walCs.getNotes())
                        .build();
                newSkills.add(newCs);
            }
        }
        dbChar.getCharacterSkills().clear();
        dbChar.getCharacterSkills().addAll(newSkills);

        // 12. Copy scalar fields from WAL that may not have survived the flat MERGE
        dbChar.setName(walChar.getName());
        dbChar.setDescription(walChar.getDescription());
        dbChar.setAlignment(walChar.getAlignment());
        dbChar.setUseDoubleWeaponsAsDual(walChar.isUseDoubleWeaponsAsDual());

        // 13. Ensure statBlock is not null (updateCharacter requires it)
        if (dbChar.getStatBlock() == null) {
            ai.elthoria.models.StatBlock emptySb = ai.elthoria.models.StatBlock.builder().build();
            emptySb.setCharacter(dbChar);
            statBlockRepository.save(emptySb);
            dbChar.setStatBlock(emptySb);
        }

        // 14. Ensure inventory is not null
        if (dbChar.getInventory() == null) {
            ai.elthoria.models.items.Inventory emptyInv = new ai.elthoria.models.items.Inventory();
            inventoryRepository.save(emptyInv);
            dbChar.setInventory(emptyInv);
        }

        // 15. Repair all bidirectional relationships and save
        dbChar.repairRelationships();
        characterService.updateCharacter(dbChar);
    }

    /**
     * Clean up all child entities for a character using native SQL.
     * Does NOT delete the character itself — only orphaned children.
     * Follows the same FK-safe ordering as CharacterService.deleteCharacter().
     */
    private void cleanupCharacterChildren(Long charId) {
        // Get stat_block_id and inventory_id before cleanup
        Long statBlockId = null;
        Long inventoryId = null;
        try {
            Object[] ids = (Object[]) entityManager.createNativeQuery(
                    "SELECT STAT_BLOCK_ID, INVENTORY_ID FROM CHARACTERS WHERE ID = ?")
                    .setParameter(1, charId).getSingleResult();
            statBlockId = ids[0] != null ? ((Number) ids[0]).longValue() : null;
            inventoryId = ids[1] != null ? ((Number) ids[1]).longValue() : null;
        } catch (Exception e) {
            log.debug("Could not get FK IDs for character {}: {}", charId, e.getMessage());
        }

        // Delete children in FK-safe order (same as CharacterService.deleteCharacter)
        entityManager.createNativeQuery("DELETE FROM CHARACTER_FEATS WHERE CHARACTER_ID = ?")
                .setParameter(1, charId).executeUpdate();
        entityManager.createNativeQuery("DELETE FROM CHARACTER_BUFFS WHERE CHARACTER_ID = ?")
                .setParameter(1, charId).executeUpdate();
        entityManager.createNativeQuery("DELETE FROM CHARACTER_SPELL WHERE CHARACTER_ID = ?")
                .setParameter(1, charId).executeUpdate();
        entityManager.createNativeQuery("DELETE FROM CHARACTER_SKILLS WHERE CHARACTER_ID = ?")
                .setParameter(1, charId).executeUpdate();
        entityManager.createNativeQuery("DELETE FROM PREPARED_SPELLS WHERE CHARACTER_ID = ?")
                .setParameter(1, charId).executeUpdate();
        entityManager.createNativeQuery("DELETE FROM SPELL_SLOT_USAGE WHERE CHARACTER_ID = ?")
                .setParameter(1, charId).executeUpdate();

        // DefaultSettings and their Modifiers
        entityManager.createNativeQuery(
                "DELETE FROM MODIFIERS WHERE DEFAULT_SETTING_ID IN (SELECT ID FROM DEFAULT_SETTINGS WHERE CHARACTER_ID = ?)")
                .setParameter(1, charId).executeUpdate();
        entityManager.createNativeQuery("DELETE FROM DEFAULT_SETTINGS WHERE CHARACTER_ID = ?")
                .setParameter(1, charId).executeUpdate();

        // Step 1: Null out SPELL_BOOK_ID FK on CHARACTER_CLASSES before deleting spell books
        entityManager.createNativeQuery("UPDATE CHARACTER_CLASSES SET SPELL_BOOK_ID = NULL WHERE CHARACTER_ID = ?")
                .setParameter(1, charId).executeUpdate();

        // Step 2: Delete spellbook children (spells_per_day, spellbook_spell)
        entityManager.createNativeQuery(
                "DELETE FROM SPELLS_PER_DAY WHERE SPELLBOOK_ID IN (SELECT ID FROM SPELL_BOOK WHERE CHARACTER_ID = ?)")
                .setParameter(1, charId).executeUpdate();
        entityManager.createNativeQuery(
                "DELETE FROM SPELLBOOK_SPELL WHERE SPELLBOOK_ID IN (SELECT ID FROM SPELL_BOOK WHERE CHARACTER_ID = ?)")
                .setParameter(1, charId).executeUpdate();

        // Step 3: Delete spell books owned by character
        entityManager.createNativeQuery("DELETE FROM SPELL_BOOK WHERE CHARACTER_ID = ?")
                .setParameter(1, charId).executeUpdate();

        // Step 4: Delete character class children
        entityManager.createNativeQuery(
                "DELETE FROM SPELL_SLOTS_USED WHERE CHARACTER_CLASS_ID IN (SELECT ID FROM CHARACTER_CLASSES WHERE CHARACTER_ID = ?)")
                .setParameter(1, charId).executeUpdate();
        entityManager.createNativeQuery(
                "DELETE FROM PREPARED_SPELLS_USED WHERE CHARACTER_CLASS_ID IN (SELECT ID FROM CHARACTER_CLASSES WHERE CHARACTER_ID = ?)")
                .setParameter(1, charId).executeUpdate();

        // Step 5: Delete character classes
        entityManager.createNativeQuery("DELETE FROM CHARACTER_CLASSES WHERE CHARACTER_ID = ?")
                .setParameter(1, charId).executeUpdate();

        // InventoryItems
        if (inventoryId != null) {
            entityManager.createNativeQuery("DELETE FROM INVENTORY_ITEM WHERE INVENTORY_ID = ?")
                    .setParameter(1, inventoryId).executeUpdate();
        }

        // StatBlock children
        if (statBlockId != null) {
            entityManager.createNativeQuery("DELETE FROM UNIFIED_BONUS_APPLICATIONS WHERE STATBLOCK_ID = ?")
                    .setParameter(1, statBlockId).executeUpdate();
            entityManager.createNativeQuery("DELETE FROM ABILITIES WHERE STAT_BLOCK_ID = ?")
                    .setParameter(1, statBlockId).executeUpdate();
            entityManager.createNativeQuery("DELETE FROM HIT_DICE WHERE STAT_BLOCK_ID = ?")
                    .setParameter(1, statBlockId).executeUpdate();
        }

        // Profile picture
        entityManager.createNativeQuery("DELETE FROM CHARACTER_PROFILE_PICTURES WHERE CHARACTER_ID = ?")
                .setParameter(1, charId).executeUpdate();

        // Null out FK references on the character row
        entityManager.createNativeQuery(
                "UPDATE CHARACTERS SET STAT_BLOCK_ID = NULL, INVENTORY_ID = NULL WHERE ID = ?")
                .setParameter(1, charId).executeUpdate();

        // Delete old StatBlock and Inventory
        if (statBlockId != null) {
            entityManager.createNativeQuery("DELETE FROM STAT_BLOCKS WHERE ID = ?")
                    .setParameter(1, statBlockId).executeUpdate();
        }
        if (inventoryId != null) {
            entityManager.createNativeQuery("DELETE FROM INVENTORY WHERE ID = ?")
                    .setParameter(1, inventoryId).executeUpdate();
        }

        entityManager.flush();
    }

    // ── Backup Database Restoration ────────────────────────────────────────

    /**
     * Restore the 10 real campaign characters from a backup H2 database file.
     * Reads directly from the backup via JDBC and uses ORM/services to properly
     * reconstruct all relationships (classes, skills, feats, buffs, inventory, spellbooks).
     *
     * @param backupDbPath relative or absolute path to backup .mv.db file (without extension)
     */
    public ReconstructionResult restoreFromBackup(String backupDbPath) {
        ReconstructionResult result = new ReconstructionResult();

        // Get services/repos from ApplicationContext
        ai.elthoria.services.CharacterService characterService =
                applicationContext.getBean(ai.elthoria.services.CharacterService.class);
        ai.elthoria.repositories.CharacterRepository characterRepository =
                applicationContext.getBean(ai.elthoria.repositories.CharacterRepository.class);
        ai.elthoria.repositories.RPGClassRepository rpgClassRepository =
                applicationContext.getBean(ai.elthoria.repositories.RPGClassRepository.class);
        ai.elthoria.repositories.FeatRepository featRepository =
                applicationContext.getBean(ai.elthoria.repositories.FeatRepository.class);
        ai.elthoria.repositories.BuffRepository buffRepository =
                applicationContext.getBean(ai.elthoria.repositories.BuffRepository.class);
        ai.elthoria.repositories.SpellRepository spellRepository =
                applicationContext.getBean(ai.elthoria.repositories.SpellRepository.class);
        ai.elthoria.repositories.ItemRepository itemRepository =
                applicationContext.getBean(ai.elthoria.repositories.ItemRepository.class);
        ai.elthoria.repositories.StatBlockRepository statBlockRepository =
                applicationContext.getBean(ai.elthoria.repositories.StatBlockRepository.class);
        ai.elthoria.repositories.InventoryRepository inventoryRepository =
                applicationContext.getBean(ai.elthoria.repositories.InventoryRepository.class);
        ai.elthoria.repositories.CharacterSkillRepository characterSkillRepository =
                applicationContext.getBean(ai.elthoria.repositories.CharacterSkillRepository.class);

        String jdbcUrl = "jdbc:h2:file:" + backupDbPath + ";ACCESS_MODE_DATA=r";
        log.info("Restoring from backup database: {}", jdbcUrl);

        try (Connection backupConn = DriverManager.getConnection(jdbcUrl, "sa", "password")) {

            // ── Step 1: Ensure required RPG classes and items exist ──────────
            TransactionTemplate setupTx = new TransactionTemplate(transactionManager);
            setupTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            // RPG classes in their own transaction
            try {
                setupTx.executeWithoutResult(status -> {
                    try {
                        ensureRpgClassesFromBackup(backupConn, rpgClassRepository);
                    } catch (Exception e) {
                        log.warn("Failed to ensure RPG classes: {}", e.getMessage());
                    }
                });
            } catch (Exception e) {
                log.warn("RPG class setup transaction failed: {}", e.getMessage());
            }
            // Fix corrupt ITEM DTYPE entries (WAL replay creates items with DTYPE='ITEM')
            try {
                setupTx.executeWithoutResult(status -> {
                    // Default corrupt 'ITEM' dtype to 'ACCESSORY' so Hibernate can load them
                    int fixed = entityManager.createNativeQuery(
                            "UPDATE ITEM SET DTYPE = 'ACCESSORY' WHERE DTYPE = 'ITEM'").executeUpdate();
                    if (fixed > 0) log.info("Fixed {} items with corrupt DTYPE='ITEM' -> 'ACCESSORY'", fixed);
                });
            } catch (Exception e) {
                log.warn("DTYPE fix failed: {}", e.getMessage());
            }

            // Items — each item in its own transaction to isolate PK failures
            try {
                ensureItemsFromBackupSafe(backupConn, itemRepository);
            } catch (Exception e) {
                log.warn("Item setup failed: {}", e.getMessage());
            }

            // ── Step 2: Read all backup characters ─────────────────────────
            List<Map<String, Object>> backupChars = new ArrayList<>();
            try (Statement stmt = backupConn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT ID, NAME, ALIGNMENT, DESCRIPTION, USE_DOUBLE_WEAPONS_AS_DUAL, XP FROM CHARACTERS ORDER BY ID")) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", rs.getLong("ID"));
                    row.put("name", rs.getString("NAME"));
                    row.put("alignment", rs.getString("ALIGNMENT"));
                    row.put("description", rs.getString("DESCRIPTION"));
                    row.put("useDoubleWeaponsAsDual", rs.getBoolean("USE_DOUBLE_WEAPONS_AS_DUAL"));
                    row.put("xp", rs.getInt("XP"));
                    backupChars.add(row);
                }
            }

            result.totalCharacters = backupChars.size();
            log.info("Found {} characters in backup database", backupChars.size());

            // ── Step 3: Process each character ─────────────────────────────
            TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);
            txTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

            for (Map<String, Object> backupChar : backupChars) {
                String charName = (String) backupChar.get("name");
                long backupCharId = (Long) backupChar.get("id");

                try {
                    txTemplate.executeWithoutResult(status -> {
                        try {
                            restoreSingleCharacterFromBackup(
                                    backupConn, backupCharId, charName, backupChar,
                                    characterService, characterRepository,
                                    rpgClassRepository, featRepository, buffRepository,
                                    spellRepository, itemRepository,
                                    statBlockRepository, inventoryRepository,
                                    characterSkillRepository);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    });
                    result.reconstructed++;
                    log.info("Restored {}/{}: {}", result.reconstructed, result.totalCharacters, charName);
                } catch (Exception e) {
                    result.failed++;
                    String msg = charName + ": " + getRootCauseMessage(e);
                    result.errors.add(msg);
                    log.warn("Failed to restore character {}: {}", charName, msg, e);
                }
            }

        } catch (Exception e) {
            log.error("Failed to connect to backup database: {}", e.getMessage(), e);
            result.errors.add("Backup DB connection failed: " + e.getMessage());
        }

        log.info("Backup restoration complete: {}/{} restored, {} failed",
                result.reconstructed, result.totalCharacters, result.failed);
        return result;
    }

    /**
     * Ensure all RPG classes from the backup exist in the current database.
     * First resets the H2 identity sequence, then creates missing classes.
     */
    private void ensureRpgClassesFromBackup(Connection backupConn,
            ai.elthoria.repositories.RPGClassRepository rpgClassRepository) throws Exception {

        // Reset the identity counter to max(id)+1 to avoid PK collisions
        try {
            Object maxId = entityManager.createNativeQuery("SELECT MAX(ID) FROM RPG_CLASS").getSingleResult();
            if (maxId != null) {
                long nextId = ((Number) maxId).longValue() + 1;
                entityManager.createNativeQuery("ALTER TABLE RPG_CLASS ALTER COLUMN ID RESTART WITH " + nextId)
                        .executeUpdate();
                log.info("Reset RPG_CLASS identity to {}", nextId);
            }
        } catch (Exception e) {
            log.warn("Could not reset RPG_CLASS identity: {}", e.getMessage());
        }

        try (Statement stmt = backupConn.createStatement();
             ResultSet rs = stmt.executeQuery(
                 "SELECT rc.NAME, rc.BASE_ATTACK_BONUS_PROGRESSION, rc.FORTITUDE_SAVE_PROGRESSION, " +
                 "rc.REFLEX_SAVE_PROGRESSION, rc.WILL_SAVE_PROGRESSION, rc.DESCRIPTION, " +
                 "rc.CASTER_TYPE, rc.SPELLCASTING_ABILITY, rc.SKILL_POINTS_PER_LEVEL, " +
                 "d.NUMBER as DICE_NUMBER, d.TYPE as DICE_TYPE " +
                 "FROM RPG_CLASS rc LEFT JOIN DICE d ON rc.DICE_ID = d.DICE_ID")) {

            while (rs.next()) {
                String name = rs.getString("NAME");
                if (rpgClassRepository.findFirstByName(name).isEmpty()) {
                    log.info("Creating missing RPG class: {}", name);
                    ai.elthoria.models.Dice hitDice = null;
                    String diceType = rs.getString("DICE_TYPE");
                    if (diceType != null) {
                        hitDice = ai.elthoria.models.Dice.builder()
                                .number(rs.getInt("DICE_NUMBER"))
                                .type(ai.elthoria.models.Dice.DiceType.valueOf(diceType))
                                .build();
                    }

                    String babStr = rs.getString("BASE_ATTACK_BONUS_PROGRESSION");
                    String fortStr = rs.getString("FORTITUDE_SAVE_PROGRESSION");
                    String refStr = rs.getString("REFLEX_SAVE_PROGRESSION");
                    String willStr = rs.getString("WILL_SAVE_PROGRESSION");
                    String casterTypeStr = rs.getString("CASTER_TYPE");
                    String spellAbilStr = rs.getString("SPELLCASTING_ABILITY");

                    ai.elthoria.models.RPGClass newClass = ai.elthoria.models.RPGClass.builder()
                            .name(name)
                            .description(rs.getString("DESCRIPTION"))
                            .hitDice(hitDice)
                            .baseAttackBonusProgression(babStr != null ?
                                    ai.elthoria.models.BaseAttackBonusProgression.valueOf(babStr) : null)
                            .fortitudeSaveProgression(fortStr != null ?
                                    ai.elthoria.models.items.SavingThrowProgression.valueOf(fortStr) : null)
                            .reflexSaveProgression(refStr != null ?
                                    ai.elthoria.models.items.SavingThrowProgression.valueOf(refStr) : null)
                            .willSaveProgression(willStr != null ?
                                    ai.elthoria.models.items.SavingThrowProgression.valueOf(willStr) : null)
                            .casterType(casterTypeStr != null ?
                                    ai.elthoria.models.CasterType.valueOf(casterTypeStr) : null)
                            .spellcastingAbility(spellAbilStr != null ?
                                    ai.elthoria.models.AbilityType.valueOf(spellAbilStr) : null)
                            .skillPointsPerLevel(rs.getInt("SKILL_POINTS_PER_LEVEL"))
                            .build();
                    rpgClassRepository.save(newClass);
                    entityManager.flush();
                }
            }
        }
    }

    /**
     * Ensure all items from the backup exist in the current database.
     * Creates each item in its own transaction to isolate PK failures.
     */
    private void ensureItemsFromBackupSafe(Connection backupConn,
            ai.elthoria.repositories.ItemRepository itemRepository) throws Exception {

        // First collect all items we need to create
        List<Map<String, String>> itemsToCreate = new ArrayList<>();
        try (Statement stmt = backupConn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT NAME, DTYPE, DESCRIPTION, WEIGHT FROM ITEM")) {
            while (rs.next()) {
                Map<String, String> item = new LinkedHashMap<>();
                item.put("name", rs.getString("NAME"));
                item.put("dtype", rs.getString("DTYPE"));
                item.put("description", rs.getString("DESCRIPTION"));
                item.put("weight", String.valueOf(rs.getInt("WEIGHT")));
                itemsToCreate.add(item);
            }
        }

        TransactionTemplate itemTx = new TransactionTemplate(transactionManager);
        itemTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        int created = 0;
        for (Map<String, String> item : itemsToCreate) {
            String name = item.get("name");
            try {
                Boolean exists = itemTx.execute(status -> itemRepository.findFirstByName(name).isPresent());
                if (Boolean.TRUE.equals(exists)) continue;

                itemTx.executeWithoutResult(status -> {
                    String dtype = item.get("dtype");
                    ai.elthoria.models.items.Item newItem;
                    switch (dtype) {
                        case "WEAPON":
                            newItem = new ai.elthoria.models.items.Weapon();
                            break;
                        case "ARMOR":
                            newItem = new ai.elthoria.models.items.Armor();
                            break;
                        case "ACCESSORY":
                            newItem = new ai.elthoria.models.items.Accessory();
                            break;
                        default:
                            newItem = new ai.elthoria.models.items.Accessory();
                            break;
                    }
                    newItem.setName(name);
                    newItem.setDescription(item.get("description"));
                    newItem.setWeight(Integer.parseInt(item.get("weight")));
                    itemRepository.save(newItem);
                });
                created++;
                log.info("Created missing item: {} ({})", name, item.get("dtype"));
            } catch (Exception e) {
                log.debug("Skipped item '{}': {}", name, e.getMessage());
            }
        }
        log.info("Item import complete: {} new items created", created);
    }

    /**
     * Restore a single character from the backup database.
     * Cleans up existing children, then rebuilds all relationships from backup data.
     */
    private void restoreSingleCharacterFromBackup(
            Connection backupConn, long backupCharId, String charName,
            Map<String, Object> backupChar,
            ai.elthoria.services.CharacterService characterService,
            ai.elthoria.repositories.CharacterRepository characterRepository,
            ai.elthoria.repositories.RPGClassRepository rpgClassRepository,
            ai.elthoria.repositories.FeatRepository featRepository,
            ai.elthoria.repositories.BuffRepository buffRepository,
            ai.elthoria.repositories.SpellRepository spellRepository,
            ai.elthoria.repositories.ItemRepository itemRepository,
            ai.elthoria.repositories.StatBlockRepository statBlockRepository,
            ai.elthoria.repositories.InventoryRepository inventoryRepository,
            ai.elthoria.repositories.CharacterSkillRepository characterSkillRepository) throws Exception {

        // Find or create the character in the current DB by name
        entityManager.clear();
        ai.elthoria.models.RPGCharacter tempChar = characterRepository.findByName(charName);
        final Long charId;
        if (tempChar == null) {
            log.info("Character '{}' not found in current DB, creating new", charName);

            // Reset identity sequences to avoid PK collisions
            try {
                Object maxCharId = entityManager.createNativeQuery("SELECT COALESCE(MAX(ID),0) FROM CHARACTERS").getSingleResult();
                entityManager.createNativeQuery("ALTER TABLE CHARACTERS ALTER COLUMN ID RESTART WITH " + (((Number) maxCharId).longValue() + 1)).executeUpdate();
                Object maxSbId = entityManager.createNativeQuery("SELECT COALESCE(MAX(ID),0) FROM STAT_BLOCKS").getSingleResult();
                entityManager.createNativeQuery("ALTER TABLE STAT_BLOCKS ALTER COLUMN ID RESTART WITH " + (((Number) maxSbId).longValue() + 1)).executeUpdate();
                Object maxInvId = entityManager.createNativeQuery("SELECT COALESCE(MAX(ID),0) FROM INVENTORY").getSingleResult();
                entityManager.createNativeQuery("ALTER TABLE INVENTORY ALTER COLUMN ID RESTART WITH " + (((Number) maxInvId).longValue() + 1)).executeUpdate();
            } catch (Exception e) {
                log.debug("Identity reset: {}", e.getMessage());
            }

            ai.elthoria.models.RPGCharacter newChar = new ai.elthoria.models.RPGCharacter();
            newChar.setName(charName);
            // Create empty stat block and inventory so save doesn't fail
            ai.elthoria.models.StatBlock emptySb = ai.elthoria.models.StatBlock.builder().build();
            emptySb.setCharacter(newChar);
            statBlockRepository.save(emptySb);
            newChar.setStatBlock(emptySb);
            ai.elthoria.models.items.Inventory emptyInv = new ai.elthoria.models.items.Inventory();
            inventoryRepository.save(emptyInv);
            newChar.setInventory(emptyInv);
            newChar = characterRepository.save(newChar);
            charId = newChar.getId();
            entityManager.flush();
        } else {
            charId = tempChar.getId();
            // Clean up existing children for this character
            cleanupCharacterChildren(charId);
        }

        log.info("Restoring character '{}' (currentDbId={}, backupId={})", charName, charId, backupCharId);
        entityManager.clear();

        // Reload the bare character — final reference for lambdas
        final ai.elthoria.models.RPGCharacter dbChar = characterRepository.findById(charId).orElse(null);
        if (dbChar == null) return;

        // ── Copy scalar fields from backup ─────────────────────────────
        String alignment = (String) backupChar.get("alignment");
        if (alignment != null) {
            try {
                dbChar.setAlignment(ai.elthoria.models.Alignment.valueOf(alignment));
            } catch (Exception e) {
                log.debug("Could not set alignment '{}': {}", alignment, e.getMessage());
            }
        }
        String description = (String) backupChar.get("description");
        if (description != null) dbChar.setDescription(description);
        dbChar.setUseDoubleWeaponsAsDual((Boolean) backupChar.get("useDoubleWeaponsAsDual"));

        // ── Rebuild StatBlock with Abilities ────────────────────────────
        try (PreparedStatement ps = backupConn.prepareStatement(
                "SELECT HIT_POINTS, ARMOR_CLASS, FORTITUDE_SAVE, REFLEX_SAVE, WILL_SAVE, BASE_SPEED, SPEED, SIZE, TYPE, ALIGNMENT FROM STAT_BLOCKS WHERE ID = ?")) {
            ps.setLong(1, backupCharId); // statBlock ID matches character ID in backup
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ai.elthoria.models.StatBlock newSb = ai.elthoria.models.StatBlock.builder()
                            .hitPoints(rs.getInt("HIT_POINTS"))
                            .armorClass(rs.getInt("ARMOR_CLASS"))
                            .fortitudeSave(rs.getInt("FORTITUDE_SAVE"))
                            .reflexSave(rs.getInt("REFLEX_SAVE"))
                            .willSave(rs.getInt("WILL_SAVE"))
                            .baseSpeed(rs.getInt("BASE_SPEED"))
                            .speed(rs.getInt("SPEED"))
                            .size(rs.getString("SIZE"))
                            .type(rs.getString("TYPE"))
                            .alignment(rs.getString("ALIGNMENT"))
                            .build();
                    newSb.setCharacter(dbChar);

                    // Abilities
                    List<ai.elthoria.models.Ability> abilities = new ArrayList<>();
                    try (PreparedStatement aps = backupConn.prepareStatement(
                            "SELECT TYPE, BASE_SCORE, TOTAL_SCORE FROM ABILITIES WHERE STAT_BLOCK_ID = ?")) {
                        aps.setLong(1, backupCharId);
                        try (ResultSet ars = aps.executeQuery()) {
                            while (ars.next()) {
                                ai.elthoria.models.Ability ability = ai.elthoria.models.Ability.builder()
                                        .type(ai.elthoria.models.AbilityType.valueOf(ars.getString("TYPE")))
                                        .baseScore(ars.getInt("BASE_SCORE"))
                                        .totalScore(ars.getInt("TOTAL_SCORE"))
                                        .build();
                                ability.setStatBlock(newSb);
                                abilities.add(ability);
                            }
                        }
                    }
                    newSb.setAbilities(abilities);

                    statBlockRepository.save(newSb);
                    dbChar.setStatBlock(newSb);
                }
            }
        }

        // ── Rebuild Inventory with Items ────────────────────────────────
        ai.elthoria.models.items.Inventory newInv = new ai.elthoria.models.items.Inventory();
        Set<ai.elthoria.models.items.InventoryItem> items = new HashSet<>();

        try (PreparedStatement ps = backupConn.prepareStatement(
                "SELECT i.NAME, ii.EQUIPPED, ii.QUANTITY FROM INVENTORY_ITEM ii " +
                "JOIN ITEM i ON ii.ITEM_ID = i.ID WHERE ii.INVENTORY_ID = ?")) {
            ps.setLong(1, backupCharId); // inventory ID matches character ID in backup
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String itemName = rs.getString("NAME");
                    boolean equipped = rs.getBoolean("EQUIPPED");
                    int quantity = rs.getInt("QUANTITY");
                    itemRepository.findFirstByName(itemName).ifPresent(realItem -> {
                        ai.elthoria.models.items.InventoryItem ii = ai.elthoria.models.items.InventoryItem.builder()
                                .item(realItem)
                                .equipped(equipped)
                                .quantity(quantity)
                                .build();
                        ii.setInventory(newInv);
                        items.add(ii);
                    });
                }
            }
        }
        newInv.setItems(items);
        inventoryRepository.save(newInv);
        dbChar.setInventory(newInv);

        // ── Rebuild CharacterClasses with SpellBooks ────────────────────
        Set<ai.elthoria.models.CharacterClass> newClasses = new LinkedHashSet<>();

        try (PreparedStatement ps = backupConn.prepareStatement(
                "SELECT cc.ID as CC_ID, cc.LEVEL, cc.SPELL_BOOK_ID, rc.NAME as CLASS_NAME " +
                "FROM CHARACTER_CLASSES cc JOIN RPG_CLASS rc ON cc.RPG_CLASS_ID = rc.ID " +
                "WHERE cc.CHARACTER_ID = ?")) {
            ps.setLong(1, backupCharId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String className = rs.getString("CLASS_NAME");
                    int level = rs.getInt("LEVEL");
                    long sbIdVal = rs.getLong("SPELL_BOOK_ID");
                    boolean hasSpellBook = !rs.wasNull() && sbIdVal > 0;
                    final long finalSbId = sbIdVal;

                    Optional<ai.elthoria.models.RPGClass> realClassOpt = rpgClassRepository.findFirstByName(className);
                    if (realClassOpt.isPresent()) {
                        ai.elthoria.models.RPGClass realClass = realClassOpt.get();
                        ai.elthoria.models.CharacterClass newCc = ai.elthoria.models.CharacterClass.builder()
                                .rpgClass(realClass)
                                .character(dbChar)
                                .level(level)
                                .build();

                        // SpellBook
                        if (hasSpellBook) {
                            try {
                                ai.elthoria.models.SpellBook newSb2 = buildSpellBookFromBackup(
                                        backupConn, finalSbId, dbChar, newCc, spellRepository);
                                newCc.setSpellBook(newSb2);
                            } catch (Exception e) {
                                log.warn("Failed to build spellbook for {} class {}: {}",
                                        charName, className, e.getMessage());
                            }
                        }

                        newClasses.add(newCc);
                    }
                }
            }
        }
        dbChar.getCharacterClasses().clear();
        dbChar.getCharacterClasses().addAll(newClasses);

        // ── Rebuild CharacterFeats ──────────────────────────────────────
        Set<ai.elthoria.models.CharacterFeat> newFeats = new LinkedHashSet<>();
        Set<String> addedFeatNames = new HashSet<>(); // deduplicate

        try (PreparedStatement ps = backupConn.prepareStatement(
                "SELECT f.NAME as FEAT_NAME FROM CHARACTER_FEATS cf " +
                "JOIN FEATS f ON cf.FEAT_ID = f.ID WHERE cf.CHARACTER_ID = ?")) {
            ps.setLong(1, backupCharId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String featName = rs.getString("FEAT_NAME");
                    if (addedFeatNames.contains(featName)) continue;
                    Optional<ai.elthoria.models.Feat> realFeatOpt = featRepository.findFirstByName(featName);
                    if (realFeatOpt.isPresent()) {
                        ai.elthoria.models.CharacterFeat newCf = ai.elthoria.models.CharacterFeat.builder()
                                .character(dbChar)
                                .feat(realFeatOpt.get())
                                .enabled(true)
                                .build();
                        newFeats.add(newCf);
                        addedFeatNames.add(featName);
                    }
                }
            }
        }
        dbChar.getCharacterFeats().clear();
        dbChar.getCharacterFeats().addAll(newFeats);

        // ── Rebuild CharacterBuffs ──────────────────────────────────────
        Set<ai.elthoria.models.CharacterBuff> newBuffs = new LinkedHashSet<>();

        try (PreparedStatement ps = backupConn.prepareStatement(
                "SELECT b.NAME as BUFF_NAME, cb.ENABLED FROM CHARACTER_BUFFS cb " +
                "JOIN BUFFS b ON cb.BUFF_ID = b.ID WHERE cb.CHARACTER_ID = ?")) {
            ps.setLong(1, backupCharId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String buffName = rs.getString("BUFF_NAME");
                    boolean enabled = rs.getBoolean("ENABLED");
                    Optional<ai.elthoria.models.Buff> realBuffOpt = buffRepository.findFirstByName(buffName);
                    if (realBuffOpt.isPresent()) {
                        ai.elthoria.models.CharacterBuff newCb = ai.elthoria.models.CharacterBuff.builder()
                                .character(dbChar)
                                .buff(realBuffOpt.get())
                                .enabled(enabled)
                                .build();
                        newBuffs.add(newCb);
                    }
                }
            }
        }
        dbChar.getCharacterBuffs().clear();
        dbChar.getCharacterBuffs().addAll(newBuffs);

        // ── Rebuild CharacterSkills ─────────────────────────────────────
        Set<ai.elthoria.models.CharacterSkill> newSkills = new LinkedHashSet<>();

        try (PreparedStatement ps = backupConn.prepareStatement(
                "SELECT SKILL_TYPE, RANKS, NOTES FROM CHARACTER_SKILLS WHERE CHARACTER_ID = ?")) {
            ps.setLong(1, backupCharId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String skillTypeStr = rs.getString("SKILL_TYPE");
                    int ranks = rs.getInt("RANKS");
                    String notes = rs.getString("NOTES");

                    try {
                        ai.elthoria.models.CharacterSkill newCs = ai.elthoria.models.CharacterSkill.builder()
                                .character(dbChar)
                                .skillType(ai.elthoria.models.SkillType.valueOf(skillTypeStr))
                                .ranks(ranks)
                                .notes(notes)
                                .build();
                        newSkills.add(newCs);
                    } catch (Exception e) {
                        log.debug("Could not create skill '{}': {}", skillTypeStr, e.getMessage());
                    }
                }
            }
        }
        dbChar.getCharacterSkills().clear();
        dbChar.getCharacterSkills().addAll(newSkills);

        // ── Repair relationships and save ───────────────────────────────
        // Remove skills from character before updateCharacter (it doesn't handle them)
        dbChar.getCharacterSkills().clear();
        dbChar.repairRelationships();
        characterService.updateCharacter(dbChar);

        // Save skills directly via repository (updateCharacter doesn't handle CharacterSkills)
        for (ai.elthoria.models.CharacterSkill skill : newSkills) {
            skill.setCharacter(dbChar);
            characterSkillRepository.save(skill);
        }
        entityManager.flush();

        log.info("Successfully restored '{}': classes={}, feats={}, buffs={}, skills={}, items={}",
                charName, newClasses.size(), newFeats.size(), newBuffs.size(), newSkills.size(), items.size());
    }

    /**
     * Build a SpellBook from backup database data.
     */
    private ai.elthoria.models.SpellBook buildSpellBookFromBackup(
            Connection backupConn, long spellBookId,
            ai.elthoria.models.RPGCharacter owner,
            ai.elthoria.models.CharacterClass charClass,
            ai.elthoria.repositories.SpellRepository spellRepository) throws Exception {

        ai.elthoria.models.SpellBook sb = new ai.elthoria.models.SpellBook();
        sb.setOwner(owner);
        sb.setCharacterClass(charClass);

        // Get spellbook name
        try (PreparedStatement ps = backupConn.prepareStatement(
                "SELECT NAME FROM SPELL_BOOK WHERE ID = ?")) {
            ps.setLong(1, spellBookId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    sb.setName(rs.getString("NAME"));
                }
            }
        }

        // Get spells
        Set<ai.elthoria.models.Spell> spells = new LinkedHashSet<>();
        try (PreparedStatement ps = backupConn.prepareStatement(
                "SELECT s.NAME FROM SPELLBOOK_SPELL sbs JOIN SPELLS s ON sbs.SPELL_ID = s.ID WHERE sbs.SPELLBOOK_ID = ?")) {
            ps.setLong(1, spellBookId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String spellName = rs.getString("NAME");
                    spellRepository.findFirstByName(spellName).ifPresent(spells::add);
                }
            }
        }
        sb.setSpells(spells);

        // Get spells per day
        Set<ai.elthoria.models.SpellsPerDay> spd = new LinkedHashSet<>();
        try (PreparedStatement ps = backupConn.prepareStatement(
                "SELECT SPELL_LEVEL, SPELLS_PER_DAY FROM SPELLS_PER_DAY WHERE SPELLBOOK_ID = ?")) {
            ps.setLong(1, spellBookId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ai.elthoria.models.SpellsPerDay entry = ai.elthoria.models.SpellsPerDay.builder()
                            .spellLevel(rs.getInt("SPELL_LEVEL"))
                            .spellsPerDay(rs.getInt("SPELLS_PER_DAY"))
                            .spellBook(sb)
                            .build();
                    spd.add(entry);
                }
            }
        }
        sb.setSpellsPerDay(spd);

        return sb;
    }
}
