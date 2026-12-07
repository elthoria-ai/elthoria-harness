package ai.elthoria.controllers;

import ai.elthoria.models.dto.SavedGridDTO;
import ai.elthoria.services.SavedGridService;
import ai.elthoria.services.board.TacticalBoardException;
import ai.elthoria.services.board.TacticalBoardService;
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

/**
 * REST controller for saved grid operations
 */
@RestController
@RequestMapping("/api/saved-grids")
@CrossOrigin(origins = {"${elthoria.tactical-board.localhost-origin:http://localhost:8090}",
        "${elthoria.tactical-board.loopback-origin:http://127.0.0.1:8090}"}, maxAge = 600)
public class SavedGridController {
    
    @Autowired
    private SavedGridService savedGridService;
    
    /**
     * Save a grid from memory to database
     */
    @PostMapping("/save/{gridId}")
    public ResponseEntity<?> saveGrid(
            @PathVariable String gridId,
            @RequestBody Map<String, Object> request) {
        try {
            String name = (String) request.get("name");
            String description = (String) request.get("description");
            String campaign = (String) request.get("campaign");
            String tags = (String) request.get("tags");
            Map<String, Object> discoveryState = (Map<String, Object>) request.get("discoveryState");
            
            SavedGridDTO savedGrid = savedGridService.saveGrid(gridId, name, description, campaign, tags, discoveryState, expectedRevision(request));
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("savedGrid", savedGrid);
            response.put("message", "Grid saved successfully");
            
            return ResponseEntity.ok(response);
        } catch (TacticalBoardException e) {
            return boardFailure(e);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Failed to save grid: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * Update an existing saved grid
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateGrid(
            @PathVariable Long id,
            @RequestBody Map<String, Object> request) {
        try {
            String name = (String) request.get("name");
            String description = (String) request.get("description");
            String campaign = (String) request.get("campaign");
            String tags = (String) request.get("tags");
            Map<String, Object> discoveryState = (Map<String, Object>) request.get("discoveryState");
            
            SavedGridDTO updatedGrid = savedGridService.updateGrid(id, name, description, campaign, tags, discoveryState, expectedRevision(request));
            
            return ResponseEntity.ok(updatedGrid);
        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.notFound().build();
        } catch (TacticalBoardException e) {
            return boardFailure(e);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Failed to update grid: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }
    
    /**
     * Load a saved grid into memory
     */
    @PostMapping("/{id}/load")
    public ResponseEntity<?> loadGrid(@PathVariable Long id) {
        try {
            Map<String, Object> loadResult = savedGridService.loadGrid(id);

            Map<String, Object> response = new HashMap<>();
            response.put("gridId", loadResult.get("gridId"));
            response.put("savedGridId", loadResult.get("savedGridId"));
            response.put("boardRevision", loadResult.get("boardRevision"));
            response.put("discoveryState", loadResult.get("discoveryState"));
            response.put("name", loadResult.get("name"));
            response.put("gridType", loadResult.get("gridType"));
            response.put("width", loadResult.get("width"));
            response.put("height", loadResult.get("height"));
            response.put("message", "Grid loaded successfully");

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.notFound().build();
        } catch (TacticalBoardException e) {
            return boardFailure(e);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Failed to load grid: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    /**
     * Get all saved grids with pagination
     */
    @GetMapping
    public ResponseEntity<Page<SavedGridDTO>> getAllGrids(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "updatedAt,desc") String sort) {
        
        String[] sortParams = sort.split(",");
        Sort.Direction direction = sortParams.length > 1 && sortParams[1].equalsIgnoreCase("asc") 
            ? Sort.Direction.ASC : Sort.Direction.DESC;
        
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortParams[0]));
        Page<SavedGridDTO> grids = savedGridService.getAllGrids(pageable);
        
        return ResponseEntity.ok(grids);
    }
    
    /**
     * Get a specific saved grid by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getGridById(@PathVariable Long id) {
        SavedGridDTO grid = savedGridService.getGridById(id);
        if (grid != null) {
            return ResponseEntity.ok(grid);
        } else {
            return ResponseEntity.notFound().build();
        }
    }
    
    /**
     * Delete a saved grid
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteGrid(@PathVariable Long id) {
        try {
            savedGridService.deleteGrid(id);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Grid deleted successfully");
            
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }
    
    /**
     * Search saved grids by name
     */
    @GetMapping("/search")
    public ResponseEntity<List<SavedGridDTO>> searchByName(@RequestParam String name) {
        List<SavedGridDTO> grids = savedGridService.findByName(name);
        return ResponseEntity.ok(grids);
    }
    
    /**
     * Get saved grids by campaign
     */
    @GetMapping("/campaign/{campaign}")
    public ResponseEntity<List<SavedGridDTO>> getByCampaign(@PathVariable String campaign) {
        List<SavedGridDTO> grids = savedGridService.findByCampaign(campaign);
        return ResponseEntity.ok(grids);
    }
    
    /**
     * Update discovery state for a saved grid
     */
    @PutMapping("/{gridId}/discovery-state")
    public ResponseEntity<?> updateDiscoveryState(
            @PathVariable String gridId,
            @RequestBody Map<String, Object> discoveryState) {
        try {
            String revision = expectedRevision(discoveryState);
            Map<String, Object> state = new HashMap<>(discoveryState);
            state.remove("boardRevision"); state.remove("expected_revision");
            SavedGridDTO updated = savedGridService.updateDiscoveryState(gridId, state, revision);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("savedGridId", updated.getId());
            response.put("boardRevision", updated.getBoardRevision());
            response.put("message", "Discovery state updated");
            
            return ResponseEntity.ok(response);
        } catch (TacticalBoardException e) {
            return boardFailure(e);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Failed to update discovery state: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }
    
    /**
     * Get recent saved grids
     */
    @GetMapping("/recent")
    public ResponseEntity<List<SavedGridDTO>> getRecentGrids(@RequestParam(defaultValue = "10") int limit) {
        List<SavedGridDTO> grids = savedGridService.getRecentGrids(limit);
        return ResponseEntity.ok(grids);
    }
    
    private static String expectedRevision(Map<String, Object> request) {
        if (request.containsKey("boardRevision") && request.containsKey("expected_revision"))
            throw TacticalBoardService.invalid("Supply only one revision field");
        Object value = request.containsKey("boardRevision") ? request.get("boardRevision") : request.get("expected_revision");
        if (value != null && !(value instanceof String)) throw TacticalBoardService.invalid("Revision must be a string");
        return (String) value;
    }

    private static ResponseEntity<?> boardFailure(TacticalBoardException e) {
        return ResponseEntity.status(e.status()).body(Map.of("code", e.code(), "message", e.getMessage()));
    }

    /**
     * Copy the full grid state to clipboard format
     */
    @GetMapping("/{id}/export")
    public ResponseEntity<?> exportGridState(@PathVariable Long id) {
        try {
            Map<String, Object> gridState = savedGridService.exportGridState(id);
            return ResponseEntity.ok(gridState);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        } catch (TacticalBoardException e) {
            return boardFailure(e);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Failed to export grid state: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
}
