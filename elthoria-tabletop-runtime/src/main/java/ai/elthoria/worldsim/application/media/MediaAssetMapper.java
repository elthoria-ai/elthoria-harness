package ai.elthoria.worldsim.application.media;

import ai.elthoria.contracts.media.MediaAsset;
import ai.elthoria.models.ContentAsset;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Adapts the legacy content library entity to the provider-neutral media contract.
 *
 * <p>The mapper deliberately omits the base64 payload from catalog responses. Consumers
 * receive stable content and thumbnail URIs instead, so the same contract can later point
 * at object storage or a generated-media provider without changing Play or Studio.</p>
 */
@Component
public class MediaAssetMapper {

    public MediaAsset toMediaAsset(ContentAsset asset) {
        Objects.requireNonNull(asset, "asset");

        String id = asset.getId() == null ? "content-asset:unknown" : idFor(asset.getId());
        boolean hasContent = hasText(asset.getData());
        boolean hasThumbnail = hasText(asset.getThumbnail());

        return new MediaAsset(
                id,
                asset.getType() == null ? ContentAsset.AssetType.OTHER.name() : asset.getType().name(),
                asset.getName(),
                asset.getId() == null || !hasContent ? null : contentUri(id),
                asset.getId() == null || !hasThumbnail ? null : thumbnailUri(id),
                asset.getContentType(),
                asset.getWidth(),
                asset.getHeight(),
                "content-library",
                hasContent ? "READY" : "MISSING",
                tags(asset.getTags()),
                metadata(asset)
        );
    }

    public List<MediaAsset> toMediaAssets(List<ContentAsset> assets) {
        return assets == null ? List.of() : assets.stream().map(this::toMediaAsset).toList();
    }

    public static String idFor(Long id) {
        return "content-asset:" + id;
    }

    public static String contentUri(String mediaAssetId) {
        return "/api/media/assets/" + mediaAssetId + "/content";
    }

    public static String thumbnailUri(String mediaAssetId) {
        return "/api/media/assets/" + mediaAssetId + "/thumbnail";
    }

    private static List<String> tags(String rawTags) {
        if (!hasText(rawTags)) {
            return List.of();
        }
        return Arrays.stream(rawTags.split(","))
                .map(String::trim)
                .filter(MediaAssetMapper::hasText)
                .distinct()
                .collect(Collectors.toUnmodifiableList());
    }

    private static Map<String, String> metadata(ContentAsset asset) {
        Map<String, String> metadata = new LinkedHashMap<>();
        putIfPresent(metadata, "legacyId", asset.getId());
        putIfPresent(metadata, "fileName", asset.getFileName());
        putIfPresent(metadata, "description", asset.getDescription());
        putIfPresent(metadata, "fileSize", asset.getFileSize());
        putIfPresent(metadata, "createdDate", asset.getCreatedDate());
        putIfPresent(metadata, "modifiedDate", asset.getModifiedDate());
        return metadata;
    }

    private static void putIfPresent(Map<String, String> metadata, String key, Object value) {
        if (value != null && hasText(String.valueOf(value))) {
            metadata.put(key, String.valueOf(value));
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
