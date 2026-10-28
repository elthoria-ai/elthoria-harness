package ai.elthoria.contentio;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Filesystem-backed host adapter for immutable content archives.
 *
 * <p>Each archive is published as one atomically moved directory containing
 * {@code metadata.json} and canonical {@code bundle.json}. Incomplete writes
 * remain hidden under a dot-prefixed staging directory and are removed before
 * the operation returns.</p>
 */
public final class FileSystemContentArchiveStore implements ContentArchiveStore {

    static final String METADATA_FILE = "metadata.json";
    static final String BUNDLE_FILE = "bundle.json";
    private static final String PENDING_PREFIX = ".pending-";
    private static final String DELETING_PREFIX = ".deleting-";

    private final Path root;
    private final ObjectMapper objectMapper;

    public FileSystemContentArchiveStore(Path root, ObjectMapper objectMapper) {
        this.root = Objects.requireNonNull(root, "root")
                .toAbsolutePath()
                .normalize();
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper").copy();
    }

    public Path root() {
        return root;
    }

    @Override
    public void save(ContentArchive archive) {
        Objects.requireNonNull(archive, "archive");
        String archiveId = ContentArchiveMetadata.requireArchiveId(archive.metadata().id());
        Path archiveRoot = ensureRoot();
        Path destination = resolveArchive(archiveId);
        if (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) {
            throw alreadyExists(archiveId);
        }

        Path staging = null;
        try {
            staging = Files.createTempDirectory(archiveRoot, PENDING_PREFIX);
            writeNew(staging.resolve(METADATA_FILE),
                    objectMapper.writeValueAsBytes(archive.metadata()));
            writeNew(staging.resolve(BUNDLE_FILE), archive.content());
            try {
                Files.move(staging, destination, StandardCopyOption.ATOMIC_MOVE);
                staging = null;
            } catch (FileAlreadyExistsException exception) {
                throw alreadyExists(archiveId, exception);
            } catch (AtomicMoveNotSupportedException exception) {
                throw storeFailure(
                        archiveId,
                        "Archive filesystem does not support atomic publication",
                        exception);
            }
        } catch (ContentArchiveException exception) {
            throw exception;
        } catch (IOException exception) {
            throw storeFailure(archiveId, "Could not save content archive", exception);
        } finally {
            if (staging != null) {
                deleteQuietly(staging);
            }
        }
    }

    @Override
    public List<ContentArchiveMetadata> list() {
        Path archiveRoot = ensureRoot();
        List<ContentArchiveMetadata> result = new ArrayList<>();
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(archiveRoot)) {
            for (Path entry : entries) {
                String name = entry.getFileName().toString();
                if (!ContentArchiveMetadata.isValidArchiveId(name)) {
                    continue;
                }
                requireArchiveDirectory(entry, name);
                result.add(readMetadata(entry, name));
            }
            return List.copyOf(result);
        } catch (ContentArchiveException exception) {
            throw exception;
        } catch (IOException exception) {
            throw storeFailure(null, "Could not list content archives", exception);
        }
    }

    @Override
    public Optional<ContentArchive> find(String archiveId) {
        String validId = ContentArchiveMetadata.requireArchiveId(archiveId);
        ensureRoot();
        Path archiveDirectory = resolveArchive(validId);
        if (!Files.exists(archiveDirectory, LinkOption.NOFOLLOW_LINKS)) {
            return Optional.empty();
        }
        requireArchiveDirectory(archiveDirectory, validId);
        ContentArchiveMetadata metadata = readMetadata(archiveDirectory, validId);
        if (!validId.equals(metadata.id())) {
            throw corrupt(validId, "Archive directory does not match metadata id", null);
        }

        Path bundlePath = archiveDirectory.resolve(BUNDLE_FILE);
        requireRegularFile(bundlePath, validId, BUNDLE_FILE);
        try {
            return Optional.of(new ContentArchive(metadata, Files.readAllBytes(bundlePath)));
        } catch (ContentArchiveException exception) {
            throw exception;
        } catch (IllegalArgumentException exception) {
            throw corrupt(validId, "Archive content does not match its metadata", exception);
        } catch (IOException exception) {
            throw storeFailure(validId, "Could not read archive content", exception);
        }
    }

    @Override
    public boolean delete(String archiveId) {
        String validId = ContentArchiveMetadata.requireArchiveId(archiveId);
        Path archiveRoot = ensureRoot();
        Path archiveDirectory = resolveArchive(validId);
        if (!Files.exists(archiveDirectory, LinkOption.NOFOLLOW_LINKS)) {
            return false;
        }
        requireArchiveDirectory(archiveDirectory, validId);

        Path tombstone = archiveRoot.resolve(DELETING_PREFIX + validId + "-" + UUID.randomUUID());
        try {
            try {
                Files.move(archiveDirectory, tombstone, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                throw storeFailure(
                        validId,
                        "Archive filesystem does not support atomic deletion",
                        exception);
            }
            deleteTree(tombstone);
            return true;
        } catch (ContentArchiveException exception) {
            throw exception;
        } catch (IOException exception) {
            throw storeFailure(validId, "Could not delete content archive", exception);
        }
    }

    private Path ensureRoot() {
        try {
            Files.createDirectories(root);
            if (Files.isSymbolicLink(root)
                    || !Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) {
                throw storeFailure(null, "Archive root must be a real directory", null);
            }
            return root;
        } catch (ContentArchiveException exception) {
            throw exception;
        } catch (IOException exception) {
            throw storeFailure(null, "Could not initialize archive root", exception);
        }
    }

    private Path resolveArchive(String archiveId) {
        Path resolved = root.resolve(archiveId).normalize();
        if (!resolved.getParent().equals(root)) {
            throw new ContentArchiveException(
                    ContentArchiveError.INVALID_ARCHIVE_ID,
                    archiveId,
                    "Archive id does not resolve directly below the archive root");
        }
        return resolved;
    }

    private void requireArchiveDirectory(Path directory, String archiveId) {
        if (Files.isSymbolicLink(directory)
                || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
            throw corrupt(archiveId, "Archive path must be a real directory", null);
        }
    }

    private void requireRegularFile(Path file, String archiveId, String name) {
        if (Files.isSymbolicLink(file)
                || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw corrupt(archiveId, "Archive is missing a regular " + name, null);
        }
    }

    private ContentArchiveMetadata readMetadata(Path directory, String archiveId) {
        Path metadataPath = directory.resolve(METADATA_FILE);
        requireRegularFile(metadataPath, archiveId, METADATA_FILE);
        try {
            return objectMapper.readValue(metadataPath.toFile(), ContentArchiveMetadata.class);
        } catch (IOException | IllegalArgumentException exception) {
            throw corrupt(archiveId, "Archive metadata is invalid", exception);
        }
    }

    private static void writeNew(Path file, byte[] content) throws IOException {
        try (FileChannel channel = FileChannel.open(
                file,
                StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE)) {
            ByteBuffer buffer = ByteBuffer.wrap(content);
            while (buffer.hasRemaining()) {
                channel.write(buffer);
            }
            channel.force(true);
        }
    }

    private void deleteTree(Path directory) throws IOException {
        Path normalized = directory.toAbsolutePath().normalize();
        if (!normalized.getParent().equals(root)) {
            throw new IOException("Refusing to delete path outside archive root");
        }
        try (Stream<Path> paths = Files.walk(normalized)) {
            List<Path> ordered = paths.sorted(Comparator.reverseOrder()).toList();
            for (Path path : ordered) {
                Files.deleteIfExists(path);
            }
        }
    }

    private void deleteQuietly(Path directory) {
        try {
            deleteTree(directory);
        } catch (IOException ignored) {
            // Preserve the original failure. Dot-prefixed staging remains invisible
            // to archive discovery and can be removed by an operator if needed.
        }
    }

    private static ContentArchiveException alreadyExists(String archiveId) {
        return alreadyExists(archiveId, null);
    }

    private static ContentArchiveException alreadyExists(
            String archiveId,
            Throwable cause) {
        return new ContentArchiveException(
                ContentArchiveError.ALREADY_EXISTS,
                archiveId,
                "Content archive already exists: " + archiveId,
                cause);
    }

    private static ContentArchiveException corrupt(
            String archiveId,
            String message,
            Throwable cause) {
        return new ContentArchiveException(
                ContentArchiveError.CORRUPT_ARCHIVE,
                archiveId,
                message,
                cause);
    }

    private static ContentArchiveException storeFailure(
            String archiveId,
            String message,
            Throwable cause) {
        return new ContentArchiveException(
                ContentArchiveError.STORE_FAILURE,
                archiveId,
                message,
                cause);
    }
}
