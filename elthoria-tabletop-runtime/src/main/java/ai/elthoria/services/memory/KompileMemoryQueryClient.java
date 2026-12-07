package ai.elthoria.services.memory;

import ai.elthoria.config.KompileProperties;
import ai.elthoria.memory.CampaignMemoryPatternQuery;
import ai.elthoria.memory.CampaignTurnMemoryIndex;
import ai.elthoria.memory.CampaignTurnMemoryPayload;
import ai.elthoria.models.KompileConfig;
import ai.elthoria.repositories.KompileConfigRepository;
import ai.elthoria.services.KompileClientService;
import ai.elthoria.services.ManagedKompileChatProcessManager;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Focused HTTP client for Kompile's campaign-memory fact and exact node endpoints. */
@Slf4j
@Service
public class KompileMemoryQueryClient {

    private static final String PAYLOAD_KIND = "elthoria-ai-gm-turn";
    private static final String INDEX_KIND = "elthoria-ai-gm-turn-index";

    private final KompileClientService availability;
    private final KompileProperties properties;
    private final KompileConfigRepository configs;
    private final ManagedKompileChatProcessManager managedChat;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    @Autowired
    public KompileMemoryQueryClient(
            KompileClientService availability,
            KompileProperties properties,
            KompileConfigRepository configs,
            ManagedKompileChatProcessManager managedChat,
            ObjectMapper objectMapper) {
        this(availability, properties, configs, managedChat, objectMapper,
                restTemplate(
                        memoryConnectTimeout(properties),
                        memoryReadTimeout(properties)));
    }

    /** Focused test constructor. */
    KompileMemoryQueryClient(
            KompileClientService availability,
            KompileProperties properties,
            KompileConfigRepository configs,
            ManagedKompileChatProcessManager managedChat,
            RestTemplate restTemplate) {
        this(availability, properties, configs, managedChat, new ObjectMapper(), restTemplate);
    }

    KompileMemoryQueryClient(
            KompileClientService availability,
            KompileProperties properties,
            KompileConfigRepository configs,
            ManagedKompileChatProcessManager managedChat,
            ObjectMapper objectMapper,
            RestTemplate restTemplate) {
        this.availability = availability;
        this.properties = properties;
        this.configs = configs;
        this.managedChat = managedChat;
        this.objectMapper = objectMapper;
        this.restTemplate = restTemplate;
    }

    public Map<String, Object> queryFacts(CampaignMemoryPatternQuery query) {
        if (!availability.isAvailable()) {
            return unavailable("Kompile knowledge base is not available");
        }
        List<Map<String, Object>> conjuncts = query.conjuncts().stream()
                .map(conjunct -> Map.<String, Object>of(
                        "predicate", conjunct.predicate(),
                        "args", conjunct.args()))
                .toList();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("conjuncts", conjuncts);
        body.put("factSheetId", query.factSheetId());
        body.put("maxResults", query.maxResults());
        body.put("minConfidence", query.minConfidence());
        if (query.sessionId() != null) {
            body.put("sessionId", query.sessionId());
        }

        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    baseUrl() + "/api/kb-grounding/query",
                    HttpMethod.POST,
                    jsonEntity(body),
                    new ParameterizedTypeReference<>() {});
            return response.getBody() == null ? Map.of() : response.getBody();
        } catch (RestClientException exception) {
            log.warn("Kompile campaign-memory query failed: {}", exception.getMessage());
            return unavailable(exception.getMessage());
        }
    }

    /** Stage an immutable payload node. Repeated writes must carry the identical body. */
    public void savePayload(long factSheetId, CampaignTurnMemoryPayload payload) {
        requireAvailable();
        Map<String, Object> existing = findExactNode(factSheetId, payload.turnId());
        if (existing != null) {
            CampaignTurnMemoryPayload stored = parsePayload(existing);
            if (!payload.equals(stored)) {
                throw new IllegalStateException("Kompile turn payload id collision: " + payload.turnId());
            }
            return;
        }

        Map<String, Object> body = nodeBody(
                factSheetId,
                payload.turnId(),
                serialize(payload),
                Map.of(
                        "kind", PAYLOAD_KIND,
                        "schemaVersion", payload.schemaVersion(),
                        "campaignId", payload.campaignId(),
                        "sessionId", payload.sessionId(),
                        "assistantMessageId", payload.assistantMessageId()));
        try {
            restTemplate.exchange(
                    baseUrl() + "/api/knowledge-graph/nodes",
                    HttpMethod.POST,
                    jsonEntity(body),
                    Map.class);
        } catch (RestClientException exception) {
            // A concurrent idempotent creator may have won. Verify exact immutable content once.
            Map<String, Object> raced = findExactNode(factSheetId, payload.turnId());
            if (raced != null && payload.equals(parsePayload(raced))) {
                return;
            }
            throw new IllegalStateException("Unable to save Kompile turn payload", exception);
        }
    }

    /** Publish a successfully asserted payload into the exact newest-first campaign index. */
    public void publishPayload(long factSheetId, CampaignTurnMemoryPayload payload) {
        requireAvailable();
        String indexId = indexId(payload.campaignId());
        Map<String, Object> existing = findExactNode(factSheetId, indexId);
        List<String> ids = new ArrayList<>();
        if (existing != null) {
            CampaignTurnMemoryIndex index = parseIndex(existing);
            if (index.campaignId() != payload.campaignId()) {
                throw new IllegalStateException("Kompile campaign-turn index scope mismatch");
            }
            ids.addAll(index.turnIds());
        }
        ids.remove(payload.turnId());
        ids.add(0, payload.turnId());
        int configuredTurns = Math.max(1, Math.min(properties.getMemoryMaxTurns(), 50));
        int configuredRetention = Math.max(1,
                Math.min(properties.getMemoryScanLimit(), CampaignTurnMemoryIndex.MAX_ENTRIES));
        int retention = Math.max(configuredTurns, configuredRetention);
        if (ids.size() > retention) {
            ids = new ArrayList<>(ids.subList(0, retention));
        }
        CampaignTurnMemoryIndex index = new CampaignTurnMemoryIndex(
                CampaignTurnMemoryIndex.CURRENT_SCHEMA_VERSION,
                payload.campaignId(),
                ids);

        // The current Kompile matrix graph backend uses deterministic node IDs and POST upsert.
        // Unlike the legacy controller's PATCH update, this remains compatible with the
        // SimpleClientHttpRequestFactory used by JVM and native distributions.
        Map<String, Object> body = nodeBody(
                factSheetId,
                indexId,
                serialize(index),
                Map.of(
                        "kind", INDEX_KIND,
                        "schemaVersion", index.schemaVersion(),
                        "campaignId", index.campaignId()));
        try {
            restTemplate.exchange(
                    baseUrl() + "/api/knowledge-graph/nodes",
                    HttpMethod.POST,
                    jsonEntity(body),
                    Map.class);
        } catch (RestClientException exception) {
            throw new IllegalStateException("Unable to publish Kompile turn index", exception);
        }
    }

    public List<String> recentTurnIds(long factSheetId, long campaignId, int limit) {
        requireAvailable();
        if (limit <= 0) {
            return List.of();
        }
        Map<String, Object> node = findExactNode(factSheetId, indexId(campaignId));
        if (node == null) {
            return List.of();
        }
        CampaignTurnMemoryIndex index = parseIndex(node);
        if (index.campaignId() != campaignId) {
            return List.of();
        }
        return index.turnIds().stream().limit(Math.min(limit, 200)).toList();
    }

    /** Load the exact campaign index and payload window under one aggregate deadline. */
    public List<CampaignTurnMemoryPayload> loadRecentPayloads(
            long factSheetId, long campaignId, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        long requestBudget = java.util.concurrent.TimeUnit.MILLISECONDS.toNanos(
                memoryRequestTimeout(properties));
        long deadline = System.nanoTime()
                + java.util.concurrent.TimeUnit.MILLISECONDS.toNanos(aggregateTimeout(properties));
        Map<String, Object> indexNode = findExactNode(factSheetId, indexId(campaignId));
        if (indexNode == null) {
            return List.of();
        }
        CampaignTurnMemoryIndex index = parseIndex(indexNode);
        if (index.campaignId() != campaignId) {
            return List.of();
        }

        List<CampaignTurnMemoryPayload> payloads = new ArrayList<>();
        for (String turnId : index.turnIds().stream().limit(Math.min(limit, 200)).toList()) {
            if (deadline - System.nanoTime() < requestBudget) {
                log.warn("Campaign-memory recall reached its aggregate deadline");
                break;
            }
            Map<String, Object> node = findExactNode(factSheetId, turnId);
            if (node == null) {
                continue;
            }
            CampaignTurnMemoryPayload payload = parsePayload(node);
            if (payload.campaignId() == campaignId && turnId.equals(payload.turnId())) {
                payloads.add(payload);
            }
        }
        return List.copyOf(payloads);
    }

    public List<CampaignTurnMemoryPayload> loadPayloads(
            long factSheetId, long campaignId, List<String> turnIds) {
        requireAvailable();
        if (turnIds == null || turnIds.isEmpty()) {
            return List.of();
        }
        long deadline = System.nanoTime()
                + java.util.concurrent.TimeUnit.MILLISECONDS.toNanos(aggregateTimeout(properties));
        List<CampaignTurnMemoryPayload> payloads = new ArrayList<>();
        for (String turnId : turnIds.stream().distinct().limit(200).toList()) {
            if (System.nanoTime() >= deadline) {
                log.warn("Campaign-memory payload fetch reached its aggregate deadline");
                break;
            }
            if (!CampaignTurnMemoryPayload.isCanonicalTurnId(turnId)) {
                continue;
            }
            Map<String, Object> node = findExactNode(factSheetId, turnId);
            if (node == null) {
                continue;
            }
            CampaignTurnMemoryPayload payload = parsePayload(node);
            if (payload.campaignId() == campaignId && turnId.equals(payload.turnId())) {
                payloads.add(payload);
            }
        }
        return List.copyOf(payloads);
    }

    /** Exact current-backend lookup only; never substitutes semantic search for identity. */
    private Map<String, Object> findExactNode(long factSheetId, String externalId) {
        String deterministicNodeId = "custom_" + externalId;
        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    nodeUrl(deterministicNodeId),
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<>() {});
            Map<String, Object> node = response.getBody();
            if (node == null) {
                throw new IllegalStateException("Kompile exact-node lookup returned an empty body");
            }
            if (!externalId.equals(stringValue(node.get("externalId")))) {
                throw new IllegalStateException("Kompile exact-node lookup returned a different external id");
            }
            if (!scopeMatches(node, factSheetId)) {
                throw new IllegalStateException("Kompile exact-node lookup crossed fact-sheet scope");
            }
            return node;
        } catch (HttpClientErrorException.NotFound ignored) {
            // Missing exact node is a normal cache miss.
        } catch (RestClientException exception) {
            throw new IllegalStateException(
                    "Unable to perform exact Kompile campaign-memory lookup", exception);
        }
        return null;
    }

    private CampaignTurnMemoryPayload parsePayload(Map<String, Object> node) {
        String description = boundedDescription(node);
        try {
            return objectMapper.readValue(description, CampaignTurnMemoryPayload.class);
        } catch (JsonProcessingException | IllegalArgumentException exception) {
            throw new IllegalStateException("Malformed Kompile campaign-turn payload", exception);
        }
    }

    private CampaignTurnMemoryIndex parseIndex(Map<String, Object> node) {
        String description = boundedDescription(node);
        try {
            return objectMapper.readValue(description, CampaignTurnMemoryIndex.class);
        } catch (JsonProcessingException | IllegalArgumentException exception) {
            throw new IllegalStateException("Malformed Kompile campaign-turn index", exception);
        }
    }

    private String boundedDescription(Map<String, Object> node) {
        String description = stringValue(node.get("description"));
        if (description == null || description.length() > 100_000) {
            throw new IllegalStateException("Kompile campaign-memory node has an invalid description");
        }
        return description;
    }

    private Map<String, Object> nodeBody(
            long factSheetId,
            String externalId,
            String description,
            Map<String, Object> metadata) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", "CUSTOM");
        body.put("externalId", externalId);
        body.put("title", externalId);
        body.put("description", description);
        body.put("metadata", metadata);
        body.put("factSheetId", factSheetId);
        return body;
    }

    private void requireAvailable() {
        if (!availability.isAvailable()) {
            throw new IllegalStateException("Kompile knowledge base is not available");
        }
    }

    private String serialize(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize campaign memory", exception);
        }
    }

    private HttpEntity<Map<String, Object>> jsonEntity(Map<String, Object> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }

    private String nodeUrl(String nodeId) {
        return UriComponentsBuilder.fromHttpUrl(baseUrl())
                .pathSegment("api", "knowledge-graph", "nodes", nodeId)
                .build()
                .encode()
                .toUriString();
    }

    private boolean scopeMatches(Map<String, Object> node, long factSheetId) {
        Object value = node.get("factSheetId");
        if (value instanceof Number number) {
            return number.longValue() == factSheetId;
        }
        if (value instanceof String text) {
            try {
                return Long.parseLong(text) == factSheetId;
            } catch (NumberFormatException ignored) {
                return false;
            }
        }
        return false;
    }

    private String indexId(long campaignId) {
        return "gm_memory_index_c" + campaignId;
    }

    private String baseUrl() {
        if (managedChat.isConfigured()) {
            return managedChat.getServerUrl();
        }
        return configs.findFirst()
                .map(KompileConfig::getServerUrl)
                .filter(url -> url != null && !url.isBlank())
                .orElse(properties.getServerUrl());
    }

    private static RestTemplate restTemplate(int connectTimeout, int readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        return new RestTemplate(factory);
    }

    private static int memoryRequestTimeout(KompileProperties properties) {
        return Math.max(250, Math.min(properties.getMemoryRequestTimeoutMs(), 30_000));
    }

    private static int memoryConnectTimeout(KompileProperties properties) {
        int request = memoryRequestTimeout(properties);
        return Math.max(0, Math.min(properties.getConnectTimeoutMs(), Math.max(100, request / 3)));
    }

    private static int memoryReadTimeout(KompileProperties properties) {
        return Math.max(100, memoryRequestTimeout(properties) - memoryConnectTimeout(properties));
    }

    private static int aggregateTimeout(KompileProperties properties) {
        int minimum = memoryRequestTimeout(properties) * 2;
        return Math.min(60_000, Math.max(minimum,
                Math.max(0, properties.getMemoryAggregateTimeoutMs())));
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Map<String, Object> unavailable(String reason) {
        return Map.of(
                "status", "UNAVAILABLE",
                "available", false,
                "error", reason == null ? "Kompile memory unavailable" : reason);
    }
}
