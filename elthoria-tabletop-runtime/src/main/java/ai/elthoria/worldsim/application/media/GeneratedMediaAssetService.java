package ai.elthoria.worldsim.application.media;

import ai.elthoria.contracts.media.MediaAsset;
import ai.elthoria.contracts.media.MediaGenerationRequest;
import ai.elthoria.contracts.media.MediaGenerationResult;
import ai.elthoria.integration.spi.GeneratedMediaAssetSink;
import ai.elthoria.repositories.GeneratedMediaAssetRepository;
import ai.elthoria.worldsim.entity.GeneratedMediaAsset;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Persists provider output as reusable catalog references.
 *
 * <p>Provider binaries stay at their returned URI; this service owns the durable
 * scene/cue association and metadata needed by Play, Studio, REST, and MCP.</p>
 */
@Service
public class GeneratedMediaAssetService implements GeneratedMediaAssetSink {

    @Autowired
    private GeneratedMediaAssetRepository repository;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    @Transactional
    public void persist(MediaGenerationRequest request, MediaGenerationResult result) {
        if (request == null || result == null || !result.completed() || result.assets().isEmpty()) {
            return;
        }

        for (MediaAsset asset : result.assets()) {
            if (asset == null || !hasText(asset.id())) {
                continue;
            }

            GeneratedMediaAsset entity = repository.findByAssetId(asset.id())
                    .orElseGet(GeneratedMediaAsset::new);
            entity.setAssetId(asset.id());
            entity.setSceneId(request.sceneId());
            entity.setCueId(request.cueId());
            entity.setProviderId(result.providerId());
            entity.setKind(hasText(asset.kind()) ? asset.kind() : request.kind());
            entity.setName(hasText(asset.name()) ? asset.name() : request.cueId());
            entity.setUri(asset.uri());
            entity.setThumbnailUri(asset.thumbnailUri());
            entity.setContentType(asset.contentType());
            entity.setWidth(asset.width());
            entity.setHeight(asset.height());
            entity.setSource(hasText(asset.source()) ? asset.source() : result.providerId());
            entity.setStatus(hasText(asset.status()) ? asset.status() : "READY");
            entity.setTags(String.join(",", asset.tags()));
            entity.setMetadataJson(writeMetadata(asset.metadata()));
            repository.save(entity);
        }
    }

    @Transactional(readOnly = true)
    public List<MediaAsset> list(String query) {
        return list(null, null, query);
    }

    /**
     * Lists generated assets using structured scene/cue selectors in addition to
     * the legacy free-text query. The selectors make catalog reads deterministic
     * for Play, Studio, and external integration clients.
     */
    @Transactional(readOnly = true)
    public List<MediaAsset> list(String sceneId, String cueId, String query) {
        String normalizedSceneId = hasText(sceneId) ? sceneId.trim() : null;
        String normalizedCueId = hasText(cueId) ? cueId.trim() : null;
        String normalizedQuery = hasText(query) ? query.trim().toLowerCase(Locale.ROOT) : null;
        List<GeneratedMediaAsset> storedAssets = normalizedSceneId == null
                ? repository.findAllByOrderByUpdatedAtDesc()
                : repository.findBySceneIdOrderByUpdatedAtDesc(normalizedSceneId);
        return storedAssets.stream()
                .filter(asset -> normalizedCueId == null || normalizedCueId.equals(asset.getCueId()))
                .filter(asset -> normalizedQuery == null || matches(asset, normalizedQuery))
                .map(this::toMediaAsset)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<MediaAsset> find(String assetId) {
        return repository.findByAssetId(assetId).map(this::toMediaAsset);
    }

    @Transactional(readOnly = true)
    public Map<String, String> assetRefsForScene(String sceneId) {
        if (!hasText(sceneId)) {
            return Map.of();
        }
        Map<String, String> assetRefs = new LinkedHashMap<>();
        repository.findBySceneIdOrderByUpdatedAtDesc(sceneId).stream()
                .filter(asset -> hasText(asset.getCueId()) && hasText(asset.getAssetId()))
                .forEach(asset -> assetRefs.putIfAbsent(asset.getCueId(), asset.getAssetId()));
        return assetRefs;
    }

    private MediaAsset toMediaAsset(GeneratedMediaAsset asset) {
        return new MediaAsset(
                asset.getAssetId(),
                asset.getKind(),
                asset.getName(),
                asset.getUri(),
                asset.getThumbnailUri(),
                asset.getContentType(),
                asset.getWidth(),
                asset.getHeight(),
                asset.getSource(),
                asset.getStatus(),
                splitTags(asset.getTags()),
                metadata(asset)
        );
    }

    private Map<String, String> metadata(GeneratedMediaAsset asset) {
        Map<String, String> metadata = new LinkedHashMap<>(readMetadata(asset.getMetadataJson()));
        if (hasText(asset.getSceneId())) {
            metadata.put("sceneId", asset.getSceneId());
        }
        if (hasText(asset.getCueId())) {
            metadata.put("cueId", asset.getCueId());
        }
        return metadata;
    }

    private String writeMetadata(Map<String, String> metadata) {
        try {
            return objectMapper.writeValueAsString(metadata == null ? Map.of() : metadata);
        } catch (JsonProcessingException ignored) {
            return "{}";
        }
    }

    private Map<String, String> readMetadata(String metadataJson) {
        if (!hasText(metadataJson)) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(metadataJson, new TypeReference<LinkedHashMap<String, String>>() {});
        } catch (Exception ignored) {
            return Map.of();
        }
    }

    private static boolean matches(GeneratedMediaAsset asset, String query) {
        return contains(asset.getAssetId(), query)
                || contains(asset.getSceneId(), query)
                || contains(asset.getCueId(), query)
                || contains(asset.getName(), query)
                || contains(asset.getKind(), query)
                || contains(asset.getTags(), query)
                || contains(asset.getMetadataJson(), query);
    }

    private static List<String> splitTags(String tags) {
        if (!hasText(tags)) {
            return List.of();
        }
        return Arrays.stream(tags.split(","))
                .map(String::trim)
                .filter(GeneratedMediaAssetService::hasText)
                .distinct()
                .toList();
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
