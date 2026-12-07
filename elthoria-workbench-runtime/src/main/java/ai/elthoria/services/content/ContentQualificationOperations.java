package ai.elthoria.services.content;

import ai.elthoria.contentio.workbench.WorkbenchCodec;
import ai.elthoria.contentio.workbench.WorkbenchStore;
import ai.elthoria.contenttooling.workbench.WorkbenchContracts;
import ai.elthoria.contenttooling.workbench.WorkbenchContracts.*;
import ai.elthoria.contenttooling.workbench.WorkbenchOutputSchema;
import ai.elthoria.contenttooling.workbench.WorkbenchValidator;
import ai.elthoria.contenttooling.workbench.qualification.CrawlQualificationEvaluator;
import ai.elthoria.contenttooling.workbench.qualification.ModelQualificationEvaluator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/** Private, bounded offline artifacts. Called under the workbench lock; never invokes a backend. */
final class ContentQualificationOperations {
    private final ContentWorkbenchService workbench;
    private final WorkbenchCodec codec;
    private final ModelQualificationEvaluator models = new ModelQualificationEvaluator();
    private final CrawlQualificationEvaluator crawls = new CrawlQualificationEvaluator();

    ContentQualificationOperations(ContentWorkbenchService workbench, WorkbenchCodec codec) {
        this.workbench = workbench;
        this.codec = codec;
    }

    record Artifact(int schemaVersion, String id, String digest, Map<String, Object> payload) {
        Artifact {
            WorkbenchContracts.version(schemaVersion); WorkbenchContracts.id(id); WorkbenchContracts.hash(digest);
            payload = WorkbenchContracts.freeze(payload);
        }
    }

    Object execute(WorkbenchStore store, Map<String, Object> args) throws IOException {
        return switch (text(args, "action", 64)) {
            case "fixture_save" -> fixtureSave(store, args);
            case "fixture_get" -> {
                keys(args, "action", "fixtureId"); Artifact fixture = load(store, "fixtures", text(args, "fixtureId", 96));
                fixtureBinding(store, fixture); yield fixture;
            }
            case "model_plan" -> {
                keys(args, "action", "fixtureId"); Artifact fixture = load(store, "fixtures", text(args, "fixtureId", 96));
                var binding = fixtureBinding(store, fixture);
                yield Map.of("fixture", fixture, "requests", workbench.planResult(binding.plan()), "executionVerified", false,
                        "defaultPromotionAllowed", false, "warning", "Plan only. No model has executed; fixture approval is a human assertion, not backend evidence.");
            }
            case "model_evaluate" -> modelEvaluate(store, args);
            case "report_get" -> {
                keys(args, "action", "reportId"); Artifact report = load(store, "reports", text(args, "reportId", 96));
                Map<String, Object> payload = report.payload();
                byte[] raw = store.read(rawPath(report.id()), WorkbenchCodec.MAX_BYTES);
                if (!WorkbenchCodec.sha256(raw).equals(payload.get("rawSha256"))) throw new IOException("Qualification raw artifact checksum mismatch");
                yield report; // Historical offline comparison, never current readiness or an approval.
            }
            case "crawl_plan" -> {
                keys(args, "action"); Map<String, Object> request = workbench.indexPlan(store);
                CrawlQualificationEvaluator.Plan plan = crawlPlan(store, request);
                yield save(store, "plans", "qualification-plan", Map.of("plan", plan, "crawlRequest", request.get("arguments"),
                        "tool", "crawl_documents", "executionVerified", false, "indexed", false));
            }
            case "crawl_evaluate" -> crawlEvaluate(store, args);
            default -> throw new IllegalArgumentException("Unsupported offline qualification action; no run/probe/promote/index_ack actions exist");
        };
    }

    private Object fixtureSave(WorkbenchStore store, Map<String, Object> args) throws IOException {
        keys(args, "action", "planId", "digest", "kind", "approvalReason", "expectedEnvelope", "formatTags");
        var binding = workbench.qualificationBinding(store, text(args, "planId", 96), text(args, "digest", 64));
        String kind = text(args, "kind", 64);
        WorkbenchContracts.kind(kind);
        Map<String, Object> expected = object(args, "expectedEnvelope");
        validateEnvelope(binding, kind, expected);
        if (!ModelQualificationEvaluator.PASS.equals(models.evaluate(binding.profile(), kind, expected, expected).status()))
            throw new IOException("Reference fixture fails the pinned schema/semantic contract");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("planId", binding.plan().planId()); payload.put("planDigest", binding.plan().digest());
        payload.put("sourceSha256", binding.source().sha256()); payload.put("profileSha256", binding.profile().sha256());
        payload.put("kind", kind); payload.put("expectedEnvelope", expected); payload.put("expectedSha256", codec.digest(expected));
        payload.put("approvalReason", text(args, "approvalReason", 4096));
        payload.put("referenceAuthority", "HUMAN_ASSERTED_REFERENCE"); payload.put("formatTags", tags(args));
        return save(store, "fixtures", "fixture", payload);
    }

    private ContentWorkbenchService.QualificationBinding fixtureBinding(WorkbenchStore store, Artifact fixture) throws IOException {
        Map<String, Object> p = fixture.payload();
        var binding = workbench.qualificationBinding(store, text(p, "planId", 96), text(p, "planDigest", 64));
        if (!binding.source().sha256().equals(p.get("sourceSha256")) || !binding.profile().sha256().equals(p.get("profileSha256"))
                || !codec.digest(object(p, "expectedEnvelope")).equals(p.get("expectedSha256")))
            throw new IOException("Qualification fixture pin mismatch");
        validateEnvelope(binding, text(p, "kind", 64), object(p, "expectedEnvelope"));
        return binding;
    }

    private Object modelEvaluate(WorkbenchStore store, Map<String, Object> args) throws IOException {
        keys(args, "action", "fixtureId", "rawOutput", "observedExecution");
        Artifact fixture = load(store, "fixtures", text(args, "fixtureId", 96));
        var binding = fixtureBinding(store, fixture);
        String kind = text(fixture.payload(), "kind", 64);
        String raw = text(args, "rawOutput", binding.profile().profile().maxResponseChars());
        byte[] bytes = raw.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > WorkbenchCodec.MAX_BYTES) throw new IOException("Qualification raw byte bound exceeded");
        Map<String, Object> observed = args.containsKey("observedExecution") ? object(args, "observedExecution") : Map.of();
        List<String> errors = new ArrayList<>();
        checkObservation(observed, binding.profile().profile(), errors);
        Map<String, Object> evaluated = Map.of();
        try {
            @SuppressWarnings("unchecked") Map<String, Object> actual = codec.decode(raw, Map.class);
            validateEnvelope(binding, kind, actual);
            evaluated = models.evaluate(binding.profile(), kind, object(fixture.payload(), "expectedEnvelope"), actual).toMap();
        } catch (IOException | IllegalArgumentException e) {
            errors.add("Invalid bounded complete output: " + e.getMessage());
        }
        Map<String, Object> payload = new LinkedHashMap<>(offlineReport("model", evaluated, errors));
        payload.put("fixtureId", fixture.id()); payload.put("fixtureDigest", fixture.digest());
        payload.put("planId", binding.plan().planId()); payload.put("planDigest", binding.plan().digest());
        payload.put("sourceSha256", binding.source().sha256()); payload.put("profileSha256", binding.profile().sha256());
        payload.put("observedExecution", observed);
        return saveReport(store, bytes, payload);
    }

    private void validateEnvelope(ContentWorkbenchService.QualificationBinding binding, String kind, Map<String, Object> data) throws IOException {
        if (!binding.plan().kinds().contains(kind)) throw new IOException("Fixture kind is outside pinned plan");
        if (codec.json(data).length() > binding.profile().profile().maxResponseChars()) throw new IOException("Envelope exceeds profile output budget");
        List<String> errors = WorkbenchOutputSchema.validate(binding.profile().profile().outputSchema(), data);
        if (!errors.isEmpty()) throw new IOException("Pinned output schema failed: " + errors);
        CaptureEnvelope envelope = codec.convert(data, CaptureEnvelope.class);
        WorkbenchValidator.SemanticBudget preflight = new WorkbenchValidator.SemanticBudget();
        try {
            for (Candidate candidate : envelope.candidates()) preflight.reserve(candidate.kind(), candidate.data());
        } catch (IllegalArgumentException e) {
            throw new IOException("Envelope semantic preflight failed: " + e.getMessage(), e);
        }
        WorkbenchValidator.SemanticBudget budget = new WorkbenchValidator.SemanticBudget();
        for (Candidate candidate : envelope.candidates()) {
            if (!kind.equals(candidate.kind())) throw new IOException("Every fixture candidate must match its explicit kind");
            Source source = binding.source(); ParsePlan plan = binding.plan();
            ContentRecord record = new ContentRecord(1, "qualification-candidate", 1, kind, candidate.title(), candidate.data(),
                    workbench.bindEvidence(candidate.evidence(), plan, binding.physicalPages()), source.sourceId(), source.revision(), source.sha256(),
                    plan.profileId(), plan.profileRevision(), plan.digest(), "private-offline-output", source.visibility(), "draft", "Offline assertion only", Map.of());
            Validation validation = workbench.validateCandidate(record, binding.physicalPages(), budget);
            if (!validation.valid()) throw new IOException("Invalid candidate semantics: " + validation.diagnostics());
        }
    }

    private static void checkObservation(Map<String, Object> observed, ParseProfile profile, List<String> errors) {
        keys(observed, "runId", "status", "provider", "modelId", "operation", "terminal", "truncated");
        for (var entry : observed.entrySet()) {
            if (Set.of("terminal", "truncated").contains(entry.getKey())) {
                if (!(entry.getValue() instanceof Boolean)) throw new IllegalArgumentException("Observation completion flags require booleans");
            } else if (!(entry.getValue() instanceof String value) || value.isBlank() || value.length() > 512)
                throw new IllegalArgumentException("Observation requires bounded scalar strings");
        }
        if (observed.isEmpty()) return;
        if (!"COMPLETED".equals(observed.get("status")) || !Boolean.TRUE.equals(observed.get("terminal")) || !Boolean.FALSE.equals(observed.get("truncated")))
            errors.add("Supplied model observation is failed, partial, nonterminal or truncated");
        if (!profile.provider().equals(observed.get("provider")) || !profile.modelId().equals(observed.get("modelId")) || !profile.operation().equals(observed.get("operation")))
            errors.add("Supplied model observation does not match the explicit profile route");
    }

    private Object crawlEvaluate(WorkbenchStore store, Map<String, Object> args) throws IOException {
        keys(args, "action", "planId", "digest", "observation");
        Artifact stored = load(store, "plans", text(args, "planId", 96));
        if (!stored.digest().equals(text(args, "digest", 64))) throw new IOException("Qualification crawl plan digest mismatch");
        CrawlQualificationEvaluator.Plan plan = codec.convert(stored.payload().get("plan"), CrawlQualificationEvaluator.Plan.class);
        Map<String, Object> observation = object(args, "observation");
        byte[] raw = codec.encode(observation);
        List<String> errors = new ArrayList<>();
        Map<String, Object> evaluated;
        try {
            CrawlQualificationEvaluator.Observation actual = codec.convert(observation, CrawlQualificationEvaluator.Observation.class);
            evaluated = crawls.evaluate(plan, actual).toMap();
        } catch (IOException | IllegalArgumentException e) {
            errors.add("Invalid crawl observation: " + e.getMessage()); evaluated = crawls.evaluate(plan, null).toMap();
        }
        try {
            Map<String, Object> request = workbench.indexPlan(store);
            if (!codec.digest(plan).equals(codec.digest(crawlPlan(store, request)))
                    || !codec.digest(stored.payload().get("crawlRequest")).equals(codec.digest(request.get("arguments"))))
                errors.add("Canonical source/publication snapshot changed since qualification planning");
        } catch (IOException | IllegalArgumentException e) {
            errors.add("Current canonical source/publication verification failed: " + e.getMessage());
        }
        Map<String, Object> payload = new LinkedHashMap<>(offlineReport("crawl", evaluated, errors));
        payload.put("planId", stored.id()); payload.put("planDigest", stored.digest());
        return saveReport(store, raw, payload);
    }

    private CrawlQualificationEvaluator.Plan crawlPlan(WorkbenchStore store, Map<String, Object> request) throws IOException {
        Map<String, Object> normalized = codec.convert(request, Map.class);
        Map<String, Object> arguments = object(normalized, "arguments");
        Path root = workbench.sourcesRoot(store);
        Map<String, String> baseline = new TreeMap<>(store.snapshot(store.workspace().relativize(root), 1024, 64L * 1024 * 1024));
        List<CrawlQualificationEvaluator.PublishedTarget> targets = new ArrayList<>();
        for (Object item : (List<?>) normalized.get("acceptedPublishedTargets")) {
            var target = codec.convert(item, CrawlQualificationEvaluator.PublishedTarget.class);
            if (!target.sha256().equals(baseline.remove(target.target()))) throw new IOException("Published snapshot checksum mismatch");
            targets.add(target);
        }
        @SuppressWarnings("unchecked") List<String> steps = (List<String>) arguments.get("steps");
        return new CrawlQualificationEvaluator.Plan(text(object(arguments, "knowledgeBase"), "name", 128), root.toString(), steps, targets, baseline);
    }

    private static Map<String, Object> offlineReport(String type, Map<String, Object> evaluation, List<String> errors) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("type", type); result.put("status", errors.isEmpty() && ModelQualificationEvaluator.PASS.equals(evaluation.get("status"))
                ? ModelQualificationEvaluator.PASS : ModelQualificationEvaluator.FAIL);
        result.put("evaluation", evaluation); result.put("errors", List.copyOf(errors));
        result.put("executionVerified", false); result.put("defaultPromotionAllowed", false); result.put("indexed", false);
        result.put("modelReadiness", "UNKNOWN"); result.put("evidenceCategory", "CALLER_SUPPLIED_UNVERIFIED");
        return result;
    }

    private Artifact saveReport(WorkbenchStore store, byte[] raw, Map<String, Object> payload) throws IOException {
        String id = "qualification-report-" + UUID.randomUUID();
        payload.put("rawOutputRef", rawPath(id).toString()); payload.put("rawSha256", WorkbenchCodec.sha256(raw));
        // Check the entire report before writing either artifact. Interrupted writes remain private, never approvals.
        Artifact report = artifact(id, payload); codec.encode(report);
        store.immutable(rawPath(id), raw); store.immutable(path("reports", id), report);
        return report;
    }
    private Artifact save(WorkbenchStore store, String group, String prefix, Map<String, Object> payload) throws IOException {
        Artifact artifact = artifact(prefix + "-" + UUID.randomUUID(), payload);
        store.immutable(path(group, artifact.id()), artifact); return artifact;
    }
    private Artifact artifact(String id, Map<String, Object> payload) throws IOException {
        @SuppressWarnings("unchecked") Map<String, Object> normalized = codec.convert(payload, Map.class);
        return new Artifact(1, id, codec.digest(normalized), normalized);
    }
    private Artifact load(WorkbenchStore store, String group, String id) throws IOException {
        Artifact artifact = store.read(path(group, id), Artifact.class);
        if (!id.equals(artifact.id()) || !codec.digest(artifact.payload()).equals(artifact.digest())) throw new IOException("Qualification artifact digest mismatch");
        return artifact;
    }
    private static Path path(String group, String id) { return Path.of("data/content/qualification", group, WorkbenchContracts.id(id), "artifact.json"); }
    private static Path rawPath(String id) { return Path.of("data/content/qualification/reports", WorkbenchContracts.id(id), "raw-output.json"); }
    private static List<String> tags(Map<String, Object> args) {
        if (!args.containsKey("formatTags")) return List.of();
        if (!(args.get("formatTags") instanceof List<?> list) || list.size() > 16) throw new IllegalArgumentException("At most 16 format tags required");
        List<String> result = new ArrayList<>();
        for (Object item : list) {
            if (!(item instanceof String text) || text.isBlank() || text.length() > 64) throw new IllegalArgumentException("Bounded format tag required");
            result.add(text);
        }
        if (Set.copyOf(result).size() != result.size()) throw new IllegalArgumentException("Duplicate format tag");
        return List.copyOf(result);
    }
    private static void keys(Map<String, Object> args, String... allowed) {
        Set<String> set = Set.of(allowed);
        for (String key : args.keySet()) if (!set.contains(key)) throw new IllegalArgumentException("Unknown argument: " + key);
    }
    private static String text(Map<String, Object> args, String key, int max) {
        if (!(args.get(key) instanceof String value) || value.isBlank() || value.length() > max) throw new IllegalArgumentException(key + " requires bounded nonblank text");
        return value;
    }
    @SuppressWarnings("unchecked") private static Map<String, Object> object(Map<String, Object> args, String key) {
        if (!(args.get(key) instanceof Map<?, ?> value) || value.keySet().stream().anyMatch(k -> !(k instanceof String))) throw new IllegalArgumentException(key + " requires object");
        return (Map<String, Object>) value;
    }
}
