package ai.elthoria.controllers;

import ai.elthoria.models.SavedGrid;
import ai.elthoria.models.dto.ParsedAntlrData;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.repositories.SavedGridRepository;
import ai.elthoria.services.EntityStatBlockService;
import ai.elthoria.services.GridService;
import ai.elthoria.services.NPCService;
import ai.elthoria.services.TTRPGMapFormatter;
import ai.elthoria.grid.model.Furniture;
import ai.elthoria.grid.model.Grid;
import ai.elthoria.grid.model.Position;
import ai.elthoria.grid.model.TerrainType;
import ai.elthoria.grid.quest.Quest;
import ai.elthoria.grid.story.StoryContext;
import ai.elthoria.util.StatBlockFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.persistence.EntityNotFoundException;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * REST controller for grid generation operations
 */
@RestController
@RequestMapping("/api/grid")
public class GridController {

    @Autowired
    private GridService gridService;

    @Autowired
    private SavedGridRepository savedGridRepository;

    @Autowired
    private NPCService npcService;

    @Autowired
    private EntityStatBlockService entityStatBlockService;

    @Autowired
    private StatBlockFormatter statBlockFormatter;

    /**
     * Parse ANTLR data for a grid
     */
    @GetMapping("/{gridId}/parse-antlr")
    public ResponseEntity<Map<String, Object>> parseAntlrData(@PathVariable String gridId) {
        try {
            ParsedAntlrData parsedData = gridService.parseAntlrData(gridId);

            Map<String, Object> response = new HashMap<>();
            response.put("gridId", gridId);
            response.put("parsedData", parsedData);

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Error parsing ANTLR data: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Get ANTLR text representation of a grid by ID
     */
    @GetMapping("/{gridId}/antlr-text")
    public ResponseEntity<Map<String, Object>> getAntlrText(@PathVariable String gridId) {
        try {
            Grid grid = gridService.getGrid(gridId);
            if (grid == null) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "Grid not found: " + gridId);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
            }

            String antlrText = TTRPGMapFormatter.gridToTTRPGMap(
                    grid,
                    "Grid " + gridId,
                    "Campaign Builder",
                    "Current Campaign",
                    new HashMap<>()
            );

            Map<String, Object> response = new HashMap<>();
            response.put("gridId", gridId);
            response.put("antlrText", antlrText);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Error generating ANTLR text: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Get ANTLR text for a grid (accepts gridId in request body)
     * Returns stored ttrpgMapContent from SavedGrid if available,
     * otherwise generates from grid structure
     */
    @PostMapping("/antlr-text")
    public ResponseEntity<Map<String, Object>> getAntlrTextForGrid(@RequestBody Map<String, String> request) {
        try {
            String gridId = request.get("gridId");
            if (gridId == null || gridId.trim().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "gridId is required");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }

            String antlrText = null;

            // First, try to get from SavedGrid (for saved grids)
            Optional<SavedGrid> savedGridOpt = savedGridRepository.findByGridId(gridId);
            if (savedGridOpt.isPresent()) {
                SavedGrid savedGrid = savedGridOpt.get();
                antlrText = savedGrid.getTtrpgMapContent();
            }

            // If no saved ANTLR text, generate from grid structure
            if (antlrText == null || antlrText.trim().isEmpty()) {
                Grid grid = gridService.getGrid(gridId);
                if (grid != null) {
                    String gridTitle = "Grid " + gridId;
                    antlrText = TTRPGMapFormatter.gridToTTRPGMap(
                            grid,
                            gridTitle,
                            "Campaign Builder",
                            "Current Campaign",
                            new HashMap<>()
                    );
                }
            }

            if (antlrText == null || antlrText.trim().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "No ANTLR text available for grid: " + gridId);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
            }

            Map<String, Object> response = new HashMap<>();
            response.put("gridId", gridId);
            response.put("antlrText", antlrText);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Error generating ANTLR text: " + e.getMessage());
            e.printStackTrace(); // Log the full stack trace
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Generate a new grid with specified parameters
     */
    @PostMapping("/generate")
    public ResponseEntity<Map<String, Object>> generateGrid(@RequestBody GridGenerationRequest request) {
        // Prepare parameters including story settings
        Map<String, Object> params = request.getParameters();
        if (params == null) {
            params = new HashMap<>();
        }

        // Add quest configuration parameters
        params.put("questMode", request.getQuestMode());
        params.put("numQuests", request.getNumQuests());
        params.put("customQuests", request.getCustomQuests());
        
        // Add story configuration parameters
        params.put("storyMode", request.getStoryMode());
        params.put("numStoryElements", request.getNumStoryElements());
        params.put("storyTheme", request.getStoryTheme());
        params.put("customStoryContext", request.getCustomStoryContext());

        String gridId = gridService.generateGrid(
                request.getWidth(),
                request.getHeight(),
                request.getType(),
                request.getSeed(),
                request.getAlgorithm(),
                params
        );

        Grid grid = gridService.getGrid(gridId);

        // Generate ANTLR representation
        Map<String, Object> antlrParams = new HashMap<>();
        if (request.getParameters() != null) {
            antlrParams.putAll(request.getParameters());
        }
        antlrParams.put("seed", request.getSeed());
        antlrParams.put("algorithm", request.getAlgorithm());

        String antlrRepresentation = TTRPGMapFormatter.gridToTTRPGMap(
                grid,
                "Generated " + request.getType(),
                "System",
                "Campaign Builder",
                antlrParams
        );

        Map<String, Object> response = new HashMap<>();
        response.put("gridId", gridId);
        response.put("grid", convertGridToDTO(grid));
        response.put("antlrRepresentation", antlrRepresentation);

        return ResponseEntity.ok(response);

    }

    /**
     * Generate a random grid with default settings
     */
    @GetMapping("/random")
    public ResponseEntity<Map<String, Object>> generateRandomGrid(
            @RequestParam(required = false, defaultValue = "30") int width,
            @RequestParam(required = false, defaultValue = "20") int height,
            @RequestParam(required = false, defaultValue = "dungeon") String type,
            @RequestParam(required = false, defaultValue = "cellular_automata") String algorithm) {

        try {
            // Generate random seed
            long seed = System.currentTimeMillis();

            // Default parameters
            Map<String, Object> parameters = TTRPGMapFormatter.generateSampleMetadata();

            // Generate the grid
            String gridId = gridService.generateGrid(width, height, type, seed, algorithm, parameters);
            Grid grid = gridService.getGrid(gridId);

            // Generate ANTLR representation
            String antlrRepresentation = TTRPGMapFormatter.gridToTTRPGMap(
                    grid,
                    "Random " + type,
                    "System",
                    "Campaign Builder",
                    parameters
            );

            // Create and return the response
            Map<String, Object> response = new HashMap<>();
            response.put("gridId", gridId);
            response.put("grid", convertGridToDTO(grid));
            response.put("seed", seed);
            response.put("parameters", parameters);
            response.put("antlrRepresentation", antlrRepresentation);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Generate a random TTRPG map with default settings
     */
    @GetMapping("/random-ttrpg")
    public ResponseEntity<Map<String, Object>> generateRandomTTRPGMap(
            @RequestParam(required = false, defaultValue = "30") int width,
            @RequestParam(required = false, defaultValue = "20") int height,
            @RequestParam(required = false, defaultValue = "Generated Dungeon") String title,
            @RequestParam(required = false, defaultValue = "System Generator") String author,
            @RequestParam(required = false, defaultValue = "Random Campaign") String campaign,
            @RequestParam(required = false, defaultValue = "cellular_automata") String algorithm) {

        try {
            // Generate random seed
            long seed = System.currentTimeMillis();

            // Default parameters
            Map<String, Object> parameters = TTRPGMapFormatter.generateSampleMetadata();

            // Generate the TTRPG map
            String mapId = gridService.generateTTRPGMapDirect(
                    width, height, title, author, campaign, seed, algorithm, parameters);

            // Get the map content
            String mapContent = gridService.getTTRPGMap(mapId);

            // Create and return the response
            Map<String, Object> response = new HashMap<>();
            response.put("mapId", mapId);
            response.put("content", mapContent);
            response.put("seed", seed);
            response.put("parameters", parameters);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Get a grid by ID
     */
    @GetMapping("/{gridId}")
    public ResponseEntity<Map<String, Object>> getGrid(@PathVariable String gridId) {
        Grid grid = gridService.getGrid(gridId);

        if (grid == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Grid not found: " + gridId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }

        // Prefer cached original ANTLR text (preserves all sections like ENTITY_STATS, ENCOUNTERS, etc.)
        String antlrRepresentation = gridService.getTTRPGMap(gridId);
        if (antlrRepresentation == null || antlrRepresentation.trim().isEmpty()) {
            // Fall back to regenerating from grid structure (lossy - only produces basic sections)
            antlrRepresentation = TTRPGMapFormatter.gridToTTRPGMap(
                    grid,
                    "Grid " + gridId,
                    "System",
                    "Campaign Builder",
                    TTRPGMapFormatter.generateSampleMetadata()
            );
        }

        Map<String, Object> response = new HashMap<>();
        response.put("gridId", gridId);
        response.put("grid", convertGridToDTO(grid));
        response.put("antlrRepresentation", antlrRepresentation);

        return ResponseEntity.ok(response);
    }

    /**
     * Generate a grid from a map file
     */
    @PostMapping("/generate-from-file")
    public ResponseEntity<Map<String, Object>> generateFromFile(@RequestBody Map<String, String> request) {
        try {
            String filePath = request.get("filePath");
            if (filePath == null || filePath.isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "File path is required");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }

            String gridId = gridService.generateFromFile(filePath);
            Grid grid = gridService.getGrid(gridId);

            // Generate ANTLR representation
            String antlrRepresentation = TTRPGMapFormatter.gridToTTRPGMap(
                    grid,
                    "Grid from file",
                    "System",
                    "Campaign Builder",
                    TTRPGMapFormatter.generateSampleMetadata()
            );

            Map<String, Object> response = new HashMap<>();
            response.put("gridId", gridId);
            response.put("grid", convertGridToDTO(grid));
            response.put("antlrRepresentation", antlrRepresentation);

            return ResponseEntity.ok(response);
        } catch (IOException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Error reading file: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Generate a grid from pasted markup text
     */
    @PostMapping("/generate-from-markup")
    public ResponseEntity<Map<String, Object>> generateFromMarkup(@RequestBody Map<String, String> request) {
        try {
            String markupText = request.get("markupText");
            String type = request.getOrDefault("type", "dungeon");

            if (markupText == null || markupText.isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "Markup text is required");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }

            // Parse markup to generate a grid using ANTLR grammar
            String gridId = gridService.generateFromTTRPGMapString(markupText);
            Grid grid = gridService.getGrid(gridId);

            Map<String, Object> response = new HashMap<>();
            response.put("gridId", gridId);
            response.put("grid", convertGridToDTO(grid));
            response.put("antlrRepresentation", markupText); // The original markup is already in ANTLR format

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Error generating grid from markup: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Validate pasted grid markup
     */
    @PostMapping("/validate-markup")
    public ResponseEntity<Map<String, Object>> validateGridMarkup(@RequestBody Map<String, String> request) {
        try {
            String markupText = request.get("markupText");
            if (markupText == null || markupText.isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "Markup text is required");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }

            // Validate the markup based on the type
            List<String> errors = gridService.validateTTRPGMapMarkup(markupText);

            boolean isValid = errors.isEmpty();

            Map<String, Object> response = new HashMap<>();
            response.put("valid", isValid);

            if (isValid) {
                response.put("message", "Markup is valid");
            } else {
                response.put("message", "Invalid markup format");
                response.put("errors", errors);
            }

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("valid", false);
            response.put("message", "Error validating markup: " + e.getMessage());
            List<String> errors = new ArrayList<>();
            errors.add(e.getMessage());
            response.put("errors", errors);
            return ResponseEntity.ok(response); // Still return 200 status with validation result
        }
    }

    /**
     * Delete a grid by ID
     */
    @DeleteMapping("/{gridId}")
    public ResponseEntity<Map<String, Object>> deleteGrid(@PathVariable String gridId) {
        boolean deleted = gridService.deleteGrid(gridId);

        Map<String, Object> response = new HashMap<>();
        if (deleted) {
            response.put("success", true);
            response.put("message", "Grid deleted: " + gridId);
            return ResponseEntity.ok(response);
        } else {
            response.put("error", "Grid not found: " + gridId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
    }


    @PostMapping("/generate-from-antlr")
    public ResponseEntity<Map<String, Object>> generateFromAntlrMarkup(@RequestBody Map<String, String> request) {
        try {
            String antlrText = request.get("antlrText");
            if (antlrText == null || antlrText.isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "ANTLR text is required");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }

            // Use the existing method to generate grid from ANTLR text
            String gridId = gridService.generateFromTTRPGMapString(antlrText);
            Grid grid = gridService.getGrid(gridId);

            Map<String, Object> response = new HashMap<>();
            response.put("gridId", gridId);
            response.put("grid", convertGridToDTO(grid));
            response.put("antlrRepresentation", antlrText); // Return the original ANTLR text

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Error generating grid from ANTLR: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Save a grid to a file
     */
    @PostMapping("/{gridId}/save")
    public ResponseEntity<Map<String, Object>> saveGrid(
            @PathVariable String gridId,
            @RequestBody Map<String, String> request) {

        try {
            String filePath = request.get("filePath");
            if (filePath == null || filePath.isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("error", "File path is required");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
            }

            boolean detailed = Boolean.parseBoolean(request.getOrDefault("detailed", "false"));

            if (detailed) {
                gridService.saveDetailedGridToFile(gridId, filePath);
            } else {
                gridService.saveGridToFile(gridId, filePath);
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Grid saved to: " + filePath);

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

    /**
     * Add NPC to grid from NPC library
     */
    @PostMapping("/{gridId}/add-npc")
    public ResponseEntity<Map<String, Object>> addNPCToGrid(
            @PathVariable String gridId,
            @RequestBody Map<String, Object> request) {
        
        try {
            Long npcId = Long.parseLong(request.get("npcId").toString());
            int x = (int) request.get("x");
            int y = (int) request.get("y");
            
            NPC npc = npcService.findById(npcId)
                .orElseThrow(() -> new EntityNotFoundException("NPC not found: " + npcId));
            
            // Convert NPC to ANTLR format
            String antlrStatBlock = statBlockFormatter.npcToANTLRFormat(npc);
            
            // Add NPC entity to grid
            Grid updatedGrid = entityStatBlockService.addNPCEntityToGrid(
                gridId, npc, antlrStatBlock, x, y
            );
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", String.format("Added NPC '%s' to grid at (%d,%d)", npc.getName(), x, y));
            response.put("grid", convertGridToDTO(updatedGrid));
            response.put("gridId", updatedGrid.getId());
            
            return ResponseEntity.ok(response);
            
        } catch (EntityNotFoundException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
            
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", "Error adding NPC to grid: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Replace CR marker with NPC from library
     */
    @PostMapping("/{gridId}/replace-marker/{markerId}")
    public ResponseEntity<Map<String, Object>> replaceCRMarkerWithNPC(
            @PathVariable String gridId,
            @PathVariable String markerId,
            @RequestBody Map<String, Object> request) {
        
        try {
            Long npcId = Long.parseLong(request.get("npcId").toString());
            
            NPC npc = npcService.findById(npcId)
                .orElseThrow(() -> new EntityNotFoundException("NPC not found: " + npcId));
            
            Grid updatedGrid = gridService.replaceCRMarkerWithNPC(gridId, markerId, npc);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", String.format("Replaced marker '%s' with NPC '%s'", markerId, npc.getName()));
            response.put("grid", convertGridToDTO(updatedGrid));
            response.put("gridId", updatedGrid.getId());
            
            return ResponseEntity.ok(response);
            
        } catch (EntityNotFoundException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
            
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", "Error replacing marker with NPC: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Convert a Grid to a DTO suitable for JSON serialization
     */
    private Map<String, Object> convertGridToDTO(Grid grid) {
        Map<String, Object> dto = new HashMap<>();

        dto.put("width", grid.getWidth());
        dto.put("height", grid.getHeight());

        // Add biome type if available
        if (grid.getBiomeType() != null) {
            dto.put("biomeType", grid.getBiomeType().toString());
        }

        // Add markers (add this after other fields)
        if (grid.getMarkers() != null && !grid.getMarkers().isEmpty()) {
            dto.put("markers", grid.getMarkers());
        }

        // Get the base grid representation
        String baseGridString = grid.toString();
        char[][] gridCells = new char[grid.getHeight()][grid.getWidth()];

        // Parse the base grid into a 2D char array
        String[] lines = baseGridString.split("\n");
        for (int y = 0; y < Math.min(lines.length, grid.getHeight()); y++) {
            String line = lines[y];
            for (int x = 0; x < Math.min(line.length(), grid.getWidth()); x++) {
                gridCells[y][x] = line.charAt(x);
            }
        }

        // Update cells with entities, traps, etc.
        // Add traps
        grid.getTraps().forEach((pos, trap) -> {
            if (pos.getY() < gridCells.length && pos.getX() < gridCells[pos.getY()].length) {
                gridCells[pos.getY()][pos.getX()] = 'T';
            }
        });

        // Add puzzles
        grid.getPuzzles().forEach((pos, puzzle) -> {
            if (pos.getY() < gridCells.length && pos.getX() < gridCells[pos.getY()].length) {
                gridCells[pos.getY()][pos.getX()] = 'P';
            }
        });

        // Add loot
        grid.getLoot().forEach((pos, loot) -> {
            if (pos.getY() < gridCells.length && pos.getX() < gridCells[pos.getY()].length) {
                gridCells[pos.getY()][pos.getX()] = 'L';
            }
        });

        // Add entities
        grid.getEntities().forEach((pos, entity) -> {
            if (pos.getY() < gridCells.length && pos.getX() < gridCells[pos.getY()].length) {
                // Use entity's symbol or default to 'E'
                gridCells[pos.getY()][pos.getX()] = entity.getSymbol() != 0 ? entity.getSymbol() : 'E';
            }
        });

        // Add obstacles
        grid.getObstacles().forEach((id, obstacle) -> {
            for (Position pos : obstacle.getPositions()) {
                if (pos.getY() < gridCells.length && pos.getX() < gridCells[pos.getY()].length) {
                    gridCells[pos.getY()][pos.getX()] = 'F';
                }
            }
        });

        // Convert back to a string
        StringBuilder enhancedGridString = new StringBuilder();
        for (int y = 0; y < gridCells.length; y++) {
            for (int x = 0; x < gridCells[y].length; x++) {
                enhancedGridString.append(gridCells[y][x]);
            }
            if (y < gridCells.length - 1) {
                enhancedGridString.append("\n");
            }
        }

        dto.put("cells", enhancedGridString.toString());

        // Add terrain types if available
        if (grid.getTerrainTypes() != null && !grid.getTerrainTypes().isEmpty()) {
            Map<String, Object> terrainTypesMap = new HashMap<>();
            grid.getTerrainTypes().forEach((id, terrainType) -> {
                Map<String, Object> terrainData = new HashMap<>();
                terrainData.put("symbol", String.valueOf(terrainType.getSymbol()));
                terrainData.put("name", terrainType.getName());
                terrainData.put("walkable", terrainType.isWalkable());
                terrainData.put("transparent", terrainType.isTransparent());
                terrainData.put("liquid", terrainType.isLiquid());
                terrainData.put("movementCost", terrainType.getMovementCost());

                if (terrainType.getColor() != null) {
                    terrainData.put("color", terrainType.getColor());
                }

                if (terrainType.getEffects() != null && !terrainType.getEffects().isEmpty()) {
                    List<String> effects = new ArrayList<>();
                    for (TerrainType.TerrainEffect effect : terrainType.getEffects()) {
                        effects.add(effect.getId());
                    }
                    terrainData.put("effects", effects);
                }

                if (terrainType.getProperties() != null) {
                    terrainData.put("properties", terrainType.getProperties());
                }

                terrainTypesMap.put(id, terrainData);
            });
            dto.put("terrainTypes", terrainTypesMap);
        }

        // Add terrain map if available
        if (grid.getTerrainMap() != null && !grid.getTerrainMap().isEmpty()) {
            Map<String, String> terrainMapDTO = new HashMap<>();
            grid.getTerrainMap().forEach((pos, terrainId) -> {
                terrainMapDTO.put(pos.getX() + "," + pos.getY(), terrainId);
            });
            dto.put("terrainMap", terrainMapDTO);
        }

        // Add furniture if available (as a special case of obstacles with more properties)
        Map<String, Object> furnitureMap = new HashMap<>();
        grid.getObstacles().forEach((id, obstacle) -> {
            if (obstacle instanceof Furniture) {
                Furniture furniture = (Furniture) obstacle;
                Map<String, Object> furnitureData = new HashMap<>();
                furnitureData.put("id", furniture.getId());
                furnitureData.put("type", furniture.getType());

                // Convert positions
                List<Map<String, Integer>> positionsList = new ArrayList<>();
                for (Position pos : furniture.getPositions()) {
                    positionsList.add(positionToDTO(pos));
                }
                furnitureData.put("positions", positionsList);

                // Add furniture-specific properties
                furnitureData.put("category", furniture.getCategory().getValue());
                furnitureData.put("movable", furniture.isMovable());
                furnitureData.put("blocksMovement", furniture.isBlocksMovement());
                furnitureData.put("sizeWidth", furniture.getSizeWidth());
                furnitureData.put("sizeHeight", furniture.getSizeHeight());

                if (furniture.getUses() != null && !furniture.getUses().isEmpty()) {
                    furnitureData.put("uses", furniture.getUses());
                }

                // Add general properties
                furnitureData.put("properties", furniture.getProperties());

                furnitureMap.put(id, furnitureData);
            }
        });

        if (!furnitureMap.isEmpty()) {
            dto.put("furniture", furnitureMap);
        }

        Map<String, Object> obstaclesMap = new HashMap<>();
        grid.getObstacles().forEach((id, obstacle) -> {
            // Skip obstacles that are already included as furniture
            if (!(obstacle instanceof Furniture)) {
                Map<String, Object> obstacleData = new HashMap<>();
                obstacleData.put("id", obstacle.getId());
                obstacleData.put("type", obstacle.getType());

                // Convert positions for multi-square obstacles
                List<Map<String, Integer>> positionsList = new ArrayList<>();
                for (Position pos : obstacle.getPositions()) {
                    positionsList.add(positionToDTO(pos));
                }
                obstacleData.put("positions", positionsList);

                // Add properties
                obstacleData.put("properties", obstacle.getProperties());

                obstaclesMap.put(id, obstacleData);
            }
        });
        dto.put("obstacles", obstaclesMap);

        // Add all traps
        Map<String, Object> trapsMap = new HashMap<>();
        grid.getTraps().forEach((pos, trap) -> {
            Map<String, Object> trapData = new HashMap<>();
            trapData.put("id", trap.getId());
            trapData.put("type", trap.getType());
            trapData.put("description", trap.getDescription());
            trapData.put("position", positionToDTO(pos));
            if (trap.getProperties() != null && !trap.getProperties().isEmpty()) {
                trapData.put("properties", trap.getProperties());
            }
            trapsMap.put(trap.getId(), trapData);
        });
        dto.put("traps", trapsMap);

        // Add all puzzles
        Map<String, Object> puzzlesMap = new HashMap<>();
        grid.getPuzzles().forEach((pos, puzzle) -> {
            Map<String, Object> puzzleData = new HashMap<>();
            puzzleData.put("id", puzzle.getId());
            puzzleData.put("type", puzzle.getType());
            puzzleData.put("description", puzzle.getDescription());
            puzzleData.put("position", positionToDTO(pos));
            if (puzzle.getProperties() != null && !puzzle.getProperties().isEmpty()) {
                puzzleData.put("properties", puzzle.getProperties());
            }
            puzzlesMap.put(puzzle.getId(), puzzleData);
        });
        dto.put("puzzles", puzzlesMap);

        // Add all loot
        Map<String, Object> lootMap = new HashMap<>();
        grid.getLoot().forEach((pos, loot) -> {
            Map<String, Object> lootData = new HashMap<>();
            lootData.put("id", loot.getId());
            lootData.put("description", loot.getDescription());
            lootData.put("position", positionToDTO(pos));
            if (loot.getItems() != null && loot.getItems().length > 0) {
                lootData.put("items", loot.getItems());
            }
            if (loot.getProperties() != null && !loot.getProperties().isEmpty()) {
                lootData.put("properties", loot.getProperties());
            }
            lootMap.put(loot.getId(), lootData);
        });
        dto.put("loot", lootMap);

        // Add all entities
        System.out.println("DEBUG convertGridToDTO: Grid has " + grid.getEntities().size() + " entities");
        // Add all entities with their stat blocks merged
        Map<String, Object> entitiesMap = new HashMap<>();
        Map<String, Map<String, Object>> entityStatsDetails = null;
        if (grid.getProperty("entityStatsDetails") != null) {
            @SuppressWarnings("unchecked")
            Map<String, Map<String, Object>> stats = (Map<String, Map<String, Object>>) grid.getProperty("entityStatsDetails");
            entityStatsDetails = stats;
        }
        final Map<String, Map<String, Object>> entityStatsDetailCopy = entityStatsDetails;

        // Build entityStats for DTO — combine both ANTLR path and procedural generator path
        Map<String, Map<String, Object>> combinedEntityStats = new HashMap<>();

        // Path 1: ANTLR parsing stores stats in grid property
        if (entityStatsDetailCopy != null) {
            combinedEntityStats.putAll(entityStatsDetailCopy);
        }

        // Path 2: Procedural generator stores stats on Entity.getStatBlock()
        grid.getEntities().forEach((pos, entity) -> {
            if (entity.getStatBlock() != null && !combinedEntityStats.containsKey(entity.getId())) {
                ParsedAntlrData.EntityStatBlock sb = entity.getStatBlock();
                Map<String, Object> stats = new LinkedHashMap<>();
                if (sb.getName() != null) stats.put("name", sb.getName());
                if (sb.getCr() != null) stats.put("cr", sb.getCr());
                if (sb.getHp() != null) stats.put("hp", sb.getHp());
                if (sb.getAc() != null) stats.put("ac", sb.getAc());
                if (sb.getSize() != null) stats.put("size", sb.getSize());
                if (sb.getType() != null) stats.put("type", sb.getType());
                if (sb.getAlignment() != null) stats.put("alignment", sb.getAlignment());
                if (sb.getAbilities() != null) stats.put("abilities", sb.getAbilities());
                if (sb.getSaves() != null) stats.put("saves", sb.getSaves());
                if (sb.getSpeed() != null) stats.put("speed", sb.getSpeed());
                if (sb.getAttacks() != null) stats.put("attacks", sb.getAttacks());
                if (sb.getSkills() != null) stats.put("skills", sb.getSkills());
                if (sb.getTraits() != null) stats.put("traits", sb.getTraits());
                if (sb.getActions() != null) stats.put("actions", sb.getActions());
                combinedEntityStats.put(entity.getId(), stats);
            }
        });

        final Map<String, Map<String, Object>> finalEntityStats = combinedEntityStats;

        grid.getEntities().forEach((pos, entity) -> {
            Map<String, Object> entityData = new HashMap<>();
            entityData.put("id", entity.getId());
            entityData.put("type", entity.getType());
            entityData.put("symbol", entity.getSymbol());
            entityData.put("position", positionToDTO(pos));

            // Merge stat block from combined stats (handles both ANTLR and procedural paths)
            String statBlockId = entity.getProperty("statBlockId");
            // For procedural generator entities, use entity ID as stat block key
            String lookupKey = statBlockId != null ? statBlockId : entity.getId();

            Map<String, Object> stats = null;
            if (finalEntityStats.containsKey(lookupKey)) {
                stats = finalEntityStats.get(lookupKey);
            } else if (statBlockId != null) {
                // Try with "stat_" prefix
                if (finalEntityStats.containsKey("stat_" + statBlockId)) {
                    stats = finalEntityStats.get("stat_" + statBlockId);
                }
                // Try removing "stat_" prefix if present
                else if (statBlockId.startsWith("stat_") && finalEntityStats.containsKey(statBlockId.substring(5))) {
                    stats = finalEntityStats.get(statBlockId.substring(5));
                }
            }

            if (stats != null) {
                // Save entity classification type before merge
                String entityClassificationType = (String) entityData.get("type");
                entityData.putAll(stats); // Merge all stat properties into entity data
                // Restore entity classification type (stat block "type" goes to "creatureType")
                if (stats.containsKey("type")) {
                    entityData.put("creatureType", stats.get("type"));
                }
                entityData.put("type", entityClassificationType);
            }

            // Store statBlockId on the entity data for frontend lookup
            if (statBlockId != null) {
                entityData.put("statBlockId", statBlockId);
            } else if (entity.getStatBlock() != null) {
                // Procedural generator: use entity ID as statBlockId
                entityData.put("statBlockId", entity.getId());
            }

            // Include all entity instance properties (attitude, hp, status, etc.)
            if (entity.getProperties() != null && !entity.getProperties().isEmpty()) {
                for (Map.Entry<String, String> prop : entity.getProperties().entrySet()) {
                    // Don't overwrite already-set keys (statBlockId is already handled)
                    if (!"statBlockId".equals(prop.getKey())) {
                        entityData.put(prop.getKey(), prop.getValue());
                    }
                }
            }

            // Store entity name — prefer stat block name over generic entity name
            if (entity.getStatBlock() != null && entity.getStatBlock().getName() != null
                    && !entity.getStatBlock().getName().isEmpty()) {
                entityData.put("name", entity.getStatBlock().getName());
            } else {
                entityData.put("name", entity.getName());
            }

            // Include CR from entity if not already from stat block
            if (!entityData.containsKey("cr") && entity.getChallengeRating() != null) {
                entityData.put("cr", entity.getChallengeRating());
            }

            entitiesMap.put(entity.getId(), entityData);
        });
        dto.put("entities", entitiesMap);

        // Add entity stat blocks for frontend lookup
        if (!combinedEntityStats.isEmpty()) {
            dto.put("entityStats", combinedEntityStats);
        }

        // Add all passages
        Map<String, Object> passagesMap = new HashMap<>();
        grid.getPassages().forEach((id, passage) -> {
            Map<String, Object> passageData = new HashMap<>();
            passageData.put("id", passage.getId());
            passageData.put("type", passage.getType());
            passageData.put("description", passage.getDescription());
            passageData.put("bidirectional", passage.isBidirectional());
            passageData.put("status", passage.getStatus());

            if (passage.getFromPosition() != null) {
                passageData.put("fromPosition", positionToDTO(passage.getFromPosition()));
            }

            if (passage.getToPosition() != null) {
                passageData.put("toPosition", positionToDTO(passage.getToPosition()));
            }

            // Add properties
            passageData.put("properties", passage.getProperties());

            passagesMap.put(id, passageData);
        });
        dto.put("passages", passagesMap);

        // Add all rooms
        Map<String, Object> roomsMap = new HashMap<>();
        grid.getRooms().forEach((id, room) -> {
            Map<String, Object> roomData = new HashMap<>();
            roomData.put("id", room.getId());
            roomData.put("description", room.getDescription());

            // Convert positions
            List<Map<String, Integer>> positionsList = new ArrayList<>();
            for (Position pos : room.getPositions()) {
                positionsList.add(positionToDTO(pos));
            }
            roomData.put("positions", positionsList);

            // Add center position if available
            Position centerPos = room.getCenterPosition();
            if (centerPos != null) {
                roomData.put("centerPosition", positionToDTO(centerPos));
            }

            // Add properties
            roomData.put("properties", room.getProperties());

            roomsMap.put(id, roomData);
        });
        dto.put("rooms", roomsMap);

        // Add entrance/exit positions
        if (grid.getEntrancePosition() != null) {
            dto.put("entrance", positionToDTO(grid.getEntrancePosition()));
        }

        if (grid.getExitPosition() != null) {
            dto.put("exit", positionToDTO(grid.getExitPosition()));
        }

        // Add room positions map
        if (grid.getRoomPositions() != null && !grid.getRoomPositions().isEmpty()) {
            Map<String, String> roomPosMap = new HashMap<>();
            grid.getRoomPositions().forEach((pos, roomId) -> {
                roomPosMap.put(pos.getX() + "," + pos.getY(), roomId);
            });
            dto.put("roomPositions", roomPosMap);
        }

        // Add corridor positions
        if (grid.getCorridorPositions() != null && !grid.getCorridorPositions().isEmpty()) {
            Map<String, List<Map<String, Integer>>> corridorPosMap = new HashMap<>();
            grid.getCorridorPositions().forEach((passageId, posList) -> {
                List<Map<String, Integer>> positions = new ArrayList<>();
                for (Position pos : posList) {
                    positions.add(positionToDTO(pos));
                }
                corridorPosMap.put(passageId, positions);
            });
            dto.put("corridorPositions", corridorPosMap);
        }

        // Add story context if present
        if (grid.getStoryContext() != null) {
            Map<String, Object> storyMap = new HashMap<>();
            StoryContext storyContext = grid.getStoryContext();
            storyMap.put("theme", storyContext.getTheme());
            storyMap.put("setting", storyContext.getSetting());
            storyMap.put("mainConflict", storyContext.getMainConflict());
            storyMap.put("narrativeBeats", storyContext.getNarrativeBeats());
            dto.put("storyContext", storyMap);
        }

        // Add narrative if present
        if (grid.getNarrative() != null) {
            dto.put("narrative", grid.getNarrative());
        }

        // Add quests if present
        if (grid.getQuests() != null && !grid.getQuests().isEmpty()) {
            List<Map<String, Object>> questsList = new ArrayList<>();
            grid.getQuests().values().forEach(quest -> {
                Map<String, Object> questData = new HashMap<>();
                questData.put("id", quest.getId());
                questData.put("name", quest.getName());
                questData.put("description", quest.getDescription());
                questData.put("type", quest.getType().toString());
                questData.put("status", quest.getStatus().toString());
                questData.put("progressPercentage", quest.getProgressPercentage());
                questData.put("recommendedLevel", quest.getRecommendedLevel());
                questData.put("difficultyRating", quest.getDifficultyRating());

                // Add objectives
                List<Map<String, Object>> objectivesList = new ArrayList<>();
                quest.getObjectives().forEach(objective -> {
                    Map<String, Object> objData = new HashMap<>();
                    objData.put("id", objective.getId());
                    objData.put("description", objective.getDescription());
                    objData.put("type", objective.getType().toString());
                    objData.put("completed", objective.isCompleted());
                    objData.put("progressPercentage", objective.getProgressPercentage());
                    if (objective.getTargetPosition() != null) {
                        objData.put("targetPosition", positionToDTO(objective.getTargetPosition()));
                    }
                    objectivesList.add(objData);
                });
                questData.put("objectives", objectivesList);

                questData.put("rewards", quest.getRewards());
                questsList.add(questData);
            });
            dto.put("quests", questsList);
        }
        System.out.println("DEBUG: Final DTO entities count: " + ((Map<?, ?>)dto.get("entities")).size());
        System.out.println("DEBUG: Final DTO entityStats count: " + (dto.get("entityStats") != null ? ((Map<?, ?>)dto.get("entityStats")).size() : "null"));
        return dto;
    }

    /**
     * Convert a Position to a DTO
     */
    private Map<String, Integer> positionToDTO(Position position) {
        Map<String, Integer> posDTO = new HashMap<>();
        posDTO.put("x", position.getX());
        posDTO.put("y", position.getY());
        return posDTO;
    }

    /**
     * Request object for grid generation
     */
    public static class GridGenerationRequest {
        private int width;
        private int height;
        private String type;
        private long seed;
        private String algorithm;
        private Map<String, Object> parameters;
        
        // Quest configuration
        private String questMode = "none";  // "none", "generate", "custom"
        private int numQuests = 3;  // Used when questMode = "generate"
        private List<Quest> customQuests;  // Used when questMode = "custom"
        
        // Story configuration
        private String storyMode = "none";  // "none", "generate", "custom"
        private int numStoryElements = 5;  // Used when storyMode = "generate"
        private String storyTheme = "classic_dungeon";  // Used when storyMode = "generate"
        private StoryContext customStoryContext;  // Used when storyMode = "custom"

        public int getWidth() {
            return width;
        }

        public void setWidth(int width) {
            this.width = width;
        }

        public int getHeight() {
            return height;
        }

        public void setHeight(int height) {
            this.height = height;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public long getSeed() {
            return seed;
        }

        public void setSeed(long seed) {
            this.seed = seed;
        }

        public String getAlgorithm() {
            return algorithm;
        }

        public void setAlgorithm(String algorithm) {
            this.algorithm = algorithm;
        }

        public Map<String, Object> getParameters() {
            return parameters;
        }

        public void setParameters(Map<String, Object> parameters) {
            this.parameters = parameters;
        }

        // Quest configuration getters and setters
        
        public String getQuestMode() {
            return questMode;
        }

        public void setQuestMode(String questMode) {
            this.questMode = questMode;
        }

        public int getNumQuests() {
            return numQuests;
        }

        public void setNumQuests(int numQuests) {
            this.numQuests = numQuests;
        }

        public List<Quest> getCustomQuests() {
            return customQuests;
        }

        public void setCustomQuests(List<Quest> customQuests) {
            this.customQuests = customQuests;
        }

        // Story configuration getters and setters
        
        public String getStoryMode() {
            return storyMode;
        }

        public void setStoryMode(String storyMode) {
            this.storyMode = storyMode;
        }

        public int getNumStoryElements() {
            return numStoryElements;
        }

        public void setNumStoryElements(int numStoryElements) {
            this.numStoryElements = numStoryElements;
        }

        public String getStoryTheme() {
            return storyTheme;
        }

        public void setStoryTheme(String storyTheme) {
            this.storyTheme = storyTheme;
        }

        public StoryContext getCustomStoryContext() {
            return customStoryContext;
        }

        public void setCustomStoryContext(StoryContext customStoryContext) {
            this.customStoryContext = customStoryContext;
        }
    }

    /**
     * Regenerate story and quests for an existing grid
     */
    @PostMapping("/{gridId}/regenerate-story-quests")
    public ResponseEntity<Map<String, Object>> regenerateStoryAndQuests(
            @PathVariable String gridId,
            @RequestBody Map<String, Object> request) {

        Grid grid = gridService.getGrid(gridId);

        if (grid == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Grid not found: " + gridId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }

        // Get story theme from request
        String storyTheme = (String) request.get("storyTheme");

        // Call service method to regenerate
        boolean success = gridService.regenerateStoryAndQuests(gridId, storyTheme);

        if (success) {
            Grid updatedGrid = gridService.getGrid(gridId);

            Map<String, Object> response = new HashMap<>();
            response.put("gridId", gridId);
            response.put("grid", convertGridToDTO(updatedGrid));
            response.put("message", "Story and quests regenerated successfully");

            return ResponseEntity.ok(response);
        } else {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Failed to regenerate story and quests");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
}
