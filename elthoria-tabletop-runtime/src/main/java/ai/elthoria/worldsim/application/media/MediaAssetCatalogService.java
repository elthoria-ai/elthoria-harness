package ai.elthoria.worldsim.application.media;

import ai.elthoria.application.port.MediaCatalogPort;
import ai.elthoria.contracts.media.MediaAsset;
import ai.elthoria.contracts.media.MediaContent;
import ai.elthoria.models.ContentAsset;
import ai.elthoria.services.ContentAssetService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Application-facing catalog for reusable media.
 *
 * <p>This is an adapter around the existing content asset persistence. The legacy
 * CRUD service remains intact while new clients consume the stable media contract.</p>
 */
@Service
@Transactional(readOnly = true)
public class MediaAssetCatalogService implements MediaCatalogPort {

    @Autowired
    private ContentAssetService contentAssetService;

    @Autowired
    private MediaAssetMapper mediaAssetMapper;

    @Autowired
    private GeneratedMediaAssetService generatedMediaAssetService;

    public List<MediaAsset> list(ContentAsset.AssetType type, String query) {
        return listLegacy(type, query, null, null);
    }

    @Override
    public List<MediaAsset> list(String type, String query, String sceneId, String cueId) {
        return listLegacy(parseType(type), query, sceneId, cueId);
    }

    /**
     * Lists catalog assets with optional scene/cue selectors. Structured selectors
     * target generated assets only because legacy content assets have no scene
     * association; this keeps integration reads exact rather than guess-based.
     */
    private List<MediaAsset> listLegacy(ContentAsset.AssetType type, String query, String sceneId, String cueId) {
        if (hasText(sceneId) || hasText(cueId)) {
            if (type != null || generatedMediaAssetService == null) {
                return List.of();
            }
            return generatedMediaAssetService.list(sceneId, cueId, query);
        }

        List<ContentAsset> assets;
        if (type != null) {
            assets = contentAssetService.searchAssets(type, query);
        } else if (hasText(query)) {
            String normalizedQuery = query.trim().toLowerCase(Locale.ROOT);
            assets = contentAssetService.getAllAssets().stream()
                    .filter(asset -> matches(asset, normalizedQuery))
                    .toList();
        } else {
            assets = contentAssetService.getAllAssets();
        }
        List<MediaAsset> catalog = new ArrayList<>();
        if (type == null && generatedMediaAssetService != null) {
            catalog.addAll(generatedMediaAssetService.list(query));
        }
        catalog.addAll(mediaAssetMapper.toMediaAssets(assets));
        return catalog;
    }

    @Override
    public Optional<MediaAsset> find(String mediaAssetId) {
        Optional<MediaAsset> legacyAsset = findContentAsset(mediaAssetId).map(mediaAssetMapper::toMediaAsset);
        if (legacyAsset.isPresent() || generatedMediaAssetService == null) {
            return legacyAsset;
        }
        return generatedMediaAssetService.find(mediaAssetId);
    }

    @Override
    public Optional<MediaContent> findContent(String mediaAssetId) {
        return findContentAsset(mediaAssetId)
                .map(asset -> new MediaContent(asset.getContentType(), asset.getData(), asset.getThumbnail()));
    }

    /** Legacy persistence lookup retained for Studio compatibility adapters. */
    public Optional<ContentAsset> findContentAsset(String mediaAssetId) {
        return legacyId(mediaAssetId).flatMap(contentAssetService::getAssetById);
    }

    private static Optional<Long> legacyId(String mediaAssetId) {
        if (!hasText(mediaAssetId) || !mediaAssetId.startsWith("content-asset:")) {
            return Optional.empty();
        }
        try {
            return Optional.of(Long.parseLong(mediaAssetId.substring("content-asset:".length())));
        } catch (NumberFormatException ignored) {
            return Optional.empty();
        }
    }

    private static boolean matches(ContentAsset asset, String query) {
        return contains(asset.getName(), query) || contains(asset.getTags(), query)
                || contains(asset.getDescription(), query);
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static ContentAsset.AssetType parseType(String value) {
        if (!hasText(value)) {
            return null;
        }
        try {
            return ContentAsset.AssetType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Unknown media asset type: " + value, exception);
        }
    }
}
