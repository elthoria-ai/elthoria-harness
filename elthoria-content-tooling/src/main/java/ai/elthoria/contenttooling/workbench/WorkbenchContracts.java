package ai.elthoria.contenttooling.workbench;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Pure, versioned workbench contracts. Unknown literal fields belong inside data, never the envelope. */
public final class WorkbenchContracts {
    private WorkbenchContracts() { }
    public static final int SCHEMA_VERSION = 1;
    public static final Set<String> KINDS = Set.of("class_table", "statblock", "roll_table", "rule_text", "portrait", "map");
    public static final Set<String> VISIBILITIES = Set.of("gm_only", "player_safe");

    public static void version(int version) {
        if (version != SCHEMA_VERSION) throw new IllegalArgumentException("Unsupported workbench schema version: " + version);
    }
    public static String required(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        if (value.length() > 16_384) throw new IllegalArgumentException(field + " is too long");
        return value;
    }
    public static String id(String value) {
        if (value == null || !value.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,95}"))
            throw new IllegalArgumentException("Invalid workbench identifier");
        return value;
    }
    public static String hash(String value) {
        if (value == null || !value.matches("[a-f0-9]{64}")) throw new IllegalArgumentException("Expected SHA256");
        return value;
    }
    public static void positive(int value, String field) {
        if (value < 1) throw new IllegalArgumentException(field + " must be positive");
    }
    public static void kind(String value) {
        if (!KINDS.contains(value)) throw new IllegalArgumentException("Unsupported kind: " + value);
    }
    public static void visibility(String value) {
        if (!VISIBILITIES.contains(value)) throw new IllegalArgumentException("Visibility must be gm_only or player_safe; shared indexing is not an ACL");
    }
    /** Recursively freezes JSON data without losing nulls, unknown fields, zero, blank, or dash. */
    public static Map<String, Object> freeze(Map<String, Object> values) {
        if (values == null) throw new IllegalArgumentException("Object is required");
        Map<String, Object> result = new LinkedHashMap<>();
        values.forEach((key, value) -> result.put(required(key, "data key"), freezeValue(value)));
        return Collections.unmodifiableMap(result);
    }
    private static Object freezeValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, item) -> {
                if (!(key instanceof String text)) throw new IllegalArgumentException("JSON object keys must be strings");
                result.put(required(text, "data key"), freezeValue(item));
            });
            return Collections.unmodifiableMap(result);
        }
        if (value instanceof List<?> list) {
            List<Object> result = new ArrayList<>();
            list.forEach(item -> result.add(freezeValue(item)));
            return Collections.unmodifiableList(result);
        }
        if (value instanceof Double d && !Double.isFinite(d) || value instanceof Float f && !Float.isFinite(f)) throw new IllegalArgumentException("Non-finite JSON number");
        if (value == null || value instanceof String || value instanceof Boolean || value instanceof Number) return value;
        throw new IllegalArgumentException("Non-JSON value in data");
    }

    public record Region(BigDecimal x, BigDecimal y, BigDecimal width, BigDecimal height) { }
    public record PageEvidence(int page1based, Region region, String quote) { }
    public record Evidence(int page1based, Region region, String quote, String sourceId,
                           int sourceRevision, String sourceSha256, String profileId,
                           int profileRevision, String planDigest) { }
    public record Source(int schemaVersion, String sourceId, int revision, String title,
                         String ruleset, String edition, String visibility, String rights,
                         String sha256, long bytes, int pageCount) {
        public Source {
            version(schemaVersion); id(sourceId); positive(revision, "revision");
            required(title, "title"); required(ruleset, "ruleset"); required(edition, "edition");
            WorkbenchContracts.visibility(visibility); hash(sha256); positive(pageCount, "pageCount");
            if (bytes < 5 || bytes > 64L * 1024 * 1024) throw new IllegalArgumentException("PDF byte limit exceeded");
        }
    }
    public record ParseProfile(int schemaVersion, String provider, String modelId, String operation,
                               String promptVersion, String outputSchemaVersion, List<String> kinds,
                               Map<String, Object> outputSchema, String prompt, String systemPrompt,
                               int maxPages, int maxResponseChars, int timeoutMinutes, String thinking) {
        public ParseProfile {
            version(schemaVersion); required(provider, "provider"); required(modelId, "modelId"); required(operation, "operation");
            if (!Set.of("pdf", "image", "text").contains(operation)) throw new IllegalArgumentException("Explicit pdf/image/text operation is required");
            required(promptVersion, "promptVersion"); required(outputSchemaVersion, "outputSchemaVersion");
            required(prompt, "prompt"); required(systemPrompt, "systemPrompt");
            if (kinds == null || kinds.isEmpty()) throw new IllegalArgumentException("kinds are required");
            kinds.forEach(WorkbenchContracts::kind); kinds = List.copyOf(kinds);
            outputSchema = freeze(outputSchema);
            if (outputSchema.isEmpty()) throw new IllegalArgumentException("outputSchema is required");
            WorkbenchOutputSchema.checkSupported(outputSchema);
            positive(maxPages, "maxPages"); positive(maxResponseChars, "maxResponseChars"); positive(timeoutMinutes, "timeoutMinutes");
            if (maxPages > 256 || maxResponseChars > 2_000_000 || timeoutMinutes > 60)
                throw new IllegalArgumentException("Profile limits exceed MVP safety bounds (256 pages, 2M chars, 60 minutes)");
        }
    }
    public record ProfileRevision(int schemaVersion, String profileId, int revision,
                                  ParseProfile profile, String sha256) {
        public ProfileRevision { version(schemaVersion); id(profileId); positive(revision, "revision"); hash(sha256); if (profile == null) throw new IllegalArgumentException("profile required"); }
    }
    public record ParsePlan(int schemaVersion, String planId, String sourceId, int sourceRevision,
                            String sourceSha256, String profileId, int profileRevision, String profileSha256,
                            List<String> kinds, int startPage, int endPage, String digest,
                            Map<String, Object> pipelineDefinition, Map<String, Object> pipelineInput) {
        public ParsePlan {
            version(schemaVersion); id(planId); id(sourceId); id(profileId); positive(sourceRevision, "sourceRevision");
            positive(profileRevision, "profileRevision"); hash(sourceSha256); hash(profileSha256); hash(digest);
            kinds = List.copyOf(kinds); kinds.forEach(WorkbenchContracts::kind);
            positive(startPage, "startPage"); if (endPage < startPage) throw new IllegalArgumentException("Descending page range");
            pipelineDefinition = freeze(pipelineDefinition); pipelineInput = freeze(pipelineInput);
        }
    }
    public record Candidate(int schemaVersion, String kind, String title, Map<String, Object> data,
                            List<PageEvidence> evidence) {
        public Candidate {
            version(schemaVersion); WorkbenchContracts.kind(kind); required(title, "title"); data = freeze(data);
            if (evidence == null || evidence.isEmpty()) throw new IllegalArgumentException("Physical page evidence is required");
            evidence = List.copyOf(evidence);
        }
    }
    public record CaptureEnvelope(int schemaVersion, List<Candidate> candidates) {
        public CaptureEnvelope {
            version(schemaVersion);
            if (candidates == null || candidates.isEmpty() || candidates.size() > 100) throw new IllegalArgumentException("Capture requires 1..100 complete candidates");
            candidates = List.copyOf(candidates);
        }
    }
    public record ContentRecord(int schemaVersion, String recordId, int revision, String kind,
                                String title, Map<String, Object> data, List<Evidence> evidence,
                                String sourceId, int sourceRevision, String sourceSha256,
                                String profileId, int profileRevision, String planDigest,
                                String rawOutputRef, String visibility, String state, String reason,
                                Map<String, Object> observedExecution) {
        public ContentRecord {
            version(schemaVersion); id(recordId); id(sourceId); id(profileId); positive(revision, "revision"); WorkbenchContracts.kind(kind);
            required(title, "title"); hash(sourceSha256); hash(planDigest); WorkbenchContracts.visibility(visibility);
            positive(sourceRevision, "sourceRevision"); positive(profileRevision, "profileRevision");
            if (!Set.of("draft", "accepted", "rejected", "archived").contains(state)) throw new IllegalArgumentException("Invalid record state");
            data = freeze(data); evidence = List.copyOf(evidence); observedExecution = freeze(observedExecution);
            required(rawOutputRef, "rawOutputRef");
        }
    }
    public record CaptureObservation(int schemaVersion, String captureId, String planDigest,
                                     String rawSha256, Map<String, Object> observedExecution) {
        public CaptureObservation { version(schemaVersion); id(captureId); hash(planDigest); hash(rawSha256); observedExecution = freeze(observedExecution); }
    }
    public record Diagnostic(String severity, String code, String field, String message) { }
    public record Validation(boolean valid, boolean playableCompatible, List<Diagnostic> diagnostics,
                             Map<String, String> diceDistribution) {
        public Validation { diagnostics = List.copyOf(diagnostics); diceDistribution = Map.copyOf(diceDistribution); }
    }
    public record PublishPreview(int schemaVersion, String previewId, String recordId, int revision,
                                 String digest, String markdown, String contentSha256, String target) {
        public PublishPreview { version(schemaVersion); id(previewId); id(recordId); positive(revision, "revision"); hash(digest); hash(contentSha256); if (markdown == null || markdown.isBlank()) throw new IllegalArgumentException("markdown required"); required(target, "target"); }
    }
    public record Publication(int schemaVersion, String recordId, int revision, String previewId,
                              String digest, String contentSha256, String target, String state) {
        public Publication { version(schemaVersion); id(recordId); positive(revision, "revision"); id(previewId); hash(digest); hash(contentSha256); required(target, "target"); if (!"PUBLISHED_INDEX_PENDING".equals(state)) throw new IllegalArgumentException("Only index-pending receipts are supported"); }
    }
    public record Tombstone(int schemaVersion, String id, String reason) {
        public Tombstone { version(schemaVersion); WorkbenchContracts.id(id); required(reason, "reason"); }
    }
}
