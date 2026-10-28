package ai.elthoria.contenttooling.usage;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentUsageAnalyzerTest {

    private static final ContentUsageAnalyzer ANALYZER = new ContentUsageAnalyzer();

    @Test
    void canonicalKindsIncludeEverySupportedRelationship() {
        Set<ContentUsageKind> expected = Set.of(
                ContentUsageKind.RPG_CLASS,
                ContentUsageKind.RACE,
                ContentUsageKind.FEAT,
                ContentUsageKind.SPELL,
                ContentUsageKind.BUFF,
                ContentUsageKind.ITEM,
                ContentUsageKind.CLASS_FEATURE);

        Set<ContentUsageKind> actual = Arrays.stream(ContentUsageKind.values())
                .filter(ContentUsageKind::isCanonical)
                .collect(java.util.stream.Collectors.toSet());

        assertEquals(expected, actual);
        assertEquals(ContentUsageKind.RPG_CLASS, ContentUsageKind.from("rpg_classes"));
        assertEquals(ContentUsageKind.CLASS_FEATURE, ContentUsageKind.from("class-feature"));
        assertEquals("armors", ContentUsageKind.ARMOR.externalName());
        assertEquals(ContentUsageKind.ARMOR,
                ContentUsageKind.fromExternalName(ContentUsageKind.ARMOR.externalName()));
    }

    @Test
    void itemAliasesCanonicalizeAndMatchItemReferences() {
        UsageSubject subject = subject(11L, "Ari");
        ContentUsageSnapshot snapshot = new ContentUsageSnapshot(List.of(
                reference(ContentUsageKind.ITEM, 7L, subject)));

        for (ContentUsageKind alias : List.of(
                ContentUsageKind.WEAPON,
                ContentUsageKind.ARMOR,
                ContentUsageKind.ACCESSORY)) {
            assertTrue(alias.isItemAlias());
            assertEquals(ContentUsageKind.ITEM, alias.canonical());
            ContentUsageQuery query = ContentUsageQuery.of(alias, 7L, alias.externalName());
            assertEquals(ContentUsageKind.ITEM, query.target().kind());
            assertTrue(ANALYZER.analyze(snapshot, query).inUse());
        }
    }

    @Test
    void everyCanonicalKindCanBeAnalyzed() {
        List<ContentUsageKind> kinds = List.of(
                ContentUsageKind.RPG_CLASS,
                ContentUsageKind.RACE,
                ContentUsageKind.FEAT,
                ContentUsageKind.SPELL,
                ContentUsageKind.BUFF,
                ContentUsageKind.ITEM,
                ContentUsageKind.CLASS_FEATURE);

        for (int index = 0; index < kinds.size(); index++) {
            ContentUsageKind kind = kinds.get(index);
            long id = index + 1L;
            ContentUsageSnapshot snapshot = new ContentUsageSnapshot(List.of(
                    reference(kind, id, subject(100L + index, "Subject " + index))));
            ContentUsageAnalysis analysis = ANALYZER.analyze(
                    snapshot,
                    ContentUsageQuery.of(kind, id, kind.externalName()));

            assertEquals(List.of(subject(100L + index, "Subject " + index)),
                    analysis.dependents());
            assertEquals(ContentUsageAction.ARCHIVE, analysis.recommendedAction());
            assertFalse(analysis.canDelete());
        }
    }

    @Test
    void classFeatureUsageIsRepresentedByFlattenedIndirectReference() {
        ContentUsageSnapshot snapshot = new ContentUsageSnapshot(List.of(
                reference(ContentUsageKind.CLASS_FEATURE, 42L, subject(3L, "Knight"))));

        ContentUsageAnalysis analysis = ANALYZER.analyze(
                snapshot,
                ContentUsageQuery.of(ContentUsageKind.CLASS_FEATURE, 42L, "Power Strike"));

        assertTrue(analysis.inUse());
        assertEquals(List.of(subject(3L, "Knight")), analysis.dependents());
    }

    @Test
    void emptyAnalysisRecommendsSafeDelete() {
        ContentUsageAnalysis analysis = ANALYZER.analyze(
                ContentUsageSnapshot.empty(),
                ContentUsageQuery.of(ContentUsageKind.SPELL, 99L, "Unused spell"));

        assertFalse(analysis.inUse());
        assertEquals(0, analysis.dependencyCount());
        assertEquals(ContentUsageAction.SAFE_DELETE, analysis.recommendedAction());
        assertTrue(analysis.canDelete());
        assertTrue(analysis.canUpdate());
    }

    @Test
    void duplicateReferencesDeduplicateByStableSubjectIdAndPreferStableDetails() {
        ContentUsageKey target = new ContentUsageKey(ContentUsageKind.ITEM, 8L);
        UsageSubject idTwoZed = subject(2L, "Zed");
        UsageSubject idTwoAmy = subject(2L, "Amy");
        UsageSubject idThree = subject(3L, "Mina");
        UsageSubject idOne = subject(1L, "Zoe");

        ContentUsageAnalysis firstOrder = ANALYZER.analyze(
                new ContentUsageSnapshot(List.of(
                        new ContentUsageReference(target, idThree),
                        new ContentUsageReference(target, idTwoZed),
                        new ContentUsageReference(target, idOne),
                        new ContentUsageReference(target, idTwoAmy),
                        new ContentUsageReference(target, idThree))),
                ContentUsageQuery.of(ContentUsageKind.ITEM, 8L, "Lantern"));

        ContentUsageAnalysis secondOrder = ANALYZER.analyze(
                new ContentUsageSnapshot(List.of(
                        new ContentUsageReference(target, idTwoAmy),
                        new ContentUsageReference(target, idThree),
                        new ContentUsageReference(target, idOne),
                        new ContentUsageReference(target, idTwoZed))),
                ContentUsageQuery.of(ContentUsageKind.ITEM, 8L, "Lantern"));

        assertEquals(firstOrder, secondOrder);
        assertEquals(List.of(idOne, idTwoAmy, idThree), firstOrder.dependents());
        assertEquals(3, firstOrder.dependencyCount());
    }

    @Test
    void resultsAreOrderedByStableSubjectId() {
        ContentUsageSnapshot snapshot = new ContentUsageSnapshot(List.of(
                reference(ContentUsageKind.RACE, 1L, subject(30L, "Thirty")),
                reference(ContentUsageKind.RACE, 1L, subject(10L, "Ten")),
                reference(ContentUsageKind.RACE, 1L, subject(20L, "Twenty"))));

        assertEquals(
                List.of(10L, 20L, 30L),
                ANALYZER.analyze(
                                snapshot,
                                ContentUsageQuery.of(ContentUsageKind.RACE, 1L, "Human"))
                        .dependents().stream()
                        .map(UsageSubject::id)
                        .toList());
    }

    @Test
    void snapshotAndAnalysisCollectionsAreDefensivelyCopied() {
        List<ContentUsageReference> source = new ArrayList<>();
        source.add(reference(ContentUsageKind.FEAT, 4L, subject(1L, "One")));
        ContentUsageSnapshot snapshot = new ContentUsageSnapshot(source);
        source.clear();

        assertEquals(1, snapshot.references().size());
        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.references().clear());

        ContentUsageAnalysis analysis = ANALYZER.analyze(
                snapshot,
                ContentUsageQuery.of(ContentUsageKind.FEAT, 4L, "Alert"));
        assertThrows(UnsupportedOperationException.class,
                () -> analysis.dependents().add(subject(2L, "Two")));
    }

    @Test
    void batchAnalysisPreservesQueryOrderAndIsImmutable() {
        ContentUsageSnapshot snapshot = new ContentUsageSnapshot(List.of(
                reference(ContentUsageKind.ITEM, 1L, subject(1L, "One"))));
        List<ContentUsageAnalysis> analyses = ANALYZER.analyzeAll(
                snapshot,
                List.of(
                        ContentUsageQuery.of(ContentUsageKind.ITEM, 2L, "Unused"),
                        ContentUsageQuery.of(ContentUsageKind.ITEM, 1L, "Used")));

        assertEquals(2, analyses.size());
        assertEquals(ContentUsageAction.SAFE_DELETE, analyses.get(0).recommendedAction());
        assertEquals(ContentUsageAction.ARCHIVE, analyses.get(1).recommendedAction());
        assertThrows(UnsupportedOperationException.class, () -> analyses.clear());
    }

    @Test
    void analyzerIsStatelessAcrossSnapshots() {
        ContentUsageQuery query = ContentUsageQuery.of(ContentUsageKind.BUFF, 5L, "Blessing");
        ContentUsageSnapshot used = new ContentUsageSnapshot(List.of(
                reference(ContentUsageKind.BUFF, 5L, subject(1L, "Used"))));
        ContentUsageSnapshot unused = ContentUsageSnapshot.empty();

        assertEquals(ContentUsageAction.ARCHIVE,
                ANALYZER.analyze(used, query).recommendedAction());
        assertEquals(ContentUsageAction.SAFE_DELETE,
                ANALYZER.analyze(unused, query).recommendedAction());
    }

    @Test
    void nullAndEmptyInputsHaveExplicitValidation() {
        ContentUsageKey key = new ContentUsageKey(ContentUsageKind.ITEM, 1L);
        UsageSubject subject = subject(1L, "One");

        assertThrows(NullPointerException.class,
                () -> new ContentUsageKey(null, 1L));
        assertThrows(NullPointerException.class,
                () -> new ContentUsageKey(ContentUsageKind.ITEM, null));
        assertThrows(NullPointerException.class,
                () -> new UsageSubject(null, "One", 1, null));
        assertThrows(NullPointerException.class,
                () -> new UsageSubject(1L, null, 1, null));
        assertThrows(IllegalArgumentException.class,
                () -> new UsageSubject(1L, "", 1, null));
        assertThrows(NullPointerException.class,
                () -> new ContentUsageReference(null, subject));
        assertThrows(NullPointerException.class,
                () -> new ContentUsageReference(key, null));
        assertThrows(NullPointerException.class,
                () -> new ContentUsageSnapshot(null));
        assertThrows(NullPointerException.class,
                () -> new ContentUsageQuery(null, "Item"));
        assertEquals(null, new ContentUsageQuery(key, null).name());
        assertEquals(" ", new ContentUsageQuery(key, " ").name());
        assertThrows(NullPointerException.class,
                () -> ANALYZER.analyze(null, ContentUsageQuery.of(
                        ContentUsageKind.ITEM, 1L, "Item")));
        assertThrows(NullPointerException.class,
                () -> ANALYZER.analyze(ContentUsageSnapshot.empty(), null));
        assertThrows(NullPointerException.class,
                () -> ANALYZER.analyzeAll(ContentUsageSnapshot.empty(), null));

        assertTrue(new ContentUsageSnapshot(List.of()).references().isEmpty());
        assertTrue(ANALYZER.analyzeAll(
                ContentUsageSnapshot.empty(), List.of()).isEmpty());
    }

    private static ContentUsageReference reference(
            ContentUsageKind kind,
            Long targetId,
            UsageSubject dependent) {
        return ContentUsageReference.of(kind, targetId, dependent);
    }

    private static UsageSubject subject(Long id, String name) {
        return new UsageSubject(id, name, 1, "Fighter");
    }
}
