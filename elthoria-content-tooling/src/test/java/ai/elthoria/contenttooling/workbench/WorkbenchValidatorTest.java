package ai.elthoria.contenttooling.workbench;

import ai.elthoria.contenttooling.workbench.WorkbenchContracts.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class WorkbenchValidatorTest {
    private static final String HASH = "a".repeat(64);
    private final WorkbenchValidator validator = new WorkbenchValidator();
    private ContentRecord record(String kind, Map<String, Object> data) {
        return new ContentRecord(1, "record-1", 1, kind, "Authored fixture", data,
                List.of(new Evidence(1, null, "Literal quote", "source-1", 1, HASH, "profile-1", 1, HASH)),
                "source-1", 1, HASH, "profile-1", 1, HASH, "data/content/runs/plan-1/capture-1/raw-output.json", "gm_only", "draft", "fixture", Map.of());
    }
    private boolean has(Validation validation, String code) { return validation.diagnostics().stream().anyMatch(d -> code.equals(d.code())); }

    @Test void summedDiceAreNotUniformEndpointWidths() {
        Validation validation = validator.validate(record("roll_table", Map.of("dice", "2d6", "rows", List.of(
                Map.of("start", 2, "end", 6, "outcome", "low"), Map.of("start", 7, "end", 12, "outcome", "high")))), 1);
        assertTrue(validation.valid()); assertFalse(validation.playableCompatible());
        assertEquals("15/36", validation.diceDistribution().get("0"));
        assertEquals("21/36", validation.diceDistribution().get("1"));
        assertEquals(BigInteger.valueOf(6), WorkbenchValidator.diceDistribution("2d6").get(7));
        assertEquals(BigInteger.ONE, WorkbenchValidator.diceDistribution("2d6+2").get(4));
    }
    @Test void tableOverlapsGapsAndOutOfDomainRemainDiagnostics() {
        Validation result = validator.validate(record("roll_table", Map.of("dice", "1d6", "rows", List.of(
                Map.of("start", 1, "end", 3, "outcome", "a"), Map.of("start", 3, "end", 4, "outcome", "b"),
                Map.of("start", 8, "end", 9, "outcome", "c")))), 1);
        assertFalse(result.valid()); assertTrue(has(result, "OVERLAP")); assertTrue(has(result, "GAPS")); assertTrue(has(result, "DICE_DOMAIN"));
        assertThrows(IllegalArgumentException.class, () -> WorkbenchValidator.diceDistribution("20d1000"));
        assertThrows(IllegalArgumentException.class, () -> WorkbenchValidator.diceDistribution("garbage"));
    }
    @Test void oversizedDiceArraysAndAggregateConvolutionWorkFailBeforeConvolution() {
        for (int count : List.of(5, 1000)) {
            var fixture = record("statblock", Map.of("numbers", Map.of("hp", 10),
                    "dice", Collections.nCopies(count, "20d100")));
            var result = assertTimeout(Duration.ofSeconds(2), () -> validator.validate(fixture, 1));
            assertFalse(result.valid()); assertTrue(has(result, "DICE"));
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.message().contains(count == 5 ? "Aggregate" : "array")));
        }
        var budget = new WorkbenchValidator.SemanticBudget();
        for (int i = 0; i < 4; i++) budget.reserve("statblock", Map.of("dice", "20d100"));
        assertThrows(IllegalArgumentException.class, () -> budget.reserve("statblock", Map.of("dice", "20d100")));
        assertThrows(IllegalArgumentException.class, () -> new WorkbenchValidator.SemanticBudget().reserve("statblock",
                Map.of("dice", Collections.nCopies(WorkbenchValidator.MAX_DICE_EXPRESSIONS + 1, "1d1"))));
    }
    @Test void normalDiceArraysModifiersAndRepeatedExpressionsRemainExactAndBudgetsArePerCall() {
        var fixture = record("statblock", Map.of("numbers", Map.of("hp", 10),
                "dice", List.of("2d6", "2d6", "1d20-1")));
        assertTrue(validator.validate(fixture, 1).valid());
        assertTrue(validator.validate(fixture, 1).valid());
        assertTrue(validator.validate(record("statblock", Map.of("numbers", Map.of("hp", 10),
                "dice", Collections.nCopies(WorkbenchValidator.MAX_DICE_EXPRESSIONS, "1d1"))), 1).valid());
        var budget = new WorkbenchValidator.SemanticBudget();
        assertTrue(validator.validate(fixture, 1, budget).valid());
        var table = record("roll_table", Map.of("dice", "2d6", "rows", List.of(
                Map.of("start", 2, "end", 6, "outcome", "low"), Map.of("start", 7, "end", 12, "outcome", "high"))));
        var first = validator.validate(table, 1, budget);
        var repeated = validator.validate(table, 1, budget);
        assertTrue(first.valid()); assertEquals(first, repeated);
        assertEquals("15/36", repeated.diceDistribution().get("0"));
        assertEquals(BigInteger.ONE, WorkbenchValidator.diceDistribution("1d20-1").get(0));
        assertEquals(BigInteger.valueOf(36), WorkbenchValidator.diceDistribution("2d6").values().stream().reduce(BigInteger.ZERO, BigInteger::add));
    }
    @Test void repeatedRollIntervalsAlsoSpendTheAggregateSemanticBudget() {
        var data = Map.<String, Object>of("dice", "1d1000", "rows",
                Collections.nCopies(1000, Map.of("start", 1, "end", 1000, "outcome", "Authored")));
        var budget = new WorkbenchValidator.SemanticBudget();
        for (int i = 0; i < 7; i++) budget.reserve("roll_table", data);
        assertThrows(IllegalArgumentException.class, () -> budget.reserve("roll_table", data));
    }
    @Test void classCellsKeepUnknownBlankDashAndZeroWithoutForcedMapping() {
        Map<String, Object> cells = new LinkedHashMap<>();
        cells.put("spellSlots", "-"); cells.put("unreadable", null); cells.put("blank", ""); cells.put("zero", 0);
        ContentRecord record = record("class_table", Map.of("rows", List.of(Map.of("level", 1, "cells", cells)), "unknownPrintedNote", "retain me"));
        cells.put("spellSlots", "mutated later");
        Validation result = validator.validate(record, 1);
        assertTrue(result.valid()); assertFalse(result.playableCompatible());
        assertEquals("retain me", record.data().get("unknownPrintedNote"));
        assertEquals("-", ((Map<?, ?>) ((Map<?, ?>) ((List<?>) record.data().get("rows")).get(0)).get("cells")).get("spellSlots"));
        assertThrows(UnsupportedOperationException.class, () -> record.data().put("new", 1));
    }
    @Test void classDuplicateLevelsSequenceAndAlignmentAreErrors() {
        Validation result = validator.validate(record("class_table", Map.of("rows", List.of(
                Map.of("level", 1, "cells", Map.of("bab", 0)), Map.of("level", 1, "cells", Map.of("slots", "-")),
                Map.of("level", 3, "cells", Map.of("bab", "+2"))))), 1);
        assertFalse(result.valid()); assertTrue(has(result, "DUPLICATE_LEVEL")); assertTrue(has(result, "LEVEL_SEQUENCE")); assertTrue(has(result, "COLUMN_ALIGNMENT"));
    }
    @Test void statsStayNullableAndLiteralNoClampOrStringCoercion() {
        Map<String, Object> numbers = new LinkedHashMap<>(); numbers.put("strength", null); numbers.put("cr", new BigDecimal("0.5")); numbers.put("hp", -5);
        ContentRecord record = record("statblock", Map.of("numbers", numbers));
        Validation result = validator.validate(record, 1);
        assertTrue(result.valid()); assertTrue(has(result, "MISSING_NUMBER"));
        assertNull(((Map<?, ?>) record.data().get("numbers")).get("strength"));
        assertEquals(-5, ((Map<?, ?>) record.data().get("numbers")).get("hp"));
        assertFalse(validator.validate(record("statblock", Map.of("numbers", Map.of("hp", "10"))), 1).valid());
    }
    @Test void evidenceUsesPhysicalPagesAndNormalizedBounds() {
        assertFalse(validator.validate(record("rule_text", Map.of("text", "Rule")), 0).valid());
        assertTrue(WorkbenchValidator.validRegion(new Region(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ONE)));
        assertFalse(WorkbenchValidator.validRegion(new Region(new BigDecimal("0.8"), BigDecimal.ZERO, new BigDecimal("0.3"), BigDecimal.ONE)));
        assertFalse(validator.validate(record("rule_text", Map.of("text", "")), 1).valid());
    }
    @Test void extremeDecimalScalesAndPrecisionAreRejectedBeforeArithmeticWithoutRounding() {
        for (var decimal : List.of(new BigDecimal("1e-100000000"), new BigDecimal("1e+100000000"),
                new BigDecimal(BigInteger.ONE, Integer.MIN_VALUE), new BigDecimal("9".repeat(129)))) {
            assertTimeout(Duration.ofSeconds(2), () -> {
                assertFalse(WorkbenchValidator.validRegion(new Region(decimal, BigDecimal.ZERO, new BigDecimal("0.5"), BigDecimal.ONE)));
                assertFalse(WorkbenchValidator.validRegion(new Region(BigDecimal.ZERO, BigDecimal.ZERO, decimal, BigDecimal.ONE)));
                assertThrows(IllegalArgumentException.class, () -> WorkbenchValidator.boundedDecimal(decimal));
                assertNull(WorkbenchValidator.integer(decimal));
                assertFalse(validator.validate(record("statblock", Map.of("numbers", Map.of("hp", decimal))), 1).valid());
            });
        }
        assertEquals(new BigDecimal("0.1000"), WorkbenchValidator.boundedDecimal(new BigDecimal("0.1000")));
        assertTrue(WorkbenchValidator.validRegion(new Region(new BigDecimal("1e-128"), BigDecimal.ZERO, new BigDecimal("0.5"), BigDecimal.ONE)));
    }
    @Test void originalVisualReferencesAreNotInventedAssetsOrTopology() {
        Map<String, Object> reference = Map.of("sourceId", "source-1", "sourceRevision", 1, "page1based", 1);
        assertTrue(validator.validate(record("map", Map.of("reference", reference)), 1).valid());
        assertFalse(validator.validate(record("map", Map.of("reference", reference, "walls", List.of())), 1).valid());
        assertFalse(validator.validate(record("portrait", Map.of("reference", Map.of("url", "https://invalid.example"))), 1).valid());
        assertTrue(WorkbenchValidator.validCalibration(Map.of("gridType", "square", "units", "feet", "cellPixels", 32, "origin", Map.of("x", 0, "y", 0))));
        assertFalse(WorkbenchValidator.validCalibration(Map.of("gridType", "square", "units", "feet", "cellPixels", 0, "origin", Map.of("x", 0, "y", 0))));
    }
    @Test void schemaAssertionsAreDeterministicAndUnsupportedVocabularyFails() {
        Map<String, Object> schema = Map.of("type", "object", "required", List.of("count"), "properties", Map.of("count", Map.of("type", "integer", "minimum", 1)), "additionalProperties", false);
        assertTrue(WorkbenchOutputSchema.validate(schema, Map.of("count", 1)).isEmpty());
        assertFalse(WorkbenchOutputSchema.validate(schema, Map.of("count", "1")).isEmpty());
        assertFalse(WorkbenchOutputSchema.validate(schema, Map.of("count", 0)).isEmpty());
        assertFalse(WorkbenchOutputSchema.validate(schema, Map.of("count", 1, "hidden", 2)).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> WorkbenchOutputSchema.checkSupported(Map.of("$ref", "elsewhere")));
    }
    @Test void versionsAndProviderModelBindingsAreMandatory() {
        assertThrows(IllegalArgumentException.class, () -> new Candidate(2, "rule_text", "Rule", Map.of("text", "a"), List.of(new PageEvidence(1, null, null))));
        assertThrows(IllegalArgumentException.class, () -> new ParseProfile(1, null, "chosen", "pdf", "p1", "s1", List.of("rule_text"), Map.of("type", "object"), "prompt", "system", 1, 1000, 1, null));
        var missingOperation = assertThrows(IllegalArgumentException.class, () -> new ParseProfile(1, "explicit-provider", "chosen", null, "p1", "s1", List.of("rule_text"), Map.of("type", "object"), "prompt", "system", 1, 1000, 1, null));
        assertTrue(missingOperation.getMessage().contains("operation"));
        assertThrows(IllegalArgumentException.class, () -> WorkbenchContracts.id("../outside"));
        assertThrows(IllegalArgumentException.class, () -> WorkbenchContracts.visibility("shared"));
    }
}
