package ai.elthoria.data.wal;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;
import java.util.zip.GZIPOutputStream;

/**
 * Write-Ahead Log service for database backup, recovery, and undo functionality.
 *
 * This service logs ALL database operations to a separate append-only log file
 * AFTER they are committed to the database. This provides:
 * - Complete audit trail of all database changes
 * - Ability to recover from database corruption
 * - Point-in-time recovery capabilities
 * - Undo functionality for recent operations
 * - Debugging and forensics support
 *
 * WAL files are stored in ./data/wal/ directory and automatically rotated
 * when they reach a certain size (default: 100MB).
 */
@Slf4j
@Service
public class WriteAheadLogService {

    @Value("${campaignbuilder.wal.directory:./data/wal}")
    private String walDirectoryPath = "./data/wal";
    private static final String CURRENT_WAL_FILE = "current.wal";
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    @Value("${campaignbuilder.wal.max-size-mb:100}")
    private long maxWalSizeMb;

    @Value("${campaignbuilder.wal.archive.enabled:true}")
    private boolean archiveEnabled;

    @Value("${campaignbuilder.wal.archive.max-archives:5}")
    private int maxArchives;

    /**
     * Whether the nightly archive job runs. Enabled in {@code application.properties};
     * the code default stays off so a bare or test configuration never folds WALs on its
     * own. Archiving tars every rotated WAL, deletes the originals, and drops the oldest
     * archive past {@code max-archives}. Manual archiving is unaffected either way.
     */
    @Value("${campaignbuilder.wal.archive.scheduled:false}")
    private boolean scheduledArchiveEnabled;

    @Value("${campaignbuilder.wal.enabled:true}")
    private boolean walEnabled;

    private final ObjectMapper objectMapper;
    private final AtomicLong sequenceNumber;
    private final ReentrantLock walLock;

    private Path walDirectory;
    private Path currentWalPath;
    private BufferedWriter walWriter;
    private FileChannel walChannel;
    private ExecutorService walExecutor;

    public WriteAheadLogService() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        this.objectMapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);

        this.sequenceNumber = new AtomicLong(0);
        this.walLock = new ReentrantLock();

        // Create async executor for WAL writes (single thread, bounded queue)
        this.walExecutor = new ThreadPoolExecutor(
            1, 1,
            60L, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(1000),
            r -> {
                Thread t = new Thread(r, "wal-async-writer");
                t.setDaemon(true);
                return t;
            },
            new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }

    private long getMaxWalSizeBytes() {
        return maxWalSizeMb * 1024 * 1024;
    }

    @PostConstruct
    public void initialize() {
        if (!walEnabled) {
            log.info("Write-Ahead Log is disabled");
            return;
        }

        try {
            walDirectory = Paths.get(walDirectoryPath);
            Files.createDirectories(walDirectory);

            // Find highest sequence number from existing WAL files
            long maxSeq = recoverSequenceNumber();
            sequenceNumber.set(maxSeq + 1);

            // Open current WAL file
            currentWalPath = walDirectory.resolve(CURRENT_WAL_FILE);
            openWalFile();

            log.info("Write-Ahead Log initialized: directory={}, sequence={}", walDirectory, sequenceNumber.get());

            // Write initialization marker
            writeCheckpoint("WAL service initialized");

        } catch (Exception e) {
            log.error("Failed to initialize Write-Ahead Log", e);
        }
    }

    @PreDestroy
    public void shutdown() {
        if (!walEnabled) {
            return;
        }

        walExecutor.shutdown();
        try {
            if (!walExecutor.awaitTermination(10, TimeUnit.SECONDS)) {
                log.warn("WAL executor did not terminate in time, forcing shutdown");
                walExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            log.error("Interrupted while waiting for WAL executor shutdown", e);
            walExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }

        walLock.lock();
        try {
            writeCheckpoint("WAL service shutting down");
            closeWalFile();
            log.info("Write-Ahead Log shut down successfully");
        } catch (Exception e) {
            log.error("Error shutting down Write-Ahead Log", e);
        } finally {
            walLock.unlock();
        }
    }

    /**
     * Periodic task to create WAL archives (runs daily at 3 AM).
     *
     * <p>Gated on {@code campaignbuilder.wal.archive.scheduled}. With it off, the only
     * archives created are the ones someone asks for.
     */
    @Scheduled(cron = "0 0 3 * * *")
    public void scheduledArchiveCreation() {
        if (!walEnabled || !archiveEnabled || !scheduledArchiveEnabled) {
            return;
        }

        try {
            log.info("Starting scheduled WAL archive creation");
            createArchive();
        } catch (Exception e) {
            log.error("Failed to create scheduled WAL archive", e);
        }
    }

    /**
     * Log a database operation to the WAL
     */
    public void logOperation(String entityType, WALOperationType operationType,
                            Long entityId, Object entity, Object previousEntity) {
        logOperation(entityType, operationType, entityId, entity, previousEntity, null);
    }

    /**
     * Log a database operation to the WAL with notes.
     * This method queues the write asynchronously to avoid blocking database operations.
     */
    public void logOperation(String entityType, WALOperationType operationType,
                            Long entityId, Object entity, Object previousEntity, String notes) {
        if (!walEnabled) {
            return;
        }

        walExecutor.submit(() -> {
            walLock.lock();
            try {
                // Serialize entity to JSON
                String entityData = null;
                String previousData = null;

                if (entity != null) {
                    try {
                        entityData = objectMapper.writeValueAsString(entity);
                    } catch (Exception e) {
                        log.warn("Failed to serialize entity for WAL: {}", e.getMessage());
                        entityData = "{\"error\": \"serialization_failed\"}";
                    }
                }

                if (previousEntity != null) {
                    try {
                        previousData = objectMapper.writeValueAsString(previousEntity);
                    } catch (Exception e) {
                        log.warn("Failed to serialize previous entity for WAL: {}", e.getMessage());
                    }
                }

                // Create WAL entry
                WALEntry entry = WALEntry.builder()
                        .sequenceNumber(sequenceNumber.getAndIncrement())
                        .timestamp(LocalDateTime.now())
                        .entityType(entityType)
                        .operationType(operationType)
                        .entityId(entityId)
                        .entityData(entityData)
                        .previousData(previousData)
                        .notes(notes)
                        .threadName(Thread.currentThread().getName())
                        .build();

                // Calculate checksum
                entry.calculateChecksum();

                // Write to WAL file
                writeEntry(entry);

                // Check if rotation needed
                checkRotation();

            } catch (Exception e) {
                log.error("Failed to log WAL operation: entityType={}, operation={}, id={}",
                         entityType, operationType, entityId, e);
            } finally {
                walLock.unlock();
            }
        });
    }

    /**
     * Write a checkpoint marker to the WAL
     */
    public void writeCheckpoint(String notes) {
        if (!walEnabled) {
            return;
        }

        walLock.lock();
        try {
            WALEntry entry = WALEntry.builder()
                    .sequenceNumber(sequenceNumber.getAndIncrement())
                    .timestamp(LocalDateTime.now())
                    .entityType("CHECKPOINT")
                    .operationType(WALOperationType.CHECKPOINT)
                    .notes(notes)
                    .threadName(Thread.currentThread().getName())
                    .build();

            entry.calculateChecksum();
            writeEntry(entry);

        } catch (Exception e) {
            log.error("Failed to write checkpoint", e);
        } finally {
            walLock.unlock();
        }
    }

    /**
     * Force rotation of the current WAL file
     */
    public void rotateWalFile() {
        if (!walEnabled) {
            return;
        }

        walLock.lock();
        try {
            log.info("Manually rotating WAL file");
            performRotation();
        } catch (Exception e) {
            log.error("Failed to rotate WAL file", e);
        } finally {
            walLock.unlock();
        }
    }

    /**
     * Compress old WAL files to save space
     */
    public void compressOldWalFiles() {
        if (!walEnabled) {
            return;
        }

        try {
            Files.list(walDirectory)
                    .filter(path -> path.toString().endsWith(".wal"))
                    .filter(path -> !path.equals(currentWalPath))
                    .filter(path -> !path.toString().endsWith(".gz"))
                    .forEach(this::compressFile);
        } catch (Exception e) {
            log.error("Failed to compress old WAL files", e);
        }
    }

    /**
     * Create a consolidated archive of all compressed WAL files
     */
    public Path createArchive() throws IOException {
        if (!walEnabled || !archiveEnabled) {
            throw new IllegalStateException("WAL archiving is disabled");
        }

        String timestamp = LocalDateTime.now().format(TIMESTAMP_FORMAT);
        String archiveName = "wal-archive-" + timestamp + ".tar.gz";
        Path archivePath = walDirectory.resolve(archiveName);

        log.info("Creating WAL archive: {}", archiveName);

        List<Path> walFiles = Files.list(walDirectory)
                .filter(path -> path.toString().endsWith(".wal.gz"))
                .filter(path -> !path.getFileName().toString().startsWith("wal-archive-"))
                .sorted()
                .collect(Collectors.toList());

        if (walFiles.isEmpty()) {
            log.warn("No compressed WAL files to archive");
            return null;
        }

        try {
            List<String> command = new ArrayList<>();
            command.add("tar");
            command.add("-czf");
            // Use just the filename since we set the working directory to walDirectory
            command.add(archiveName);
            walFiles.forEach(path -> command.add(path.getFileName().toString()));

            ProcessBuilder pb = new ProcessBuilder(command);
            pb.directory(walDirectory.toFile());
            pb.redirectErrorStream(true);

            Process process = pb.start();
            int exitCode = process.waitFor();

            if (exitCode != 0) {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream()))) {
                    String error = reader.lines().collect(Collectors.joining("\n"));
                    throw new IOException("tar command failed with exit code " + exitCode + ": " + error);
                }
            }

            long archiveSize = Files.size(archivePath);
            log.info("Created WAL archive: {} ({} bytes, {} files)", archiveName, archiveSize, walFiles.size());

            // Delete individual compressed files that were archived
            for (Path walFile : walFiles) {
                try {
                    Files.delete(walFile);
                } catch (IOException e) {
                    log.warn("Failed to delete archived WAL file: {}", walFile, e);
                }
            }

            cleanupOldArchives();
            return archivePath;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Archive creation interrupted", e);
        }
    }

    /**
     * Get current WAL statistics
     */
    public WALStats getStats() {
        if (!walEnabled) {
            return new WALStats(0, 0, 0, 0, "DISABLED");
        }

        walLock.lock();
        try {
            long currentSize = 0;
            if (Files.exists(currentWalPath)) {
                currentSize = Files.size(currentWalPath);
            }

            long totalFiles = Files.list(walDirectory)
                    .filter(path -> path.toString().endsWith(".wal") ||
                                  path.toString().endsWith(".wal.gz"))
                    .count();

            long totalSize = Files.list(walDirectory)
                    .filter(path -> path.toString().endsWith(".wal") ||
                                  path.toString().endsWith(".wal.gz"))
                    .mapToLong(path -> {
                        try {
                            return Files.size(path);
                        } catch (IOException e) {
                            return 0;
                        }
                    })
                    .sum();

            return new WALStats(
                    sequenceNumber.get(),
                    currentSize,
                    totalFiles,
                    totalSize,
                    currentWalPath.toString()
            );

        } catch (Exception e) {
            log.error("Failed to get WAL stats", e);
            return new WALStats(0, 0, 0, 0, "ERROR");
        } finally {
            walLock.unlock();
        }
    }

    /**
     * Get the current sequence number
     */
    public long getCurrentSequence() {
        return sequenceNumber.get();
    }

    /**
     * Check if WAL is enabled
     */
    public boolean isEnabled() {
        return walEnabled;
    }

    // ========== Private Helper Methods ==========

    private void openWalFile() throws IOException {
        FileOutputStream fos = new FileOutputStream(currentWalPath.toFile(), true);
        walChannel = fos.getChannel();
        walWriter = new BufferedWriter(new OutputStreamWriter(fos, StandardCharsets.UTF_8));
    }

    private void closeWalFile() {
        try {
            if (walWriter != null) {
                walWriter.flush();
                walWriter.close();
            }
            if (walChannel != null) {
                walChannel.close();
            }
        } catch (IOException e) {
            log.error("Error closing WAL file", e);
        }
    }

    private void writeEntry(WALEntry entry) throws IOException {
        if (walWriter == null || walChannel == null || !walChannel.isOpen()) {
            log.warn("WAL stream was closed, reopening...");
            openWalFile();
        }

        String json = objectMapper.writeValueAsString(entry);
        walWriter.write(json);
        walWriter.newLine();
        walWriter.flush();

        // Force fsync to ensure durability
        walChannel.force(true);
    }

    private void checkRotation() throws IOException {
        if (Files.size(currentWalPath) >= getMaxWalSizeBytes()) {
            log.info("WAL file size exceeded {}MB, rotating", maxWalSizeMb);
            performRotation();
        }
    }

    private void performRotation() throws IOException {
        // Write rotation marker
        WALEntry rotationMarker = WALEntry.builder()
                .sequenceNumber(sequenceNumber.getAndIncrement())
                .timestamp(LocalDateTime.now())
                .entityType("ROTATION")
                .operationType(WALOperationType.ROTATION_MARKER)
                .notes("WAL file rotation")
                .threadName(Thread.currentThread().getName())
                .build();
        rotationMarker.calculateChecksum();
        writeEntry(rotationMarker);

        // Close current file
        closeWalFile();

        // Rename current file with timestamp
        String timestamp = LocalDateTime.now().format(TIMESTAMP_FORMAT);
        String rotatedName = "wal-" + timestamp + ".wal";
        Path rotatedPath = walDirectory.resolve(rotatedName);
        Files.move(currentWalPath, rotatedPath);

        log.info("Rotated WAL file to: {}", rotatedName);

        // Open new current file
        openWalFile();

        // Compress rotated file in background
        new Thread(() -> compressFile(rotatedPath), "wal-compressor").start();
    }

    private void compressFile(Path source) {
        try {
            Path dest = Paths.get(source.toString() + ".gz");
            log.info("Compressing WAL file: {} -> {}", source.getFileName(), dest.getFileName());

            try (FileInputStream fis = new FileInputStream(source.toFile());
                 GZIPOutputStream gzos = new GZIPOutputStream(new FileOutputStream(dest.toFile()))) {

                byte[] buffer = new byte[8192];
                int len;
                while ((len = fis.read(buffer)) > 0) {
                    gzos.write(buffer, 0, len);
                }
            }

            Files.delete(source);
            log.info("Compressed and deleted original: {}", source.getFileName());

        } catch (Exception e) {
            log.error("Failed to compress WAL file: {}", source, e);
        }
    }

    private long recoverSequenceNumber() {
        AtomicLong maxSeq = new AtomicLong(0);
        try {
            if (!Files.exists(walDirectory)) {
                return 0;
            }

            Files.list(walDirectory)
                    .filter(path -> path.toString().endsWith(".wal"))
                    .forEach(path -> {
                        try (BufferedReader reader = Files.newBufferedReader(path)) {
                            String line;
                            while ((line = reader.readLine()) != null) {
                                try {
                                    WALEntry entry = objectMapper.readValue(line, WALEntry.class);
                                    if (entry.getSequenceNumber() > maxSeq.get()) {
                                        maxSeq.set(entry.getSequenceNumber());
                                    }
                                } catch (Exception ignored) {
                                    // Skip malformed entries
                                }
                            }
                        } catch (Exception e) {
                            log.warn("Error reading WAL file during recovery: {}", path, e);
                        }
                    });
        } catch (Exception e) {
            log.error("Error recovering sequence number", e);
        }
        return maxSeq.get();
    }

    private void cleanupOldArchives() {
        try {
            List<Path> archives = Files.list(walDirectory)
                    .filter(path -> path.getFileName().toString().startsWith("wal-archive-"))
                    .filter(path -> path.toString().endsWith(".tar.gz"))
                    .sorted((a, b) -> {
                        try {
                            return Long.compare(
                                Files.getLastModifiedTime(b).toMillis(),
                                Files.getLastModifiedTime(a).toMillis()
                            );
                        } catch (IOException e) {
                            return 0;
                        }
                    })
                    .collect(Collectors.toList());

            if (archives.size() > maxArchives) {
                log.info("Found {} WAL archives, keeping only {}", archives.size(), maxArchives);
                List<Path> toDelete = archives.subList(maxArchives, archives.size());

                for (Path archive : toDelete) {
                    try {
                        Files.delete(archive);
                        log.info("Deleted old WAL archive: {}", archive.getFileName());
                    } catch (IOException e) {
                        log.error("Failed to delete old archive: {}", archive, e);
                    }
                }
            }

        } catch (Exception e) {
            log.error("Error cleaning up old WAL archives", e);
        }
    }

    // ========== Stats Class ==========

    public static class WALStats {
        public final long currentSequence;
        public final long currentFileSize;
        public final long totalFiles;
        public final long totalSize;
        public final String currentFile;

        public WALStats(long currentSequence, long currentFileSize, long totalFiles,
                       long totalSize, String currentFile) {
            this.currentSequence = currentSequence;
            this.currentFileSize = currentFileSize;
            this.totalFiles = totalFiles;
            this.totalSize = totalSize;
            this.currentFile = currentFile;
        }
    }
}
