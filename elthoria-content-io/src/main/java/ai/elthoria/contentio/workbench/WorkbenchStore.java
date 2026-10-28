package ai.elthoria.contentio.workbench;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SecureDirectoryStream;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributeView;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Folder-scoped immutable revision store. Cooperating JVMs/processes serialize through one lock.
 * File reads/writes/rename use NOFOLLOW directory handles (no unsafe non-POSIX fallback).
 * Interrupted writes can leave empty revision directories, but never a partial manifest.
 */
public final class WorkbenchStore {
    @FunctionalInterface public interface IOOperation<T> { T run() throws IOException; }
    private static final ConcurrentHashMap<Path, ReentrantLock> LOCKS = new ConcurrentHashMap<>();
    private final Path workspace;
    private final WorkbenchCodec codec;

    public WorkbenchStore(Path workspace, WorkbenchCodec codec) throws IOException {
        Files.createDirectories(workspace);
        this.workspace = workspace.toRealPath();
        this.codec = codec;
        locked(() -> { directory(Path.of("data/content")); return null; });
    }
    public Path workspace() { return workspace; }
    public <T> T locked(IOOperation<T> operation) throws IOException {
        ReentrantLock local = LOCKS.computeIfAbsent(workspace, ignored -> new ReentrantLock());
        local.lock();
        try (SecureDirectoryStream<Path> root = openDirectory(workspace);
             SeekableByteChannel channel = root.newByteChannel(Path.of(".content-workbench.lock"),
                     Set.of(StandardOpenOption.CREATE, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS))) {
            if (!(channel instanceof FileChannel file)) throw new IOException("Filesystem must support file locks");
            try (FileLock ignored = file.lock()) { return operation.run(); }
        } finally { local.unlock(); }
    }
    public static String id(String id) {
        if (id == null || !id.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,95}")) throw new IllegalArgumentException("Invalid workbench identifier");
        return id;
    }
    private static String collection(String name) {
        if (!Set.of("sources", "profiles", "runs", "library", "previews").contains(name)) throw new IllegalArgumentException("Invalid collection");
        return name;
    }
    public Path manifest(String collection, String id, int revision) {
        if (revision < 1) throw new IllegalArgumentException("Revision must be positive");
        return Path.of("data/content", collection(collection), id(id), Integer.toString(revision), "manifest.json");
    }
    /** Must be called within locked() for optimistic concurrency. */
    public <T> void append(String collection, String id, int expectedRevision, T value) throws IOException {
        if (latest(collection, id) != expectedRevision) throw new IOException("Revision conflict: expected " + expectedRevision + " for " + id);
        immutable(manifest(collection, id, expectedRevision + 1), codec.encode(value));
    }
    public int latest(String collection, String id) throws IOException {
        int latest = 0;
        for (String child : children(Path.of("data/content", collection(collection), id(id)))) {
            if (!child.matches("[1-9][0-9]{0,8}")) continue;
            int revision = Integer.parseInt(child);
            if (exists(manifest(collection, id, revision))) latest = Math.max(latest, revision);
        }
        return latest;
    }
    public List<Integer> revisions(String collection, String id) throws IOException {
        List<Integer> revisions = new ArrayList<>();
        for (String child : children(Path.of("data/content", collection(collection), id(id)))) {
            if (child.matches("[1-9][0-9]{0,8}")) {
                int revision = Integer.parseInt(child);
                if (exists(manifest(collection, id, revision))) revisions.add(revision);
            }
        }
        revisions.sort(Comparator.naturalOrder()); return List.copyOf(revisions);
    }
    public List<String> ids(String collection) throws IOException {
        List<String> ids = new ArrayList<>();
        for (String child : children(Path.of("data/content", collection(collection)))) {
            id(child);
            if (latest(collection, child) > 0) ids.add(child);
        }
        ids.sort(Comparator.naturalOrder()); return List.copyOf(ids);
    }
    /**
     * Bounded catalog for indexing. Call inside locked(); this does not read manifest content.
     * One shared budget charges every collection and ID-directory entry before inspecting it,
     * including pending entries, non-directories and revisions without a manifest. Manifest
     * lookups use anchored NOFOLLOW handles, not another directory enumeration or latest() scan.
     * maxEntries must be 1..4096; exceeding the total fails without returning a partial catalog.
     * IDs and revisions are sorted, immutable, and omitted when no committed revision exists.
     */
    public Map<String, List<Integer>> revisionCatalog(String collection, int maxEntries) throws IOException {
        String group = collection(collection);
        if (maxEntries < 1 || maxEntries > 4096) throw new IOException("Revision catalog limits outside supported bounds");
        return withDirectory(Path.of("data/content"), content -> {
            Path collectionName = Path.of(group);
            BasicFileAttributes collectionAttributes;
            try { collectionAttributes = attributes(content, collectionName); }
            catch (java.nio.file.NoSuchFileException missing) { return Map.of(); }
            if (!collectionAttributes.isDirectory()) throw new IOException("Workbench collection must be a directory without symlinks");
            Map<String, List<Integer>> catalog = new TreeMap<>();
            int visited = 0;
            try (SecureDirectoryStream<Path> entries = content.newDirectoryStream(collectionName, LinkOption.NOFOLLOW_LINKS)) {
                for (Path entry : entries) {
                    if (++visited > maxEntries) throw new IOException("Revision catalog entry limit exceeded");
                    Path name = entry.getFileName();
                    BasicFileAttributes entryAttributes = attributes(entries, name);
                    if (entryAttributes.isSymbolicLink()) throw new IOException("Symlink in workbench collection");
                    if (!entryAttributes.isDirectory() || name.toString().startsWith(".pending-")) continue;
                    String recordId = id(name.toString());
                    List<Integer> revisions = new ArrayList<>();
                    try (SecureDirectoryStream<Path> record = entries.newDirectoryStream(name, LinkOption.NOFOLLOW_LINKS)) {
                        for (Path revisionEntry : record) {
                            if (++visited > maxEntries) throw new IOException("Revision catalog entry limit exceeded");
                            Path revisionName = revisionEntry.getFileName();
                            BasicFileAttributes revisionAttributes = attributes(record, revisionName);
                            if (revisionAttributes.isSymbolicLink()) throw new IOException("Symlink in workbench revisions");
                            if (!revisionAttributes.isDirectory() || !revisionName.toString().matches("[1-9][0-9]{0,8}")) continue;
                            int revision = Integer.parseInt(revisionName.toString());
                            try (SecureDirectoryStream<Path> committed = record.newDirectoryStream(revisionName, LinkOption.NOFOLLOW_LINKS)) {
                                BasicFileAttributes manifestAttributes;
                                try { manifestAttributes = attributes(committed, Path.of("manifest.json")); }
                                catch (java.nio.file.NoSuchFileException pending) { continue; }
                                if (!manifestAttributes.isRegularFile()) throw new IOException("Revision manifest must be a regular file without symlinks");
                                revisions.add(revision);
                            }
                        }
                    }
                    if (!revisions.isEmpty()) {
                        revisions.sort(Comparator.naturalOrder());
                        catalog.put(recordId, List.copyOf(revisions));
                    }
                }
            }
            return Collections.unmodifiableMap(catalog);
        });
    }
    public <T> T read(String collection, String id, int revision, Class<T> type) throws IOException {
        if (revision == 0) revision = latest(collection, id);
        if (revision < 1) throw new IOException("Unknown " + collection + " id: " + id);
        return codec.decode(read(manifest(collection, id, revision), WorkbenchCodec.MAX_BYTES), type);
    }
    public <T> T read(Path relative, Class<T> type) throws IOException { return codec.decode(read(relative, WorkbenchCodec.MAX_BYTES), type); }
    public void immutable(Path relative, Object value) throws IOException { immutable(relative, codec.encode(value)); }
    public void immutable(Path relative, byte[] bytes) throws IOException { atomic(relative, bytes, false); }
    public void replace(Path relative, byte[] bytes) throws IOException { atomic(relative, bytes, true); }

    public Path path(Path relative) throws IOException {
        checkRelative(relative);
        Path current = workspace;
        for (Path segment : relative) {
            current = current.resolve(segment);
            if (Files.isSymbolicLink(current)) throw new IOException("Symlinks are forbidden in workbench paths");
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS) && !current.toRealPath().startsWith(workspace)) throw new IOException("Path escapes workspace");
        }
        return current;
    }
    public Path directory(Path relative) throws IOException {
        checkRelative(relative);
        List<SecureDirectoryStream<Path>> handles = new ArrayList<>();
        try {
            SecureDirectoryStream<Path> root = openDirectory(workspace); handles.add(root);
            SecureDirectoryStream<Path> current = root;
            for (Path segment : relative) {
                SecureDirectoryStream<Path> next;
                try { next = current.newDirectoryStream(segment, LinkOption.NOFOLLOW_LINKS); }
                catch (java.nio.file.NoSuchFileException missing) {
                    // Java has no secure mkdirat API: create under the trusted canonical root,
                    // then move the empty directory through anchored handles, never through a descendant path.
                    if (Files.isSymbolicLink(workspace) || !workspace.toRealPath().equals(workspace)) throw new IOException("Workspace root changed");
                    Path temporary = Files.createTempDirectory(workspace, ".pending-dir-");
                    try { root.move(temporary.getFileName(), current, segment); }
                    finally { try { root.deleteDirectory(temporary.getFileName()); } catch (java.nio.file.NoSuchFileException ignored) { } }
                    next = current.newDirectoryStream(segment, LinkOption.NOFOLLOW_LINKS);
                }
                handles.add(next); current = next;
            }
            return path(relative);
        } finally { for (int i = handles.size() - 1; i >= 0; i--) handles.get(i).close(); }
    }
    public boolean exists(Path relative) throws IOException {
        Path path = path(relative);
        return Files.exists(path, LinkOption.NOFOLLOW_LINKS);
    }
    public byte[] read(Path relative, int limit) throws IOException {
        checkRelative(relative);
        return withDirectory(relative.getParent(), dir -> {
            BasicFileAttributes attributes = attributes(dir, relative.getFileName());
            if (!attributes.isRegularFile() || attributes.size() > limit) throw new IOException("Not a bounded regular file: " + relative);
            try (SeekableByteChannel channel = dir.newByteChannel(relative.getFileName(), Set.of(StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS))) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                ByteBuffer buffer = ByteBuffer.allocate(8192);
                for (int n; (n = channel.read(buffer)) >= 0;) {
                    if (bytes.size() + n > limit) throw new IOException("File exceeds limit");
                    bytes.write(buffer.array(), 0, n); buffer.clear();
                }
                return bytes.toByteArray();
            }
        });
    }
    /** Bounded filesystem-only evidence snapshot. Call inside locked(); this never indexes content. */
    public java.util.Map<String, String> snapshot(Path relative, int maxFiles, long maxBytes) throws IOException {
        checkRelative(relative);
        if (maxFiles < 1 || maxFiles > 1024 || maxBytes < 1 || maxBytes > 64L * 1024 * 1024)
            throw new IOException("Snapshot limits outside supported bounds");
        java.util.Map<String, String> result = new java.util.TreeMap<>();
        long[] total = {0, 0};
        withDirectory(relative, dir -> { snapshot(dir, "", 0, maxFiles, maxBytes, total, result); return null; });
        return java.util.Collections.unmodifiableMap(result);
    }
    private static void snapshot(SecureDirectoryStream<Path> dir, String prefix, int depth, int maxFiles,
                                 long maxBytes, long[] total, java.util.Map<String, String> result) throws IOException {
        if (depth > 32) throw new IOException("Snapshot directory depth exceeded");
        for (Path entry : dir) {
            if (++total[1] > 4096) throw new IOException("Snapshot entry limit exceeded");
            Path name = entry.getFileName();
            String key = prefix + name;
            BasicFileAttributes before = attributes(dir, name);
            if (before.isDirectory()) {
                try (SecureDirectoryStream<Path> child = dir.newDirectoryStream(name, LinkOption.NOFOLLOW_LINKS)) {
                    snapshot(child, key + "/", depth + 1, maxFiles, maxBytes, total, result);
                }
            } else {
                if (!before.isRegularFile() || result.size() >= maxFiles || before.size() > maxBytes - total[0])
                    throw new IOException("Snapshot requires bounded regular files, without symlinks");
                java.security.MessageDigest digest;
                try { digest = java.security.MessageDigest.getInstance("SHA-256"); }
                catch (java.security.NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
                long bytes = 0;
                try (SeekableByteChannel channel = dir.newByteChannel(name, Set.of(StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS))) {
                    ByteBuffer buffer = ByteBuffer.allocate(8192);
                    for (int n; (n = channel.read(buffer)) >= 0;) {
                        bytes += n;
                        if (bytes > maxBytes - total[0]) throw new IOException("Snapshot byte budget exceeded");
                        digest.update(buffer.array(), 0, n); buffer.clear();
                    }
                }
                BasicFileAttributes after = attributes(dir, name);
                if (bytes != before.size() || !after.isRegularFile() || after.size() != before.size()
                        || !java.util.Objects.equals(before.fileKey(), after.fileKey())
                        || !before.lastModifiedTime().equals(after.lastModifiedTime()))
                    throw new IOException("Source changed during snapshot");
                total[0] += bytes;
                result.put(key, java.util.HexFormat.of().formatHex(digest.digest()));
            }
        }
    }
    private void atomic(Path relative, byte[] bytes, boolean replace) throws IOException {
        checkRelative(relative); directory(relative.getParent());
        withDirectory(relative.getParent(), dir -> {
            Path name = relative.getFileName();
            try {
                BasicFileAttributes old = attributes(dir, name);
                if (!old.isRegularFile() || !replace) throw new IOException("Immutable file exists or unsafe target: " + relative);
            } catch (java.nio.file.NoSuchFileException ignored) { }
            Path temporary = Path.of(".pending-" + UUID.randomUUID());
            try {
                try (SeekableByteChannel channel = dir.newByteChannel(temporary,
                        Set.of(StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS))) {
                    ByteBuffer buffer = ByteBuffer.wrap(bytes);
                    while (buffer.hasRemaining()) channel.write(buffer);
                    if (channel instanceof FileChannel file) file.force(true);
                }
                dir.move(temporary, dir, name);
            } finally {
                try { dir.deleteFile(temporary); } catch (java.nio.file.NoSuchFileException ignored) { }
            }
            return null;
        });
    }
    private List<String> children(Path relative) throws IOException {
        if (!exists(relative)) return List.of();
        return withDirectory(relative, dir -> {
            List<String> names = new ArrayList<>();
            for (Path child : dir) {
                String name = child.getFileName().toString();
                if (name.startsWith(".pending-")) continue;
                BasicFileAttributes attrs = attributes(dir, child.getFileName());
                if (attrs.isSymbolicLink()) throw new IOException("Symlink in workbench collection");
                if (attrs.isDirectory()) names.add(name);
            }
            return names;
        });
    }
    private static BasicFileAttributes attributes(SecureDirectoryStream<Path> dir, Path name) throws IOException {
        return dir.getFileAttributeView(name, BasicFileAttributeView.class, LinkOption.NOFOLLOW_LINKS).readAttributes();
    }
    private static void checkRelative(Path relative) throws IOException {
        if (relative == null || relative.isAbsolute() || relative.toString().isBlank()) throw new IOException("Workspace-relative path required");
        for (Path part : relative) if (part.toString().equals("..") || part.toString().equals(".")) throw new IOException("Traversal forbidden");
    }
    private static SecureDirectoryStream<Path> openDirectory(Path path) throws IOException {
        Path parent = path.getParent();
        DirectoryStream<Path> opened = Files.newDirectoryStream(parent == null ? path : parent);
        if (!(opened instanceof SecureDirectoryStream<Path> secure)) {
            opened.close(); throw new IOException("Workbench requires secure directory stream support; refusing unsafe filesystem fallback");
        }
        if (parent == null) return secure;
        try (secure) { return secure.newDirectoryStream(path.getFileName(), LinkOption.NOFOLLOW_LINKS); }
    }
    @FunctionalInterface private interface DirectoryOperation<T> { T run(SecureDirectoryStream<Path> directory) throws IOException; }
    private <T> T withDirectory(Path relative, DirectoryOperation<T> operation) throws IOException {
        if (relative != null) checkRelative(relative);
        List<SecureDirectoryStream<Path>> handles = new ArrayList<>();
        try {
            SecureDirectoryStream<Path> current = openDirectory(workspace); handles.add(current);
            if (relative != null) for (Path part : relative) {
                current = current.newDirectoryStream(part, LinkOption.NOFOLLOW_LINKS); handles.add(current);
            }
            return operation.run(current);
        } finally {
            for (int i = handles.size() - 1; i >= 0; i--) handles.get(i).close();
        }
    }
}
