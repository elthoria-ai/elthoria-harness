package ai.elthoria.contracts.media;

import java.util.List;

/**
 * Result returned by a media adapter. A provider failure is represented in the
 * result so the player can fall back to a placeholder without failing the scene.
 */
public record MediaGenerationResult(
        String providerId,
        boolean completed,
        List<MediaAsset> assets,
        String error
) {
    public MediaGenerationResult {
        assets = assets == null ? List.of() : List.copyOf(assets);
    }

    public static MediaGenerationResult failure(String providerId, String error) {
        return new MediaGenerationResult(providerId, false, List.of(), error);
    }
}
