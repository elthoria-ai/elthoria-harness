package ai.elthoria.controllers;

import ai.elthoria.application.port.ContentAssetPort;
import ai.elthoria.contracts.media.ContentAssetPayload;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/content-assets")
@CrossOrigin(origins = "*")
public class ContentAssetController {

    @Autowired
    private ContentAssetPort contentAssetService;

    /**
     * Get all assets
     */
    @GetMapping
    public ResponseEntity<List<ContentAssetPayload>> getAllAssets() {
        List<ContentAssetPayload> assets = contentAssetService.getAllAssets();
        return ResponseEntity.ok(assets);
    }

    /**
     * Get assets by type
     */
    @GetMapping("/type/{type}")
    public ResponseEntity<List<ContentAssetPayload>> getAssetsByType(@PathVariable String type) {
        List<ContentAssetPayload> assets = contentAssetService.getAssetsByType(type);
        return ResponseEntity.ok(assets);
    }

    /**
     * Get asset by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<ContentAssetPayload> getAssetById(@PathVariable Long id) {
        Optional<ContentAssetPayload> asset = contentAssetService.getAssetById(id);
        return asset.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Search assets
     */
    @GetMapping("/search")
    public ResponseEntity<List<ContentAssetPayload>> searchAssets(
            @RequestParam String type,
            @RequestParam(required = false) String query) {
        List<ContentAssetPayload> assets = contentAssetService.searchAssets(type, query);
        return ResponseEntity.ok(assets);
    }

    /**
     * Create new asset
     */
    @PostMapping
    public ResponseEntity<ContentAssetPayload> createAsset(@RequestBody ContentAssetPayload asset) {
        try {
            ContentAssetPayload createdAsset = contentAssetService.createAsset(asset);
            return ResponseEntity.status(HttpStatus.CREATED).body(createdAsset);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Update existing asset
     */
    @PutMapping("/{id}")
    public ResponseEntity<ContentAssetPayload> updateAsset(
            @PathVariable Long id, @RequestBody ContentAssetPayload asset) {
        try {
            ContentAssetPayload updatedAsset = contentAssetService.updateAsset(id, asset);
            return ResponseEntity.ok(updatedAsset);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Delete asset
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAsset(@PathVariable Long id) {
        try {
            contentAssetService.deleteAsset(id);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Get asset count by type
     */
    @GetMapping("/count/{type}")
    public ResponseEntity<Long> getAssetCountByType(@PathVariable String type) {
        long count = contentAssetService.getAssetCountByType(type);
        return ResponseEntity.ok(count);
    }

    /**
     * Check if asset name exists
     */
    @GetMapping("/exists")
    public ResponseEntity<Boolean> assetNameExists(@RequestParam String name) {
        boolean exists = contentAssetService.assetNameExists(name);
        return ResponseEntity.ok(exists);
    }
}
