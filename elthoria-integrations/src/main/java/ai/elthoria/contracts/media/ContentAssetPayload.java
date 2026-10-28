package ai.elthoria.contracts.media;

import java.time.LocalDateTime;

/**
 * Versioned compatibility payload for Studio's legacy content-asset library.
 *
 * <p>Reusable Play and integration consumers should prefer {@link MediaAsset} and
 * {@link MediaContent}; this payload preserves the existing CRUD wire shape while
 * keeping the persistence entity behind an application adapter.</p>
 */
public record ContentAssetPayload(
        Long id,
        String name,
        String type,
        String fileName,
        String contentType,
        String data,
        String thumbnail,
        Integer width,
        Integer height,
        Long fileSize,
        LocalDateTime createdDate,
        LocalDateTime modifiedDate,
        String description,
        String tags
) {
    public static final String SCHEMA_VERSION = "elthoria.content-asset-payload.v1";
}
