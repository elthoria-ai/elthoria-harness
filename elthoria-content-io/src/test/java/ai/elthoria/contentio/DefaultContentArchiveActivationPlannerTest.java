package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.contenttooling.importvalidation.ImportMode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DefaultContentArchiveActivationPlannerTest {

    private static final ContentPayloadSchema PAYLOAD_SCHEMA =
            ContentPayloadSchema.of(ContentType.SPELLS, ExternalSpell.class);
    private static final ContentDiffSchema DIFF_SCHEMA =
            ContentDiffSchema.of(new ContentDiffBinding<>(
                    ContentType.SPELLS,
                    ExternalSpell.class,
                    ExternalSpell::id,
                    ExternalSpell::name));

    @Test
    void plansCurrentToArchivedTargetWithoutMutation() {
        Fixture fixture = fixture(ContentBundle.single(
                ContentType.SPELLS,
                List.of(
                        new ExternalSpell(1L, "Fireball", 4),
                        new ExternalSpell(0L, "Shield", 1))));
        List<ContentType> loadedTypes = new ArrayList<>();

        ContentArchiveActivationPlan plan = fixture.planner.plan(
                fixture.metadata.id(),
                "replace",
                PAYLOAD_SCHEMA,
                type -> {
                    loadedTypes.add(type);
                    return List.of(new ExternalSpell(1L, "Fireball", 3));
                },
                DIFF_SCHEMA);

        assertEquals(fixture.metadata, plan.archive());
        assertEquals(ImportMode.REPLACE, plan.mode());
        assertEquals(List.of(ContentType.SPELLS), loadedTypes);
        assertEquals(1, plan.preview().added());
        assertEquals(1, plan.preview().changed());
        assertEquals(0, plan.preview().removed());
        assertEquals(
                new ExternalSpell(0L, "Shield", 1),
                plan.target().items(ContentType.SPELLS, ExternalSpell.class).get(1));
    }

    @Test
    void defaultsToReplaceAndNormalizesTheLegacyCreateAlias() {
        Fixture fixture = fixture(new ContentBundle(Map.of()));

        assertEquals(
                ImportMode.REPLACE,
                fixture.planner.plan(
                        fixture.metadata.id(),
                        null,
                        new ContentPayloadSchema(Map.of()),
                        type -> {
                            throw new AssertionError("empty archive must not load host content");
                        },
                        new ContentDiffSchema(List.of()))
                        .mode());
        assertEquals(
                ImportMode.ADD,
                fixture.planner.plan(
                        fixture.metadata.id(),
                        " create ",
                        new ContentPayloadSchema(Map.of()),
                        type -> List.of(),
                        new ContentDiffSchema(List.of()))
                        .mode());
    }

    @Test
    void rejectsUnknownActivationModeWithAStableArchiveError() {
        Fixture fixture = fixture(new ContentBundle(Map.of()));

        ContentArchiveException exception = assertThrows(
                ContentArchiveException.class,
                () -> fixture.planner.plan(
                        fixture.metadata.id(),
                        "merge-everything",
                        new ContentPayloadSchema(Map.of()),
                        type -> List.of(),
                        new ContentDiffSchema(List.of())));

        assertEquals(ContentArchiveError.INVALID_ACTIVATION_MODE, exception.error());
        assertEquals(fixture.metadata.id(), exception.archiveId());
    }

    @Test
    void emptyArchiveProducesAnEmptyPreviewWithoutExpandingToAllFamilies() {
        Fixture fixture = fixture(new ContentBundle(Map.of()));

        ContentArchiveActivationPlan plan = fixture.planner.plan(
                fixture.metadata.id(),
                "replace",
                new ContentPayloadSchema(Map.of()),
                type -> {
                    throw new AssertionError("empty archive must not export all content");
                },
                new ContentDiffSchema(List.of()));

        assertTrue(plan.target().isEmpty());
        assertEquals(0, plan.preview().added());
        assertEquals(0, plan.preview().removed());
        assertEquals(0, plan.preview().changed());
    }

    private static Fixture fixture(ContentBundle archivedBundle) {
        ContentBundleCodec codec = new JacksonContentBundleCodec(new ObjectMapper());
        InMemoryStore store = new InMemoryStore();
        ContentArchiveRuntime archives = new DefaultContentArchiveRuntime(
                codec,
                store,
                Clock.fixed(
                        Instant.parse("2026-08-15T00:00:00Z"),
                        ZoneOffset.UTC));
        ContentArchiveMetadata metadata = archives.create("Activation", archivedBundle);
        ContentIoRuntime contentIo = new ContentIoRuntime() {
            @Override
            public ContentBundle export(
                    Set<ContentType> selectedTypes,
                    ContentSource source) {
                Map<String, List<?>> sections = new LinkedHashMap<>();
                for (ContentType type : ContentType.values()) {
                    if (selectedTypes.contains(type)) {
                        sections.put(type.wireType(), source.load(type));
                    }
                }
                return new ContentBundle(sections);
            }

            @Override
            public ContentImportResult importBundle(
                    ContentBundle bundle,
                    String mode,
                    List<ContentImportBinding<?>> bindings) {
                throw new AssertionError("planning must not execute an import");
            }
        };
        ContentArchiveActivationPlanner planner =
                new DefaultContentArchiveActivationPlanner(
                        archives,
                        contentIo,
                        new JacksonContentBundleDiffer(new ObjectMapper()));
        return new Fixture(metadata, planner);
    }

    private static final class InMemoryStore implements ContentArchiveStore {

        private final Map<String, ContentArchive> archives = new LinkedHashMap<>();

        @Override
        public void save(ContentArchive archive) {
            archives.put(archive.metadata().id(), archive);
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

    private record Fixture(
            ContentArchiveMetadata metadata,
            ContentArchiveActivationPlanner planner) {
    }

    private record ExternalSpell(Long id, String name, int level) {
    }
}
