package ai.elthoria.contenttooling.workbench.qualification;

import ai.elthoria.contenttooling.workbench.qualification.CrawlQualificationEvaluator.*;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/** All identities/checksums are authored values; these tests never perform a crawl or touch the filesystem. */
class CrawlQualificationEvaluatorTest {
    private static final String HASH = "a".repeat(64);
    private static final String ROOT = "/offline/authored-sources";
    private static final List<String> STEPS = List.of("LOADING", "MARKDOWN_EXTRACTION", "CHUNKING", "LEXICAL_INDEX");
    private static final PublishedTarget TARGET = new PublishedTarget("published/authored.md", HASH, "authored-record", 3);
    private static final Map<String, String> BASELINE = Map.of("unrelated/source.md", "b".repeat(64));
    private final CrawlQualificationEvaluator evaluator = new CrawlQualificationEvaluator();

    private static Plan plan() { return new Plan("canonical-folder-knowledge", ROOT, STEPS, List.of(TARGET), BASELINE); }
    private static Observation observed(String kb, String root, List<String> requested, List<String> completed,
                                        List<PublishedTarget> targets, Map<String, String> baseline,
                                        String state, boolean terminal, boolean truncated, List<String> errors) {
        return new Observation(kb, root, requested, completed, targets, baseline, state, terminal, truncated, errors);
    }
    private static Observation complete() {
        return observed("canonical-folder-knowledge", ROOT, STEPS, STEPS, List.of(TARGET), BASELINE, "COMPLETED", true, false, List.of());
    }
    private static boolean failed(Report report, String field) {
        return report.checks().stream().anyMatch(c -> field.equals(c.field()) && !c.matches());
    }

    @Test void completedCallerReceiptCanOnlyPassOfflineAndCannotPromoteOrVerify() {
        var report = evaluator.evaluate(plan(), complete());
        assertEquals("PASS_OFFLINE_UNVERIFIED", report.status()); assertFalse(report.executionVerified());
        assertFalse(report.defaultPromotionAllowed()); assertEquals("CALLER_SUPPLIED_UNVERIFIED", report.evidenceCategory());
        assertEquals(false, report.toMap().get("executionVerified"));
        assertTrue(report.checks().stream().allMatch(Check::matches));
        assertEquals(report, evaluator.evaluate(plan(), complete()));
        assertThrows(UnsupportedOperationException.class, () -> report.toMap().put("status", "QUALIFIED"));
    }

    @Test void kbAndRootIdentityCannotChangeOrBeNormalizedIntoAClaimedMatch() {
        for (String kb : List.of("different-knowledge", "canonical-folder-knowledge ", "")) {
            var report = evaluator.evaluate(plan(), observed(kb, ROOT, STEPS, STEPS, List.of(TARGET), BASELINE, "COMPLETED", true, false, List.of()));
            assertEquals("FAIL_OFFLINE", report.status()); assertTrue(failed(report, "knowledgeBase"));
        }
        for (String root : List.of(ROOT + "/", ROOT + "/child/..", "/other/authored-sources")) {
            var report = evaluator.evaluate(plan(), observed("canonical-folder-knowledge", root, STEPS, STEPS,
                    List.of(TARGET), BASELINE, "COMPLETED", true, false, List.of()));
            assertEquals("FAIL_OFFLINE", report.status()); assertTrue(failed(report, "root"));
        }
    }

    @Test void targetChecksumRecordIdRevisionAndExactTargetMustMatch() {
        for (var target : List.of(new PublishedTarget(TARGET.target(), "c".repeat(64), TARGET.recordId(), 3),
                new PublishedTarget(TARGET.target(), HASH, TARGET.recordId(), 4),
                new PublishedTarget(TARGET.target(), HASH, "other-record", 3),
                new PublishedTarget("published/different.md", HASH, TARGET.recordId(), 3))) {
            var report = evaluator.evaluate(plan(), observed("canonical-folder-knowledge", ROOT, STEPS, STEPS,
                    List.of(target), BASELINE, "COMPLETED", true, false, List.of()));
            assertEquals("FAIL_OFFLINE", report.status()); assertTrue(failed(report, "targets"));
        }
    }

    @Test void baselineDeletionMutationAndAdditionAllFailAndInputsRemainUntouched() {
        for (var baseline : List.of(Map.<String, String>of(), Map.of("unrelated/source.md", "c".repeat(64)),
                Map.of("unrelated/source.md", "b".repeat(64), "hallucinated.md", HASH))) {
            var report = evaluator.evaluate(plan(), observed("canonical-folder-knowledge", ROOT, STEPS, STEPS,
                    List.of(TARGET), baseline, "COMPLETED", true, false, List.of()));
            assertEquals("FAIL_OFFLINE", report.status()); assertTrue(failed(report, "unrelatedSourceBaseline"));
        }
        assertEquals(Map.of("unrelated/source.md", "b".repeat(64)), plan().unrelatedSourceBaseline());
    }

    @Test void graphVectorModelLearningAndUnknownStagesFailInBothPlanAndObservation() {
        for (String stage : List.of("GRAPH_EXTRACTION", "VECTOR_INDEXING", "ENTITY_RESOLUTION", "ENRICHMENT", "LEARNING", "MODEL_INFERENCE", "UNKNOWN")) {
            List<String> forbidden = new ArrayList<>(STEPS); forbidden.add(stage);
            var badPlan = new Plan("canonical-folder-knowledge", ROOT, forbidden, List.of(TARGET), BASELINE);
            assertEquals("FAIL_OFFLINE", evaluator.evaluate(badPlan, complete()).status());
            var badRequested = observed("canonical-folder-knowledge", ROOT, forbidden, STEPS, List.of(TARGET), BASELINE, "COMPLETED", true, false, List.of());
            var badCompleted = observed("canonical-folder-knowledge", ROOT, STEPS, forbidden, List.of(TARGET), BASELINE, "COMPLETED", true, false, List.of());
            assertTrue(failed(evaluator.evaluate(plan(), badRequested), "requestedSteps"));
            assertTrue(failed(evaluator.evaluate(plan(), badCompleted), "completedSteps"));
        }
    }

    @Test void lexicalIndexIsMandatoryAndMissingDuplicateOrReorderedStepsFail() {
        for (var steps : List.of(List.of("LOADING", "CHUNKING"), List.of("LEXICAL_INDEX", "LEXICAL_INDEX"),
                List.of("LEXICAL_INDEX", "CHUNKING", "MARKDOWN_EXTRACTION", "LOADING"))) {
            var bad = observed("canonical-folder-knowledge", ROOT, steps, steps, List.of(TARGET), BASELINE, "COMPLETED", true, false, List.of());
            assertEquals("FAIL_OFFLINE", evaluator.evaluate(plan(), bad).status());
        }
        var badPlan = new Plan("canonical-folder-knowledge", ROOT, List.of("LOADING", "CHUNKING"), List.of(TARGET), BASELINE);
        assertTrue(failed(evaluator.evaluate(badPlan, complete()), "plan.steps"));
    }

    @Test void failedPartialTruncatedRunningAndErrorOutputsNeverPass() {
        for (String state : List.of("FAILED", "PARTIAL", "RUNNING", "CANCELLED", "QUALIFIED", "completed")) {
            var bad = observed("canonical-folder-knowledge", ROOT, STEPS, STEPS, List.of(TARGET), BASELINE, state, true, false, List.of());
            assertTrue(failed(evaluator.evaluate(plan(), bad), "completion"));
        }
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(plan(), null).status());
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(plan(), observed("canonical-folder-knowledge", ROOT, STEPS, STEPS,
                List.of(TARGET), BASELINE, "COMPLETED", false, false, List.of())).status());
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(plan(), observed("canonical-folder-knowledge", ROOT, STEPS, STEPS,
                List.of(TARGET), BASELINE, "COMPLETED", true, true, List.of())).status());
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(plan(), observed("canonical-folder-knowledge", ROOT, STEPS, STEPS,
                List.of(TARGET), BASELINE, "COMPLETED", true, false, List.of("Checksum output failed"))).status());
    }

    @Test void missingExtraDuplicateAndUnboundedTargetsFailEvenOnCompletedOutput() {
        var extra = new PublishedTarget("published/extra.md", HASH, "extra-record", 1);
        for (var targets : List.of(List.<PublishedTarget>of(), List.of(TARGET, extra), List.of(TARGET, TARGET), Collections.nCopies(101, TARGET))) {
            assertEquals("FAIL_OFFLINE", evaluator.evaluate(plan(), observed("canonical-folder-knowledge", ROOT, STEPS, STEPS,
                    targets, BASELINE, "COMPLETED", true, false, List.of())).status());
        }
    }

    @Test void invalidPlanIdentityChecksumsTraversalAndBaselineOverlapFailClosed() {
        assertTrue(failed(evaluator.evaluate(new Plan("", ROOT, STEPS, List.of(TARGET), BASELINE), complete()), "plan.knowledgeBase"));
        assertTrue(failed(evaluator.evaluate(new Plan("canonical-folder-knowledge", "relative/root", STEPS, List.of(TARGET), BASELINE), complete()), "plan.root"));
        assertTrue(failed(evaluator.evaluate(new Plan("canonical-folder-knowledge", ROOT + "/..", STEPS, List.of(TARGET), BASELINE), complete()), "plan.root"));
        assertTrue(failed(evaluator.evaluate(new Plan("canonical-folder-knowledge", ROOT, STEPS, List.of(TARGET), Map.of(TARGET.target(), HASH)), complete()), "plan.baseline"));
        for (var badTarget : List.of(new PublishedTarget("../escape.md", HASH, "record", 1),
                new PublishedTarget("published/child/../authored.md", HASH, "record", 1),
                new PublishedTarget("..", HASH, "record", 1),
                new PublishedTarget("/offline/outside-root.md", HASH, "record", 1),
                new PublishedTarget(TARGET.target(), "bad-checksum", "record", 1),
                new PublishedTarget(TARGET.target(), HASH, "../bad-record", 1),
                new PublishedTarget(TARGET.target(), HASH, "record", 0))) {
            var badPlan = new Plan("canonical-folder-knowledge", ROOT, STEPS, List.of(badTarget), BASELINE);
            assertTrue(failed(evaluator.evaluate(badPlan, complete()), "plan.targets"));
        }
    }

    @Test void absoluteTargetsMustStayInsidePinnedRootAndCannotBeRewrittenAsRelativeMatches() {
        var absolute = new PublishedTarget(ROOT + "/published/authored.md", HASH, "authored-record", 3);
        var pinned = new Plan("canonical-folder-knowledge", ROOT, STEPS, List.of(absolute), BASELINE);
        var exact = observed("canonical-folder-knowledge", ROOT, STEPS, STEPS, List.of(absolute), BASELINE, "COMPLETED", true, false, List.of());
        assertEquals("PASS_OFFLINE_UNVERIFIED", evaluator.evaluate(pinned, exact).status());
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(pinned, complete()).status());
        assertEquals("FAIL_OFFLINE", evaluator.evaluate(plan(), exact).status());
    }

    @Test void relativeAbsoluteTargetAliasesFailInBothPlanAndObservationEvenWithMatchingPins() {
        var absolute = new PublishedTarget(ROOT + "/" + TARGET.target(), HASH, TARGET.recordId(), TARGET.recordRevision());
        for (var aliases : List.of(List.of(TARGET, absolute), List.of(absolute, TARGET))) {
            var pinned = new Plan("canonical-folder-knowledge", ROOT, STEPS, aliases, BASELINE);
            var matching = observed("canonical-folder-knowledge", ROOT, STEPS, STEPS, aliases, BASELINE, "COMPLETED", true, false, List.of());
            var report = evaluator.evaluate(pinned, matching);
            assertEquals("FAIL_OFFLINE", report.status()); assertTrue(failed(report, "plan.targets"));
            assertTrue(failed(report, "observation.targets"));
            assertFalse(report.executionVerified()); assertFalse(report.defaultPromotionAllowed());
            assertEquals(false, report.toMap().get("executionVerified"));
            assertEquals(false, report.toMap().get("defaultPromotionAllowed"));
            assertTrue(failed(evaluator.evaluate(plan(), matching), "observation.targets"));
        }
    }

    @Test void relativeAbsoluteBaselineOverlapFailsInBothDirectionsWithoutRewritingObservationPins() {
        var absolute = new PublishedTarget(ROOT + "/" + TARGET.target(), HASH, TARGET.recordId(), TARGET.recordRevision());
        for (var target : List.of(TARGET, absolute)) {
            String alias = target == TARGET ? absolute.target() : TARGET.target();
            var baseline = Map.of(alias, "b".repeat(64));
            var pinned = new Plan("canonical-folder-knowledge", ROOT, STEPS, List.of(target), baseline);
            var matching = observed("canonical-folder-knowledge", ROOT, STEPS, STEPS, List.of(target), baseline, "COMPLETED", true, false, List.of());
            var report = evaluator.evaluate(pinned, matching);
            assertEquals("FAIL_OFFLINE", report.status()); assertTrue(failed(report, "plan.baseline"));
            assertFalse(report.executionVerified()); assertFalse(report.defaultPromotionAllowed());
            assertEquals(baseline, pinned.unrelatedSourceBaseline()); assertEquals(baseline, matching.unrelatedSources());
        }
        var duplicateBaseline = Map.of("unrelated/source.md", "b".repeat(64), ROOT + "/unrelated/source.md", "c".repeat(64));
        var duplicatePlan = new Plan("canonical-folder-knowledge", ROOT, STEPS, List.of(TARGET), duplicateBaseline);
        var duplicateObservation = observed("canonical-folder-knowledge", ROOT, STEPS, STEPS, List.of(TARGET), duplicateBaseline, "COMPLETED", true, false, List.of());
        assertTrue(failed(evaluator.evaluate(duplicatePlan, duplicateObservation), "plan.baseline"));
        var absoluteBaseline = Map.of(ROOT + "/unrelated/source.md", "b".repeat(64));
        var pinned = new Plan("canonical-folder-knowledge", ROOT, STEPS, List.of(TARGET), absoluteBaseline);
        var matching = observed("canonical-folder-knowledge", ROOT, STEPS, STEPS, List.of(TARGET), absoluteBaseline, "COMPLETED", true, false, List.of());
        assertEquals("PASS_OFFLINE_UNVERIFIED", evaluator.evaluate(pinned, matching).status());
        assertTrue(failed(evaluator.evaluate(pinned, complete()), "unrelatedSourceBaseline"));
        assertTrue(failed(evaluator.evaluate(plan(), matching), "unrelatedSourceBaseline"));
    }

    @Test void exactTargetSetIgnoresObservationOrderButNotPinsAndContractsAreImmutable() {
        var second = new PublishedTarget("published/second.md", "c".repeat(64), "second-record", 2);
        var targets = new ArrayList<>(List.of(TARGET, second));
        var plan = new Plan("canonical-folder-knowledge", ROOT, STEPS, targets, BASELINE); targets.clear();
        var reversed = observed("canonical-folder-knowledge", ROOT, STEPS, STEPS, List.of(second, TARGET), BASELINE, "COMPLETED", true, false, List.of());
        assertEquals("PASS_OFFLINE_UNVERIFIED", evaluator.evaluate(plan, reversed).status());
        assertEquals(2, plan.acceptedPublishedTargets().size());
        assertThrows(UnsupportedOperationException.class, () -> plan.acceptedPublishedTargets().clear());
        assertThrows(UnsupportedOperationException.class, () -> reversed.unrelatedSources().clear());
    }
}
