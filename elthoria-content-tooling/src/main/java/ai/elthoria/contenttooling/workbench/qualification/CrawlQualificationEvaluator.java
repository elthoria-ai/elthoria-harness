package ai.elthoria.contenttooling.workbench.qualification;

import ai.elthoria.contenttooling.workbench.WorkbenchContracts;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * Offline comparison only: never executes a crawl, reads a file or authenticates a backend receipt.
 * The app owns approval/publication verification and filesystem canonicalization before making a Plan.
 * COMPLETED, checksums and revisions in an Observation are caller claims, never trusted execution evidence.
 */
public final class CrawlQualificationEvaluator {
    private static final Set<String> LEXICAL_STEPS = Set.of("LOADING", "MARKDOWN_EXTRACTION", "CHUNKING", "LEXICAL_INDEX");

    /** Exact app-approved published artifact pin; the evaluator does not itself grant approval. */
    public record PublishedTarget(String target, String sha256, String recordId, int recordRevision) { }

    public record Plan(String canonicalKnowledgeBase, String canonicalRoot, List<String> steps,
                       List<PublishedTarget> acceptedPublishedTargets, Map<String, String> unrelatedSourceBaseline) {
        public Plan {
            steps = List.copyOf(steps); acceptedPublishedTargets = List.copyOf(acceptedPublishedTargets);
            unrelatedSourceBaseline = Map.copyOf(unrelatedSourceBaseline);
        }
    }

    /** No user-selectable trusted-evidence category is accepted by this contract. */
    public record Observation(String knowledgeBase, String root, List<String> requestedSteps,
                              List<String> completedSteps, List<PublishedTarget> targets,
                              Map<String, String> unrelatedSources, String state, boolean terminal,
                              boolean truncated, List<String> errors) {
        public Observation {
            requestedSteps = List.copyOf(requestedSteps); completedSteps = List.copyOf(completedSteps);
            targets = List.copyOf(targets); unrelatedSources = Map.copyOf(unrelatedSources); errors = List.copyOf(errors);
        }
    }

    public record Check(String field, boolean matches, String detail) {
        public Map<String, Object> toMap() { return Map.of("field", field, "matches", matches, "detail", detail); }
    }

    public record Report(String status, List<Check> checks) {
        public Report {
            if (!ModelQualificationEvaluator.PASS.equals(status) && !ModelQualificationEvaluator.FAIL.equals(status))
                throw new IllegalArgumentException("Offline status required");
            checks = List.copyOf(checks);
        }
        public boolean executionVerified() { return false; }
        public boolean defaultPromotionAllowed() { return false; }
        public String evidenceCategory() { return "CALLER_SUPPLIED_UNVERIFIED"; }
        public Map<String, Object> toMap() {
            return WorkbenchContracts.freeze(Map.of("schemaVersion", 1, "status", status,
                    "executionVerified", executionVerified(), "defaultPromotionAllowed", defaultPromotionAllowed(),
                    "evidenceCategory", evidenceCategory(), "checks", checks.stream().map(Check::toMap).toList()));
        }
    }

    public Report evaluate(Plan plan, Observation observation) {
        Objects.requireNonNull(plan, "plan");
        List<Check> checks = new ArrayList<>();
        add(checks, "plan.knowledgeBase", nonblank(plan.canonicalKnowledgeBase()), "Explicit canonical KB identity required");
        add(checks, "plan.root", normalizedAbsolute(plan.canonicalRoot()), "App-canonical absolute root required; no filesystem inspection");
        add(checks, "plan.steps", lexicalOnly(plan.steps()), "Lexical-only steps must include LEXICAL_INDEX, without duplicates");
        Map<String, PublishedTarget> plannedTargets = targets(plan.acceptedPublishedTargets(), plan.canonicalRoot(), "plan.targets", checks);
        add(checks, "plan.baseline", baselineValid(plan.unrelatedSourceBaseline(), plannedTargets, plan.canonicalRoot()),
                "Unrelated baseline requires exact SHA256 pins and no overlap with published targets");
        if (observation == null) {
            add(checks, "observation", false, "Complete caller observation required");
            return report(checks);
        }
        add(checks, "knowledgeBase", Objects.equals(plan.canonicalKnowledgeBase(), observation.knowledgeBase()), "KB identity must not change");
        add(checks, "root", Objects.equals(plan.canonicalRoot(), observation.root()), "Canonical root must match exactly; no normalization of observed identity");
        add(checks, "requestedSteps", lexicalOnly(observation.requestedSteps()) && plan.steps().equals(observation.requestedSteps()),
                "Observed request must match the exact lexical-only plan");
        add(checks, "completedSteps", lexicalOnly(observation.completedSteps()) && plan.steps().equals(observation.completedSteps()),
                "Every planned lexical step must be complete, without forbidden graph/model stages");
        add(checks, "completion", "COMPLETED".equals(observation.state()) && observation.terminal()
                && !observation.truncated() && observation.errors().isEmpty(), "Terminal complete nontruncated error-free output required; status is not verification");
        Map<String, PublishedTarget> observedTargets = targets(observation.targets(), plan.canonicalRoot(), "observation.targets", checks);
        add(checks, "targets", plannedTargets.equals(observedTargets), "Exact targets, content checksums, record ids and record revisions required");
        add(checks, "unrelatedSourceBaseline", plan.unrelatedSourceBaseline().equals(observation.unrelatedSources()),
                "All unrelated sources/checksums must remain unchanged, with no additions or deletions");
        return report(checks);
    }

    private static Report report(List<Check> checks) {
        return new Report(checks.stream().allMatch(Check::matches) ? ModelQualificationEvaluator.PASS : ModelQualificationEvaluator.FAIL, checks);
    }
    private static void add(List<Check> checks, String field, boolean matches, String detail) { checks.add(new Check(field, matches, detail)); }
    private static boolean nonblank(String value) { return value != null && !value.isBlank(); }
    private static boolean lexicalOnly(List<String> steps) {
        return steps.contains("LEXICAL_INDEX") && LEXICAL_STEPS.containsAll(steps)
                && new java.util.HashSet<>(steps).size() == steps.size();
    }
    private static Map<String, PublishedTarget> targets(List<PublishedTarget> targets, String root, String field, List<Check> checks) {
        Map<String, PublishedTarget> result = new TreeMap<>();
        Set<Path> identities = new HashSet<>();
        if (targets.isEmpty() || targets.size() > 100) {
            add(checks, field, false, "1..100 targets required"); return result;
        }
        boolean valid = true;
        for (PublishedTarget target : targets) {
            boolean pinValid = containedTarget(target.target(), root) && validHash(target.sha256())
                    && validId(target.recordId()) && target.recordRevision() > 0;
            valid &= pinValid;
            if (pinValid) valid &= identities.add(lexicalPath(target.target(), root));
            // Keep raw pins for exact observation matching; lexical identities are only for collision checks.
            if (nonblank(target.target())) valid &= result.put(target.target(), target) == null;
        }
        add(checks, field, valid, "1..100 unique app-approved target paths with exact SHA256 and positive record revision pins required");
        return result;
    }
    private static boolean baselineValid(Map<String, String> baseline, Map<String, PublishedTarget> targets, String root) {
        Set<Path> targetPaths = new HashSet<>(), baselinePaths = new HashSet<>();
        for (String target : targets.keySet()) targetPaths.add(lexicalPath(target, root));
        for (var entry : baseline.entrySet()) {
            Path path = lexicalPath(entry.getKey(), root);
            if (path == null || !validHash(entry.getValue()) || targetPaths.contains(path) || !baselinePaths.add(path)) return false;
        }
        return true;
    }
    private static boolean validHash(String value) { return value != null && value.matches("[a-f0-9]{64}"); }
    private static boolean validId(String value) { return value != null && value.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,95}"); }
    private static boolean normalizedAbsolute(String value) {
        if (!nonblank(value)) return false;
        try { Path path = Path.of(value); return path.isAbsolute() && path.normalize().toString().equals(value); }
        catch (InvalidPathException e) { return false; }
    }
    private static Path lexicalPath(String value, String root) {
        if (!nonblank(value) || !normalizedAbsolute(root)) return null;
        try { return Path.of(root).resolve(Path.of(value)).normalize(); }
        catch (InvalidPathException e) { return null; }
    }
    private static boolean containedTarget(String value, String root) {
        if (!nonblank(value) || !normalizedAbsolute(root)) return false;
        try {
            Path path = Path.of(value), rootPath = Path.of(root);
            if (value.contains("\\") || value.contains(":") || !path.normalize().toString().equals(value)) return false;
            Path resolved = lexicalPath(value, root);
            return resolved.startsWith(rootPath) && !resolved.equals(rootPath);
        } catch (InvalidPathException e) { return false; }
    }
}
