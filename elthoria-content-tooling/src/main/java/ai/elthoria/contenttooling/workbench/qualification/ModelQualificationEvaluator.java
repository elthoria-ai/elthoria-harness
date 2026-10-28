package ai.elthoria.contenttooling.workbench.qualification;

import ai.elthoria.contenttooling.workbench.WorkbenchContracts;
import ai.elthoria.contenttooling.workbench.WorkbenchContracts.*;
import ai.elthoria.contenttooling.workbench.WorkbenchOutputSchema;
import ai.elthoria.contenttooling.workbench.WorkbenchValidator;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Pure comparison of caller-approved fixtures with caller-supplied output, not a model runner.
 * Candidate order and every literal field (including evidence and source references) are significant.
 * The supplied profile SHA is echoed, not independently authenticated. No result authorizes defaults.
 */
public final class ModelQualificationEvaluator {
    public static final String PASS = "PASS_OFFLINE_UNVERIFIED";
    public static final String FAIL = "FAIL_OFFLINE";
    public static final int MAX_CANDIDATES = 100;
    private static final int MAX_NODES = 50_000;
    private static final int MAX_DEPTH = 48;
    public static final long MAX_REPORT_BYTES = 2_000_000;
    private static final String FIXTURE_HASH = "0".repeat(64);

    public record FieldAssertion(String path, String result, boolean expectedPresent, Object expectedValue,
                                 boolean actualPresent, Object actualValue) {
        public Map<String, Object> toMap() {
            return object("path", path, "result", result, "expectedPresent", expectedPresent,
                    "expectedValue", expectedValue, "actualPresent", actualPresent, "actualValue", actualValue);
        }
    }

    public record Coverage(int expectedCases, int actualCases, int comparedCases, int exactCases,
                           int missingCases, int extraCases, int matchedFields, int missingFields,
                           int extraFields, int mismatchedFields) {
        public Map<String, Object> toMap() {
            return object("expectedCases", expectedCases, "actualCases", actualCases, "comparedCases", comparedCases,
                    "exactCases", exactCases, "missingCases", missingCases, "extraCases", extraCases,
                    "matchedFields", matchedFields, "missingFields", missingFields,
                    "extraFields", extraFields, "mismatchedFields", mismatchedFields);
        }
    }

    public record CaseReport(int index, boolean expectedValid, boolean actualValid, boolean exactMatch,
                             List<String> expectedErrors, List<String> actualErrors,
                             List<FieldAssertion> assertions) {
        public CaseReport {
            expectedErrors = List.copyOf(expectedErrors); actualErrors = List.copyOf(actualErrors);
            assertions = List.copyOf(assertions);
        }
        public int matchedFields() { return count(assertions, "MATCH"); }
        public int missingFields() { return count(assertions, "MISSING"); }
        public int extraFields() { return count(assertions, "EXTRA"); }
        public int mismatchedFields() { return count(assertions, "MISMATCH"); }
        public Map<String, Object> toMap() {
            return object("index", index, "expectedValid", expectedValid, "actualValid", actualValid,
                    "exactMatch", exactMatch, "expectedErrors", expectedErrors, "actualErrors", actualErrors,
                    "matchedFields", matchedFields(), "missingFields", missingFields(), "extraFields", extraFields(),
                    "mismatchedFields", mismatchedFields(), "assertions", assertions.stream().map(FieldAssertion::toMap).toList());
        }
    }

    public record Report(String status, String profileId, int profileRevision, String profileSha256, String kind,
                         List<String> expectedSchemaErrors, List<String> actualSchemaErrors,
                         List<String> diagnostics, Coverage coverage, List<CaseReport> cases,
                         List<FieldAssertion> envelopeAssertions) {
        public Report {
            if (!PASS.equals(status) && !FAIL.equals(status)) throw new IllegalArgumentException("Offline status required");
            expectedSchemaErrors = List.copyOf(expectedSchemaErrors); actualSchemaErrors = List.copyOf(actualSchemaErrors);
            diagnostics = List.copyOf(diagnostics); cases = List.copyOf(cases);
            envelopeAssertions = List.copyOf(envelopeAssertions);
        }
        public boolean executionVerified() { return false; }
        public boolean defaultPromotionAllowed() { return false; }
        public boolean expectedSchemaValid() { return expectedSchemaErrors.isEmpty(); }
        public boolean actualSchemaValid() { return actualSchemaErrors.isEmpty(); }
        public String evidenceCategory() { return "CALLER_SUPPLIED_UNVERIFIED"; }
        public Map<String, Object> toMap() {
            return object("schemaVersion", 1, "status", status, "profileId", profileId,
                    "profileRevision", profileRevision, "profileSha256", profileSha256, "kind", kind,
                    "executionVerified", executionVerified(), "defaultPromotionAllowed", defaultPromotionAllowed(),
                    "evidenceCategory", evidenceCategory(), "expectedSchemaValid", expectedSchemaValid(),
                    "actualSchemaValid", actualSchemaValid(), "expectedSchemaErrors", expectedSchemaErrors,
                    "actualSchemaErrors", actualSchemaErrors, "diagnostics", diagnostics, "coverage", coverage.toMap(),
                    "cases", cases.stream().map(CaseReport::toMap).toList(),
                    "envelopeAssertions", envelopeAssertions.stream().map(FieldAssertion::toMap).toList());
        }
    }

    /** Both envelopes must satisfy the pinned schema and the strict capture/semantic contracts. */
    public Report evaluate(ProfileRevision pinnedProfile, String kind, Map<String, Object> expectedEnvelope,
                           Map<String, Object> actualEnvelope) {
        Objects.requireNonNull(pinnedProfile, "pinnedProfile");
        try { return evaluateBounded(pinnedProfile, kind, expectedEnvelope, actualEnvelope); }
        catch (ReportLimit e) {
            return new Report(FAIL, pinnedProfile.profileId(), pinnedProfile.revision(), pinnedProfile.sha256(), kind,
                    List.of("Comparison aborted before complete validation"), List.of("Comparison aborted before complete validation"),
                    List.of(e.getMessage()), new Coverage(0, 0, 0, 0, 0, 0, 0, 0, 0, 0), List.of(), List.of());
        }
    }

    private Report evaluateBounded(ProfileRevision pinnedProfile, String kind, Map<String, Object> expectedEnvelope,
                                   Map<String, Object> actualEnvelope) {
        List<String> diagnostics = new ArrayList<>();
        if (kind == null || !WorkbenchContracts.KINDS.contains(kind)) diagnostics.add("Explicit supported kind required");
        else if (!pinnedProfile.profile().kinds().contains(kind)) diagnostics.add("Kind is not allowed by the pinned profile");
        List<String> expectedErrors = new ArrayList<>(), actualErrors = new ArrayList<>();
        // Charge both trees, including repeated ancestor-key lengths, before producing schema errors or paths.
        ReportBudget inputBudget = new ReportBudget();
        Map<String, Object> expected = snapshot(expectedEnvelope, expectedErrors, inputBudget);
        Map<String, Object> actual = snapshot(actualEnvelope, actualErrors, inputBudget);
        schema(pinnedProfile, expected, expectedErrors);
        schema(pinnedProfile, actual, actualErrors);
        List<?> expectedCases = candidates(expected, expectedErrors), actualCases = candidates(actual, actualErrors);
        boolean semanticAllowed = semanticPreflight(kind, expectedCases, actualCases, diagnostics);
        WorkbenchValidator.SemanticBudget semanticBudget = new WorkbenchValidator.SemanticBudget();
        List<CaseReport> cases = new ArrayList<>();
        List<FieldAssertion> all = new ArrayList<>(), envelopeAssertions = new ArrayList<>();
        ReportBudget reportBudget = new ReportBudget();
        reportBudget.errors(expectedErrors); reportBudget.errors(actualErrors); reportBudget.errors(diagnostics);
        compare(withoutCandidates(expected), expected != null, withoutCandidates(actual), actual != null,
                "$", envelopeAssertions, reportBudget);
        all.addAll(envelopeAssertions);
        int exactCases = 0;
        for (int i = 0; i < Math.max(expectedCases.size(), actualCases.size()); i++) {
            boolean hasExpected = i < expectedCases.size(), hasActual = i < actualCases.size();
            Object e = hasExpected ? expectedCases.get(i) : null, a = hasActual ? actualCases.get(i) : null;
            List<String> es = new ArrayList<>(), as = new ArrayList<>();
            SourceBinding binding = sourceBinding(e, kind, es);
            validateCase(e, hasExpected, kind, pinnedProfile, binding, es, semanticAllowed, semanticBudget);
            validateCase(a, hasActual, kind, pinnedProfile, binding, as, semanticAllowed, semanticBudget);
            caseSchemaErrors(expectedErrors, i, es); caseSchemaErrors(actualErrors, i, as);
            List<FieldAssertion> fields = new ArrayList<>();
            compare(e, hasExpected, a, hasActual, "$/candidates/" + i, fields, reportBudget);
            reportBudget.errors(es); reportBudget.errors(as);
            boolean exact = hasExpected && hasActual && fields.stream().allMatch(f -> "MATCH".equals(f.result()));
            boolean ev = hasExpected && es.isEmpty(), av = hasActual && as.isEmpty();
            if (exact && ev && av) exactCases++;
            cases.add(new CaseReport(i, ev, av, exact, sorted(es), sorted(as), fields));
            all.addAll(fields);
        }
        Coverage coverage = new Coverage(expectedCases.size(), actualCases.size(),
                Math.min(expectedCases.size(), actualCases.size()), exactCases,
                Math.max(0, expectedCases.size() - actualCases.size()), Math.max(0, actualCases.size() - expectedCases.size()),
                count(all, "MATCH"), count(all, "MISSING"), count(all, "EXTRA"), count(all, "MISMATCH"));
        boolean pass = diagnostics.isEmpty() && expectedErrors.isEmpty() && actualErrors.isEmpty()
                && coverage.expectedCases() > 0 && coverage.exactCases() == coverage.expectedCases()
                && coverage.expectedCases() == coverage.actualCases()
                && all.stream().allMatch(f -> "MATCH".equals(f.result()));
        return new Report(pass ? PASS : FAIL, pinnedProfile.profileId(), pinnedProfile.revision(), pinnedProfile.sha256(),
                kind, sorted(expectedErrors), sorted(actualErrors), sorted(diagnostics), coverage, cases, envelopeAssertions);
    }

    private static int count(List<FieldAssertion> assertions, String result) {
        return (int) assertions.stream().filter(a -> result.equals(a.result())).count();
    }
    private static boolean semanticPreflight(String kind, List<?> expected, List<?> actual, List<String> diagnostics) {
        // Reserve both complete envelopes before validating even the first candidate. This budget performs no convolution.
        WorkbenchValidator.SemanticBudget preflight = new WorkbenchValidator.SemanticBudget();
        try {
            for (List<?> candidates : List.of(expected, actual)) for (Object value : candidates) {
                if (value instanceof Map<?, ?> candidate && candidate.get("data") instanceof Map<?, ?> data)
                    preflight.reserve(kind, data);
            }
            return true;
        } catch (IllegalArgumentException e) {
            diagnostics.add("Dice semantic preflight: " + e.getMessage());
            return false;
        }
    }
    private static List<String> sorted(List<String> errors) { return errors.stream().sorted().toList(); }
    private static void caseSchemaErrors(List<String> schemaErrors, int index, List<String> errors) {
        String prefix = "$.candidates[" + index + "]";
        for (String error : schemaErrors) {
            if (!error.startsWith("$.candidates[") || error.startsWith(prefix)) errors.add("Output schema: " + error);
        }
    }

    private static final class ReportLimit extends IllegalArgumentException {
        private ReportLimit() { super("JSON comparison report budget exceeded (paths, values or diagnostics)"); }
    }
    /** Conservative UTF-8/JSON bound: six bytes per UTF-16 unit covers escaping; never serialize to measure. */
    private static final class ReportBudget {
        private long bytes;
        void reserve(long additional) {
            if (additional < 0 || additional > MAX_REPORT_BYTES - bytes) throw new ReportLimit();
            bytes += additional;
        }
        void errors(List<String> errors) { for (String error : errors) reserve(16L + 6L * error.length()); }
        void assertion(String path, Object expected, Object actual) {
            reserve(256L + 6L * path.length());
            value(expected); value(actual);
        }
        private void value(Object value) {
            if (value instanceof Map<?, ?> map) {
                reserve(2L + map.size());
                for (var entry : map.entrySet()) { reserve(4L + 6L * ((String) entry.getKey()).length()); value(entry.getValue()); }
            } else if (value instanceof List<?> list) {
                reserve(2L + list.size()); for (Object item : list) value(item);
            } else reserve(scalarBytes(value));
        }
    }
    private static long scalarBytes(Object value) {
        if (value instanceof String text) return 8L + 6L * text.length();
        if (value instanceof Number n) return 8L + WorkbenchValidator.boundedDecimal(n).toString().length();
        return 8L;
    }
    private static long escapedLength(String key) {
        long length = key.length();
        for (int i = 0; i < key.length(); i++) if (key.charAt(i) == '~' || key.charAt(i) == '/') length++;
        return length;
    }
    private static Map<String, Object> snapshot(Map<String, Object> input, List<String> errors, ReportBudget budget) {
        if (input == null) { errors.add("$: envelope is required"); return null; }
        if (input.get("candidates") instanceof List<?> list && list.size() > MAX_CANDIDATES) {
            errors.add("$/candidates: at most 100 candidates allowed"); return null;
        }
        try {
            @SuppressWarnings("unchecked") Map<String, Object> result = (Map<String, Object>) copyJson(input, 0, new int[]{0}, 1, budget);
            return result;
        } catch (ReportLimit e) { throw e; }
        catch (IllegalArgumentException e) { errors.add("$: " + e.getMessage()); return null; }
    }
    private static Object copyJson(Object value, int depth, int[] nodes, long pathLength, ReportBudget budget) {
        if (depth > MAX_DEPTH || ++nodes[0] > MAX_NODES) throw new IllegalArgumentException("JSON comparison budget exceeded");
        budget.reserve(256L + 6L * pathLength);
        if (!(value instanceof Map) && !(value instanceof List)) budget.reserve(scalarBytes(value));
        if (value instanceof Map<?, ?> map) {
            TreeSet<String> keys = new TreeSet<>();
            for (Object key : map.keySet()) {
                if (!(key instanceof String text) || text.isBlank()) throw new IllegalArgumentException("Non-string or blank JSON key");
                WorkbenchContracts.required(text, "JSON key");
                budget.reserve(4L + 6L * text.length());
                keys.add(text);
            }
            Map<String, Object> result = new LinkedHashMap<>();
            for (String key : keys) result.put(key, copyJson(map.get(key), depth + 1, nodes,
                    pathLength + 1 + escapedLength(key), budget));
            return Collections.unmodifiableMap(result);
        }
        if (value instanceof List<?> list) {
            List<Object> result = new ArrayList<>();
            for (int i = 0; i < list.size(); i++) result.add(copyJson(list.get(i), depth + 1, nodes,
                    pathLength + 1 + Integer.toString(i).length(), budget));
            return Collections.unmodifiableList(result);
        }
        if (value instanceof Number number) {
            if (!(number instanceof Byte || number instanceof Short || number instanceof Integer || number instanceof Long
                    || number instanceof Float || number instanceof Double || number instanceof BigInteger || number instanceof BigDecimal))
                throw new IllegalArgumentException("Unsupported JSON number");
            WorkbenchValidator.boundedDecimal(number);
            return number;
        }
        if (value == null || value instanceof String || value instanceof Boolean) return value;
        throw new IllegalArgumentException("Non-JSON value");
    }
    private static void schema(ProfileRevision profile, Map<String, Object> envelope, List<String> errors) {
        if (envelope == null) return;
        try { errors.addAll(WorkbenchOutputSchema.validate(profile.profile().outputSchema(), envelope)); }
        catch (IllegalArgumentException e) { errors.add("$: invalid pinned output schema: " + e.getMessage()); }
    }
    private static List<?> candidates(Map<String, Object> envelope, List<String> errors) {
        if (envelope == null) return List.of();
        only(envelope, Set.of("schemaVersion", "candidates"), "$", errors);
        version(envelope.get("schemaVersion"), "$", errors);
        if (!(envelope.get("candidates") instanceof List<?> list) || list.isEmpty() || list.size() > MAX_CANDIDATES) {
            errors.add("$/candidates: 1..100 complete candidates required"); return List.of();
        }
        return list;
    }
    private static Map<String, Object> withoutCandidates(Map<String, Object> envelope) {
        if (envelope == null) return null;
        Map<String, Object> result = new LinkedHashMap<>(envelope); result.remove("candidates"); return result;
    }

    private record SourceBinding(String id, int revision) { }
    private static SourceBinding sourceBinding(Object candidate, String kind, List<String> errors) {
        if (("map".equals(kind) || "portrait".equals(kind))
                && candidate instanceof Map<?, ?> c && c.get("data") instanceof Map<?, ?> data
                && data.get("reference") instanceof Map<?, ?> ref) {
            Object id = ref.get("sourceId"); Integer revision = WorkbenchValidator.integer(ref.get("sourceRevision"));
            try {
                if (!(id instanceof String text) || revision == null) throw new IllegalArgumentException("Source id/revision required");
                WorkbenchContracts.id(text); WorkbenchContracts.positive(revision, "sourceRevision");
                return new SourceBinding(text, revision);
            } catch (IllegalArgumentException e) { errors.add("data/reference: " + e.getMessage()); }
        }
        return new SourceBinding("offline-fixture-source", 1);
    }

    private static void validateCase(Object value, boolean present, String kind, ProfileRevision profile,
                                     SourceBinding binding, List<String> errors, boolean semanticAllowed,
                                     WorkbenchValidator.SemanticBudget semanticBudget) {
        if (!present) { errors.add("Candidate is absent"); return; }
        if (!(value instanceof Map<?, ?> candidate)) { errors.add("Candidate must be an object"); return; }
        only(candidate, Set.of("schemaVersion", "kind", "title", "data", "evidence"), "candidate", errors);
        version(candidate.get("schemaVersion"), "candidate", errors);
        if (kind == null || !WorkbenchContracts.KINDS.contains(kind)) errors.add("Explicit supported kind required");
        else if (!profile.profile().kinds().contains(kind)) errors.add("Kind is not allowed by the pinned profile");
        if (!Objects.equals(kind, candidate.get("kind"))) errors.add("Candidate kind must equal the explicit qualification kind");
        if (!(candidate.get("title") instanceof String title) || title.isBlank()) errors.add("Candidate title required");
        if (!(candidate.get("data") instanceof Map<?, ?>)) errors.add("Candidate data object required");
        if (("map".equals(kind) || "portrait".equals(kind)) && candidate.get("data") instanceof Map<?, ?> data
                && data.get("reference") instanceof Map<?, ?> ref && ref.containsKey("sourceSha256")) {
            if (!(ref.get("sourceSha256") instanceof String sha) || !sha.matches("[a-f0-9]{64}"))
                errors.add("data/reference/sourceSha256: exact SHA256 required when supplied");
        }
        List<Evidence> evidence = new ArrayList<>();
        if (!(candidate.get("evidence") instanceof List<?> items) || items.isEmpty()) errors.add("Physical page evidence required");
        else for (int i = 0; i < items.size(); i++) {
            String path = "evidence/" + i;
            if (!(items.get(i) instanceof Map<?, ?> item)) { errors.add(path + ": object required"); continue; }
            only(item, Set.of("page1based", "region", "quote"), path, errors);
            Integer page = WorkbenchValidator.integer(item.get("page1based"));
            if (page == null || page < 1) { errors.add(path + ": positive exact page required"); continue; }
            Object quote = item.get("quote");
            if (quote != null && !(quote instanceof String)) { errors.add(path + ": literal quote or null required"); continue; }
            Region region = region(item.get("region"), path, errors);
            evidence.add(new Evidence(page, region, (String) quote, binding.id(), binding.revision(), FIXTURE_HASH,
                    profile.profileId(), profile.revision(), FIXTURE_HASH));
        }
        if (!errors.isEmpty()) return;
        if (!semanticAllowed) { errors.add("Dice semantic validation blocked by preflight"); return; }
        try {
            @SuppressWarnings("unchecked") Map<String, Object> data = (Map<String, Object>) candidate.get("data");
            ContentRecord record = new ContentRecord(1, "offline-fixture-record", 1, kind, (String) candidate.get("title"),
                    data, evidence, binding.id(), binding.revision(), FIXTURE_HASH, profile.profileId(), profile.revision(),
                    FIXTURE_HASH, "offline-fixture-not-a-file", "gm_only", "draft", "Offline comparison", Map.of());
            // No original PDF is inspected: only positivity is independently checked here. Exact fixture
            // page assertions detect relocation; this upper bound is not proof of the original's page count.
            Validation validation = new WorkbenchValidator().validate(record, Integer.MAX_VALUE, semanticBudget);
            validation.diagnostics().stream().filter(d -> "error".equals(d.severity()))
                    .forEach(d -> errors.add(d.field() + ": " + d.code() + ": " + d.message()));
        } catch (IllegalArgumentException e) { errors.add("Candidate contract: " + e.getMessage()); }
    }
    private static Region region(Object value, String path, List<String> errors) {
        if (value == null) return null;
        if (!(value instanceof Map<?, ?> map)) { errors.add(path + "/region: object or null required"); return null; }
        only(map, Set.of("x", "y", "width", "height"), path + "/region", errors);
        List<BigDecimal> values = new ArrayList<>();
        for (String key : List.of("x", "y", "width", "height")) {
            if (!(map.get(key) instanceof Number n)) { errors.add(path + "/region/" + key + ": number required"); return null; }
            values.add(WorkbenchValidator.boundedDecimal(n));
        }
        Region region = new Region(values.get(0), values.get(1), values.get(2), values.get(3));
        if (!WorkbenchValidator.validRegion(region)) errors.add(path + "/region: normalized bounds required");
        return region;
    }
    private static void version(Object value, String path, List<String> errors) {
        if (!Integer.valueOf(1).equals(WorkbenchValidator.integer(value))) errors.add(path + "/schemaVersion: version 1 required");
    }
    private static void only(Map<?, ?> map, Set<String> allowed, String path, List<String> errors) {
        for (Object key : map.keySet()) if (!allowed.contains(key)) errors.add(path + ": extra envelope field " + key);
    }

    /** Presence is separate from value, so an absent key can never compare equal to an explicit null. */
    private static void compare(Object expected, boolean ep, Object actual, boolean ap, String path,
                                List<FieldAssertion> assertions, ReportBudget budget) {
        if (!ep && !ap) return;
        if (!ep || !ap) {
            Object present = ep ? expected : actual;
            if (present instanceof Map<?, ?> map && !map.isEmpty()) {
                for (Object key : map.keySet()) compare(ep ? map.get(key) : null, ep, ap ? map.get(key) : null, ap,
                        path + "/" + escape((String) key), assertions, budget);
            } else if (present instanceof List<?> list && !list.isEmpty()) {
                for (int i = 0; i < list.size(); i++) compare(ep ? list.get(i) : null, ep, ap ? list.get(i) : null, ap,
                        path + "/" + i, assertions, budget);
            } else {
                budget.assertion(path, expected, actual);
                assertions.add(new FieldAssertion(path, ep ? "MISSING" : "EXTRA", ep, expected, ap, actual));
            }
            return;
        }
        if (expected instanceof Map<?, ?> e && actual instanceof Map<?, ?> a && (!e.isEmpty() || !a.isEmpty())) {
            TreeSet<String> keys = new TreeSet<>();
            e.keySet().forEach(k -> keys.add((String) k)); a.keySet().forEach(k -> keys.add((String) k));
            for (String key : keys) compare(e.get(key), e.containsKey(key), a.get(key), a.containsKey(key),
                    path + "/" + escape(key), assertions, budget);
            return;
        }
        if (expected instanceof List<?> e && actual instanceof List<?> a && (!e.isEmpty() || !a.isEmpty())) {
            for (int i = 0; i < Math.max(e.size(), a.size()); i++) compare(i < e.size() ? e.get(i) : null, i < e.size(),
                    i < a.size() ? a.get(i) : null, i < a.size(), path + "/" + i, assertions, budget);
            return;
        }
        budget.assertion(path, expected, actual);
        boolean equal = expected instanceof Number e && actual instanceof Number a
                ? WorkbenchValidator.boundedDecimal(e).compareTo(WorkbenchValidator.boundedDecimal(a)) == 0 : Objects.equals(expected, actual);
        assertions.add(new FieldAssertion(path, equal ? "MATCH" : "MISMATCH", true, expected, true, actual));
    }
    private static String escape(String key) { return key.replace("~", "~0").replace("/", "~1"); }
    private static Map<String, Object> object(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) result.put((String) pairs[i], pairs[i + 1]);
        return WorkbenchContracts.freeze(result);
    }
}
