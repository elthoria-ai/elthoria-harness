package ai.elthoria.contracts.media;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Provider-neutral reference to a playable media asset.
 */
public record MediaAsset(
        String id,
        String kind,
        String name,
        String uri,
        String thumbnailUri,
        String contentType,
        Integer width,
        Integer height,
        String source,
        String status,
        List<String> tags,
        Map<String, String> metadata
) {
    public MediaAsset {
        tags = tags == null ? List.of() : List.copyOf(tags);
        metadata = metadata == null || metadata.isEmpty()
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(metadata));
    }
}
