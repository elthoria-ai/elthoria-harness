package ai.elthoria.services;

import ai.elthoria.config.KompileLocalProperties;
import ai.elthoria.config.KompileProperties;
import ai.elthoria.models.KompileConfig;
import ai.elthoria.models.dto.kompile.*;
import ai.elthoria.repositories.KompileConfigRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.util.*;

@Slf4j
@Service
public class KompileClientService {

    private static final long AVAILABILITY_CACHE_TTL = 15000; // 15 seconds

    private final KompileProperties properties;
    private final KompileConfigRepository configRepository;
    private final ObjectMapper objectMapper;
    private final ManagedKompileChatProcessManager managedChat;
    private final KompileLocalProperties localProperties;
    private RestTemplate restTemplate;
    private String currentServerUrl;

    private volatile boolean cachedAvailable = false;
    private volatile long lastAvailabilityCheck = 0;

    public KompileClientService(KompileProperties properties,
                                 KompileConfigRepository configRepository,
                                 ObjectMapper objectMapper,
                                 ManagedKompileChatProcessManager managedChat,
                                 KompileLocalProperties localProperties) {
        this.properties = properties;
        this.configRepository = configRepository;
        this.objectMapper = objectMapper;
        this.managedChat = managedChat;
        this.localProperties = localProperties;
    }

    @PostConstruct
    public void initialize() {
        KompileConfig config = getEffectiveConfig();
        this.currentServerUrl = managedChat.isConfigured()
                ? managedChat.getServerUrl()
                : config.getServerUrl();
        this.restTemplate = createRestTemplate(properties.getConnectTimeoutMs(), properties.getReadTimeoutMs());
        log.info("KompileClientService initialized with server URL: {}, enabled: {}, managedChatReady: {}",
                currentServerUrl, config.isEnabled(), managedChat.isReady());
    }

    private RestTemplate createRestTemplate(int connectTimeout, int readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        return new RestTemplate(factory);
    }

    private String baseUrl() {
        return currentServerUrl;
    }

    public boolean isEnabled() {
        if (localProperties.isEnabled()) {
            return false;
        }
        return getEffectiveConfig().isEnabled() || managedChat.isReady();
    }

    // ===== Connection =====

    public boolean isAvailable() {
        if (!isEnabled()) return false;
        long now = System.currentTimeMillis();
        if (now - lastAvailabilityCheck < AVAILABILITY_CACHE_TTL) {
            return cachedAvailable;
        }
        return refreshAvailability();
    }

    public boolean refreshAvailability() {
        if (localProperties.isEnabled()) {
            cachedAvailable = false;
            lastAvailabilityCheck = System.currentTimeMillis();
            return false;
        }
        if (managedChat.isConfigured()) {
            cachedAvailable = managedChat.isReady();
            lastAvailabilityCheck = System.currentTimeMillis();
            return cachedAvailable;
        }
        if (!isEnabled()) {
            cachedAvailable = false;
            lastAvailabilityCheck = System.currentTimeMillis();
            return false;
        }
        try {
            RestTemplate quickCheck = createRestTemplate(3000, 5000);
            quickCheck.getForEntity(baseUrl() + "/api/fact-sheets", String.class);
            cachedAvailable = true;
        } catch (RestClientException legacyCheckFailure) {
            // During focused/minimal startup the fact-sheet probe may be temporarily
            // unavailable; the stable agent-chat health endpoint is a compatible fallback.
            try {
                RestTemplate quickCheck = createRestTemplate(3000, 5000);
                quickCheck.getForEntity(baseUrl() + "/api/agents/chat/health", String.class);
                cachedAvailable = true;
            } catch (RestClientException focusedCheckFailure) {
                log.debug("Kompile server not available at {}: {}", baseUrl(), focusedCheckFailure.getMessage());
                cachedAvailable = false;
            }
        }
        lastAvailabilityCheck = System.currentTimeMillis();
        return cachedAvailable;
    }

    public KompileStatusResponse getStatus() {
        KompileStatusResponse status = new KompileStatusResponse();
        status.setServerUrl(currentServerUrl);
        status.setAvailable(isAvailable());
        if (status.isAvailable()) {
            try {
                status.setActiveFactSheet(getActiveFactSheet());
            } catch (Exception e) {
                log.debug("Could not fetch active fact sheet: {}", e.getMessage());
            }
        }
        return status;
    }

    // ===== Config =====

    public KompileConfig getEffectiveConfig() {
        if (localProperties.isEnabled()) {
            return KompileConfig.builder()
                    .serverUrl(properties.getServerUrl())
                    .enabled(false)
                    .ragEnabled(false)
                    .ragMaxResults(properties.getRagMaxResults())
                    .ragAutoInject(false)
                    .build();
        }
        return configRepository.findFirst().orElseGet(() -> KompileConfig.builder()
                .serverUrl(properties.getServerUrl())
                .enabled(properties.isEnabled())
                .ragEnabled(properties.isRagEnabled())
                .ragMaxResults(properties.getRagMaxResults())
                .ragAutoInject(properties.isRagAutoInject())
                .build());
    }

    public KompileConfig updateConfig(KompileConfig update) {
        KompileConfig existing = configRepository.findFirst().orElse(new KompileConfig());
        existing.setServerUrl(update.getServerUrl());
        existing.setEnabled(update.isEnabled());
        existing.setRagEnabled(update.isRagEnabled());
        existing.setRagMaxResults(update.getRagMaxResults());
        existing.setRagAutoInject(update.isRagAutoInject());
        KompileConfig saved = configRepository.save(existing);

        // A managed focused-chat process owns the effective URL while enabled;
        // persisted remote settings must not redirect its client away from port 8081.
        if (!managedChat.isConfigured() && !Objects.equals(this.currentServerUrl, saved.getServerUrl())) {
            this.currentServerUrl = saved.getServerUrl();
            this.restTemplate = createRestTemplate(properties.getConnectTimeoutMs(), properties.getReadTimeoutMs());
            log.info("Kompile server URL changed to: {}", currentServerUrl);
        }
        // Invalidate availability cache so next check reflects the new config immediately
        lastAvailabilityCheck = 0;
        return saved;
    }

    // ===== Fact Sheets =====

    public List<Map<String, Object>> listFactSheets() {
        try {
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    baseUrl() + "/api/fact-sheets",
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody() != null ? response.getBody() : Collections.emptyList();
        } catch (RestClientException e) {
            log.error("Failed to list fact sheets: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    public KompileFactSheetDTO getActiveFactSheet() {
        try {
            ResponseEntity<KompileFactSheetDTO> response = restTemplate.getForEntity(
                    baseUrl() + "/api/fact-sheets/active", KompileFactSheetDTO.class);
            return response.getBody();
        } catch (RestClientException e) {
            log.debug("No active fact sheet: {}", e.getMessage());
            return null;
        }
    }

    public Map<String, Object> getFactSheet(Long id) {
        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/fact-sheets/" + id,
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.error("Failed to get fact sheet {}: {}", id, e.getMessage());
            return null;
        }
    }

    public Map<String, Object> createFactSheet(String name, String description) {
        try {
            Map<String, String> body = new LinkedHashMap<>();
            body.put("name", name);
            if (description != null) body.put("description", description);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, String>> request = new HttpEntity<>(body, headers);
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/fact-sheets",
                    HttpMethod.POST, request,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.error("Failed to create fact sheet: {}", e.getMessage());
            return null;
        }
    }

    public Map<String, Object> updateFactSheet(Long id, Map<String, Object> updates) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(updates, headers);
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/fact-sheets/" + id,
                    HttpMethod.PUT, request,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.error("Failed to update fact sheet {}: {}", id, e.getMessage());
            return null;
        }
    }

    public boolean deleteFactSheet(Long id) {
        try {
            restTemplate.delete(baseUrl() + "/api/fact-sheets/" + id);
            return true;
        } catch (RestClientException e) {
            log.error("Failed to delete fact sheet {}: {}", id, e.getMessage());
            return false;
        }
    }

    public Map<String, Object> activateFactSheet(Long id) {
        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/fact-sheets/" + id + "/activate",
                    HttpMethod.POST, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.error("Failed to activate fact sheet {}: {}", id, e.getMessage());
            return null;
        }
    }

    // ===== Facts (documents within a fact sheet) =====

    public List<Map<String, Object>> getFactSheetFacts(Long factSheetId) {
        try {
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    baseUrl() + "/api/fact-sheets/" + factSheetId + "/facts",
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody() != null ? response.getBody() : Collections.emptyList();
        } catch (RestClientException e) {
            log.error("Failed to get facts for sheet {}: {}", factSheetId, e.getMessage());
            return Collections.emptyList();
        }
    }

    public List<Map<String, Object>> getActiveFactSheetFacts() {
        try {
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    baseUrl() + "/api/fact-sheets/active/facts",
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody() != null ? response.getBody() : Collections.emptyList();
        } catch (RestClientException e) {
            log.error("Failed to get active fact sheet facts: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    public boolean deleteFact(Long factId) {
        try {
            restTemplate.delete(baseUrl() + "/api/fact-sheets/facts/" + factId);
            return true;
        } catch (RestClientException e) {
            log.error("Failed to delete fact {}: {}", factId, e.getMessage());
            return false;
        }
    }

    public Map<String, Object> updateFact(Long factId, Map<String, Object> updates) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(updates, headers);
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/fact-sheets/facts/" + factId,
                    HttpMethod.PUT, request,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.error("Failed to update fact {}: {}", factId, e.getMessage());
            return null;
        }
    }

    public List<Map<String, Object>> searchFacts(String query) {
        try {
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    baseUrl() + "/api/fact-sheets/active/facts/search?q=" + query,
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody() != null ? response.getBody() : Collections.emptyList();
        } catch (RestClientException e) {
            log.error("Failed to search facts: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    public Map<String, Object> getIndexingStats(Long factSheetId) {
        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/fact-sheets/" + factSheetId + "/indexing-stats",
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.error("Failed to get indexing stats: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    // ===== Document Upload =====

    public Map<String, Object> uploadDocument(MultipartFile file) throws IOException {
        return doUpload(file, "/api/documents/upload", null, null);
    }

    public Map<String, Object> uploadDocumentAsync(MultipartFile file) throws IOException {
        return doUpload(file, "/api/documents/upload-async", null, null);
    }

    /**
     * Upload with explicit loader and processing mode selection.
     *
     * @param loaderName Optional loader name (e.g., "OCR Document Processor" for VLM/OCR)
     * @param processingMode Optional subprocess routing mode: "auto", "subprocess", "inprocess"
     */
    public Map<String, Object> uploadDocumentAsync(MultipartFile file, String loaderName,
                                                    String processingMode) throws IOException {
        return doUpload(file, "/api/documents/upload-async", loaderName, processingMode);
    }

    private Map<String, Object> doUpload(MultipartFile file, String path,
                                          String loaderName, String processingMode) throws IOException {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        ByteArrayResource fileResource = new ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return file.getOriginalFilename();
            }
        };
        body.add("file", fileResource);
        if (loaderName != null && !loaderName.isBlank()) {
            body.add("loader", loaderName);
        }
        if (processingMode != null && !processingMode.isBlank()) {
            body.add("processingMode", processingMode);
        }

        HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(body, headers);
        // Use longer timeout for uploads — VLM/OCR can take minutes
        RestTemplate uploadTemplate = createRestTemplate(properties.getConnectTimeoutMs(), 300000);
        ResponseEntity<Map<String, Object>> response = uploadTemplate.exchange(
                baseUrl() + path,
                HttpMethod.POST, request,
                new ParameterizedTypeReference<>() {});
        return response.getBody();
    }

    // ===== OCR / VLM Pipeline =====

    /**
     * List available document loaders (includes OCR Document Processor when available).
     */
    public List<Map<String, Object>> listLoaders() {
        try {
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    baseUrl() + "/api/documents/loaders",
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.error("Failed to list loaders: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * List available chunking strategies.
     */
    public List<Map<String, Object>> listChunkers() {
        try {
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    baseUrl() + "/api/documents/chunkers",
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.error("Failed to list chunkers: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Get OCR/VLM system status (models loaded, available pipelines).
     */
    public Map<String, Object> getOcrStatus() {
        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/ocr/debug/status",
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.debug("OCR status not available: {}", e.getMessage());
            return Map.of("available", false, "error", e.getMessage());
        }
    }

    /**
     * Get VLM model status and available models.
     */
    public Map<String, Object> getVlmStatus() {
        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/ocr/debug/vlm-status",
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.debug("VLM status not available: {}", e.getMessage());
            return Map.of("available", false, "error", e.getMessage());
        }
    }

    /**
     * Load a VLM model for OCR processing.
     */
    public Map<String, Object> loadVlmModel(String modelId) {
        try {
            Map<String, Object> body = Map.of("modelId", modelId);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            // VLM model loading can take a while
            RestTemplate longTimeout = createRestTemplate(properties.getConnectTimeoutMs(), 300000);
            ResponseEntity<Map<String, Object>> response = longTimeout.exchange(
                    baseUrl() + "/api/ocr/debug/load-vlm",
                    HttpMethod.POST, request,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.error("Failed to load VLM model: {}", e.getMessage());
            return Map.of("error", e.getMessage());
        }
    }

    /**
     * List available OCR/VLM models from the model registry.
     */
    public List<Map<String, Object>> listOcrModels() {
        try {
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    baseUrl() + "/api/ocr/debug/models",
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.debug("OCR models not available: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    public Map<String, Object> getIngestStatus(String taskId) {
        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/documents/ingest-status/" + taskId,
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.error("Failed to get ingest status: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    public Map<String, Object> getProcessingStatus() {
        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/documents/processing-status",
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.error("Failed to get processing status: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    /**
     * Ingest raw text content into the active fact sheet.
     */
    public Map<String, Object> addText(String title, String content) {
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("text", content);
            body.put("title", title);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/documents/add-text",
                    HttpMethod.POST, request,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.error("Failed to add text: {}", e.getMessage());
            return Map.of("error", e.getMessage());
        }
    }

    /**
     * Ingest content from a URL into the active fact sheet.
     */
    public Map<String, Object> addUrl(String url) {
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("url", url);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/documents/add-url",
                    HttpMethod.POST, request,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.error("Failed to add URL: {}", e.getMessage());
            return Map.of("error", e.getMessage());
        }
    }

    /**
     * Ingest a file from a server-side path into the active fact sheet.
     */
    public Map<String, Object> addPath(String filePath) {
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("path", filePath);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/documents/add-path",
                    HttpMethod.POST, request,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.error("Failed to add path: {}", e.getMessage());
            return Map.of("error", e.getMessage());
        }
    }

    // ===== Focused Chat =====

    /**
     * Sends a focused-chat request through the managed or configured Kompile
     * process. The request shape mirrors Kompile's {@code /api/chat} contract.
     */
    public Map<String, Object> chat(Map<String, Object> requestBody) {
        if (!isEnabled()) {
            return Map.of(
                    "error", "Kompile Chat is not configured.",
                    "available", false);
        }
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(
                    requestBody != null ? requestBody : Collections.emptyMap(), headers);
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/chat",
                    HttpMethod.POST,
                    request,
                    new ParameterizedTypeReference<>() {});
            return response.getBody() != null
                    ? response.getBody()
                    : Map.of("error", "Kompile Chat returned an empty response.");
        } catch (RestClientException e) {
            log.error("Kompile Chat request failed: {}", e.getMessage());
            return Map.of("error", "Kompile Chat request failed: " + e.getMessage());
        }
    }

    // ===== RAG =====

    public KompileRagResult queryRag(String query, int maxResults) {
        if (!isEnabled()) {
            KompileRagResult result = new KompileRagResult();
            result.setQuery(query);
            result.setAnswer("Kompile knowledge base is not configured. Enable it in Settings > Knowledge Base.");
            return result;
        }
        try {
            KompileRagQuery ragQuery = KompileRagQuery.builder()
                    .query(query)
                    .topK(maxResults)
                    .build();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<KompileRagQuery> request = new HttpEntity<>(ragQuery, headers);
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    baseUrl() + "/api/rag/query",
                    HttpMethod.POST, request,
                    JsonNode.class);
            return normalizeRagResult(response.getBody(), query);
        } catch (RestClientException e) {
            log.error("RAG query failed: {}", e.getMessage());
            KompileRagResult fallback = new KompileRagResult();
            fallback.setQuery(query);
            fallback.setAnswer("RAG query failed: " + e.getMessage());
            return fallback;
        } catch (IOException e) {
            log.error("Could not decode RAG response: {}", e.getMessage());
            KompileRagResult fallback = new KompileRagResult();
            fallback.setQuery(query);
            fallback.setAnswer("RAG response could not be decoded: " + e.getMessage());
            return fallback;
        }
    }

    /**
     * Focused chat wraps the core RagResult under an outer {@code answer} key,
     * while older Kompile servers returned the RagResult directly. Normalize
     * both forms at this boundary so callers do not need to know which process
     * profile is serving the request.
     */
    private KompileRagResult normalizeRagResult(JsonNode response, String query) throws IOException {
        KompileRagResult fallback = new KompileRagResult();
        fallback.setQuery(query);
        if (response == null || response.isNull()) {
            fallback.setAnswer("Kompile returned an empty RAG response.");
            return fallback;
        }

        JsonNode resultNode = response;
        JsonNode outerAnswer = response.get("answer");
        if (outerAnswer != null && outerAnswer.isObject()) {
            resultNode = outerAnswer;
        }

        KompileRagResult result = objectMapper.treeToValue(resultNode, KompileRagResult.class);
        if (result == null) {
            return fallback;
        }
        if (result.getQuery() == null) {
            result.setQuery(response.path("query").asText(query));
        }
        if (result.getAnswer() == null && outerAnswer != null && outerAnswer.isTextual()) {
            result.setAnswer(outerAnswer.asText());
        }

        if ((result.getSources() == null || result.getSources().isEmpty())
                && resultNode.has("retrievedDocs") && resultNode.get("retrievedDocs").isArray()) {
            List<KompileRagResult.RagSource> sources = new ArrayList<>();
            for (JsonNode document : resultNode.get("retrievedDocs")) {
                JsonNode metadata = document.path("metadata");
                sources.add(KompileRagResult.RagSource.builder()
                        .source(metadata.path("source").asText(metadata.path("title").asText("Kompile")))
                        .content(document.path("text").asText(""))
                        .score(document.path("score").asDouble(0.0))
                        .build());
            }
            result.setSources(sources);
        }
        return result;
    }

    // ===== Campaign memory =====

    /**
     * Assert a campaign memory atom into Kompile's fact-sheet grounding store.
     *
     * <p>The remote endpoint preserves the explicit fact-sheet scope and provenance
     * labels. Kompile currently materializes this HTTP assertion as a soft fact.</p>
     */
    public Map<String, Object> assertMemoryFact(String atom, double value, Long factSheetId,
                                                 String sessionId, String source, Long expectedVersion) {
        if (!isEnabled()) {
            return unavailableMemoryResponse();
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("atom", atom);
        body.put("value", value);
        body.put("factSheetId", factSheetId);
        body.put("sessionId", sessionId);
        body.put("source", source);
        body.put("expectedVersion", expectedVersion);
        return postMemoryRequest("/api/kb-grounding/assert", body);
    }

    /**
     * Retract an atom with Kompile's truth-maintenance dependency analysis.
     */
    public Map<String, Object> retractMemoryFact(Long factSheetId, String atomKey, String mode) {
        if (!isEnabled()) {
            return unavailableMemoryResponse();
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("factSheetId", factSheetId);
        body.put("atomKey", atomKey);
        body.put("mode", mode);
        return postMemoryRequest("/api/kb-grounding/retract", body);
    }

    /**
     * Verify an atom against the explicit campaign fact sheet.
     */
    public Map<String, Object> verifyMemoryFact(String atom, Long factSheetId,
                                                 Double minConfidence, String sessionId) {
        if (!isEnabled()) {
            return unavailableMemoryResponse();
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("atom", atom);
        body.put("factSheetId", factSheetId);
        body.put("minConfidence", minConfidence);
        body.put("sessionId", sessionId);
        return postMemoryRequest("/api/kb-grounding/verify", body);
    }

    /**
     * Query Kompile graph RAG while preserving structured graph and citation fields.
     */
    public Map<String, Object> queryGraphMemory(String query, Long factSheetId, int maxResults,
                                                String searchType, String contextMode,
                                                String conversationId, String entityType,
                                                int hopDepth, int maxTraversalNodes,
                                                double vectorWeight) {
        if (!isEnabled()) {
            return unavailableMemoryResponse();
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("query", query);
        body.put("factSheetId", factSheetId);
        body.put("maxResults", maxResults);
        body.put("searchType", searchType);
        body.put("contextMode", contextMode);
        body.put("conversationId", conversationId);
        if (entityType != null && !entityType.isBlank()) {
            body.put("entityType", entityType);
        }
        body.put("hopDepth", hopDepth);
        body.put("maxTraversalNodes", maxTraversalNodes);
        body.put("vectorWeight", vectorWeight);
        return postMemoryRequest("/api/graph-rag/search", body);
    }

    private Map<String, Object> postMemoryRequest(String path, Map<String, Object> body) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + path,
                    HttpMethod.POST,
                    request,
                    new ParameterizedTypeReference<>() {});
            return response.getBody() == null ? Map.of() : response.getBody();
        } catch (RestClientException e) {
            log.error("Kompile memory request failed at {}: {}", path, e.getMessage());
            return Map.of("status", "ERROR", "error", e.getMessage());
        }
    }

    private Map<String, Object> unavailableMemoryResponse() {
        return Map.of(
                "status", "UNAVAILABLE",
                "available", false,
                "error", "Kompile knowledge base is not enabled");
    }

    // ===== Indexer =====

    public Map<String, Object> getIndexerStatus() {
        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/indexer/status",
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.error("Failed to get indexer status: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    public Map<String, Object> rebuildIndex() {
        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/indexer/rebuild-all-sources",
                    HttpMethod.POST, null,
                    new ParameterizedTypeReference<>() {});
            return response.getBody();
        } catch (RestClientException e) {
            log.error("Failed to rebuild index: {}", e.getMessage());
            return Collections.singletonMap("error", e.getMessage());
        }
    }
}
