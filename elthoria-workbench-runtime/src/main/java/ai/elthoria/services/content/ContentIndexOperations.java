package ai.elthoria.services.content;

import ai.elthoria.contentio.workbench.WorkbenchCodec;
import ai.elthoria.contentio.workbench.WorkbenchStore;
import ai.elthoria.contenttooling.workbench.WorkbenchContracts;
import ai.elthoria.contenttooling.workbench.WorkbenchValidator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Read-only inspection of Kompile's persisted local-job and lexical corpus artifacts.
 * No CLI, provider, search runtime or ingestion is invoked. Local filesystem evidence
 * assumes the dedicated GM workspace is trusted. A receipt verifies local integrity and
 * durable job lifecycle, not authenticity against hostile local writers, provider execution,
 * or graph/model readiness. Only a fully verified current lexical publication is acknowledged.
 */
final class ContentIndexOperations {
    static final String BLOCKER = "BACKEND_JOB_BOUND_CORPUS_RECEIPT_UNAVAILABLE";
    private static final String UPDATE = "preserve-unselected-v1";
    private static final String UUID_PATTERN = "[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}";
    private static final List<String> PROJECTIONS = List.of("documents.jsonl", "chunks.jsonl", "crawl-result.json", "analysis.json");
    private static final Path BASE = Path.of("data/content/index-inspections");
    private static final int FILE_LIMIT = 6 * 1024 * 1024;
    private static final int TOTAL_LIMIT = 24 * 1024 * 1024;
    private static final int ROW_LIMIT = 4000;
    private final ContentWorkbenchService workbench;
    private final WorkbenchCodec codec;

    record Artifact(int schemaVersion, String id, String digest, Map<String, Object> payload) {
        Artifact {
            if (schemaVersion != 1) throw new IllegalArgumentException("Index artifact version required");
            WorkbenchContracts.id(id); WorkbenchContracts.hash(digest);
            payload = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(payload));
        }
    }
    private record Corpus(Map<String, Map<String, Object>> documents, Map<String, Map<String, Object>> chunks,
                          Map<String, String> rowHashes) { }
    private record Observation(Map<String, Object> payload, Evidence evidence) { }
    private static final class Evidence {
        final Map<String, byte[]> files = new LinkedHashMap<>();
        final Set<Path> absent = new java.util.HashSet<>();
        final Map<Path, Map<String, String>> directories = new LinkedHashMap<>();
        final Map<Path, Set<String>> entries = new LinkedHashMap<>();
        int bytes;
        byte[] read(WorkbenchStore store, Path path) throws IOException {
            String key = path.toString().replace('\\', '/');
            if (files.containsKey(key)) return files.get(key);
            if (bytes >= TOTAL_LIMIT) throw new IOException("Index inspection aggregate byte limit exceeded");
            byte[] value = store.read(path, Math.min(FILE_LIMIT, TOTAL_LIMIT - bytes));
            bytes += value.length;
            files.put(key, value);
            return value;
        }
        Map<String, String> hashes() {
            Map<String, String> hashes = new LinkedHashMap<>();
            files.forEach((path, bytes) -> hashes.put(path, WorkbenchCodec.sha256(bytes)));
            return hashes;
        }
        void stable(WorkbenchStore store) throws IOException {
            for (Map.Entry<String, byte[]> file : files.entrySet())
                require(java.util.Arrays.equals(file.getValue(), store.read(Path.of(file.getKey()), FILE_LIMIT)), "Backend artifacts changed during inspection");
            for (Path path : absent) require(!store.exists(path), "Backend baseline changed during inspection");
            for (Map.Entry<Path, Map<String, String>> directory : directories.entrySet())
                require(directory.getValue().equals(store.snapshot(directory.getKey(), 1024, 64L * 1024 * 1024)), "Corpus directory changed during inspection");
            for (Map.Entry<Path, Set<String>> entry : entries.entrySet())
                require(entry.getValue().equals(directoryEntries(store, entry.getKey())), "Corpus directory inventory changed during inspection");
        }
    }

    ContentIndexOperations(ContentWorkbenchService workbench, WorkbenchCodec codec) {
        this.workbench = workbench; this.codec = codec;
    }

    Object execute(WorkbenchStore store, Map<String, Object> args) throws IOException {
        return switch (text(args, "action")) {
            case "index_prepare" -> prepare(store, args);
            case "index_verify", "index_ack" -> inspect(store, args);
            case "index_status" -> status(store, args);
            default -> throw new IllegalArgumentException("Unknown index inspection action");
        };
    }

    private Artifact prepare(WorkbenchStore store, Map<String, Object> args) throws IOException {
        keys(args, "action");
        Map<String, Object> pins = pins(store);
        Path root = workbench.sourcesRoot(store);
        Evidence evidence = new Evidence();
        Corpus corpus = corpus(store, crawl(pins), root, evidence);
        publicationScope(corpus, selected(pins), root);
        Map<String, String> baseline = unrelated(corpus, selected(pins));
        Map<String, String> baselineArtifacts = baselineArtifacts(store, pins, corpus, evidence);
        Path pointer = crawl(pins).resolve("corpus-current.json");
        Object baselineGeneration = null;
        if (store.exists(pointer)) baselineGeneration = publication(store, pins, corpus, evidence).get("generationId");
        else {
            evidence.absent.add(pointer);
            require(!store.exists(crawl(pins).resolve(".corpus-publication.json")), "Backend recovery must finish before preparation");
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.putAll(pins);
        payload.put("preparedAt", Instant.now().toString());
        payload.put("sourceBaseline", store.snapshot(store.workspace().relativize(root), 1024, 64L * 1024 * 1024));
        payload.put("unrelatedCorpusBaseline", baseline);
        payload.put("unrelatedCorpusRowOrder", new ArrayList<>(baseline.keySet()));
        payload.put("corpusArtifactHashes", baselineArtifacts);
        payload.put("baselineGenerationId", baselineGeneration);
        payload.put("subsetSafety", "REQUIRES_VERIFIED_PRESERVE_UNSELECTED_RECEIPT");
        evidence.stable(store);
        flags(payload, false);
        String id = "index-" + UUID.randomUUID();
        currentPins(store, new Artifact(1, id, codec.digest(payload), payload));
        return save(store, "preparations", id, payload);
    }

    private Artifact inspect(WorkbenchStore store, Map<String, Object> args) throws IOException {
        keys(args, "action", "preparationId", "digest", "jobId");
        Artifact preparation = load(store, "preparations", text(args, "preparationId"));
        if (!preparation.digest().equals(WorkbenchContracts.hash(text(args, "digest")))) throw new IOException("Index preparation digest mismatch");
        String jobId = text(args, "jobId");
        Observation observation = observe(store, preparation, jobId);
        Map<String, Object> payload = observation.payload(); Evidence evidence = observation.evidence();
        String id = "inspection-" + codec.digest(payload);
        Path destination = BASE.resolve("observations").resolve(id).resolve("evidence");
        for (Map.Entry<String, byte[]> file : evidence.files.entrySet()) {
            Path retained = destination.resolve(file.getKey());
            if (store.exists(retained))
                require(java.util.Arrays.equals(file.getValue(), store.read(retained, FILE_LIMIT)), "Retained index evidence identity conflict");
            else store.immutable(retained, file.getValue());
        }
        return save(store, "observations", id, payload); // Manifest last; identical retries recover interrupted writes.
    }

    private Observation observe(WorkbenchStore store, Artifact preparation, String jobId) throws IOException {
        currentPins(store, preparation);
        if (!jobId.matches("local-" + UUID_PATTERN))
            throw new IOException("Exact durable local UUID jobId required, not a mutable KB selector");
        Path job = Path.of(".kompile/state/crawl-jobs", jobId);
        Evidence evidence = new Evidence();
        Map<String, Object> request = json(evidence.read(store, job.resolve("request.json")));
        // The backend persists the original submission, not its private worker request.
        require(!request.containsKey("_asyncWorker") && !request.containsKey("_asyncJobId"), "Worker request is not durable submission evidence");
        require(!request.containsKey("async") || Boolean.TRUE.equals(request.get("async")), "Stored submission was not asynchronous");
        require(!request.containsKey("waitForCompletion") || Boolean.FALSE.equals(request.get("waitForCompletion")), "Stored submission requested blocking execution");
        request = normalizedRequest(request);
        same(preparation.payload().get("request"), request, "Stored backend request differs from preparation");
        Map<String, Object> state = json(evidence.read(store, job.resolve("state.json")));
        require("kompile-local-crawl-job/v1".equals(state.get("schema")), "Unsupported durable job schema");
        require(jobId.equals(state.get("jobId")), "Durable job identity mismatch");
        require(preparation.payload().get("knowledgeBase").equals(state.get("knowledgeBaseId")), "Durable KB identity mismatch");
        Instant prepared = instant(preparation.payload(), "preparedAt");
        Instant created = instant(state, "createdAt");
        require(!created.isBefore(prepared), "Job predates index preparation");
        require(!created.isAfter(Instant.now()), "Backend job creation is in the future");
        require(state.get("terminal") instanceof Boolean, "Backend terminal flag requires a boolean");
        boolean terminal = Boolean.TRUE.equals(state.get("terminal"));
        String stateName = text(state, "status");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("preparationId", preparation.id()); payload.put("preparationDigest", preparation.digest()); payload.put("jobId", jobId);
        payload.put("backendStatus", stateName); payload.put("terminal", terminal);
        payload.put("publicationContentPresent", false); payload.put("corpusPreserved", false);
        boolean verified = false;
        if (!terminal) {
            require(Set.of("QUEUED", "RUNNING", "CANCELLING", "FINALIZING").contains(stateName), "Inconsistent nonterminal job state");
            payload.put("status", "WAITING_FOR_BACKEND");
        } else if (!"COMPLETED".equals(stateName)) {
            require(Set.of("FAILED", "CANCELLED", "INTERRUPTED", "COMPLETED_WITH_ERRORS").contains(stateName), "Unknown terminal state");
            payload.put("status", "BACKEND_NOT_SUCCESSFUL");
        } else {
            require(Boolean.TRUE.equals(state.get("resultAvailable")), "Terminal job lacks result");
            Instant started = instant(state, "startedAt"), finished = instant(state, "finishedAt");
            require(!started.isBefore(created) && !finished.isBefore(started), "Invalid backend job chronology");
            require(!finished.isAfter(Instant.now()), "Backend completion is in the future");
            Map<String, Object> result = object(state.get("result"));
            require(Boolean.FALSE.equals(result.get("error")), "Backend result is an error");
            Map<String, Object> metadata = object(result.get("metadata"));
            require("project-local".equals(metadata.get("backend")) && "COMPLETED".equals(metadata.get("status")), "Backend completion metadata mismatch");
            require(store.workspace().toString().equals(metadata.get("projectRoot"))
                    && preparation.payload().get("knowledgeBase").equals(metadata.get("knowledgeBase")), "Backend workspace identity mismatch");
            same(preparation.payload().get("request"), normalizedRequest(object(metadata.get("effectiveConfiguration"))), "Effective backend configuration drift");
            require(number(metadata, "failedDocumentCount") == 0 && List.of().equals(metadata.get("documentFailures")), "Backend extraction failures");
            List<Map<String, Object>> trace = rows(evidence.read(store, job.resolve("trace.jsonl")));
            require(!trace.isEmpty(), "Missing backend trace");
            Map<String, Object> last = trace.get(trace.size() - 1);
            require("kompile-crawl-trace/v1".equals(last.get("schema")) && "JOB_TERMINAL".equals(last.get("eventType")), "Incomplete terminal backend trace");
            require(number(last, "sequence") > 0 && text(last, "eventId").matches(UUID_PATTERN), "Invalid terminal trace envelope");
            Instant traceTime = instant(last, "timestamp");
            require(!traceTime.isBefore(finished) && !traceTime.isAfter(Instant.now()), "Terminal trace chronology mismatch");
            same(state, last.get("state"), "Backend state/terminal trace mismatch");
            Path root = workbench.sourcesRoot(store), crawl = crawl(preparation.payload());
            Corpus corpus = corpus(store, crawl, root, evidence);
            publicationScope(corpus, selected(preparation.payload()), root);
            Map<String, Object> receipt = publication(store, preparation.payload(), corpus, evidence);
            require(jobId.equals(receipt.get("jobId")), "Current corpus belongs to another backend job");
            same(receipt, metadata.get("corpusReceipt"), "Durable job/committed corpus receipt mismatch");
            require(UPDATE.equals(metadata.get("corpusUpdate")) && "LEXICAL_ONLY".equals(metadata.get("scope")), "Job receipt scope mismatch");
            same(request, receipt.get("submittedRequest"), "Receipt submission differs from preparation");
            same(request, receipt.get("effectiveRequest"), "Receipt effective request differs from preparation");
            Instant committed = instant(receipt, "committedAt");
            require(!committed.isBefore(started) && !committed.isAfter(finished), "Corpus commit/job chronology mismatch");
            Map<String, Object> before = object(receipt.get("baseline"));
            same(preparation.payload().get("baselineGenerationId"), before.get("generationId"), "Previous corpus generation changed since preparation");
            same(preparation.payload().get("corpusArtifactHashes"), before.get("artifactHashes"), "Receipt baseline differs from preparation");
            same(new ArrayList<>(selected(preparation.payload()).keySet()), receipt.get("selectedSources"), "Receipt source selection mismatch");
            Map<String, Object> counts = object(receipt.get("counts"));
            require(number(counts, "selectedDocumentCount") == selected(preparation.payload()).size()
                    && number(counts, "retainedDocumentCount") == corpus.documents().size() - selected(preparation.payload()).size(), "Receipt selection/retained counts mismatch");
            require(number(metadata, "documentCount") == corpus.documents().size() && number(metadata, "chunkCount") == corpus.chunks().size(), "Job/corpus count mismatch");
            Map<String, String> unrelated = unrelated(corpus, selected(preparation.payload()));
            same(preparation.payload().get("unrelatedCorpusBaseline"), unrelated, "Unrelated indexed corpus replaced or augmented");
            same(preparation.payload().get("unrelatedCorpusRowOrder"), new ArrayList<>(unrelated.keySet()), "Unrelated indexed row order changed");
            Map<String, Object> oldArtifacts = object(preparation.payload().get("corpusArtifactHashes"));
            for (Map<String, Object> doc : corpus.documents().values()) {
                if (selected(preparation.payload()).containsKey(doc.get("source")) || doc.get("markdownPath") == null) continue;
                String md = text(doc, "markdownPath");
                require(WorkbenchCodec.sha256(evidence.read(store, relative(md))).equals(oldArtifacts.get(md)), "Unrelated Markdown changed since preparation");
            }
            payload.put("citations", citations(store, preparation.payload(), corpus, evidence));
            payload.put("publicationContentPresent", true); payload.put("corpusPreserved", true);
            payload.put("status", "LEXICAL_CORPUS_VERIFIED");
            payload.put("generationId", receipt.get("generationId"));
            payload.put("receiptPath", crawl.resolve("corpus-generations").resolve(text(receipt, "generationId")).resolve("corpus-receipt.json").toString());
            verified = true;
        }
        // Prevent a torn observation from being saved if the backend changes any artifact while inspected.
        evidence.stable(store);
        currentPins(store, preparation);
        payload.put("artifactHashes", evidence.hashes());
        flags(payload, verified);
        return new Observation(payload, evidence);
    }

    private Object status(WorkbenchStore store, Map<String, Object> args) throws IOException {
        keys(args, "action", "preparationId", "digest", "reportId");
        Artifact preparation = load(store, "preparations", text(args, "preparationId"));
        if (!preparation.digest().equals(text(args, "digest"))) throw new IOException("Index preparation digest mismatch");
        boolean current = true;
        try { currentPins(store, preparation); } catch (IOException failure) { current = false; }
        Map<String, Object> output = new LinkedHashMap<>();
        output.put("preparation", preparation); output.put("currentPublicationAndSourcePinsMatch", current);
        boolean verified = false;
        if (args.containsKey("reportId")) {
            Artifact report = load(store, "observations", text(args, "reportId"));
            require(preparation.id().equals(report.payload().get("preparationId")) && preparation.digest().equals(report.payload().get("preparationDigest")), "Inspection preparation mismatch");
            Map<String, Object> hashes = object(report.payload().get("artifactHashes"));
            Evidence retained = new Evidence();
            boolean backendMatches = true;
            for (Map.Entry<String, Object> hash : hashes.entrySet()) {
                Path original = relative(hash.getKey());
                byte[] bytes = retained.read(store, BASE.resolve("observations").resolve(report.id()).resolve("evidence").resolve(original));
                require(WorkbenchCodec.sha256(bytes).equals(hash.getValue()), "Retained index evidence tampered");
                try { backendMatches &= WorkbenchCodec.sha256(store.read(original, FILE_LIMIT)).equals(hash.getValue()); }
                catch (IOException absentOrQuarantined) { backendMatches = false; }
            }
            output.put("report", report); output.put("historicalEvidenceRetained", true);
            output.put("currentBackendArtifactsMatch", backendMatches);
            if (current && backendMatches) {
                try {
                    Observation observed = observe(store, preparation, text(report.payload(), "jobId"));
                    same(report.payload(), observed.payload(), "Current receipt validation differs from retained report");
                    verified = Boolean.TRUE.equals(observed.payload().get("corpusReceiptVerified"));
                } catch (IOException invalid) { output.put("currentVerificationFailure", invalid.getMessage()); }
            }
        }
        flags(output, verified);
        output.put("status", verified ? "CURRENT_LEXICAL_CORPUS_VERIFIED" : "CURRENT_INDEX_NOT_VERIFIED");
        return output;
    }

    private List<Map<String, Object>> citations(WorkbenchStore store, Map<String, Object> pins, Corpus corpus, Evidence evidence) throws IOException {
        List<Map<String, Object>> citations = new ArrayList<>();
        for (Map.Entry<String, Map<String, Object>> target : selected(pins).entrySet()) {
            List<Map<String, Object>> matches = corpus.documents().values().stream().filter(doc -> target.getKey().equals(doc.get("source"))).toList();
            require(matches.size() == 1, "Publication missing/duplicated in current lexical corpus");
            Map<String, Object> doc = matches.get(0);
            require("EXTRACTED".equals(doc.get("extractionStatus")) && "STANDARD_TEXT".equals(doc.get("pipelineType"))
                    && "standard-text".equals(doc.get("pipelineId")), "Publication not extracted with deterministic text pipeline");
            Path markdown = relative(text(doc, "markdownPath"));
            require(markdown.equals(Path.of("data/markdown", text(pins, "knowledgeBase"), text(doc, "documentId") + ".md")), "Backend Markdown is not the canonical document artifact");
            String indexed = utf8(evidence.read(store, markdown));
            byte[] sourceBytes = evidence.read(store, store.workspace().relativize(Path.of(target.getKey())));
            require(number(doc, "sizeBytes") == sourceBytes.length, "Selected document/source size mismatch");
            String publication = utf8(sourceBytes);
            int offset = indexed.indexOf(publication);
            require(offset >= 0 && indexed.indexOf(publication, offset + 1) < 0, "Publication text/provenance does not match indexed Markdown");
            BitSet covered = new BitSet(indexed.length());
            List<String> chunkIds = new ArrayList<>();
            for (Map.Entry<String, Map<String, Object>> entry : corpus.chunks().entrySet()) {
                Map<String, Object> chunk = entry.getValue();
                if (!doc.get("documentId").equals(chunk.get("documentId"))) continue;
                int start = number(chunk, "start"), end = number(chunk, "end");
                String text = text(chunk, "text");
                require(start >= 0 && end > start && end <= indexed.length() && indexed.substring(start, end).equals(text), "Chunk text/offset provenance mismatch");
                covered.set(start, end); chunkIds.add(entry.getKey());
            }
            require(!chunkIds.isEmpty(), "No retrievable lexical chunks for publication");
            for (int i = 0; i < publication.length(); i++)
                require(Character.isWhitespace(publication.charAt(i)) || covered.get(offset + i), "Publication has unindexed content/provenance");
            Map<String, Object> citation = new LinkedHashMap<>(target.getValue());
            citation.put("source", target.getKey()); citation.put("documentId", doc.get("documentId")); citation.put("chunkIds", chunkIds);
            citations.add(citation);
        }
        return citations;
    }

    private Corpus corpus(WorkbenchStore store, Path crawl, Path root, Evidence evidence) throws IOException {
        Path documents = crawl.resolve("documents.jsonl"), chunks = crawl.resolve("chunks.jsonl");
        boolean hasDocuments = store.exists(documents), hasChunks = store.exists(chunks);
        require(hasDocuments == hasChunks, "Partial/quarantined lexical corpus");
        if (!hasDocuments) {
            evidence.absent.add(documents); evidence.absent.add(chunks);
            return new Corpus(Map.of(), Map.of(), Map.of());
        }
        byte[] docBytes = evidence.read(store, documents), chunkBytes = evidence.read(store, chunks);
        Map<String, Map<String, Object>> docs = indexedRows(rows(docBytes), "documentId");
        Map<String, Map<String, Object>> texts = indexedRows(rows(chunkBytes), "chunkId");
        Map<String, String> rawHashes = new LinkedHashMap<>();
        rawHashes.putAll(rowHashes(docBytes, "documentId", "document:"));
        rawHashes.putAll(rowHashes(chunkBytes, "chunkId", "chunk:"));
        require(docs.size() + texts.size() <= ROW_LIMIT, "Index corpus row limit exceeded");
        Set<String> sources = new java.util.HashSet<>();
        for (Map<String, Object> doc : docs.values()) {
            require(text(doc, "documentId").matches("[A-Za-z0-9._-]{1,256}") && !Set.of(".", "..").contains(text(doc, "documentId")), "Invalid backend document identity");
            String source = text(doc, "source"); Path path = Path.of(source);
            require(path.isAbsolute() && path.normalize().equals(path) && path.toString().equals(source) && path.startsWith(root) && sources.add(source), "Corpus source outside canonical root or duplicated");
            require(store.workspace().relativize(path).toString().replace('\\', '/').equals(doc.get("relativePath")), "Corpus source citation mismatch");
        }
        for (Map<String, Object> chunk : texts.values()) require(docs.containsKey(text(chunk, "documentId")), "Orphaned lexical chunk");
        return new Corpus(docs, texts, rawHashes);
    }
    private Map<String, String> unrelated(Corpus corpus, Map<String, Map<String, Object>> selected) throws IOException {
        Map<String, String> hashes = new LinkedHashMap<>(); Set<String> ids = new java.util.HashSet<>();
        for (Map.Entry<String, Map<String, Object>> doc : corpus.documents().entrySet()) {
            if (selected.containsKey(doc.getValue().get("source"))) continue;
            ids.add(doc.getKey()); hashes.put("document:" + doc.getKey(), corpus.rowHashes().get("document:" + doc.getKey()));
        }
        for (Map.Entry<String, Map<String, Object>> chunk : corpus.chunks().entrySet())
            if (ids.contains(chunk.getValue().get("documentId"))) hashes.put("chunk:" + chunk.getKey(), corpus.rowHashes().get("chunk:" + chunk.getKey()));
        return hashes;
    }
    private static void publicationScope(Corpus corpus, Map<String, Map<String, Object>> selected, Path root) throws IOException {
        for (Map<String, Object> doc : corpus.documents().values()) {
            String source = text(doc, "source");
            require(!Path.of(source).startsWith(root.resolve("published")) || selected.containsKey(source),
                    "Corpus contains an unselected or unreceipted library publication");
        }
    }
    /** Baseline matches the backend's fixed four projections plus all referenced fixed Markdown. */
    private Map<String, String> baselineArtifacts(WorkbenchStore store, Map<String, Object> pins, Corpus corpus, Evidence evidence) throws IOException {
        Map<String, String> result = new LinkedHashMap<>();
        for (String name : PROJECTIONS) {
            Path path = crawl(pins).resolve(name);
            if (store.exists(path)) result.put(path.toString(), WorkbenchCodec.sha256(evidence.read(store, path)));
            else evidence.absent.add(path);
        }
        Map<String, String> mdFiles = new LinkedHashMap<>();
        for (Map<String, Object> doc : corpus.documents().values()) {
            Object md = doc.get("markdownPath");
            if (md == null) {
                require(!"EXTRACTED".equals(doc.get("extractionStatus")), "Extracted document missing Markdown");
                continue;
            }
            Path path = markdown(pins, doc);
            String hash = WorkbenchCodec.sha256(evidence.read(store, path));
            result.put(path.toString(), hash); mdFiles.put(path.getFileName().toString(), hash);
        }
        snapshot(store, Path.of("data/markdown", text(pins, "knowledgeBase")), mdFiles, evidence);
        return result;
    }

    /** Validate the LAST-rename read boundary and both fixed and immutable artifact inventories. */
    private Map<String, Object> publication(WorkbenchStore store, Map<String, Object> pins, Corpus corpus, Evidence evidence) throws IOException {
        Path crawl = crawl(pins), markerPath = crawl.resolve("corpus-current.json");
        Map<String, Object> marker = json(evidence.read(store, markerPath));
        require(marker.keySet().equals(Set.of("schema", "generationId", "jobId", "receiptPath", "receiptSha256"))
                && "kompile-local-corpus-pointer/v1".equals(marker.get("schema")), "Unsupported corpus pointer schema");
        String generationId = text(marker, "generationId");
        require(generationId.matches("gen-" + UUID_PATTERN) && text(marker, "jobId").matches("local-" + UUID_PATTERN), "Invalid corpus pointer identity");
        Path generation = crawl.resolve("corpus-generations").resolve(generationId);
        Path receiptPath = generation.resolve("corpus-receipt.json");
        require(receiptPath.equals(relative(text(marker, "receiptPath"))), "Pointer receipt path mismatch");
        byte[] bytes = evidence.read(store, receiptPath);
        require(bytes.length <= 2 * 1024 * 1024 && WorkbenchCodec.sha256(bytes).equals(digestText(marker, "receiptSha256")), "Corpus receipt hash/size mismatch");
        Map<String, Object> receipt = json(bytes);
        require(receipt.keySet().equals(Set.of("schema", "corpusUpdate", "status", "scope", "jobId", "projectRoot", "knowledgeBaseId",
                "generationId", "committedAt", "submittedRequest", "effectiveRequest", "submittedRequestSha256", "effectiveRequestSha256",
                "baseline", "selectedSources", "artifacts", "counts")), "Unsupported corpus receipt fields");
        require("kompile-local-corpus-receipt/v1".equals(receipt.get("schema")) && UPDATE.equals(receipt.get("corpusUpdate"))
                && "CORPUS_COMMITTED".equals(receipt.get("status")) && "LEXICAL_ONLY".equals(receipt.get("scope"))
                && marker.get("jobId").equals(receipt.get("jobId")) && generationId.equals(receipt.get("generationId"))
                && store.workspace().toString().equals(receipt.get("projectRoot")) && pins.get("knowledgeBase").equals(receipt.get("knowledgeBaseId")), "Corpus receipt/pointer identity mismatch");
        require(!instant(receipt, "committedAt").isAfter(Instant.now()), "Future corpus commit");
        for (String request : List.of("submittedRequest", "effectiveRequest")) {
            Map<String, Object> original = object(receipt.get(request)), normalized = normalizedRequest(original);
            same(normalized, original, "Receipt request is not normalized");
            require(codec.digest(normalized).equals(digestText(receipt, request + "Sha256")), "Receipt request digest mismatch");
        }
        same(receipt.get("submittedRequest"), receipt.get("effectiveRequest"), "Receipt submission/effective configuration drift");
        Map<String, Object> before = object(receipt.get("baseline"));
        require(before.keySet().equals(Set.of("generationId", "artifactHashes")), "Invalid receipt baseline");
        require(before.get("generationId") == null || before.get("generationId") instanceof String old && old.matches("gen-" + UUID_PATTERN), "Invalid baseline generation");
        Map<String, Object> baselineHashes = object(before.get("artifactHashes"));
        require(baselineHashes.size() <= ROW_LIMIT + 4, "Baseline artifact count limit");
        for (String path : baselineHashes.keySet()) {
            relative(path); digestText(baselineHashes, path);
        }
        require(receipt.get("selectedSources") instanceof List<?> sources && !sources.isEmpty() && sources.size() <= 100, "Invalid receipt selected sources");
        Set<String> unique = new java.util.HashSet<>();
        for (Object item : (List<?>) receipt.get("selectedSources")) {
            require(item instanceof String source && Path.of(source).isAbsolute() && Path.of(source).normalize().toString().equals(source)
                    && unique.add(source), "Invalid/duplicate receipt selected source");
        }
        Map<String, Object> artifacts = object(receipt.get("artifacts"));
        require(artifacts.size() <= ROW_LIMIT * 2 + 8, "Receipt artifact count limit exceeded");
        Map<String, String> expected = new LinkedHashMap<>(), immutableInventory = new LinkedHashMap<>(), mdInventory = new LinkedHashMap<>();
        for (String name : PROJECTIONS) {
            String hash = WorkbenchCodec.sha256(evidence.read(store, generation.resolve(name)));
            expected.put(crawl.resolve(name).toString(), hash); expected.put(generation.resolve(name).toString(), hash);
            immutableInventory.put(name, hash);
        }
        for (Map<String, Object> doc : corpus.documents().values()) {
            if (doc.get("markdownPath") == null) {
                require(!"EXTRACTED".equals(doc.get("extractionStatus")), "Extracted document missing Markdown");
                continue;
            }
            Path fixed = markdown(pins, doc), immutable = generation.resolve("markdown").resolve(fixed.getFileName());
            String hash = WorkbenchCodec.sha256(evidence.read(store, immutable));
            expected.put(fixed.toString(), hash); expected.put(immutable.toString(), hash);
            immutableInventory.put("markdown/" + fixed.getFileName(), hash); mdInventory.put(fixed.getFileName().toString(), hash);
        }
        same(expected, artifacts, "Receipt artifact inventory/hash mismatch");
        for (Map.Entry<String, String> entry : expected.entrySet())
            require(WorkbenchCodec.sha256(evidence.read(store, relative(entry.getKey()))).equals(entry.getValue()), "Fixed/immutable corpus hash mismatch");
        immutableInventory.put("corpus-receipt.json", WorkbenchCodec.sha256(bytes));
        Set<String> topLevel = new java.util.HashSet<>(PROJECTIONS);
        topLevel.add("markdown/"); topLevel.add("corpus-receipt.json");
        inventory(store, generation, topLevel, evidence);
        inventory(store, generation.resolve("markdown"), mdInventory.keySet(), evidence);
        inventory(store, Path.of("data/markdown", text(pins, "knowledgeBase")), mdInventory.keySet(), evidence);
        snapshot(store, generation, immutableInventory, evidence);
        snapshot(store, Path.of("data/markdown", text(pins, "knowledgeBase")), mdInventory, evidence);
        Map<String, Object> counts = object(receipt.get("counts"));
        require(counts.keySet().equals(Set.of("documentCount", "chunkCount", "selectedDocumentCount", "retainedDocumentCount", "markdownCount"))
                && number(counts, "documentCount") == corpus.documents().size() && number(counts, "chunkCount") == corpus.chunks().size()
                && number(counts, "markdownCount") == mdInventory.size()
                && (long) number(counts, "selectedDocumentCount") + number(counts, "retainedDocumentCount") == corpus.documents().size(), "Receipt corpus count mismatch");
        Map<String, Object> summary = json(evidence.read(store, crawl.resolve("crawl-result.json")));
        require("COMPLETED".equals(summary.get("status")) && "LEXICAL_ONLY".equals(summary.get("scope")) && UPDATE.equals(summary.get("corpusUpdate"))
                && number(summary, "documentCount") == corpus.documents().size() && number(summary, "chunkCount") == corpus.chunks().size()
                && number(summary, "markdownCount") == mdInventory.size(), "Corpus summary/count mismatch");
        require(pins.get("knowledgeBase").equals(summary.get("profileId")) && pins.get("knowledgeBase").equals(summary.get("knowledgeBaseId"))
                && store.workspace().toString().equals(summary.get("projectRoot")) && receipt.get("jobId").equals(summary.get("jobId"))
                && generationId.equals(summary.get("generationId")), "Corpus summary identity mismatch");
        Object documents = object(receipt.get("effectiveRequest")).get("documents");
        require(documents instanceof List<?> selections && selections.size() == 1, "Receipt requires one canonical source selection");
        Map<String, Object> selection = object(((List<?>) documents).get(0));
        same(List.of(text(selection, "path")), summary.get("sources"), "Corpus summary source root mismatch");
        same(selection.get("includePatterns"), summary.get("includePatterns"), "Corpus summary published selection mismatch");
        same(documents, summary.get("sourceConfigurations"), "Corpus summary source configuration drift");
        require(Path.of("data/markdown", text(pins, "knowledgeBase")).toString().equals(summary.get("markdownPath"))
                && crawl.resolve("analysis.json").toString().equals(summary.get("analysisPath")), "Corpus summary artifact path mismatch");
        if (summary.containsKey("failedDocumentCount")) require(number(summary, "failedDocumentCount") == 0, "Corpus summary extraction failures");
        require(!instant(summary, "finishedAt").isAfter(instant(receipt, "committedAt")), "Summary/commit chronology mismatch");
        Map<String, Object> analysis = json(evidence.read(store, crawl.resolve("analysis.json"))), expectedAnalysis = new LinkedHashMap<>(summary);
        expectedAnalysis.put("analysisScope", "CORPUS_COUNTS_ONLY_NO_REPROCESSING");
        same(expectedAnalysis, analysis, "Corpus count analysis mismatch");
        return receipt;
    }

    private static Path markdown(Map<String, Object> pins, Map<String, Object> doc) throws IOException {
        Path expected = Path.of("data/markdown", text(pins, "knowledgeBase"), text(doc, "documentId") + ".md");
        require(expected.equals(relative(text(doc, "markdownPath"))), "Noncanonical Markdown artifact path");
        return expected;
    }
    private static void snapshot(WorkbenchStore store, Path directory, Map<String, String> expected, Evidence evidence) throws IOException {
        if (!store.exists(directory)) {
            require(expected.isEmpty(), "Missing corpus artifact directory"); evidence.absent.add(directory); return;
        }
        Map<String, String> actual = store.snapshot(directory, 1024, 64L * 1024 * 1024);
        require(expected.equals(actual), "Unexpected/missing/tampered corpus artifact directory entries");
        evidence.directories.put(directory, actual);
        if (!expected.keySet().stream().anyMatch(name -> name.contains("/"))) inventory(store, directory, expected.keySet(), evidence);
    }
    private static void inventory(WorkbenchStore store, Path directory, Set<String> expected, Evidence evidence) throws IOException {
        Set<String> actual = directoryEntries(store, directory);
        require(expected.equals(actual), "Unexpected/missing corpus directory entries"); evidence.entries.put(directory, actual);
    }
    /** NOFOLLOW anchored enumeration also rejects empty unexpected directories, not just files. */
    private static Set<String> directoryEntries(WorkbenchStore store, Path directory) throws IOException {
        List<java.nio.file.SecureDirectoryStream<Path>> handles = new ArrayList<>();
        try {
            java.nio.file.DirectoryStream<Path> opened = java.nio.file.Files.newDirectoryStream(store.workspace().getParent());
            if (!(opened instanceof java.nio.file.SecureDirectoryStream<Path> secure)) {
                opened.close(); throw new IOException("Secure directory streams required for corpus inventory");
            }
            handles.add(secure);
            java.nio.file.SecureDirectoryStream<Path> current = secure.newDirectoryStream(store.workspace().getFileName(), java.nio.file.LinkOption.NOFOLLOW_LINKS);
            handles.add(current);
            for (Path segment : relative(directory.toString())) {
                current = current.newDirectoryStream(segment, java.nio.file.LinkOption.NOFOLLOW_LINKS); handles.add(current);
            }
            Set<String> result = new java.util.HashSet<>();
            for (Path entry : current) {
                require(result.size() < 1024, "Corpus directory entry limit exceeded");
                java.nio.file.attribute.BasicFileAttributes attrs = current.getFileAttributeView(entry.getFileName(), java.nio.file.attribute.BasicFileAttributeView.class,
                        java.nio.file.LinkOption.NOFOLLOW_LINKS).readAttributes();
                require(attrs.isRegularFile() || attrs.isDirectory(), "Nonregular corpus artifact");
                result.add(entry.getFileName() + (attrs.isDirectory() ? "/" : ""));
            }
            return result;
        } finally { for (int i = handles.size() - 1; i >= 0; i--) handles.get(i).close(); }
    }
    private static Map<String, Object> normalizedRequest(Map<String, Object> request) {
        Map<String, Object> result = new LinkedHashMap<>(request);
        List.of("async", "waitForCompletion", "_asyncWorker", "_asyncJobId").forEach(result::remove);
        return result; // WorkbenchCodec sorts object keys recursively; array order is retained.
    }
    private static String digestText(Map<String, Object> map, String key) throws IOException {
        String value = text(map, key); require(value.matches("[0-9a-f]{64}"), "Invalid corpus SHA256"); return value;
    }
    private Map<String, String> rowHashes(byte[] bytes, String id, String prefix) throws IOException {
        Map<String, String> hashes = new LinkedHashMap<>(); int start = 0;
        for (int i = 0; i <= bytes.length; i++) {
            if (i != bytes.length && bytes[i] != '\n') continue;
            if (start == i && i == bytes.length) break;
            require(i > start && i - start <= 2 * 1024 * 1024 && hashes.size() < ROW_LIMIT, "Invalid/oversized JSONL row");
            Map<String, Object> row = json(java.util.Arrays.copyOfRange(bytes, start, i));
            byte[] raw = java.util.Arrays.copyOfRange(bytes, start, i < bytes.length ? i + 1 : i);
            require(hashes.put(prefix + text(row, id), WorkbenchCodec.sha256(raw)) == null, "Duplicate raw row identity");
            start = i + 1;
        }
        return hashes;
    }
    private Map<String, Object> pins(WorkbenchStore store) throws IOException {
        Map<String, Object> plan = workbench.indexPlan(store);
        Map<String, Object> request = object(plan.get("arguments"));
        return Map.of("request", request, "targets", codec.convert(plan.get("acceptedPublishedTargets"), List.class),
                "publicationPins", plan.get("publicationPins"),
                "root", workbench.sourcesRoot(store).toString(), "knowledgeBase", object(request.get("knowledgeBase")).get("name"));
    }
    private void currentPins(WorkbenchStore store, Artifact preparation) throws IOException {
        require(preparation.payload().get("publicationPins") instanceof Map<?, ?>, "Preparation lacks immutable publication/source manifest pins; prepare again");
        same(pins(store), Map.of("request", preparation.payload().get("request"), "targets", preparation.payload().get("targets"),
                "publicationPins", preparation.payload().get("publicationPins"),
                "root", preparation.payload().get("root"), "knowledgeBase", preparation.payload().get("knowledgeBase")), "Published revision/checksum or workspace identity changed");
        same(preparation.payload().get("sourceBaseline"), store.snapshot(store.workspace().relativize(workbench.sourcesRoot(store)), 1024, 64L * 1024 * 1024), "Canonical sources changed since preparation");
    }
    private Map<String, Map<String, Object>> selected(Map<String, Object> pins) throws IOException {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        if (!(pins.get("targets") instanceof List<?> targets) || targets.isEmpty() || targets.size() > 100) throw new IOException("Bounded publication targets required");
        for (Object item : targets) {
            Map<String, Object> target = object(item);
            Path relative = relative(text(target, "target"));
            require(relative.startsWith("published"), "Invalid published target");
            String path = Path.of(text(pins, "root")).resolve(relative).toString();
            require(result.put(path, target) == null, "Duplicate publication target");
        }
        return result;
    }
    private static Path crawl(Map<String, Object> pins) throws IOException {
        String kb = text(pins, "knowledgeBase");
        require(kb.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,127}"), "Invalid canonical KB");
        return Path.of("data/crawls", kb);
    }
    private List<Map<String, Object>> rows(byte[] bytes) throws IOException {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String line : utf8(bytes).split("\n", -1)) {
            if (line.isBlank()) continue;
            require(rows.size() < ROW_LIMIT, "Index artifact row limit exceeded"); rows.add(json(line.getBytes(StandardCharsets.UTF_8)));
        }
        return rows;
    }
    private Map<String, Map<String, Object>> indexedRows(List<Map<String, Object>> rows, String key) throws IOException {
        Map<String, Map<String, Object>> result = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) require(result.put(text(row, key), row) == null, "Duplicate backend row identity");
        return result;
    }
    private Artifact save(WorkbenchStore store, String group, String id, Map<String, Object> payload) throws IOException {
        Artifact artifact = new Artifact(1, id, codec.digest(payload), payload);
        Path path = BASE.resolve(group).resolve(id).resolve("artifact.json");
        if (store.exists(path)) same(artifact, store.read(path, Artifact.class), "Index artifact identity conflict");
        else store.immutable(path, artifact);
        return artifact;
    }
    private Artifact load(WorkbenchStore store, String group, String id) throws IOException {
        Artifact artifact = store.read(BASE.resolve(group).resolve(WorkbenchContracts.id(id)).resolve("artifact.json"), Artifact.class);
        require(artifact.id().equals(id) && artifact.digest().equals(codec.digest(artifact.payload())), "Stored index artifact digest mismatch");
        return artifact;
    }
    private void same(Object expected, Object actual, String message) throws IOException { require(codec.digest(expected).equals(codec.digest(actual)), message); }
    @SuppressWarnings("unchecked") private Map<String, Object> json(byte[] bytes) throws IOException { return object(codec.decode(utf8(bytes), Map.class)); }
    @SuppressWarnings("unchecked") private static Map<String, Object> object(Object value) throws IOException {
        if (!(value instanceof Map<?, ?> map) || map.keySet().stream().anyMatch(key -> !(key instanceof String))) throw new IOException("Index object required");
        return (Map<String, Object>) map;
    }
    private static String utf8(byte[] bytes) throws IOException {
        try { return StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString(); }
        catch (java.nio.charset.CharacterCodingException invalid) { throw new IOException("Malformed backend UTF-8", invalid); }
    }
    private static Path relative(String value) throws IOException {
        Path path;
        try { path = Path.of(value); } catch (java.nio.file.InvalidPathException invalid) { throw new IOException("Invalid backend relative path", invalid); }
        require(!path.isAbsolute() && !value.isBlank() && !value.contains("\\") && !value.contains(":") && path.normalize().equals(path)
                && path.toString().equals(value), "Invalid backend relative path");
        for (Path segment : path) require(!Set.of(".", "..").contains(segment.toString()), "Backend path traversal");
        return path;
    }
    private static String text(Map<String, Object> args, String key) throws IOException {
        if (!(args.get(key) instanceof String text) || text.isBlank() || text.length() > 16384) throw new IOException(key + " requires bounded text");
        return text;
    }
    private static int number(Map<String, Object> args, String key) throws IOException {
        Integer number = WorkbenchValidator.integer(args.get(key));
        require(number != null && number >= 0, "Exact nonnegative backend integer required: " + key); return number;
    }
    private static Instant instant(Map<String, Object> args, String key) throws IOException {
        try { return Instant.parse(text(args, key)); } catch (java.time.DateTimeException invalid) { throw new IOException("Invalid backend time", invalid); }
    }
    private static void require(boolean condition, String message) throws IOException { if (!condition) throw new IOException(message); }
    private static void keys(Map<String, Object> args, String... allowed) {
        Set<String> keys = Set.of(allowed);
        for (String key : args.keySet()) if (!keys.contains(key)) throw new IllegalArgumentException("Unknown index argument: " + key);
    }
    private static void flags(Map<String, Object> payload, boolean verified) {
        payload.put("indexed", verified); payload.put("corpusReceiptVerified", verified);
        payload.put("executionVerified", false); payload.put("executionAllowed", false);
        payload.put("executionVerificationScope", "PROVIDER_MODEL_EXECUTION_NOT_VERIFIED");
        payload.put("backendSubsetUpdateVerified", verified); payload.put("graphVerification", "UNKNOWN");
        payload.put("acknowledgmentScope", "LEXICAL_ONLY");
        payload.put("evidenceCategory", verified ? "JOB_BOUND_LOCAL_CORPUS_INTEGRITY_NOT_AUTHENTICATED" : "LOCAL_FILESYSTEM_OBSERVATION_NOT_JOB_BOUND");
        payload.put("acknowledgmentBlocker", verified ? null : BLOCKER);
    }
}
