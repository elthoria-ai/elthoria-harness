package ai.elthoria.application.adapter;

import ai.elthoria.application.port.ContentAssetPort;
import ai.elthoria.contracts.media.ContentAssetPayload;
import ai.elthoria.models.ContentAsset;
import ai.elthoria.services.ContentAssetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Compatibility adapter that maps the legacy content-asset entity into the
 * Studio payload while keeping persistence details out of the controller.
 */
@Service
@RequiredArgsConstructor
public class ContentAssetAdapter implements ContentAssetPort {

    private final ContentAssetService contentAssetService;

    @Override
    public List<ContentAssetPayload> getAllAssets() {
        return toPayloads(contentAssetService.getAllAssets());
    }

    @Override
    public List<ContentAssetPayload> getAssetsByType(String type) {
        return toPayloads(contentAssetService.getAssetsByType(parseType(type)));
    }

    @Override
    public Optional<ContentAssetPayload> getAssetById(Long id) {
        return contentAssetService.getAssetById(id).map(ContentAssetAdapter::toPayload);
    }

    @Override
    public List<ContentAssetPayload> searchAssets(String type, String query) {
        return toPayloads(contentAssetService.searchAssets(parseType(type), query));
    }

    @Override
    public ContentAssetPayload createAsset(ContentAssetPayload asset) {
        return toPayload(contentAssetService.createAsset(toEntity(asset)));
    }

    @Override
    public ContentAssetPayload updateAsset(Long id, ContentAssetPayload asset) {
        return toPayload(contentAssetService.updateAsset(id, toEntity(asset)));
    }

    @Override
    public void deleteAsset(Long id) {
        contentAssetService.deleteAsset(id);
    }

    @Override
    public long getAssetCountByType(String type) {
        return contentAssetService.getAssetCountByType(parseType(type));
    }

    @Override
    public boolean assetNameExists(String name) {
        return contentAssetService.assetNameExists(name);
    }

    private static List<ContentAssetPayload> toPayloads(List<ContentAsset> assets) {
        return assets == null ? List.of() : assets.stream().map(ContentAssetAdapter::toPayload).toList();
    }

    private static ContentAssetPayload toPayload(ContentAsset asset) {
        return new ContentAssetPayload(
                asset.getId(),
                asset.getName(),
                asset.getType() == null ? null : asset.getType().name(),
                asset.getFileName(),
                asset.getContentType(),
                asset.getData(),
                asset.getThumbnail(),
                asset.getWidth(),
                asset.getHeight(),
                asset.getFileSize(),
                asset.getCreatedDate(),
                asset.getModifiedDate(),
                asset.getDescription(),
                asset.getTags()
        );
    }

    private static ContentAsset toEntity(ContentAssetPayload payload) {
        ContentAsset asset = new ContentAsset();
        asset.setId(payload.id());
        asset.setName(payload.name());
        asset.setType(parseType(payload.type()));
        asset.setFileName(payload.fileName());
        asset.setContentType(payload.contentType());
        asset.setData(payload.data());
        asset.setThumbnail(payload.thumbnail());
        asset.setWidth(payload.width());
        asset.setHeight(payload.height());
        asset.setFileSize(payload.fileSize());
        asset.setCreatedDate(payload.createdDate());
        asset.setModifiedDate(payload.modifiedDate());
        asset.setDescription(payload.description());
        asset.setTags(payload.tags());
        return asset;
    }

    private static ContentAsset.AssetType parseType(String type) {
        if (type == null || type.trim().isEmpty()) {
            return null;
        }
        return ContentAsset.AssetType.valueOf(type.trim().toUpperCase(Locale.ROOT));
    }
}
