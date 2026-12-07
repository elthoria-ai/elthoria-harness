package ai.elthoria.services;

import ai.elthoria.repositories.ContentAssetRepository;
import ai.elthoria.models.ContentAsset;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ContentAssetService {

    @Autowired
    private ContentAssetRepository contentAssetRepository;

    /**
     * Get all assets
     */
    public List<ContentAsset> getAllAssets() {
        return contentAssetRepository.findAllOrderByModifiedDateDesc();
    }

    /**
     * Get assets by type
     */
    public List<ContentAsset> getAssetsByType(ContentAsset.AssetType type) {
        return contentAssetRepository.findByTypeOrderByModifiedDateDesc(type);
    }

    /**
     * Get asset by ID
     */
    public Optional<ContentAsset> getAssetById(Long id) {
        return contentAssetRepository.findById(id);
    }

    /**
     * Search assets by type and search term (name or tags)
     */
    public List<ContentAsset> searchAssets(ContentAsset.AssetType type, String searchTerm) {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return getAssetsByType(type);
        }
        return contentAssetRepository.searchByTypeAndTerm(type, searchTerm.trim());
    }

    /**
     * Create a new asset
     */
    public ContentAsset createAsset(ContentAsset asset) {
        asset.setCreatedDate(LocalDateTime.now());
        asset.setModifiedDate(LocalDateTime.now());
        return contentAssetRepository.save(asset);
    }

    /**
     * Update an existing asset
     */
    public ContentAsset updateAsset(Long id, ContentAsset updatedAsset) {
        Optional<ContentAsset> existingAsset = contentAssetRepository.findById(id);
        if (existingAsset.isPresent()) {
            ContentAsset asset = existingAsset.get();
            asset.setName(updatedAsset.getName());
            asset.setDescription(updatedAsset.getDescription());
            asset.setTags(updatedAsset.getTags());

            // Update data if provided
            if (updatedAsset.getData() != null) {
                asset.setData(updatedAsset.getData());
                asset.setFileName(updatedAsset.getFileName());
                asset.setContentType(updatedAsset.getContentType());
                asset.setWidth(updatedAsset.getWidth());
                asset.setHeight(updatedAsset.getHeight());
                asset.setFileSize(updatedAsset.getFileSize());
            }

            // Update thumbnail if provided
            if (updatedAsset.getThumbnail() != null) {
                asset.setThumbnail(updatedAsset.getThumbnail());
            }

            asset.setModifiedDate(LocalDateTime.now());
            return contentAssetRepository.save(asset);
        }
        throw new RuntimeException("Asset not found with id: " + id);
    }

    /**
     * Delete an asset
     */
    public void deleteAsset(Long id) {
        contentAssetRepository.deleteById(id);
    }

    /**
     * Check if asset name exists
     */
    public boolean assetNameExists(String name) {
        List<ContentAsset> assets = contentAssetRepository.findByNameContainingIgnoreCase(name);
        return !assets.isEmpty();
    }

    /**
     * Get total count of assets by type
     */
    public long getAssetCountByType(ContentAsset.AssetType type) {
        return contentAssetRepository.findByType(type).size();
    }
}
