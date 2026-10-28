package ai.elthoria.contentio;

import ai.elthoria.contenttooling.importvalidation.ContentType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JacksonContentBundleDifferTest {

    private static final ContentDiffBinding<SpellPayload> SPELLS =
            new ContentDiffBinding<>(
                    ContentType.SPELLS,
                    SpellPayload.class,
                    SpellPayload::id,
                    SpellPayload::name);
    private static final ContentDiffSchema SCHEMA = ContentDiffSchema.of(SPELLS);

    @Test
    void reportsCanonicalAddedRemovedChangedAndUnchangedEntries() {
        Map<String, Integer> beforeTags = new LinkedHashMap<>();
        beforeTags.put("fire", 2);
        beforeTags.put("arcane", 1);
        Map<String, Integer> afterTags = new LinkedHashMap<>();
        afterTags.put("arcane", 1);
        afterTags.put("fire", 2);

        ContentBundle before = ContentBundle.single(
                ContentType.SPELLS,
                List.of(
                        new SpellPayload(1L, "Alpha", 1, Map.of()),
                        new SpellPayload(2L, "Beta", 2, beforeTags),
                        new SpellPayload(3L, "Removed", 3, Map.of())));
        ContentBundle after = ContentBundle.single(
                ContentType.SPELLS,
                List.of(
                        new SpellPayload(2L, "Beta", 2, afterTags),
                        new SpellPayload(1L, "Alpha", 9, Map.of()),
                        new SpellPayload(0L, "Gamma", 4, Map.of())));

        ContentBundleDiff diff = differ().diff(before, after, SCHEMA);
        ContentSectionDiff spells = diff.sections().get("spells");

        assertEquals(1, diff.added());
        assertEquals(1, diff.removed());
        assertEquals(1, diff.changed());
        assertEquals(1, diff.unchanged());
        assertTrue(diff.hasChanges());
        assertEquals(3, spells.beforeCount());
        assertEquals(3, spells.afterCount());

        ContentItemDiff added = spells.added().get(0);
        assertEquals(ContentIdentityKind.NAME, added.identity().kind());
        assertEquals("gamma", added.identity().value());
        assertEquals(2, added.afterIndex());
        assertEquals(null, added.beforeIndex());

        ContentItemDiff removed = spells.removed().get(0);
        assertEquals(ContentIdentityKind.ID, removed.identity().kind());
        assertEquals(3L, removed.identity().id());
        assertEquals(2, removed.beforeIndex());
        assertEquals(null, removed.afterIndex());

        ContentItemDiff changed = spells.changed().get(0);
        assertEquals(ContentIdentityKind.ID, changed.identity().kind());
        assertEquals(1L, changed.identity().id());
        assertEquals(0, changed.beforeIndex());
        assertEquals(1, changed.afterIndex());
    }

    @Test
    void fallsBackToNormalizedNameWhenDesiredIdIsUnpersisted() {
        ContentBundle before = ContentBundle.single(
                ContentType.SPELLS,
                List.of(new SpellPayload(10L, "Magic   Missile", 1, Map.of())));
        ContentBundle after = ContentBundle.single(
                ContentType.SPELLS,
                List.of(new SpellPayload(0L, "  magic missile ", 2, Map.of())));

        ContentSectionDiff section =
                differ().diff(before, after, SCHEMA).sections().get("spells");

        assertEquals(1, section.changed().size());
        assertEquals(ContentIdentityKind.NAME, section.changed().get(0).identity().kind());
        assertEquals("magic missile", section.changed().get(0).identity().value());
        assertTrue(section.added().isEmpty());
        assertTrue(section.removed().isEmpty());
    }

    @Test
    void positiveIdPairingWinsBeforeNameFallback() {
        ContentBundle before = ContentBundle.single(
                ContentType.SPELLS,
                List.of(
                        new SpellPayload(1L, "Alpha", 1, Map.of()),
                        new SpellPayload(2L, "Beta", 2, Map.of())));
        ContentBundle after = ContentBundle.single(
                ContentType.SPELLS,
                List.of(new SpellPayload(1L, "Beta", 9, Map.of())));

        ContentSectionDiff section =
                differ().diff(before, after, SCHEMA).sections().get("spells");

        assertEquals(1L, section.changed().get(0).identity().id());
        assertEquals(2L, section.removed().get(0).identity().id());
    }

    @Test
    void ordersEntriesByCanonicalIdentityRatherThanSourceOrder() {
        ContentBundle after = ContentBundle.single(
                ContentType.SPELLS,
                List.of(
                        new SpellPayload(10L, "Ten", 1, Map.of()),
                        new SpellPayload(2L, "Two", 1, Map.of()),
                        new SpellPayload(0L, "Zulu", 1, Map.of()),
                        new SpellPayload(0L, "Alpha", 1, Map.of())));

        List<ContentItemDiff> added = differ()
                .diff(new ContentBundle(Map.of()), after, SCHEMA)
                .sections()
                .get("spells")
                .added();

        assertEquals(
                List.of("2", "10", "alpha", "zulu"),
                added.stream().map(item -> item.identity().value()).toList());
    }

    @Test
    void missingSectionsAreEmptyAndEqualBundlesHaveNoChanges() {
        ContentBundle empty = new ContentBundle(Map.of());
        ContentBundle populated = ContentBundle.single(
                ContentType.SPELLS,
                List.of(new SpellPayload(1L, "Alpha", 1, Map.of())));

        ContentBundleDiff added = differ().diff(empty, populated, SCHEMA);
        ContentBundleDiff removed = differ().diff(populated, empty, SCHEMA);
        ContentBundleDiff equal = differ().diff(populated, populated, SCHEMA);

        assertEquals(1, added.added());
        assertEquals(1, removed.removed());
        assertEquals(1, equal.unchanged());
        assertFalse(equal.hasChanges());
    }

    @Test
    void rejectsDuplicateIdsAndNormalizedNamesWithExactPaths() {
        ContentBundle duplicateId = ContentBundle.single(
                ContentType.SPELLS,
                List.of(
                        new SpellPayload(5L, "Alpha", 1, Map.of()),
                        new SpellPayload(5L, "Beta", 1, Map.of())));
        ContentBundleDiffException idFailure = assertThrows(
                ContentBundleDiffException.class,
                () -> differ().diff(new ContentBundle(Map.of()), duplicateId, SCHEMA));
        assertEquals(ContentBundleDiffError.DUPLICATE_ID, idFailure.error());
        assertEquals("$.after.sections.spells[1].id", idFailure.path());

        ContentBundle duplicateName = ContentBundle.single(
                ContentType.SPELLS,
                List.of(
                        new SpellPayload(1L, "Magic  Missile", 1, Map.of()),
                        new SpellPayload(2L, " magic missile ", 1, Map.of())));
        ContentBundleDiffException nameFailure = assertThrows(
                ContentBundleDiffException.class,
                () -> differ().diff(new ContentBundle(Map.of()), duplicateName, SCHEMA));
        assertEquals(ContentBundleDiffError.DUPLICATE_NAME, nameFailure.error());
        assertEquals("$.after.sections.spells[1].name", nameFailure.path());
    }

    @Test
    void rejectsNullSectionsNullPayloadsWrongTypesAndMissingBindings() {
        Map<String, List<?>> nullSectionMap = new LinkedHashMap<>();
        nullSectionMap.put("spells", null);
        ContentBundle nullSection = new ContentBundle(nullSectionMap);
        assertFailure(
                ContentBundleDiffError.NULL_SECTION,
                "$.after.sections.spells",
                () -> differ().diff(new ContentBundle(Map.of()), nullSection, SCHEMA));

        ContentBundle nullPayload =
                ContentBundle.single(ContentType.SPELLS, java.util.Arrays.asList((Object) null));
        assertFailure(
                ContentBundleDiffError.NULL_PAYLOAD,
                "$.after.sections.spells[0]",
                () -> differ().diff(new ContentBundle(Map.of()), nullPayload, SCHEMA));

        ContentBundle wrongType =
                ContentBundle.single(ContentType.SPELLS, List.of("not a spell"));
        assertFailure(
                ContentBundleDiffError.INVALID_PAYLOAD_TYPE,
                "$.after.sections.spells[0]",
                () -> differ().diff(new ContentBundle(Map.of()), wrongType, SCHEMA));

        ContentBundle valid = ContentBundle.single(
                ContentType.SPELLS,
                List.of(new SpellPayload(1L, "Alpha", 1, Map.of())));
        assertFailure(
                ContentBundleDiffError.MISSING_BINDING,
                "$.sections.spells",
                () -> differ().diff(
                        new ContentBundle(Map.of()),
                        valid,
                        new ContentDiffSchema(List.of())));
    }

    @Test
    void copiesTheHostMapperAndCanonicalizesNestedObjectKeys() {
        ObjectMapper hostMapper = new ObjectMapper();
        hostMapper.enable(SerializationFeature.INDENT_OUTPUT);
        JacksonContentBundleDiffer differ = new JacksonContentBundleDiffer(hostMapper);

        Map<String, Integer> first = new LinkedHashMap<>();
        first.put("b", 2);
        first.put("a", 1);
        Map<String, Integer> second = new LinkedHashMap<>();
        second.put("a", 1);
        second.put("b", 2);
        ContentBundle before = ContentBundle.single(
                ContentType.SPELLS,
                List.of(new SpellPayload(1L, "Alpha", 1, first)));
        ContentBundle after = ContentBundle.single(
                ContentType.SPELLS,
                List.of(new SpellPayload(1L, "Alpha", 1, second)));

        ContentBundleDiff diff = differ.diff(before, after, SCHEMA);

        assertEquals(1, diff.unchanged());
        assertFalse(diff.hasChanges());
        assertTrue(hostMapper.isEnabled(SerializationFeature.INDENT_OUTPUT));
    }

    private static JacksonContentBundleDiffer differ() {
        return new JacksonContentBundleDiffer(new ObjectMapper());
    }

    private static void assertFailure(
            ContentBundleDiffError error,
            String path,
            Runnable operation) {
        ContentBundleDiffException failure =
                assertThrows(ContentBundleDiffException.class, operation::run);
        assertEquals(error, failure.error());
        assertEquals(path, failure.path());
    }

    private record SpellPayload(
            Long id,
            String name,
            int level,
            Map<String, Integer> tags) {
    }
}
