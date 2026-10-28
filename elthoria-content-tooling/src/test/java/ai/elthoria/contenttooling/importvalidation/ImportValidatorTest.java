package ai.elthoria.contenttooling.importvalidation;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImportValidatorTest {
    private final ImportValidator validator = new ImportValidator();

    @Test
    void canonicalWireTypesAndActionsAreExplicit() {
        assertEquals(
                List.of("rpgClasses", "races", "feats", "spells", "buffs",
                        "items", "weapons", "armors", "accessories", "classFeatures"),
                new ArrayList<>(ContentType.supportedWireTypes()));
        assertEquals(ImportMode.REPLACE, ImportMode.fromString(" replace "));
        assertEquals(ImportAction.FORCE_DELETE, ImportAction.fromString("FORCE_DELETE"));
        assertTrue(ImportAction.fromWireValue("not-an-action").isEmpty());
    }

    @Test
    void addModeAddsMissingItemsAndSkipsExistingItems() {
        ContentSnapshot existing = existing(
                new ContentItemSnapshot("rpgClasses", 7L, "Fighter"));
        ImportValidationResult result = validator.validate(
                batch(ImportMode.ADD,
                        item("rpgClasses", null, "Ranger", 0),
                        item("rpgClasses", 7L, "Fighter", 1)),
                existing,
                emptyUsage());

        assertEquals(List.of(ImportAction.ADD, ImportAction.SKIP),
                result.items().stream().map(ImportDecision::action).toList());
        assertTrue(result.items().get(0).isNew());
        assertFalse(result.items().get(1).isNew());
        assertEquals(1, result.summary().itemsToAdd());
        assertEquals(1, result.summary().itemsSkipped());
        assertTrue(result.canProceed());
    }

    @Test
    void updateResolvesByIdFirstAndReportsUsageConflict() {
        ContentSnapshot existing = existing(
                new ContentItemSnapshot("rpgClasses", 7L, "Fighter"));
        UsageSnapshot usage = usage("rpgClasses", 7L);
        ImportValidationResult result = validator.validate(
                batch(ImportMode.UPDATE, item("rpgClasses", 7L, "Champion", 0)),
                existing,
                usage);

        ImportDecision decision = result.items().get(0);
        assertEquals(ImportAction.UPDATE, decision.action());
        assertEquals(7L, decision.existingId());
        assertTrue(decision.hasConflict());
        assertEquals(1, decision.usage().size());
        assertEquals(1, result.summary().itemsToUpdate());
        assertEquals(1, result.summary().itemsWithConflicts());
        assertTrue(result.hasConflicts());
        assertTrue(result.canProceed(), "conflicts are warnings, not validation errors");
    }

    @Test
    void updateFallsBackToNormalizedNameWhenIdDoesNotMatch() {
        ContentSnapshot existing = existing(
                new ContentItemSnapshot("feats", 11L, "Power Attack"));
        ImportValidationResult result = validator.validate(
                batch(ImportMode.UPDATE, item("feats", 999L, "  power   attack ", 0)),
                existing,
                emptyUsage());

        assertEquals(ImportAction.UPDATE, result.items().get(0).action());
        assertEquals(11L, result.items().get(0).existingId());
        assertFalse(result.items().get(0).isNew());
        assertTrue(result.canProceed());
    }

    @Test
    void replaceArchivesInUseItemsAndUpdatesUnusedItems() {
        ContentSnapshot existing = new ContentSnapshot(Map.of(
                "items", List.of(new ContentItemSnapshot("items", 1L, "Used"),
                        new ContentItemSnapshot("items", 2L, "Unused"))));
        ImportValidationResult result = validator.validate(
                batch(ImportMode.REPLACE,
                        item("items", 1L, "Used", 0),
                        item("items", 2L, "Unused", 1)),
                existing,
                usage("items", 1L));

        assertEquals(List.of(ImportAction.ARCHIVE, ImportAction.UPDATE),
                result.items().stream().map(ImportDecision::action).toList());
        assertEquals(1, result.summary().itemsToArchive());
        assertEquals(1, result.summary().itemsToUpdate());
        assertEquals(1, result.summary().itemsWithConflicts());
        assertTrue(result.canProceed());
    }

    @Test
    void duplicateIncomingIdsAndNormalizedNamesAreErrorsPerType() {
        ImportValidationResult result = validator.validate(
                batch(ImportMode.ADD,
                        item("feats", 3L, "Power Attack", 0),
                        item("feats", 3L, "power  attack", 1),
                        item("items", 3L, "Power Attack", 2)),
                new ContentSnapshot(Map.of()),
                emptyUsage());

        assertEquals(3, result.items().size());
        assertEquals(4, result.errors().size());
        assertEquals(2, result.summary().itemsWithErrors());
        assertEquals(List.of(ImportAction.SKIP, ImportAction.SKIP, ImportAction.ADD),
                result.items().stream().map(ImportDecision::action).toList());
        assertFalse(result.canProceed());
    }

    @Test
    void persistedNameAmbiguityIsAnErrorButIdFirstResolutionWins() {
        ContentSnapshot existing = new ContentSnapshot(Map.of(
                "spells", List.of(
                        new ContentItemSnapshot("spells", 1L, "Magic Missile"),
                        new ContentItemSnapshot("spells", 2L, " magic   missile "))));
        ImportValidationResult ambiguous = validator.validate(
                batch(ImportMode.UPDATE, item("spells", null, "MAGIC MISSILE", 0)),
                existing,
                emptyUsage());
        assertFalse(ambiguous.canProceed());
        assertTrue(ambiguous.errors().get(0).contains("Ambiguous persisted name"));
        assertEquals(ImportAction.SKIP, ambiguous.items().get(0).action());

        ImportValidationResult byId = validator.validate(
                batch(ImportMode.UPDATE, item("spells", 1L, "Renamed", 0)),
                existing,
                emptyUsage());
        assertTrue(byId.canProceed());
        assertEquals(ImportAction.UPDATE, byId.items().get(0).action());
        assertEquals(1L, byId.items().get(0).existingId());
    }

    @Test
    void malformedUnknownAndInvalidModeDataCannotProceed() {
        List<ImportItemSnapshot> input = new ArrayList<>();
        input.add(null);
        input.add(item("notSupported", 1L, "Unknown", 1));
        input.add(item("feats", 0L, " ", 2));
        input.add(item("feats", null, "Valid", -1));

        ImportValidationResult result = validator.validate(
                new ImportBatch(null, input),
                new ContentSnapshot(Map.of()),
                emptyUsage());

        assertEquals(4, result.items().size());
        assertEquals(4, result.summary().itemsWithErrors());
        assertEquals(6, result.errors().size());
        assertTrue(result.items().stream().allMatch(item -> item.action() == ImportAction.SKIP));
        assertFalse(result.canProceed());
    }

    @Test
    void outputOrderFollowsIncomingOrderAndIsDeterministic() {
        Map<String, List<ContentItemSnapshot>> persisted = new HashMap<>();
        persisted.put("items", List.of(new ContentItemSnapshot("items", 2L, "Second")));
        persisted.put("feats", List.of(new ContentItemSnapshot("feats", 1L, "First")));

        ImportBatch input = batch(ImportMode.UPDATE,
                item("items", null, "second", 8),
                item("feats", null, "first", 3),
                item("buffs", null, "New", 13));
        ImportValidationResult first = validator.validate(input, new ContentSnapshot(persisted), emptyUsage());
        ImportValidationResult second = validator.validate(input, new ContentSnapshot(persisted), emptyUsage());

        assertEquals(List.of("items", "feats", "buffs"),
                first.items().stream().map(ImportDecision::type).toList());
        assertEquals(first.items(), second.items());
        assertEquals(first.summary().itemsToAdd(), second.summary().itemsToAdd());
        assertEquals(List.of(8, 3, 13),
                first.items().stream().map(ImportDecision::sourceIndex).toList());
    }

    @Test
    void conflictsDoNotChangeErrorBasedCanProceedCompatibility() {
        ImportValidationResult result = validator.validate(
                batch(ImportMode.REPLACE, item("items", 5L, "Potion", 0)),
                existing(new ContentItemSnapshot("items", 5L, "Potion")),
                usage("items", 5L));

        assertTrue(result.hasConflicts());
        assertFalse(result.errors().iterator().hasNext());
        assertTrue(result.canProceed());
        assertEquals(1, result.warnings().size());
    }

    private static ImportItemSnapshot item(String type, Long id, String name, int index) {
        return new ImportItemSnapshot(type, id, name, index);
    }

    private static ImportBatch batch(ImportMode mode, ImportItemSnapshot... items) {
        return new ImportBatch(mode, List.of(items));
    }

    private static ContentSnapshot existing(ContentItemSnapshot item) {
        return new ContentSnapshot(Map.of(item.type(), List.of(item)));
    }

    private static UsageSnapshot emptyUsage() {
        return new UsageSnapshot(Map.of());
    }

    private static UsageSnapshot usage(String type, long id) {
        return new UsageSnapshot(Map.of(
                new ContentKey(type, id),
                List.of(new UsageReference("character", 100L, "Aria", 3, "Fighter"))));
    }
}
