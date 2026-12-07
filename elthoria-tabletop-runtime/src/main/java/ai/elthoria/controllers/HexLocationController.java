package ai.elthoria.controllers;

import ai.elthoria.models.HexMap;
import ai.elthoria.models.dto.HexLocationDTO;
import ai.elthoria.models.dto.HexMapDTO;
import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.services.HexCampaignMapService;
import ai.elthoria.services.HexLocationService;
import ai.elthoria.services.worldgen.HexWorldGeneratorService;
import ai.elthoria.services.worldgen.WorldGenerationConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/hex-locations")
@CrossOrigin(origins = "*")
public class HexLocationController {

    @Autowired
    private HexLocationService hexLocationService;

    @Autowired
    private HexWorldGeneratorService worldGeneratorService;

    @Autowired
    private HexCampaignMapService hexCampaignMapService;

    // ============================================================================
    // MAP OPERATIONS
    // ============================================================================

    @GetMapping("/map/{id}")
    public ResponseEntity<HexMap> getMap(@PathVariable long id) {
        return ResponseEntity.ok(hexLocationService.getMap(id));
    }

    @PostMapping("/map/update")
    public ResponseEntity<HexMapDTO> updateMap(@RequestBody HexMapDTO hexMapDTO) {
        return ResponseEntity.ok(hexLocationService.updateMap(hexMapDTO));
    }

    @PostMapping("/map")
    public ResponseEntity<HexMapDTO> createMap(@RequestBody HexMapDTO hexMapDTO) {
        return ResponseEntity.ok(hexLocationService.createMap(hexMapDTO));
    }

    /**
     * Generate a new map with world generation
     * 
     * POST /api/hex-locations/map/generate
     * Body: { "name": "My World", "description": "...", "config": {...} }
     * 
     * Returns: Generated HexMapDTO with all locations
     */
    @PostMapping("/map/generate")
    public ResponseEntity<Map<String, Object>> generateMap(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Extract map metadata
            String mapName = (String) request.getOrDefault("name", "Generated World");
            String mapDescription = (String) request.getOrDefault("description", "A procedurally generated world");
            
            // Extract config
            @SuppressWarnings("unchecked")
            Map<String, Object> configMap = (Map<String, Object>) request.get("config");
            
            // Build world generation config
            WorldGenerationConfig.WorldGenerationConfigBuilder configBuilder = WorldGenerationConfig.builder();
            configBuilder.worldTitle(mapName);
            
            if (configMap != null) {
                // Apply configuration from request
                if (configMap.containsKey("width")) {
                    configBuilder.width(((Number) configMap.get("width")).intValue());
                }
                if (configMap.containsKey("height")) {
                    configBuilder.height(((Number) configMap.get("height")).intValue());
                }
                if (configMap.containsKey("seed")) {
                    configBuilder.seed(((Number) configMap.get("seed")).longValue());
                }
                if (configMap.containsKey("theme")) {
                    String themeStr = (String) configMap.get("theme");
                    configBuilder.theme(WorldGenerationConfig.WorldTheme.valueOf(themeStr.toUpperCase().replace('-', '_')));
                }
                // Add more config parameters as needed
            }
            
            WorldGenerationConfig config = configBuilder.build();
            
            // Generate the world
            ParsedHexMapData worldData = worldGeneratorService.generateWorld(config);
            
            // Convert to HexMapDTO
            HexMapDTO hexMapDTO = new HexMapDTO();
            hexMapDTO.setName(mapName);
            hexMapDTO.setDescription(mapDescription);
            
            // Convert locations from worldData
            List<HexLocationDTO> locations = new ArrayList<>();
            for (Map.Entry<String, ParsedHexMapData.HexLocation> entry : worldData.getLocations().entrySet()) {
                ParsedHexMapData.HexLocation loc = entry.getValue();
                
                HexLocationDTO locDTO = new HexLocationDTO();
                locDTO.setHexId(loc.getId());
                locDTO.setName(loc.getName());
                locDTO.setDescription(loc.getDescription());
                
                // Parse coordinate
                if (loc.getCoordinate() != null) {
                    String[] coords = loc.getCoordinate().split(",");
                    if (coords.length >= 2) {
                        locDTO.setX(Integer.parseInt(coords[0].trim()));
                        locDTO.setY(Integer.parseInt(coords[1].trim()));
                    }
                }
                
                locations.add(locDTO);
            }
            hexMapDTO.setHexLocations(locations);
            
            // Save to database
            HexMapDTO savedMap = hexLocationService.createMap(hexMapDTO);
            
            // Build response
            response.put("success", true);
            response.put("map", savedMap);
            response.put("worldData", hexCampaignMapService.convertToMap(worldData));
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "Map generation error: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // ============================================================================
    // LOCATION OPERATIONS
    // ============================================================================

    @GetMapping
    public ResponseEntity<List<HexLocationDTO>> getAllHexLocations() {
        return ResponseEntity.ok(hexLocationService.getAllHexLocations());
    }

    @GetMapping("/coords/{x}/{y}")
    public ResponseEntity<HexLocationDTO> getHexLocationByCoords(
            @PathVariable int x,
            @PathVariable int y) {
        HexLocationDTO hexLocation = hexLocationService.getHexLocationByCoords(x, y);
        return hexLocation != null
                ? ResponseEntity.ok(hexLocation)
                : ResponseEntity.notFound().build();
    }

    @GetMapping("/{hexId}")
    public ResponseEntity<HexLocationDTO> getHexLocationById(@PathVariable String hexId) {
        HexLocationDTO hexLocation = hexLocationService.getHexLocationByHexId(hexId);
        return hexLocation != null
                ? ResponseEntity.ok(hexLocation)
                : ResponseEntity.notFound().build();
    }

    @PostMapping
    public ResponseEntity<HexLocationDTO> createHexLocation(@RequestBody HexLocationDTO hexLocationDTO) {
        return ResponseEntity.ok(hexLocationService.createHexLocation(hexLocationDTO));
    }

    @PutMapping("/{hexId}")
    public ResponseEntity<HexLocationDTO> updateHexLocation(
            @PathVariable String hexId,
            @RequestBody HexLocationDTO hexLocationDTO) {
        return ResponseEntity.ok(hexLocationService.updateHexLocation(hexId, hexLocationDTO));
    }

    @DeleteMapping("/{hexId}")
    public ResponseEntity<Void> deleteHexLocation(@PathVariable String hexId) {
        hexLocationService.deleteHexLocation(hexId);
        return ResponseEntity.ok().build();
    }

    // ============================================================================
    // BULK OPERATIONS
    // ============================================================================

    /**
     * Create multiple locations at once
     * 
     * POST /api/hex-locations/bulk
     * Body: [{ "hexId": "...", "name": "...", ... }, ...]
     * 
     * Returns: List of created locations
     */
    @PostMapping("/bulk")
    public ResponseEntity<Map<String, Object>> createBulkLocations(@RequestBody List<HexLocationDTO> locations) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            List<HexLocationDTO> created = new ArrayList<>();
            List<String> errors = new ArrayList<>();
            
            for (int i = 0; i < locations.size(); i++) {
                try {
                    HexLocationDTO loc = locations.get(i);
                    HexLocationDTO createdLoc = hexLocationService.createHexLocation(loc);
                    created.add(createdLoc);
                } catch (Exception e) {
                    errors.add("Location " + i + ": " + e.getMessage());
                }
            }
            
            response.put("success", true);
            response.put("created", created);
            response.put("createdCount", created.size());
            response.put("errors", errors);
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "Bulk create error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Search locations by name
     * 
     * GET /api/hex-locations/search?name=...
     * 
     * Returns: List of matching locations
     */
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchLocations(@RequestParam String name) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            List<HexLocationDTO> allLocations = hexLocationService.getAllHexLocations();
            List<HexLocationDTO> matches = allLocations.stream()
                .filter(loc -> loc.getName() != null && 
                              loc.getName().toLowerCase().contains(name.toLowerCase()))
                .collect(Collectors.toList());
            
            response.put("success", true);
            response.put("results", matches);
            response.put("count", matches.size());
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "Search error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get locations within a bounding box
     * 
     * GET /api/hex-locations/region?minX=0&minY=0&maxX=10&maxY=10
     * 
     * Returns: List of locations in the region
     */
    @GetMapping("/region")
    public ResponseEntity<Map<String, Object>> getLocationsInRegion(
            @RequestParam int minX,
            @RequestParam int minY,
            @RequestParam int maxX,
            @RequestParam int maxY) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            List<HexLocationDTO> allLocations = hexLocationService.getAllHexLocations();
            List<HexLocationDTO> inRegion = allLocations.stream()
                .filter(loc -> loc.getX() >= minX && loc.getX() <= maxX &&
                              loc.getY() >= minY && loc.getY() <= maxY)
                .collect(Collectors.toList());
            
            response.put("success", true);
            response.put("results", inRegion);
            response.put("count", inRegion.size());
            response.put("bounds", Map.of(
                "minX", minX, "minY", minY,
                "maxX", maxX, "maxY", maxY
            ));
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "Region query error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get statistics about all locations
     * 
     * GET /api/hex-locations/stats
     * 
     * Returns: { "total": 50, "byType": {...}, ... }
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getLocationStats() {
        Map<String, Object> response = new HashMap<>();
        
        try {
            List<HexLocationDTO> allLocations = hexLocationService.getAllHexLocations();
            
            response.put("total", allLocations.size());
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("error", "Stats error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}
