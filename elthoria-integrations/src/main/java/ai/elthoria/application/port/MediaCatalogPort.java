package ai.elthoria.application.port;

import ai.elthoria.contracts.media.MediaAsset;
import ai.elthoria.contracts.media.MediaContent;

import java.util.List;
import java.util.Optional;

/**
 * Provider-neutral media catalog port shared by Play, Studio, REST, and MCP.
 */
public interface MediaCatalogPort {

    List<MediaAsset> list(String type, String query, String sceneId, String cueId);

    Optional<MediaAsset> find(String mediaAssetId);

    Optional<MediaContent> findContent(String mediaAssetId);
}
