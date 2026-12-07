package ai.elthoria.controllers;

import ai.elthoria.models.TTRPGMapDirectGenerationRequest;
import ai.elthoria.models.TTRPGMapGenerationRequest;
import ai.elthoria.services.GridService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * REST controller for TTRPG map generation operations
 */
@RestController
@RequestMapping("/api/ttrpg-map")
public class TTRPGMapController {
    
    @Autowired
    private GridService gridService;
    
    /**
     * Generate a TTRPG map from an existing grid
     */
    @PostMapping("/generate-from-grid/{gridId}")
    public ResponseEntity<Map<String, Object>> generateFromGrid(
            @PathVariable String gridId,
            @RequestBody TTRPGMapGenerationRequest request) {
        
        try {
            String mapId = gridService.generateTTRPGMap(
                gridId,
                request.getTitle(),
                request.getAuthor(),
                request.getCampaign(),
                request.getParameters()
            );
            
            String mapContent = gridService.getTTRPGMap(mapId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("mapId", mapId);
            response.put("content", mapContent);
            
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * Generate a TTRPG map directly with parameters
     */
    @PostMapping("/generate")
    public ResponseEntity<Map<String, Object>> generateMap(@RequestBody TTRPGMapDirectGenerationRequest request) {
        try {
            String mapId = gridService.generateTTRPGMapDirect(
                request.getWidth(),
                request.getHeight(),
                request.getTitle(),
                request.getAuthor(),
                request.getCampaign(),
                request.getSeed(),
                request.getAlgorithm(),
                request.getParameters()
            );
            
            String mapContent = gridService.getTTRPGMap(mapId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("mapId", mapId);
            response.put("content", mapContent);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * Get a TTRPG map by ID
     */
    @GetMapping("/{mapId}")
    public ResponseEntity<Map<String, Object>> getMap(@PathVariable String mapId) {
        String mapContent = gridService.getTTRPGMap(mapId);
        
        if (mapContent == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "TTRPG map not found: " + mapId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }
        
        Map<String, Object> response = new HashMap<>();
        response.put("mapId", mapId);
        response.put("content", mapContent);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Validate a TTRPG map against the grammar
     */
    @GetMapping("/{mapId}/validate")
    public ResponseEntity<Map<String, Object>> validateMap(@PathVariable String mapId) {
        try {
            boolean isValid = gridService.validateTTRPGMap(mapId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("mapId", mapId);
            response.put("valid", isValid);
            
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * Delete a TTRPG map by ID
     */
    @DeleteMapping("/{mapId}")
    public ResponseEntity<Map<String, Object>> deleteMap(@PathVariable String mapId) {
        boolean deleted = gridService.deleteTTRPGMap(mapId);
        
        Map<String, Object> response = new HashMap<>();
        if (deleted) {
            response.put("success", true);
            response.put("message", "TTRPG map deleted: " + mapId);
            return ResponseEntity.ok(response);
        } else {
            response.put("error", "TTRPG map not found: " + mapId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }
    
    /**
     * Save a TTRPG map to a file
     */
    @PostMapping("/{mapId}/save")
    public ResponseEntity<Map<String, Object>> saveMap(
            @PathVariable String mapId,
            @RequestBody Map<String, String> request) {
        
        try {
            String filePath = request.get("filePath");
            if (filePath == null || filePath.isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "File path is required");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }
            
            gridService.saveTTRPGMapToFile(mapId, filePath);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "TTRPG map saved to: " + filePath);
            
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        } catch (IOException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Error saving file: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
}
