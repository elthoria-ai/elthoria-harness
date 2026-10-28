package ai.elthoria.contentio;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Deterministic archive workflow with content-integrity verification.
 *
 * <p>Archive ids are portable hashes of the normalized label and canonical bundle
 * bytes. Repeating the same label and content is idempotent; a different label
 * intentionally creates a distinct archive identity.</p>
 */
public final class DefaultContentArchiveRuntime implements ContentArchiveRuntime {

    private static final Comparator<ContentArchiveMetadata> ARCHIVE_ORDER =
            Comparator.comparing(ContentArchiveMetadata::createdAt)
                    .reversed()
                    .thenComparing(ContentArchiveMetadata::id);

    private final ContentBundleCodec codec;
    private final ContentArchiveStore store;
    private final Clock clock;

    public DefaultContentArchiveRuntime(
            ContentBundleCodec codec,
            ContentArchiveStore store,
            Clock clock) {
        this.codec = Objects.requireNonNull(codec, "codec");
        this.store = Objects.requireNonNull(store, "store");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public DefaultContentArchiveRuntime(
            ContentBundleCodec codec,
            ContentArchiveStore store) {
        this(codec, store, Clock.systemUTC());
    }

    @Override
    public ContentArchiveMetadata create(
            String label,
            ContentBundle bundle) {
        String normalizedLabel = normalizeLabel(label);
        Objects.requireNonNull(bundle, "bundle");
        byte[] content = codec.encodeBytes(bundle);
        String contentHash = sha256(content);
        String archiveId = archiveId(normalizedLabel, content);
        Instant createdAt = clock.instant();
        ContentBundleManifest manifest = ContentBundleManifest.current(bundle);
        ContentArchive archive = new ContentArchive(
                new ContentArchiveMetadata(
                        archiveId,
                        normalizedLabel,
                        createdAt,
                        contentHash,
                        content.length,
                        manifest.schemaVersion(),
                        manifest.sectionCounts()),
                content);

        Optional<ContentArchive> existing = store.find(archiveId);
        if (existing.isPresent()) {
            ContentArchive verified = verify(existing.get());
            if (!verified.metadata().label().equals(normalizedLabel)) {
                throw corrupt(
                        archiveId,
                        "Stored archive label does not match its deterministic id");
            }
            return verified.metadata();
        }

        try {
            store.save(archive);
            return archive.metadata();
        } catch (ContentArchiveException exception) {
            if (exception.error() != ContentArchiveError.ALREADY_EXISTS) {
                throw exception;
            }
            ContentArchive raced = store.find(archiveId)
                    .map(this::verify)
                    .orElseThrow(() -> exception);
            return raced.metadata();
        }
    }

    @Override
    public List<ContentArchiveMetadata> list() {
        List<ContentArchiveMetadata> metadata =
                Objects.requireNonNull(store.list(), "archive store returned null");
        return metadata.stream()
                .map(value -> Objects.requireNonNull(value, "archive metadata"))
                .sorted(ARCHIVE_ORDER)
                .toList();
    }

    @Override
    public ContentArchive load(String archiveId) {
        String validId = ContentArchiveMetadata.requireArchiveId(archiveId);
        return store.find(validId)
                .map(this::verify)
                .orElseThrow(() -> new ContentArchiveException(
                        ContentArchiveError.NOT_FOUND,
                        validId,
                        "Content archive not found: " + validId));
    }

    @Override
    public ContentBundleDocument decode(
            String archiveId,
            ContentPayloadSchema payloadSchema) {
        return decode(load(archiveId), payloadSchema);
    }

    @Override
    public ContentBundleDocument decode(
            ContentArchive archive,
            ContentPayloadSchema payloadSchema) {
        Objects.requireNonNull(payloadSchema, "payloadSchema");
        ContentArchive verified = verify(archive);
        ContentBundleDocument decoded;
        try {
            decoded = codec.decode(verified.content(), payloadSchema);
        } catch (ContentBundleCodecException exception) {
            if (exception.error() == ContentBundleCodecError.MISSING_PAYLOAD_TYPE
                    || exception.error() == ContentBundleCodecError.INVALID_PAYLOAD) {
                throw exception;
            }
            throw corrupt(
                    verified.metadata().id(),
                    "Stored archive is not a valid content bundle",
                    exception);
        }
        if (verified.metadata().schemaVersion() != decoded.manifest().schemaVersion()
                || !verified.metadata().sectionCounts()
                        .equals(decoded.manifest().sectionCounts())) {
            throw corrupt(
                    verified.metadata().id(),
                    "Stored archive metadata does not match its content manifest");
        }
        return decoded;
    }

    @Override
    public boolean delete(String archiveId) {
        return store.delete(ContentArchiveMetadata.requireArchiveId(archiveId));
    }

    private ContentArchive verify(ContentArchive archive) {
        Objects.requireNonNull(archive, "archive");
        ContentArchiveMetadata metadata = archive.metadata();
        byte[] content = archive.content();
        String actualHash = sha256(content);
        if (metadata.byteLength() != content.length
                || !metadata.sha256().equals(actualHash)) {
            throw corrupt(metadata.id(), "Stored archive content checksum does not match metadata");
        }
        String expectedId = archiveId(metadata.label(), content);
        if (!metadata.id().equals(expectedId)) {
            throw corrupt(metadata.id(), "Stored archive id does not match label and content");
        }
        return archive;
    }

    private static String normalizeLabel(String label) {
        if (label == null) {
            throw new ContentArchiveException(
                    ContentArchiveError.INVALID_LABEL,
                    null,
                    "Archive label must not be null");
        }
        String normalized = Normalizer.normalize(label, Normalizer.Form.NFKC)
                .trim()
                .replaceAll("\\s+", " ");
        if (normalized.isEmpty()
                || normalized.codePointCount(0, normalized.length())
                        > ContentArchiveMetadata.MAX_LABEL_LENGTH
                || normalized.codePoints().anyMatch(Character::isISOControl)) {
            throw new ContentArchiveException(
                    ContentArchiveError.INVALID_LABEL,
                    null,
                    "Archive label must contain 1 to "
                            + ContentArchiveMetadata.MAX_LABEL_LENGTH
                            + " non-control characters");
        }
        return normalized;
    }

    private static String archiveId(
            String normalizedLabel,
            byte[] content) {
        MessageDigest digest = newDigest();
        digest.update(normalizedLabel.getBytes(StandardCharsets.UTF_8));
        digest.update((byte) 0);
        digest.update(content);
        return "archive-" + HexFormat.of().formatHex(digest.digest());
    }

    private static String sha256(byte[] content) {
        return HexFormat.of().formatHex(newDigest().digest(content));
    }

    private static MessageDigest newDigest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the Java platform", exception);
        }
    }

    private static ContentArchiveException corrupt(
            String archiveId,
            String message) {
        return new ContentArchiveException(
                ContentArchiveError.CORRUPT_ARCHIVE,
                archiveId,
                message);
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
}
