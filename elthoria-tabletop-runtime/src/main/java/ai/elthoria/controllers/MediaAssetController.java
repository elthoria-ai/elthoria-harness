package ai.elthoria.controllers;

import ai.elthoria.application.port.MediaCatalogPort;
import ai.elthoria.contracts.media.MediaAsset;
import ai.elthoria.contracts.media.MediaContent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Base64;
import java.util.List;

/**
 * Provider-neutral media catalog and delivery surface.
 *
 * <p>The existing {@code /api/content-assets} CRUD API is intentionally left
 * compatible for Studio. This endpoint is the reusable read/delivery surface for
 * Play, integrations, and future provider adapters.</p>
 */
@RestController
@RequestMapping("/api/media/assets")
@CrossOrigin(origins = "*")
public class MediaAssetController {

    @Autowired
    private MediaCatalogPort mediaAssetCatalogService;

    @GetMapping
    public ResponseEntity<List<MediaAsset>> list(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String sceneId,
            @RequestParam(required = false) String cueId) {
        return ResponseEntity.ok(mediaAssetCatalogService.list(type, query, sceneId, cueId));
    }

    @GetMapping("/{assetId}")
    public ResponseEntity<MediaAsset> get(@PathVariable String assetId) {
        return mediaAssetCatalogService.find(assetId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{assetId}/content")
    public ResponseEntity<byte[]> content(@PathVariable String assetId) {
        return mediaAssetCatalogService.findContent(assetId)
                .map(asset -> media(asset, asset.data()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{assetId}/thumbnail")
    public ResponseEntity<byte[]> thumbnail(@PathVariable String assetId) {
        return mediaAssetCatalogService.findContent(assetId)
                .map(asset -> media(asset, asset.thumbnail()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private ResponseEntity<byte[]> media(MediaContent asset, String encodedData) {
        if (encodedData == null || encodedData.trim().isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        try {
            byte[] bytes = decode(encodedData);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(contentType(asset.contentType()));
            headers.setContentLength(bytes.length);
            return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).build();
        }
    }

    private static byte[] decode(String encodedData) {
        String normalized = encodedData.trim();
        int comma = normalized.indexOf(',');
        if (normalized.startsWith("data:") && comma >= 0) {
            normalized = normalized.substring(comma + 1);
        }
        return Base64.getDecoder().decode(normalized);
    }

    private static MediaType contentType(String contentType) {
        if (contentType == null || contentType.trim().isEmpty()) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        try {
            return MediaType.parseMediaType(contentType);
        } catch (IllegalArgumentException ignored) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
