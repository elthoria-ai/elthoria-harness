package ai.elthoria.controllers;

import ai.elthoria.models.dto.SavedMapDTO;
import ai.elthoria.models.dto.SaveAsRequest;
import ai.elthoria.services.SavedMapService;
import ai.elthoria.models.BiomeType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * REST controller for SavedMap operations
 */
@RestController
@RequestMapping("/api/saved-maps")
@CrossOrigin(origins = "*")
public class SavedMapController {

    @Autowired
    private SavedMapService savedMapService;

    /**
     * Get all saved maps with pagination
     */
    @GetMapping
    public ResponseEntity<Page<SavedMapDTO>> getAllMaps(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        
        String[] sortParams = sort.split(",");
        Sort.Direction direction = sortParams.length > 1 && sortParams[1].equalsIgnoreCase("asc") 
            ? Sort.Direction.ASC : Sort.Direction.DESC;
        
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortParams[0]));
        Page<SavedMapDTO> maps = savedMapService.getAllMaps(pageable);
        
        return ResponseEntity.ok(maps);
    }

    /**
     * Get a specific saved map by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<SavedMapDTO> getMapById(@PathVariable String id) {
        Optional<SavedMapDTO> map = savedMapService.getMapById(id);
        return map.map(ResponseEntity::ok)
                  .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Create a new saved map
     */
    @PostMapping
    public ResponseEntity<SavedMapDTO> createMap(@RequestBody SavedMapDTO mapDTO) {
        try {
            SavedMapDTO savedMap = savedMapService.saveMap(mapDTO);
            return ResponseEntity.status(HttpStatus.CREATED).body(savedMap);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    /**
     * Update an existing map
     */
    @PutMapping("/{id}")
    public ResponseEntity<SavedMapDTO> updateMap(
            @PathVariable String id,
            @RequestBody SavedMapDTO mapDTO) {
        try {
            SavedMapDTO updatedMap = savedMapService.updateMap(id, mapDTO);
            return ResponseEntity.ok(updatedMap);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    /**
     * Delete a saved map
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMap(@PathVariable String id) {
        try {
            savedMapService.deleteMap(id);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Search maps by title
     */
    @GetMapping("/search/title")
    public ResponseEntity<Page<SavedMapDTO>> searchByTitle(
            @RequestParam String title,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size);
        Page<SavedMapDTO> maps = savedMapService.findMapsByTitle(title, pageable);
        
        return ResponseEntity.ok(maps);
    }

    /**
     * Search maps by author
     */
    @GetMapping("/search/author")
    public ResponseEntity<Page<SavedMapDTO>> searchByAuthor(
            @RequestParam String author,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size);
        Page<SavedMapDTO> maps = savedMapService.findMapsByAuthor(author, pageable);
        
        return ResponseEntity.ok(maps);
    }

    /**
     * Search maps by campaign
     */
    @GetMapping("/search/campaign")
    public ResponseEntity<Page<SavedMapDTO>> searchByCampaign(
            @RequestParam String campaign,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size);
        Page<SavedMapDTO> maps = savedMapService.findMapsByCampaign(campaign, pageable);
        
        return ResponseEntity.ok(maps);
    }

    /**
     * Search maps by biome type
     */
    @GetMapping("/search/biome")
    public ResponseEntity<Page<SavedMapDTO>> searchByBiome(
            @RequestParam String biome,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        try {
            BiomeType biomeType = BiomeType.valueOf(biome.toUpperCase());
            Pageable pageable = PageRequest.of(page, size);
            Page<SavedMapDTO> maps = savedMapService.findMapsByBiomeType(biomeType, pageable);
            
            return ResponseEntity.ok(maps);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Search maps by grid type
     */
    @GetMapping("/search/grid-type")
    public ResponseEntity<List<SavedMapDTO>> searchByGridType(@RequestParam String gridType) {
        List<SavedMapDTO> maps = savedMapService.findMapsByGridType(gridType);
        return ResponseEntity.ok(maps);
    }

    /**
     * Search maps by dimensions
     */
    @GetMapping("/search/dimensions")
    public ResponseEntity<Page<SavedMapDTO>> searchByDimensions(
            @RequestParam int width,
            @RequestParam int height,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size);
        Page<SavedMapDTO> maps = savedMapService.findMapsByDimensions(width, height, pageable);
        
        return ResponseEntity.ok(maps);
    }

    /**
     * Search maps by tag
     */
    @GetMapping("/search/tag")
    public ResponseEntity<Page<SavedMapDTO>> searchByTag(
            @RequestParam String tag,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size);
        Page<SavedMapDTO> maps = savedMapService.findMapsByTag(tag, pageable);
        
        return ResponseEntity.ok(maps);
    }

    /**
     * Advanced search with multiple filters
     */
    @GetMapping("/search/advanced")
    public ResponseEntity<Page<SavedMapDTO>> advancedSearch(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) String campaign,
            @RequestParam(required = false) String biome,
            @RequestParam(required = false) Integer minWidth,
            @RequestParam(required = false) Integer maxWidth,
            @RequestParam(required = false) Integer minHeight,
            @RequestParam(required = false) Integer maxHeight,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        
        String[] sortParams = sort.split(",");
        Sort.Direction direction = sortParams.length > 1 && sortParams[1].equalsIgnoreCase("asc") 
            ? Sort.Direction.ASC : Sort.Direction.DESC;
        
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortParams[0]));
        
        BiomeType biomeType = null;
        if (biome != null && !biome.isEmpty()) {
            try {
                biomeType = BiomeType.valueOf(biome.toUpperCase());
            } catch (IllegalArgumentException e) {
                // Invalid biome type, ignore it
            }
        }
        
        Page<SavedMapDTO> results = savedMapService.searchMaps(
            title, author, campaign, biomeType,
            minWidth, maxWidth, minHeight, maxHeight,
            pageable
        );
        
        return ResponseEntity.ok(results);
    }

    /**
     * Save a copy of an existing map with new metadata
     */
    @PostMapping("/{id}/save-as")
    public ResponseEntity<SavedMapDTO> saveAs(
            @PathVariable String id,
            @RequestBody SaveAsRequest request) {
        
        Optional<SavedMapDTO> existingMap = savedMapService.getMapById(id);
        if (!existingMap.isPresent()) {
            return ResponseEntity.notFound().build();
        }
        
        // Create a copy with new metadata
        SavedMapDTO newMap = existingMap.get();
        newMap.setId(null); // Force new ID
        newMap.setTitle(request.getTitle());
        newMap.setAuthor(request.getAuthor());
        newMap.setCampaign(request.getCampaign());
        newMap.setDescription(request.getDescription());
        newMap.setTags(request.getTags());
        
        try {
            SavedMapDTO savedMap = savedMapService.saveMap(newMap);
            return ResponseEntity.status(HttpStatus.CREATED).body(savedMap);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    /**
     * Get map statistics
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        
        // Get total count
        List<SavedMapDTO> allMaps = savedMapService.getAllMaps();
        stats.put("totalMaps", allMaps.size());
        
        // Count by grid type
        Map<String, Long> gridTypeCounts = new HashMap<>();
        for (SavedMapDTO map : allMaps) {
            String gridType = map.getGridType() != null ? map.getGridType() : "unknown";
            gridTypeCounts.put(gridType, gridTypeCounts.getOrDefault(gridType, 0L) + 1);
        }
        stats.put("byGridType", gridTypeCounts);
        
        // Count by biome
        Map<String, Long> biomeCounts = new HashMap<>();
        for (SavedMapDTO map : allMaps) {
            String biome = map.getBiomeType() != null ? map.getBiomeType() : "unknown";
            biomeCounts.put(biome, biomeCounts.getOrDefault(biome, 0L) + 1);
        }
        stats.put("byBiome", biomeCounts);
        
        return ResponseEntity.ok(stats);
    }

    /**
     * Check if a map exists
     */
    @GetMapping("/{id}/exists")
    public ResponseEntity<Map<String, Boolean>> checkExists(@PathVariable String id) {
        Map<String, Boolean> response = new HashMap<>();
        response.put("exists", savedMapService.mapExists(id));
        return ResponseEntity.ok(response);
    }
}
