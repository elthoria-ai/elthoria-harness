package ai.elthoria.application.port;

import ai.elthoria.contracts.media.ContentAssetPayload;

import java.util.List;
import java.util.Optional;

/**
 * Compatibility application boundary for Studio's content-asset CRUD workflow.
 */
public interface ContentAssetPort {

    List<ContentAssetPayload> getAllAssets();

    List<ContentAssetPayload> getAssetsByType(String type);

    Optional<ContentAssetPayload> getAssetById(Long id);

    List<ContentAssetPayload> searchAssets(String type, String query);

    ContentAssetPayload createAsset(ContentAssetPayload asset);

    ContentAssetPayload updateAsset(Long id, ContentAssetPayload asset);

    void deleteAsset(Long id);

    long getAssetCountByType(String type);

    boolean assetNameExists(String name);
}
