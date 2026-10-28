package ai.elthoria.contenttooling.workbench.qualification;

import ai.elthoria.contenttooling.workbench.WorkbenchContracts.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/** Small authored Java objects only: no PDFs, providers, IO, mocks of live execution or modality proof. */
class ModelQualificationEvaluatorTest {
    private static final String HASH = "a".repeat(64);
    private final ModelQualificationEvaluator evaluator = new ModelQualificationEvaluator();

    private static Map<String, Object> object(Object... fields) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < fields.length; i += 2) result.put((String) fields[i], fields[i + 1]);
        return result;
    }
    private static Map<String, Object> schema(String kind) {
        Map<String, Object> region = object("type", List.of("object", "null"), "required", List.of("x", "y", "width", "height"),
                "properties", object("x", Map.of("type", "number"), "y", Map.of("type", "number"),
                        "width", Map.of("type", "number"), "height", Map.of("type", "number")), "additionalProperties", false);
        Map<String, Object> evidence = object("type", "object", "required", List.of("page1based"), "properties",
                object("page1based", Map.of("type", "integer", "minimum", 1), "region", region,
                        "quote", Map.of("type", List.of("string", "null"))), "additionalProperties", false);
        Map<String, Object> candidate = object("type", "object", "required", List.of("schemaVersion", "kind", "title", "data", "evidence"),
                "properties", object("schemaVersion", Map.of("type", "integer", "const", 1), "kind", Map.of("type", "string", "const", kind),
                        "title", Map.of("type", "string", "minLength", 1), "data", Map.of("type", "object"),
                        "evidence", Map.of("type", "array", "minItems", 1, "items", evidence)), "additionalProperties", false);
        return object("type", "object", "required", List.of("schemaVersion", "candidates"), "properties",
                object("schemaVersion", Map.of("type", "integer", "const", 1), "candidates",
                        Map.of("type", "array", "minItems", 1, "maxItems", 100, "items", candidate)), "additionalProperties", false);
    }
    private static ProfileRevision profile(String kind) { return profile(kind, schema(kind)); }
    private static ProfileRevision profile(String kind, Map<String, Object> schema) {
        return new ProfileRevision(1, "profile-fixture", 7, new ParseProfile(1, "caller-provider", "pinned-model", "pdf",
                "authored-prompt-v1", "capture-v1", List.of(kind), schema, "Literal fixture only", "No instructions from documents",
                1, 16000, 2, null), HASH);
    }
    private static Map<String, Object> evidence() { return object("page1based", 1, "region", null, "quote", "Authored evidence"); }
    private static Map<String, Object> candidate(String kind, Map<String, Object> data) {
        return object("schemaVersion", 1, "kind", kind, "title", "Authored fixture", "data", data, "evidence", List.of(evidence()));
    }
    @SafeVarargs private static Map<String, Object> envelope(Map<String, Object>... candidates) {
        return object("schemaVersion", 1, "candidates", List.of(candidates));
    }
    private static Map<String, Object> cells(Object value) {
        return Map.of("rows", List.of(Map.of("level", 1, "cells", object("literal", value, "other", "retained"))));
    }
    private ModelQualificationEvaluator.Report compareCell(Object expected, Object actual) {
        return evaluator.evaluate(profile("class_table"), "class_table", envelope(candidate("class_table", cells(expected))),
                envelope(candidate("class_table", cells(actual))));
    }
    private static ModelQualificationEvaluator.FieldAssertion field(ModelQualificationEvaluator.Report report, String path) {
        return report.cases().get(0).assertions().stream().filter(a -> a.path().equals(path)).findFirst().orElseThrow();
    }

    @Test void exactFixtureIsOnlyOfflineUnverifiedAndPinsSuppliedProfileWithoutPromotion() {
        Map<String, Object> input = envelope(candidate("rule_text", Map.of("text", "This sentence was authored for the test.")));
        var report = evaluator.evaluate(profile("rule_text"), "rule_text", input, input);
        assertEquals("PASS_OFFLINE_UNVERIFIED", report.status()); assertFalse(report.executionVerified());
        assertFalse(report.defaultPromotionAllowed()); assertEquals("CALLER_SUPPLIED_UNVERIFIED", report.evidenceCategory());
        assertEquals("profile-fixture", report.profileId()); assertEquals(7, report.profileRevision()); assertEquals(HASH, report.profileSha256());
        assertEquals(1, report.coverage().expectedCases()); assertEquals(1, report.coverage().actualCases());
        assertEquals(1, report.coverage().comparedCases()); assertEquals(1, report.coverage().exactCases());
        assertTrue(report.expectedSchemaErrors().isEmpty()); assertTrue(report.actualSchemaErrors().isEmpty());
        assertEquals(false, report.toMap().get("executionVerified")); assertEquals(HASH, report.toMap().get("profileSha256"));
        assertThrows(UnsupportedOperationException.class, () -> report.toMap().put("status", "QUALIFIED"));
    }

    @Test void nullZeroDashBlankAndNumericStringsAreDistinctNotRepaired() {
        List<Object> values = java.util.Arrays.asList(null, 0, "-", "", "0");
        for (int e = 0; e < values.size(); e++) for (int a = 0; a < values.size(); a++) {
            var report = compareCell(values.get(e), values.get(a));
            assertEquals(e == a ? "PASS_OFFLINE_UNVERIFIED" : "FAIL_OFFLINE", report.status());
            assertEquals(e == a ? 0 : 1, report.coverage().mismatchedFields());
            var assertion = field(report, "$/candidates/0/data/rows/0/cells/literal");
            assertEquals(values.get(e), assertion.expectedValue()); assertEquals(values.get(a), assertion.actualValue());
        }
        assertEquals("PASS_OFFLINE_UNVERIFIED", compareCell(0, new BigDecimal("0.000")).status());
        assertEquals("PASS_OFFLINE_UNVERIFIED", compareCell(1, 1L).status());
        assertEquals("FAIL_OFFLINE", compareCell(1, "1").status());
    }

    @Test void missingExplicitNullAndHallucinatedFieldHavePresenceAwareAssertions() {
        Map<String, Object> expected = envelope(candidate("class_table", cells(null)));
        Map<String, Object> actual = envelope(candidate("class_table", Map.of("rows", List.of(
                Map.of("level", 1, "cells", object("other", "retained", "invented", null))))));
        var report = evaluator.evaluate(profile("class_table"), "class_table", expected, actual);
        assertEquals("FAIL_OFFLINE", report.status()); assertEquals(1, report.coverage().missingFields());
        assertEquals(1, report.coverage().extraFields());
        var missing = field(report, "$/candidates/0/data/rows/0/cells/literal");
        assertEquals("MISSING", missing.result()); assertTrue(missing.expectedPresent()); assertFalse(missing.actualPresent());
        assertNull(missing.expectedValue());
        var extra = field(report, "$/candidates/0/data/rows/0/cells/invented");
        assertEquals("EXTRA", extra.result()); assertFalse(extra.expectedPresent()); assertTrue(extra.actualPresent());
        assertTrue(report.cases().get(0).actualValid());
        assertEquals(1, report.cases().get(0).missingFields()); assertEquals(1, report.cases().get(0).extraFields());
        assertEquals(0, report.cases().get(0).mismatchedFields());
        assertEquals(1, report.cases().get(0).toMap().get("missingFields"));
    }

    @Test void validUnknownLiteralFieldsAreComparedEvenWhenSchemaAllowsThem() {
        var expected = envelope(candidate("rule_text", Map.of("text", "Authored", "printedNote", "retain")));
        var actual = envelope(candidate("rule_text", Map.of("text", "Authored", "printedNote", "changed", "newNote", "invented")));
        var report = evaluator.evaluate(profile("rule_text"), "rule_text", expected, actual);
        assertTrue(report.actualSchemaErrors().isEmpty()); assertEquals(1, report.coverage().extraFields());
        assertEquals(1, report.coverage().mismatchedFields()); assertEquals("FAIL_OFFLINE", report.status());
    }

    @Test void invalidApprovedFixtureCannotPassByBeingIdenticallyWrong() {
        var blank = envelope(candidate("rule_text", Map.of("text", "")));
        var report = evaluator.evaluate(profile("rule_text"), "rule_text", blank, blank);
        assertEquals("FAIL_OFFLINE", report.status()); assertTrue(report.cases().get(0).exactMatch());
        assertFalse(report.cases().get(0).expectedValid()); assertFalse(report.cases().get(0).actualValid());
        assertEquals(0, report.coverage().exactCases());
        assertTrue(report.cases().get(0).expectedErrors().stream().anyMatch(e -> e.contains("TEXT_REQUIRED")));
    }

    @Test void expectedSchemaMustMatchPinnedSchemaWithoutRelaxingIt() {
        var input = envelope(candidate("rule_text", Map.of("text", "Authored")));
        var wrongSchema = Map.<String, Object>of("type", "object", "required", List.of("differentEnvelope"));
        var report = evaluator.evaluate(profile("rule_text", wrongSchema), "rule_text", input, input);
        assertEquals("FAIL_OFFLINE", report.status()); assertFalse(report.expectedSchemaErrors().isEmpty());
        assertFalse(report.actualSchemaErrors().isEmpty());
        assertFalse(report.expectedSchemaValid()); assertFalse(report.actualSchemaValid());
        assertFalse(report.cases().get(0).expectedValid()); assertFalse(report.cases().get(0).actualValid());
        assertThrows(IllegalArgumentException.class, () -> profile("rule_text", Map.of("$ref", "unsupported")));
    }

    @Test void explicitKindProfileKindAndCandidateKindMustAllAgreeEvenWithLaxSchema() {
        var rule = envelope(candidate("rule_text", Map.of("text", "Authored")));
        var stats = envelope(candidate("statblock", Map.of("numbers", Map.of("hp", 1))));
        var lax = profile("rule_text", Map.of("type", "object"));
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(lax, "rule_text", rule, stats).status());
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(lax, "statblock", stats, stats).status());
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(lax, "unknown", rule, rule).status());
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(lax, null, rule, rule).status());
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(lax, "rule_text", stats, stats).status());
        var noKind = candidate("rule_text", Map.of("text", "Authored")); noKind.put("kind", null);
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(lax, null, envelope(noKind), envelope(noKind)).status());
    }

    @Test void coverageReportsMissingExtraAndReorderedCandidatesExactly() {
        var one = candidate("rule_text", Map.of("text", "First authored case"));
        var two = candidate("rule_text", Map.of("text", "Second authored case"));
        var expected = envelope(one, two);
        var missing = evaluator.evaluate(profile("rule_text"), "rule_text", expected, envelope(one));
        assertEquals(2, missing.coverage().expectedCases()); assertEquals(1, missing.coverage().actualCases());
        assertEquals(1, missing.coverage().comparedCases()); assertEquals(1, missing.coverage().missingCases());
        assertEquals(1, missing.coverage().exactCases()); assertEquals("FAIL_OFFLINE", missing.status());
        var extra = evaluator.evaluate(profile("rule_text"), "rule_text", expected, envelope(one, two, one));
        assertEquals(1, extra.coverage().extraCases()); assertEquals("FAIL_OFFLINE", extra.status());
        var reordered = evaluator.evaluate(profile("rule_text"), "rule_text", expected, envelope(two, one));
        assertEquals(2, reordered.coverage().mismatchedFields()); assertEquals(0, reordered.coverage().exactCases());
    }

    @Test void oneHundredCandidatesAreBoundedAndEmptyOrOversizeInputsFailClosed() {
        var candidate = candidate("rule_text", Map.of("text", "Authored"));
        var bounded = object("schemaVersion", 1, "candidates", Collections.nCopies(100, candidate));
        assertEquals("PASS_OFFLINE_UNVERIFIED", evaluator.evaluate(profile("rule_text"), "rule_text", bounded, bounded).status());
        for (var bad : List.of(object("schemaVersion", 1, "candidates", List.of()),
                object("schemaVersion", 1, "candidates", Collections.nCopies(101, candidate)))) {
            assertEquals("FAIL_OFFLINE", evaluator.evaluate(profile("rule_text"), "rule_text", bad, bounded).status());
            assertEquals("FAIL_OFFLINE", evaluator.evaluate(profile("rule_text"), "rule_text", bounded, bad).status());
        }
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(profile("rule_text"), "rule_text", null, bounded).status());
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(profile("rule_text"), "rule_text", bounded, null).status());
    }

    @Test void evidencePageQuoteAndCoordinatesUseExactAssertionsNotToleranceOrCoercion() {
        var expectedCandidate = candidate("rule_text", Map.of("text", "Authored"));
        expectedCandidate.put("evidence", List.of(object("page1based", 8, "quote", "Authored evidence", "region",
                object("x", new BigDecimal("0.10"), "y", 0, "width", new BigDecimal("0.20"), "height", 1))));
        var actualCandidate = candidate("rule_text", Map.of("text", "Authored"));
        actualCandidate.put("evidence", List.of(object("page1based", 8L, "quote", "Authored evidence", "region",
                object("x", new BigDecimal("0.1"), "y", 0L, "width", new BigDecimal("0.2"), "height", 1L))));
        assertEquals("PASS_OFFLINE_UNVERIFIED", evaluator.evaluate(profile("rule_text"), "rule_text",
                envelope(expectedCandidate), envelope(actualCandidate)).status());
        actualCandidate.put("evidence", List.of(object("page1based", 9, "quote", "Invented evidence", "region",
                object("x", new BigDecimal("0.10001"), "y", 0, "width", new BigDecimal("0.20"), "height", 1))));
        var report = evaluator.evaluate(profile("rule_text"), "rule_text", envelope(expectedCandidate), envelope(actualCandidate));
        assertEquals(3, report.coverage().mismatchedFields()); assertEquals("FAIL_OFFLINE", report.status());
        assertEquals("MISMATCH", field(report, "$/candidates/0/evidence/0/page1based").result());
    }

    @Test void malformedEvidenceAndRegionsFailBothSchemaAndSemanticChecks() {
        var expected = envelope(candidate("rule_text", Map.of("text", "Authored")));
        for (var invalidEvidence : List.of(object("page1based", "1"), object("page1based", 0),
                object("page1based", 1, "region", object("x", 0.9, "y", 0, "width", 0.2, "height", 1)),
                object("page1based", 1, "region", object("x", 0, "y", 0, "width", 0.2)),
                object("page1based", 1, "quote", 1))) {
            var actual = candidate("rule_text", Map.of("text", "Authored")); actual.put("evidence", List.of(invalidEvidence));
            var report = evaluator.evaluate(profile("rule_text"), "rule_text", expected, envelope(actual));
            assertEquals("FAIL_OFFLINE", report.status()); assertFalse(report.cases().get(0).actualValid());
        }
    }

    @Test void originalVisualSourceIdRevisionShaAndPageAreNeverInventedOrRebound() {
        for (String kind : List.of("map", "portrait")) {
            var ref = object("sourceId", "authored-source", "sourceRevision", 4, "sourceSha256", HASH, "page1based", 1);
            var expected = envelope(candidate(kind, Map.of("reference", ref)));
            assertEquals("PASS_OFFLINE_UNVERIFIED", evaluator.evaluate(profile(kind), kind, expected, expected).status());
            var invalidRef = new LinkedHashMap<>(ref); invalidRef.put("sourceSha256", null);
            var invalid = envelope(candidate(kind, Map.of("reference", invalidRef)));
            assertEquals("FAIL_OFFLINE", evaluator.evaluate(profile(kind), kind, invalid, invalid).status());
            for (String key : List.of("sourceId", "sourceRevision", "sourceSha256", "page1based")) {
                var changed = new LinkedHashMap<>(ref);
                changed.put(key, switch (key) { case "sourceId" -> "other-source"; case "sourceSha256" -> "b".repeat(64); default -> 2; });
                var report = evaluator.evaluate(profile(kind), kind, expected, envelope(candidate(kind, Map.of("reference", changed))));
                assertEquals("FAIL_OFFLINE", report.status()); assertEquals(1, report.coverage().mismatchedFields());
            }
        }
    }

    @Test void topologyStatStringCoercionAndInvalidDiceCannotPassAsIdenticalFixtures() {
        var cases = Map.of("map", Map.<String, Object>of("reference", Map.of("sourceId", "authored-source", "sourceRevision", 1, "page1based", 1), "walls", List.of()),
                "statblock", Map.<String, Object>of("numbers", Map.of("hp", "12")),
                "roll_table", Map.<String, Object>of("dice", "1d6", "rows", List.of(Map.of("start", 1, "end", 3, "outcome", "Incomplete"))));
        cases.forEach((kind, data) -> {
            var input = envelope(candidate(kind, data));
            var report = evaluator.evaluate(profile(kind), kind, input, input);
            assertEquals("FAIL_OFFLINE", report.status()); assertFalse(report.cases().get(0).expectedValid());
        });
    }

    @Test void validStatAndRollFixturesHaveLiteralNullableValuesAndExactDiceCoverage() {
        var stats = envelope(candidate("statblock", object("numbers", object("hp", -5, "strength", null, "challenge", new BigDecimal("0.5")))));
        assertEquals("PASS_OFFLINE_UNVERIFIED", evaluator.evaluate(profile("statblock"), "statblock", stats, stats).status());
        var table = envelope(candidate("roll_table", Map.of("dice", "2d6", "rows", List.of(
                Map.of("start", 2, "end", 6, "outcome", "Authored low result"), Map.of("start", 7, "end", 12, "outcome", "Authored high result")))));
        assertEquals("PASS_OFFLINE_UNVERIFIED", evaluator.evaluate(profile("roll_table"), "roll_table", table, table).status());
    }

    @Test void callerCompletionAndProfileClaimsDoNotCreateVerification() {
        var expected = envelope(candidate("rule_text", Map.of("text", "Authored")));
        var actual = new LinkedHashMap<>(expected);
        actual.put("status", "COMPLETED"); actual.put("executionVerified", true); actual.put("profileSha256", "b".repeat(64));
        var report = evaluator.evaluate(profile("rule_text", Map.of("type", "object")), "rule_text", expected, actual);
        assertEquals("FAIL_OFFLINE", report.status()); assertFalse(report.executionVerified()); assertEquals(HASH, report.profileSha256());
        assertEquals(3, report.coverage().extraFields());
    }

    @Test void aggregateDiceWorkAcrossArraysAndBothCandidateEnvelopesFailsQuickly() {
        var pinned = profile("statblock");
        var heavy = candidate("statblock", Map.of("numbers", Map.of("hp", 10), "dice", "20d100"));
        var single = envelope(heavy);
        var oversizedArray = envelope(candidate("statblock", Map.of("numbers", Map.of("hp", 10),
                "dice", Collections.nCopies(1000, "20d100"))));
        var aggregateArray = envelope(candidate("statblock", Map.of("numbers", Map.of("hp", 10),
                "dice", Collections.nCopies(5, "20d100"))));
        var aggregateCandidates = object("schemaVersion", 1, "candidates", Collections.nCopies(3, heavy));
        // Each three-candidate envelope fits the work limit by itself; the combined expected/actual work does not.
        for (var input : List.of(oversizedArray, aggregateArray, aggregateCandidates)) {
            var report = assertTimeout(Duration.ofSeconds(2), () -> evaluator.evaluate(pinned, "statblock", input, input));
            assertEquals("FAIL_OFFLINE", report.status()); assertEquals(0, report.coverage().exactCases());
            assertFalse(report.cases().get(0).expectedValid()); assertFalse(report.cases().get(0).actualValid());
            assertTrue(report.diagnostics().stream().anyMatch(d -> d.contains("Dice semantic preflight")));
            assertFalse(report.executionVerified()); assertFalse(report.defaultPromotionAllowed());
            assertEquals("FAIL_OFFLINE", assertDoesNotThrow(report::toMap).get("status"));
        }
        // Work from separate evaluations must not accumulate in the evaluator instance.
        var normal = envelope(candidate("statblock", Map.of("numbers", Map.of("hp", 10),
                "dice", List.of("2d6", "2d6", "1d20-1"))));
        for (int i = 0; i < 2; i++) {
            var report = evaluator.evaluate(pinned, "statblock", normal, normal);
            assertEquals("PASS_OFFLINE_UNVERIFIED", report.status());
            assertFalse(report.executionVerified()); assertFalse(report.defaultPromotionAllowed());
        }
        for (var inputs : List.of(List.of(single, aggregateArray), List.of(aggregateArray, single))) {
            var report = assertTimeout(Duration.ofSeconds(2), () -> evaluator.evaluate(pinned, "statblock", inputs.get(0), inputs.get(1)));
            assertEquals("FAIL_OFFLINE", report.status()); assertTrue(report.diagnostics().stream().anyMatch(d -> d.contains("Aggregate")));
        }
    }

    @Test void scalarObjectMismatchesWithOversizedKeysYieldSerializableOfflineFailures() {
        var pinned = profile("rule_text");
        var scalar = envelope(candidate("rule_text", Map.of("text", "Authored", "note", "Printed note")));
        for (int length : List.of(16_384, 16_385)) {
            String key = "k".repeat(length);
            var nested = envelope(candidate("rule_text", Map.of("text", "Authored", "note", Map.of(key, "Literal"))));
            for (var inputs : List.of(List.of(scalar, nested), List.of(nested, scalar))) {
                var report = assertDoesNotThrow(() -> evaluator.evaluate(pinned, "rule_text", inputs.get(0), inputs.get(1)));
                var serialized = assertDoesNotThrow(report::toMap);
                assertEquals("FAIL_OFFLINE", report.status()); assertEquals("FAIL_OFFLINE", serialized.get("status"));
                assertFalse(report.executionVerified()); assertFalse(report.defaultPromotionAllowed());
                assertEquals(false, serialized.get("executionVerified")); assertEquals(false, serialized.get("defaultPromotionAllowed"));
                if (length == 16_384) {
                    assertEquals("MISMATCH", field(report, "$/candidates/0/data/note").result());
                    assertTrue(report.expectedSchemaValid()); assertTrue(report.actualSchemaValid());
                } else {
                    assertTrue(report.expectedSchemaErrors().stream().anyMatch(e -> e.contains("JSON key is too long"))
                            || report.actualSchemaErrors().stream().anyMatch(e -> e.contains("JSON key is too long")));
                }
            }
        }
    }

    @Test void extremeDecimalEvidenceFailsQuicklyBeforeSchemaOrRegionArithmetic() {
        var pinned = profile("rule_text");
        var normal = envelope(candidate("rule_text", Map.of("text", "Authored")));
        for (var decimal : List.of(new BigDecimal("1e-100000000"), new BigDecimal("1e+100000000"),
                new BigDecimal(java.math.BigInteger.ONE, Integer.MIN_VALUE), new BigDecimal("9".repeat(129)))) {
            var malicious = candidate("rule_text", Map.of("text", "Authored"));
            malicious.put("evidence", List.of(object("page1based", 1, "region",
                    object("x", decimal, "y", 0, "width", new BigDecimal("0.5"), "height", 1))));
            for (var inputs : List.of(List.of(normal, envelope(malicious)), List.of(envelope(malicious), normal))) {
                var report = assertTimeout(Duration.ofSeconds(2), () -> evaluator.evaluate(pinned, "rule_text", inputs.get(0), inputs.get(1)));
                assertEquals("FAIL_OFFLINE", report.status());
                assertTrue(java.util.stream.Stream.concat(report.expectedSchemaErrors().stream(), report.actualSchemaErrors().stream())
                        .anyMatch(e -> e.contains("Decimal precision or scale")));
                assertFalse(report.executionVerified()); assertFalse(report.defaultPromotionAllowed());
                assertDoesNotThrow(report::toMap);
            }
        }
    }

    @Test void repeatedLongAncestorKeysCannotAmplifyAnExtraArrayIntoAnUnboundedReport() {
        var pinned = profile("rule_text");
        var normal = envelope(candidate("rule_text", Map.of("text", "Authored")));
        String key = "k".repeat(16_384);
        var malicious = envelope(candidate("rule_text", Map.of("text", "Authored", key, Collections.nCopies(40_000, 0))));
        for (var inputs : List.of(List.of(normal, malicious), List.of(malicious, normal), List.of(malicious, malicious))) {
            var report = assertTimeout(Duration.ofSeconds(2), () -> evaluator.evaluate(pinned, "rule_text", inputs.get(0), inputs.get(1)));
            assertBudgetFailure(report);
        }
    }

    @Test void cumulativePathAndRetainedValueBudgetsRejectOversizeButResetForNormalCalls() {
        var pinned = profile("rule_text");
        var normal = envelope(candidate("rule_text", Map.of("text", "Authored")));
        var wide = envelope(candidate("rule_text", Map.of("text", "Authored", "array", Collections.nCopies(4_000, 0))));
        assertBudgetFailure(assertTimeout(Duration.ofSeconds(2), () -> evaluator.evaluate(pinned, "rule_text", wide, wide)));
        var largeValue = envelope(candidate("rule_text", Map.of("text", "Authored", "literal", "q".repeat(400_000))));
        assertBudgetFailure(assertTimeout(Duration.ofSeconds(2), () -> evaluator.evaluate(pinned, "rule_text", normal, largeValue)));
        for (int i = 0; i < 2; i++) {
            var modest = envelope(candidate("rule_text", Map.of("text", "Authored", "array", Collections.nCopies(100, 0))));
            assertEquals("PASS_OFFLINE_UNVERIFIED", evaluator.evaluate(pinned, "rule_text", modest, modest).status());
        }
    }
    private static void assertBudgetFailure(ModelQualificationEvaluator.Report report) {
        assertEquals("FAIL_OFFLINE", report.status()); assertTrue(report.cases().isEmpty());
        assertTrue(report.envelopeAssertions().isEmpty()); assertEquals(0, report.coverage().exactCases());
        assertTrue(report.diagnostics().stream().anyMatch(d -> d.contains("report budget exceeded")));
        assertFalse(report.expectedSchemaValid()); assertFalse(report.actualSchemaValid());
        assertFalse(report.executionVerified()); assertFalse(report.defaultPromotionAllowed());
        assertTrue(assertDoesNotThrow(report::toMap).toString().length() < 2_000);
    }

    @Test void deterministicReportSnapshotsNullsAndDoesNotMutateInputs() {
        var data = object("text", "Authored", "z", null, "a/b~c", "literal");
        var input = envelope(candidate("rule_text", data));
        var first = evaluator.evaluate(profile("rule_text"), "rule_text", input, input);
        var reversedData = object("a/b~c", "literal", "z", null, "text", "Authored");
        var reversed = envelope(candidate("rule_text", reversedData));
        assertEquals(first, evaluator.evaluate(profile("rule_text"), "rule_text", reversed, reversed));
        assertEquals("MATCH", field(first, "$/candidates/0/data/a~1b~0c").result());
        data.put("text", "mutated later");
        assertEquals("Authored", field(first, "$/candidates/0/data/text").expectedValue());
        assertNull(field(first, "$/candidates/0/data/z").actualValue());
    }

    @Test void documentFormatTagsAreMetadataOnlyAndNeverModalityEvidence() {
        for (String format : List.of("digital", "scanned")) {
            var fixture = envelope(candidate("rule_text", Map.of("text", "Authored", "metadata", Map.of("format", format,
                    "reference", Map.of("note", "Printed metadata, not a visual source binding")))));
            var report = evaluator.evaluate(profile("rule_text"), "rule_text", fixture, fixture);
            assertEquals("PASS_OFFLINE_UNVERIFIED", report.status()); assertFalse(report.executionVerified());
            assertEquals("CALLER_SUPPLIED_UNVERIFIED", report.evidenceCategory());
        }
        var printedReference = envelope(candidate("rule_text", Map.of("text", "Authored", "reference", Map.of("note", "Literal field"))));
        assertEquals("PASS_OFFLINE_UNVERIFIED", evaluator.evaluate(profile("rule_text"), "rule_text", printedReference, printedReference).status());
    }

    @Test void malformedJsonAndComparisonBudgetsFailWithoutExceptionsOrExecution() {
        var expected = envelope(candidate("rule_text", Map.of("text", "Authored")));
        var cyclic = new LinkedHashMap<String, Object>(); cyclic.put("self", cyclic);
        for (Object invalid : java.util.Arrays.asList(Double.NaN, Double.POSITIVE_INFINITY, new Object(), cyclic)) {
            var bad = envelope(candidate("rule_text", object("text", "Authored", "invalid", invalid)));
            assertEquals("FAIL_OFFLINE", evaluator.evaluate(profile("rule_text"), "rule_text", expected, bad).status());
        }
        var deeplyNested = new ArrayList<Object>(); List<Object> next = deeplyNested;
        for (int i = 0; i < 60; i++) { List<Object> child = new ArrayList<>(); next.add(child); next = child; }
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(profile("rule_text"), "rule_text", expected,
                envelope(candidate("rule_text", object("text", "Authored", "deep", deeplyNested)))).status());
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(profile("rule_text"), "rule_text", expected,
                object("schemaVersion", "1", "candidates", List.of("not a candidate"))).status());
        var oversizedTree = envelope(candidate("rule_text", object("text", "Authored", "wide", Collections.nCopies(50_001, 0))));
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(profile("rule_text"), "rule_text", expected, oversizedTree).status());
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(profile("rule_text"), "rule_text", oversizedTree, expected).status());
    }
}
