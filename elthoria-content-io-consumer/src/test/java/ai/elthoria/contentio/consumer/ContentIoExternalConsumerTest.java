package ai.elthoria.contentio.consumer;

import ai.elthoria.authoring.api.AuthoringImportMutationResult;
import ai.elthoria.authoring.api.AuthoringImportValidation;
import ai.elthoria.authoring.api.AuthoringSnapshotSource;
import ai.elthoria.authoring.api.AuthoringSnapshots;
import ai.elthoria.authoring.runtime.DefaultAuthoringImportValidation;
import ai.elthoria.contentio.ContentArchive;
import ai.elthoria.contentio.ContentArchiveActivationPlan;
import ai.elthoria.contentio.ContentArchiveActivationPlanner;
import ai.elthoria.contentio.ContentArchiveError;
import ai.elthoria.contentio.ContentArchiveException;
import ai.elthoria.contentio.ContentArchiveMetadata;
import ai.elthoria.contentio.ContentArchiveRuntime;
import ai.elthoria.contentio.ContentArchiveStore;
import ai.elthoria.contentio.ContentBundle;
import ai.elthoria.contentio.ContentBundleCodec;
import ai.elthoria.contentio.ContentBundleCodecError;
import ai.elthoria.contentio.ContentBundleCodecException;
import ai.elthoria.contentio.ContentBundleDiff;
import ai.elthoria.contentio.ContentBundleDiffError;
import ai.elthoria.contentio.ContentBundleDiffException;
import ai.elthoria.contentio.ContentBundleDiffer;
import ai.elthoria.contentio.ContentBundleDocument;
import ai.elthoria.contentio.ContentBundleManifest;
import ai.elthoria.contentio.ContentDiffBinding;
import ai.elthoria.contentio.ContentDiffSchema;
import ai.elthoria.contentio.ContentIdentityKind;
import ai.elthoria.contentio.ContentImportBinding;
import ai.elthoria.contentio.ContentImportResult;
import ai.elthoria.contentio.ContentIoRuntime;
import ai.elthoria.contentio.ContentItemDiff;
import ai.elthoria.contentio.ContentItemIdentity;
import ai.elthoria.contentio.ContentPayloadSchema;
import ai.elthoria.contentio.ContentSectionDiff;
import ai.elthoria.contentio.ContentSource;
import ai.elthoria.contentio.DefaultContentArchiveActivationPlanner;
import ai.elthoria.contentio.DefaultContentArchiveRuntime;
import ai.elthoria.contentio.DefaultContentIoRuntime;
import ai.elthoria.contentio.JacksonContentBundleCodec;
import ai.elthoria.contentio.JacksonContentBundleDiffer;
import ai.elthoria.contenttooling.importvalidation.ContentSnapshot;
import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.contenttooling.importvalidation.ImportAction;
import ai.elthoria.contenttooling.importvalidation.ImportMode;
import ai.elthoria.contenttooling.importvalidation.ImportValidator;
import ai.elthoria.contenttooling.importvalidation.UsageSnapshot;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentIoExternalConsumerTest {

    private static final List<String> FORBIDDEN_ENTRY_PREFIXES = List.of(
            "ai/elthoria/application/",
            "ai/elthoria/config/",
            "ai/elthoria/controllers/",
            "ai/elthoria/models/",
            "ai/elthoria/repositories/",
            "ai/elthoria/services/",
            "ai/elthoria/worldsim/",
            "org/springframework/",
            "org/hibernate/",
            "javax/persistence/",
            "jakarta/persistence/",
            "BOOT-INF/");

    private static final Class<?>[] REQUIRED_PUBLIC_TYPES = {
            ContentArchive.class,
            ContentArchiveActivationPlan.class,
            ContentArchiveActivationPlanner.class,
            ContentArchiveError.class,
            ContentArchiveException.class,
            ContentArchiveMetadata.class,
            ContentArchiveRuntime.class,
            ContentArchiveStore.class,
            ContentBundle.class,
            ContentBundleCodec.class,
            ContentBundleCodecError.class,
            ContentBundleCodecException.class,
            ContentBundleDiff.class,
            ContentBundleDiffError.class,
            ContentBundleDiffException.class,
            ContentBundleDiffer.class,
            ContentBundleDocument.class,
            ContentBundleManifest.class,
            ContentDiffBinding.class,
            ContentDiffSchema.class,
            ContentIdentityKind.class,
            ContentImportBinding.class,
            ContentImportResult.class,
            ContentIoRuntime.class,
            ContentItemDiff.class,
            ContentItemIdentity.class,
            ContentPayloadSchema.class,
            ContentSectionDiff.class,
            ContentSource.class,
            DefaultContentArchiveActivationPlanner.class,
            DefaultContentArchiveRuntime.class,
            DefaultContentIoRuntime.class,
            JacksonContentBundleCodec.class,
            JacksonContentBundleDiffer.class
    };

    @Test
    void externalConsumerUsesThePublicContentIoBoundary() {
        Map<ContentType, List<?>> unorderedSource = new HashMap<>();
        unorderedSource.put(ContentType.SPELLS, List.of("fireball"));

        ContentSource source = type -> unorderedSource.getOrDefault(type, List.of());
        ContentIoRuntime runtime = new DefaultContentIoRuntime(newExternalValidation());

        ContentBundle bundle = runtime.export(Set.of(ContentType.SPELLS), source);
        assertEquals(List.of("spells"), new ArrayList<>(bundle.sections().keySet()));

        ContentImportBinding<String> binding = new ContentImportBinding<>(
                ContentType.SPELLS,
                String.class,
                String::toString,
                operation -> AuthoringImportMutationResult.applied(ImportAction.ADD));
        ContentImportResult result = runtime.importBundle(
                bundle,
                "add",
                List.of(binding));

        assertTrue(result.successful());
        assertEquals(1, result.added());
        assertEquals(
                "spells",
                result.result(ContentType.SPELLS).orElseThrow().steps().get(0).type());
    }

    @Test
    void externalConsumerRoundTripsItsOwnPayloadTypeThroughTheVersionedCodec() {
        ContentBundleCodec codec =
                new JacksonContentBundleCodec(new ObjectMapper());
        ContentBundle source = ContentBundle.single(
                ContentType.SPELLS,
                List.of(new ExternalSpell("Fireball", 3)));

        String encoded = codec.encode(source);
        ContentBundleDocument decoded = codec.decode(
                encoded,
                ContentPayloadSchema.of(ContentType.SPELLS, ExternalSpell.class));

        assertEquals(ContentBundleManifest.CURRENT_SCHEMA_VERSION,
                decoded.manifest().schemaVersion());
        assertEquals(
                new ExternalSpell("Fireball", 3),
                decoded.bundle().items(ContentType.SPELLS, ExternalSpell.class).get(0));

        ContentBundleCodecException missingType = assertThrows(
                ContentBundleCodecException.class,
                () -> codec.decode(encoded, new ContentPayloadSchema(Map.of())));
        assertEquals(ContentBundleCodecError.MISSING_PAYLOAD_TYPE, missingType.error());
    }

    @Test
    void externalConsumerDiffsItsOwnPayloadTypeWithoutHostDtos() {
        ContentBundleDiffer differ =
                new JacksonContentBundleDiffer(new ObjectMapper());
        ContentDiffSchema schema = ContentDiffSchema.of(new ContentDiffBinding<>(
                ContentType.SPELLS,
                ExternalDiffSpell.class,
                ExternalDiffSpell::id,
                ExternalDiffSpell::name));
        ContentBundle before = ContentBundle.single(
                ContentType.SPELLS,
                List.of(new ExternalDiffSpell(1L, "Fireball", 3)));
        ContentBundle after = ContentBundle.single(
                ContentType.SPELLS,
                List.of(
                        new ExternalDiffSpell(1L, "Fireball", 4),
                        new ExternalDiffSpell(0L, "Shield", 1)));

        ContentBundleDiff diff = differ.diff(before, after, schema);

        assertEquals(1, diff.added());
        assertEquals(1, diff.changed());
        assertEquals(ContentIdentityKind.NAME,
                diff.sections().get("spells").added().get(0).identity().kind());
        assertEquals(ContentIdentityKind.ID,
                diff.sections().get("spells").changed().get(0).identity().kind());
    }

    @Test
    void externalHostOwnsStorageWhileTheLibraryOwnsArchiveSemantics() {
        ContentBundleCodec codec = new JacksonContentBundleCodec(new ObjectMapper());
        ExternalArchiveStore store = new ExternalArchiveStore();
        ContentArchiveRuntime runtime = new DefaultContentArchiveRuntime(
                codec,
                store,
                Clock.fixed(Instant.parse("2026-08-15T00:00:00Z"), ZoneOffset.UTC));
        ContentBundle bundle = ContentBundle.single(
                ContentType.SPELLS,
                List.of(new ExternalSpell("Fireball", 3)));

        ContentArchiveMetadata metadata = runtime.create("External release", bundle);

        assertEquals(metadata, runtime.list().get(0));
        assertEquals(
                new ExternalSpell("Fireball", 3),
                runtime.decode(
                                metadata.id(),
                                ContentPayloadSchema.of(ContentType.SPELLS, ExternalSpell.class))
                        .bundle()
                        .items(ContentType.SPELLS, ExternalSpell.class)
                        .get(0));

        ContentArchiveActivationPlanner planner = new DefaultContentArchiveActivationPlanner(
                runtime,
                new DefaultContentIoRuntime(newExternalValidation()),
                new JacksonContentBundleDiffer(new ObjectMapper()));
        ContentArchiveActivationPlan plan = planner.plan(
                metadata.id(),
                "replace",
                ContentPayloadSchema.of(ContentType.SPELLS, ExternalSpell.class),
                type -> type == ContentType.SPELLS
                        ? List.of(new ExternalSpell("Magic Missile", 1))
                        : List.of(),
                ContentDiffSchema.of(new ContentDiffBinding<>(
                        ContentType.SPELLS,
                        ExternalSpell.class,
                        ignored -> 0L,
                        ExternalSpell::name)));

        assertEquals(ImportMode.REPLACE, plan.mode());
        assertEquals(metadata, plan.archive());
        assertEquals(1, plan.preview().added());
        assertEquals(1, plan.preview().removed());
        assertEquals(
                new ExternalSpell("Fireball", 3),
                plan.target().items(ContentType.SPELLS, ExternalSpell.class).get(0));
        assertEquals(List.of(metadata), runtime.list(), "planning must not mutate host storage");
        assertTrue(runtime.delete(metadata.id()));
        assertTrue(runtime.list().isEmpty());
    }

    @Test
    void packagedJarContainsOnlyOwnedPublicContentIoClasses() throws IOException {
        String configuredJarPath = System.getProperty("content.io.jar.path");
        assertNotNull(configuredJarPath, "Maven must pass the packaged content-I/O JAR path");
        Path jarPath = Path.of(configuredJarPath);
        assertTrue(
                Files.isRegularFile(jarPath),
                "Expected packaged content-I/O JAR at " + jarPath.toAbsolutePath());

        try (JarFile jarFile = new JarFile(jarPath.toFile())) {
            Set<String> entries = jarFile.stream()
                    .map(JarEntry::getName)
                    .collect(Collectors.toSet());

            for (Class<?> requiredType : REQUIRED_PUBLIC_TYPES) {
                assertTrue(
                        entries.contains(classEntry(requiredType)),
                        "Missing public content-I/O class " + requiredType.getName());
            }

            List<String> hostOrFrameworkEntries = entries.stream()
                    .filter(entry -> FORBIDDEN_ENTRY_PREFIXES.stream()
                            .anyMatch(entry::startsWith))
                    .sorted()
                    .toList();
            assertTrue(
                    hostOrFrameworkEntries.isEmpty(),
                    "Packaged content-I/O JAR contains forbidden host/framework entries: "
                            + hostOrFrameworkEntries);

            List<String> foreignElthoriaClasses = entries.stream()
                    .filter(entry -> entry.endsWith(".class"))
                    .filter(entry -> entry.startsWith("ai/elthoria/"))
                    .filter(entry -> !entry.startsWith("ai/elthoria/contentio/"))
                    .sorted()
                    .toList();
            assertTrue(
                    foreignElthoriaClasses.isEmpty(),
                    "Packaged content-I/O JAR contains foreign Elthoria classes: "
                            + foreignElthoriaClasses);
        }
    }

    private static final class ExternalArchiveStore implements ContentArchiveStore {

        private final Map<String, ContentArchive> archives = new LinkedHashMap<>();

        @Override
        public void save(ContentArchive archive) {
            if (archives.putIfAbsent(archive.metadata().id(), archive) != null) {
                throw new ContentArchiveException(
                        ContentArchiveError.ALREADY_EXISTS,
                        archive.metadata().id(),
                        "Archive already exists");
            }
        }

        @Override
        public List<ContentArchiveMetadata> list() {
            return archives.values().stream().map(ContentArchive::metadata).toList();
        }

        @Override
        public Optional<ContentArchive> find(String archiveId) {
            return Optional.ofNullable(archives.get(archiveId));
        }

        @Override
        public boolean delete(String archiveId) {
            return archives.remove(archiveId) != null;
        }
    }

    private static AuthoringImportValidation newExternalValidation() {
        AuthoringSnapshotSource snapshots = () -> new AuthoringSnapshots(
                new ContentSnapshot(Map.of()),
                new UsageSnapshot(Map.of()));
        return new DefaultAuthoringImportValidation(new ImportValidator(), snapshots);
    }

    private static String classEntry(Class<?> type) {
        return type.getName().replace('.', '/') + ".class";
    }

    private record ExternalSpell(String name, int level) {
    }

    private record ExternalDiffSpell(Long id, String name, int level) {
    }
}
