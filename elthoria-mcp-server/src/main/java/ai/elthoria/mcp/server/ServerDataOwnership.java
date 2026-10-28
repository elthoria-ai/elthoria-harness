package ai.elthoria.mcp.server;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** One JVM/POSIX ownership protocol for product and ordinary default-datasource stdio. */
final class ServerDataOwnership implements AutoCloseable {
    static final String LOCK_ENV = "ELTHORIA_SERVER_DATA_LOCK";
    static final String LOCK_FILE = ".elthoria-server.lock";

    // POSIX record locks belong to the process: closing ANY descriptor for the same
    // inode can drop another owner's lock. Both entry paths must check this guard
    // BEFORE opening a second descriptor, not just catch OverlappingFileLockException.
    private static final Map<Path, ServerDataOwnership> OWNED_DATA = new HashMap<>();
    private static final Set<Object> OWNED_INODES = new HashSet<>();
    private final Path data;
    private final Object inode;
    private final FileChannel channel;
    private final FileLock lock;

    private ServerDataOwnership(Path data, Object inode, FileChannel channel, FileLock lock) {
        this.data = data;
        this.inode = inode;
        this.channel = channel;
        this.lock = lock;
    }

    /** The wrapper sets this only for stdio with its default datasource and no opt-out. */
    static ServerDataOwnership prepareOrdinary(Map<String, String> env) throws IOException {
        String value = env.get(LOCK_ENV);
        if (value == null) {
            return null;
        }
        if (value.isBlank() || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("Invalid " + LOCK_ENV);
        }
        Path path = Path.of(value);
        if (!path.isAbsolute() || path.getFileName() == null || !LOCK_FILE.equals(path.getFileName().toString())) {
            throw new IllegalArgumentException(LOCK_ENV + " must be an absolute data ownership lock path");
        }
        rejectSymlinks(path);
        return acquire(path.getParent());
    }

    static synchronized ServerDataOwnership acquire(Path suppliedData) throws IOException {
        if (!suppliedData.isAbsolute()) {
            throw new IllegalArgumentException("Data ownership directory must be absolute");
        }
        rejectSymlinks(suppliedData);
        Path data = suppliedData.normalize();
        Path path = data.resolve(LOCK_FILE);
        rejectSymlinks(path);
        Object existingInode = inodeIfPresent(path);
        if (OWNED_DATA.containsKey(data) || (existingInode != null && OWNED_INODES.contains(existingInode))) {
            throw alreadyOwned();
        }
        Files.createDirectories(data, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
        rejectSymlinks(path);
        // Recheck after directory creation, still before opening any lock descriptor.
        existingInode = inodeIfPresent(path);
        if (existingInode != null && OWNED_INODES.contains(existingInode)) {
            throw alreadyOwned();
        }
        FileChannel channel = FileChannel.open(path,
                Set.of(StandardOpenOption.CREATE, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS),
                PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
        try {
            FileLock lock;
            try {
                lock = channel.tryLock();
            } catch (OverlappingFileLockException overlapping) {
                throw alreadyOwned();
            }
            if (lock == null) {
                throw alreadyOwned();
            }
            // A refused contender must not change the current owner's permissions/state.
            Files.setPosixFilePermissions(data, PosixFilePermissions.fromString("rwx------"));
            Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-------"));
            Object inode = inodeIfPresent(path);
            ServerDataOwnership owner = new ServerDataOwnership(data, inode, channel, lock);
            OWNED_DATA.put(data, owner);
            if (inode != null) {
                OWNED_INODES.add(inode);
            }
            return owner;
        } catch (IOException | RuntimeException failure) {
            try {
                channel.close();
            } catch (IOException closingFailure) {
                failure.addSuppressed(closingFailure);
            }
            throw failure;
        }
    }

    private static Object inodeIfPresent(Path path) throws IOException {
        if (!Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
            return null;
        }
        BasicFileAttributes attributes = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        if (!attributes.isRegularFile()) {
            throw new IOException("Elthoria data ownership lock must be a regular file");
        }
        return attributes.fileKey();
    }

    private static void rejectSymlinks(Path path) throws IOException {
        for (Path current = path; current != null; current = current.getParent()) {
            if (Files.isSymbolicLink(current)) {
                throw new IOException("Refusing symbolic-link data ownership path");
            }
        }
    }

    private static IOException alreadyOwned() {
        return new IOException("Another Elthoria server already owns the data directory");
    }

    @Override
    public void close() throws IOException {
        synchronized (ServerDataOwnership.class) {
            if (!channel.isOpen()) {
                return; // A stale close must not clear a later owner's guard.
            }
            // Never unlink/replace the inode, even on startup failure or normal shutdown.
            try {
                if (lock.isValid()) {
                    lock.release();
                }
            } finally {
                try {
                    channel.close();
                } finally {
                    if (!channel.isOpen()) {
                        OWNED_DATA.remove(data, this);
                        if (inode != null) {
                            OWNED_INODES.remove(inode);
                        }
                    }
                }
            }
        }
    }
}
