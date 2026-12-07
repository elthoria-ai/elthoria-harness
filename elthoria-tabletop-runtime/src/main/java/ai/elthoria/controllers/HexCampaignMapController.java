package ai.elthoria.controllers;

import ai.elthoria.repositories.GameRepository;
import ai.elthoria.repositories.HexCampaignMapRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import ai.elthoria.models.Game;
import ai.elthoria.models.HexCampaignMapEntity;
import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.services.HexCampaignMapService;
import ai.elthoria.services.board.HexBoardService;
import ai.elthoria.services.board.HexBoardException;
import ai.elthoria.services.worldgen.HexWorldGeneratorService;
import ai.elthoria.services.worldgen.WorldGenerationConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * REST Controller for hex campaign map operations including ANTLR-based parsing and world generation
 */
@RestController
@RequestMapping("/api/hex-campaign-maps")
@CrossOrigin(origins = "*")
public class HexCampaignMapController {

    @Autowired
    private HexCampaignMapService hexCampaignMapService;

    @Autowired
    private HexWorldGeneratorService worldGeneratorService;

    @Autowired
    private HexCampaignMapRepository hexCampaignMapRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private HexBoardService hexBoardService;

    // ========================================================================
    // CRUD PERSISTENCE ENDPOINTS
    // ========================================================================

    /**
     * Save a campaign map (create or update)
     *
     * POST /api/hex-campaign-maps/save
     * Body: full HexCampaignMap JSON, optionally with id (for update) and gameId.
     * Existing-map replacement requires the boardRevision returned by load/save.
     */
    @PostMapping("/save")
    public ResponseEntity<Map<String, Object>> saveCampaignMap(@RequestBody Map<String, Object> mapData) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Extract metadata
            Number idNum = (Number) mapData.get("id");
            Long id = idNum != null ? idNum.longValue() : null;

            Number gameIdNum = (Number) mapData.get("gameId");
            Long gameId = gameIdNum != null ? gameIdNum.longValue() : null;

            // Extract title from header
            String title = null;
            Integer width = null;
            Integer height = null;
            String campaign = null;

            Object headerObj = mapData.get("header");
            if (headerObj instanceof Map) {
                Map<?, ?> header = (Map<?, ?>) headerObj;
                if (header.get("title") != null) title = header.get("title").toString();
                if (header.get("campaign") != null) campaign = header.get("campaign").toString();
            }

            Object mapDefObj = mapData.get("mapDefinition");
            if (mapDefObj instanceof Map) {
                Map<?, ?> mapDef = (Map<?, ?>) mapDefObj;
                if (mapDef.get("width") instanceof Number) width = ((Number) mapDef.get("width")).intValue();
                if (mapDef.get("height") instanceof Number) height = ((Number) mapDef.get("height")).intValue();
            }

            Game game = gameId == null ? null : gameRepository.findById(gameId).orElseThrow(() ->
                    new HexBoardException(404, "game_not_found", "Game not found"));
            HexCampaignMapEntity entity = hexBoardService.replaceLegacyMap(id, mapData.get("boardRevision"),
                    mapData, new HexBoardService.LegacyMapMetadata(title, campaign, width, height, game));

            // Return the saved map data with the assigned ID and gameId
            @SuppressWarnings("unchecked")
            Map<String, Object> savedData = objectMapper.readValue(entity.getMapData(), Map.class);
            savedData.put("id", entity.getId());
            savedData.put("boardRevision", hexBoardService.revision(entity));
            if (entity.getGame() != null) {
                savedData.put("gameId", entity.getGame().getId());
            }

            response.put("success", true);
            response.put("data", savedData);
            response.put("id", entity.getId());
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (HexBoardException e) {
            response.put("success", false);
            response.put("error", e.getMessage());
            response.put("code", e.code());
            return ResponseEntity.status(e.status()).body(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "Save error: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Load a saved campaign map by ID
     *
     * GET /api/hex-campaign-maps/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> loadCampaignMap(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();

        try {
            Optional<HexCampaignMapEntity> entityOpt = hexCampaignMapRepository.findById(id);
            if (entityOpt.isEmpty()) {
                response.put("success", false);
                response.put("error", "Map not found with id: " + id);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            HexCampaignMapEntity entity = entityOpt.get();
            @SuppressWarnings("unchecked")
            Map<String, Object> mapData = objectMapper.readValue(entity.getMapData(), Map.class);
            mapData.put("id", entity.getId());
            mapData.put("boardRevision", hexBoardService.revision(entity));
            if (entity.getGame() != null) {
                mapData.put("gameId", entity.getGame().getId());
            }

            response.put("success", true);
            response.put("data", mapData);
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "Load error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * List saved campaign maps, optionally filtered by gameId
     *
     * GET /api/hex-campaign-maps/list
     * GET /api/hex-campaign-maps/list?gameId=1
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> listCampaignMaps(
            @RequestParam(required = false) Long gameId) {
        Map<String, Object> response = new HashMap<>();

        try {
            List<HexCampaignMapEntity> entities;
            if (gameId != null) {
                entities = hexCampaignMapRepository.findAllByGameId(gameId);
            } else {
                entities = hexCampaignMapRepository.findAll();
            }

            List<Map<String, Object>> maps = entities.stream().map(entity -> {
                Map<String, Object> mapInfo = new HashMap<>();
                mapInfo.put("id", entity.getId());
                mapInfo.put("title", entity.getTitle());
                mapInfo.put("campaign", entity.getCampaign());
                mapInfo.put("width", entity.getWidth());
                mapInfo.put("height", entity.getHeight());
                mapInfo.put("lastModified", entity.getUpdatedAt() != null
                        ? entity.getUpdatedAt().toString() : null);
                return mapInfo;
            }).collect(Collectors.toList());

            response.put("success", true);
            response.put("maps", maps);
            response.put("count", maps.size());
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "List error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Delete a saved campaign map
     *
     * DELETE /api/hex-campaign-maps/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteCampaignMap(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();

        try {
            if (!hexCampaignMapRepository.existsById(id)) {
                response.put("success", false);
                response.put("error", "Map not found with id: " + id);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            hexCampaignMapRepository.deleteById(id);

            response.put("success", true);
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "Delete error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // ========================================================================
    // ANTLR PARSING & WORLD GENERATION ENDPOINTS
    // ========================================================================

    /**
     * Parse hex map text using ANTLR grammar and return structured data
     * 
     * POST /api/hex-campaign-maps/parse
     * Body: { "mapText": "## HEADER\nTitle: \"My Map\"\n..." }
     * 
     * Returns: { "success": true, "data": {...}, "errors": [] }
     */
    @PostMapping("/parse")
    public ResponseEntity<Map<String, Object>> parseHexMap(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String mapText = request.get("mapText");
            if (mapText == null || mapText.trim().isEmpty()) {
                response.put("success", false);
                response.put("error", "mapText is required");
                return ResponseEntity.badRequest().body(response);
            }
            
            // Parse the hex map text
            ParsedHexMapData parsedData = hexCampaignMapService.parseHexMap(mapText);
            
            // Validate the parsed data
            List<String> validationErrors = hexCampaignMapService.validateHexMap(parsedData);
            
            // Convert to map for JSON serialization
            Map<String, Object> mapData = hexCampaignMapService.convertToMap(parsedData);
            
            response.put("success", true);
            response.put("data", mapData);
            response.put("validationErrors", validationErrors);
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "Parse error: " + e.getMessage());
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Generate hex map text from JSON data structure
     * 
     * POST /api/hex-campaign-maps/generate-text
     * Body: { header: {...}, mapDefinition: {...}, hexGrid: [...], locations: [...] }
     * 
     * Returns: { "success": true, "mapText": "## HEADER\n..." }
     */
    @PostMapping("/generate-text")
    public ResponseEntity<Map<String, Object>> generateHexMapText(@RequestBody Map<String, Object> mapData) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            if (mapData == null) {
                response.put("success", false);
                response.put("error", "mapData is required");
                return ResponseEntity.badRequest().body(response);
            }
            
            // Convert from Map to ParsedHexMapData
            ParsedHexMapData parsedData = hexCampaignMapService.convertFromMap(mapData);
            
            // Generate ANTLR text format
            String mapText = hexCampaignMapService.generateHexMapText(parsedData);
            
            response.put("success", true);
            response.put("mapText", mapText);
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "Generation error: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Generate a complete procedural world
     * 
     * POST /api/hex-campaign-maps/generate-world
     * Body: { "width": 40, "height": 30, "theme": "BALANCED", "seed": 12345, ... }
     * 
     * Returns: { "success": true, "worldData": {...}, "mapText": "..." }
     */
    @PostMapping("/generate-world")
    public ResponseEntity<Map<String, Object>> generateWorld(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Build configuration from request
            WorldGenerationConfig.WorldGenerationConfigBuilder configBuilder = WorldGenerationConfig.builder();
            
            if (request.containsKey("width")) {
                configBuilder.width(((Number) request.get("width")).intValue());
            }
            if (request.containsKey("height")) {
                configBuilder.height(((Number) request.get("height")).intValue());
            }
            if (request.containsKey("hexScale")) {
                configBuilder.hexScale(((Number) request.get("hexScale")).intValue());
            }
            if (request.containsKey("seed")) {
                configBuilder.seed(((Number) request.get("seed")).longValue());
            }
            if (request.containsKey("worldTitle")) {
                configBuilder.worldTitle((String) request.get("worldTitle"));
            }
            if (request.containsKey("campaignName")) {
                configBuilder.campaignName((String) request.get("campaignName"));
            }
            if (request.containsKey("coordinateSystem")) {
                configBuilder.coordinateSystem((String) request.get("coordinateSystem"));
            }
            if (request.containsKey("currentSeason")) {
                configBuilder.currentSeason((String) request.get("currentSeason"));
            }
            if (request.containsKey("currentDate")) {
                configBuilder.currentDate((String) request.get("currentDate"));
            }
            
            // Enum parameters
            if (request.containsKey("theme")) {
                String themeStr = (String) request.get("theme");
                configBuilder.theme(WorldGenerationConfig.WorldTheme.valueOf(themeStr.toUpperCase().replace('-', '_')));
            }
            if (request.containsKey("civilizationDensity")) {
                String densityStr = (String) request.get("civilizationDensity");
                configBuilder.civilizationDensity(
                    WorldGenerationConfig.CivilizationDensity.valueOf(densityStr.toUpperCase()));
            }
            if (request.containsKey("magicLevel")) {
                String magicStr = (String) request.get("magicLevel");
                configBuilder.magicLevel(WorldGenerationConfig.MagicLevel.valueOf(magicStr.toUpperCase()));
            }
            if (request.containsKey("dangerLevel")) {
                String dangerStr = (String) request.get("dangerLevel");
                configBuilder.dangerLevel(WorldGenerationConfig.DangerLevel.valueOf(dangerStr.toUpperCase()));
            }
            
            // Terrain parameters
            if (request.containsKey("terrainRoughness")) {
                configBuilder.terrainRoughness(((Number) request.get("terrainRoughness")).doubleValue());
            }
            if (request.containsKey("moistureLevel")) {
                configBuilder.moistureLevel(((Number) request.get("moistureLevel")).doubleValue());
            }
            if (request.containsKey("temperatureVariation")) {
                configBuilder.temperatureVariation(((Number) request.get("temperatureVariation")).doubleValue());
            }
            
            // Settlement parameters
            if (request.containsKey("minCities")) {
                configBuilder.minCities(((Number) request.get("minCities")).intValue());
            }
            if (request.containsKey("maxCities")) {
                configBuilder.maxCities(((Number) request.get("maxCities")).intValue());
            }
            if (request.containsKey("minVillages")) {
                configBuilder.minVillages(((Number) request.get("minVillages")).intValue());
            }
            if (request.containsKey("maxVillages")) {
                configBuilder.maxVillages(((Number) request.get("maxVillages")).intValue());
            }
            
            // Faction parameters
            if (request.containsKey("minFactions")) {
                configBuilder.minFactions(((Number) request.get("minFactions")).intValue());
            }
            if (request.containsKey("maxFactions")) {
                configBuilder.maxFactions(((Number) request.get("maxFactions")).intValue());
            }
            
            // Feature density parameters
            if (request.containsKey("poiDensity")) {
                configBuilder.poiDensity(((Number) request.get("poiDensity")).doubleValue());
            }
            if (request.containsKey("ruinDensity")) {
                configBuilder.ruinDensity(((Number) request.get("ruinDensity")).doubleValue());
            }
            if (request.containsKey("dungeonDensity")) {
                configBuilder.dungeonDensity(((Number) request.get("dungeonDensity")).doubleValue());
            }
            
            WorldGenerationConfig config = configBuilder.build();
            
            // Generate the world
            ParsedHexMapData worldData = worldGeneratorService.generateWorld(config);
            
            // Convert to map for JSON
            Map<String, Object> worldDataMap = hexCampaignMapService.convertToMap(worldData);
            
            // Generate text format
            String mapText = hexCampaignMapService.generateHexMapText(worldData);
            
            // Build response
            response.put("success", true);
            response.put("worldData", worldDataMap);
            response.put("mapText", mapText);
            response.put("config", buildConfigMap(config));
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
            
        } catch (IllegalArgumentException e) {
            response.put("success", false);
            response.put("error", "Invalid parameter: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "World generation error: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Generate a world with default configuration
     * 
     * POST /api/hex-campaign-maps/generate-world/default
     * Body: (optional) { "seed": 12345 }
     * 
     * Returns: { "success": true, "worldData": {...}, "mapText": "..." }
     */
    @PostMapping("/generate-world/default")
    public ResponseEntity<Map<String, Object>> generateDefaultWorld(@RequestBody(required = false) Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            WorldGenerationConfig.WorldGenerationConfigBuilder configBuilder = WorldGenerationConfig.builder();
            
            // Apply seed if provided
            if (request != null && request.containsKey("seed")) {
                configBuilder.seed(((Number) request.get("seed")).longValue());
            }
            
            WorldGenerationConfig config = configBuilder.build();
            
            // Generate the world
            ParsedHexMapData worldData = worldGeneratorService.generateWorld(config);
            
            // Convert to map for JSON
            Map<String, Object> worldDataMap = hexCampaignMapService.convertToMap(worldData);
            
            // Generate text format
            String mapText = hexCampaignMapService.generateHexMapText(worldData);
            
            response.put("success", true);
            response.put("worldData", worldDataMap);
            response.put("mapText", mapText);
            response.put("config", buildConfigMap(config));
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "World generation error: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get world generation configuration options
     * 
     * GET /api/hex-campaign-maps/generation-options
     * 
     * Returns: { "themes": [...], "densities": [...], ... }
     */
    @GetMapping("/generation-options")
    public ResponseEntity<Map<String, Object>> getGenerationOptions() {
        Map<String, Object> options = new HashMap<>();
        
        // Themes
        List<Map<String, String>> themes = new ArrayList<>();
        for (WorldGenerationConfig.WorldTheme theme : WorldGenerationConfig.WorldTheme.values()) {
            Map<String, String> themeInfo = new HashMap<>();
            themeInfo.put("value", theme.name());
            themeInfo.put("label", formatEnumName(theme.name()));
            themes.add(themeInfo);
        }
        options.put("themes", themes);
        
        // Civilization Densities
        List<Map<String, Object>> densities = new ArrayList<>();
        for (WorldGenerationConfig.CivilizationDensity density : WorldGenerationConfig.CivilizationDensity.values()) {
            Map<String, Object> densityInfo = new HashMap<>();
            densityInfo.put("value", density.name());
            densityInfo.put("label", formatEnumName(density.name()));
            densityInfo.put("multiplier", density.multiplier);
            densities.add(densityInfo);
        }
        options.put("civilizationDensities", densities);
        
        // Magic Levels
        List<Map<String, Object>> magicLevels = new ArrayList<>();
        for (WorldGenerationConfig.MagicLevel level : WorldGenerationConfig.MagicLevel.values()) {
            Map<String, Object> levelInfo = new HashMap<>();
            levelInfo.put("value", level.name());
            levelInfo.put("label", formatEnumName(level.name()));
            levelInfo.put("multiplier", level.multiplier);
            magicLevels.add(levelInfo);
        }
        options.put("magicLevels", magicLevels);
        
        // Danger Levels
        List<Map<String, Object>> dangerLevels = new ArrayList<>();
        for (WorldGenerationConfig.DangerLevel level : WorldGenerationConfig.DangerLevel.values()) {
            Map<String, Object> levelInfo = new HashMap<>();
            levelInfo.put("value", level.name());
            levelInfo.put("label", formatEnumName(level.name()));
            levelInfo.put("multiplier", level.multiplier);
            dangerLevels.add(levelInfo);
        }
        options.put("dangerLevels", dangerLevels);
        
        // Default ranges
        Map<String, Object> defaults = new HashMap<>();
        defaults.put("width", 30);
        defaults.put("height", 20);
        defaults.put("hexScale", 6);
        defaults.put("minCities", 2);
        defaults.put("maxCities", 6);
        defaults.put("minVillages", 5);
        defaults.put("maxVillages", 15);
        defaults.put("minFactions", 2);
        defaults.put("maxFactions", 5);
        defaults.put("terrainRoughness", 0.5);
        defaults.put("moistureLevel", 0.5);
        defaults.put("temperatureVariation", 0.5);
        defaults.put("poiDensity", 0.15);
        defaults.put("ruinDensity", 0.05);
        defaults.put("dungeonDensity", 0.03);
        options.put("defaults", defaults);
        
        return ResponseEntity.ok(options);
    }

    /**
     * Validate hex map text without fully parsing
     * 
     * POST /api/hex-campaign-maps/validate
     * Body: { "mapText": "## HEADER\n..." }
     * 
     * Returns: { "valid": true/false, "errors": [...] }
     */
    @PostMapping("/validate")
    public ResponseEntity<Map<String, Object>> validateHexMap(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String mapText = request.get("mapText");
            if (mapText == null || mapText.trim().isEmpty()) {
                response.put("valid", false);
                response.put("errors", List.of("mapText is required"));
                return ResponseEntity.badRequest().body(response);
            }
            
            // Parse the hex map text
            ParsedHexMapData parsedData = hexCampaignMapService.parseHexMap(mapText);
            
            // Validate the parsed data
            List<String> errors = hexCampaignMapService.validateHexMap(parsedData);
            
            response.put("valid", errors.isEmpty());
            response.put("errors", errors);
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("valid", false);
            response.put("errors", List.of("Parse error: " + e.getMessage()));
            return ResponseEntity.ok(response);
        }
    }

    /**
     * Parse and validate in one call
     * 
     * POST /api/hex-campaign-maps/parse-and-validate
     * Body: { "mapText": "## HEADER\n..." }
     * 
     * Returns: { "success": true, "valid": true, "data": {...}, "validationErrors": [] }
     */
    @PostMapping("/parse-and-validate")
    public ResponseEntity<Map<String, Object>> parseAndValidate(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String mapText = request.get("mapText");
            if (mapText == null || mapText.trim().isEmpty()) {
                response.put("success", false);
                response.put("valid", false);
                response.put("error", "mapText is required");
                return ResponseEntity.badRequest().body(response);
            }
            
            // Parse the hex map text
            ParsedHexMapData parsedData = hexCampaignMapService.parseHexMap(mapText);
            
            // Validate the parsed data
            List<String> validationErrors = hexCampaignMapService.validateHexMap(parsedData);
            
            // Convert to map for JSON serialization
            Map<String, Object> mapData = hexCampaignMapService.convertToMap(parsedData);
            
            response.put("success", true);
            response.put("valid", validationErrors.isEmpty());
            response.put("data", mapData);
            response.put("validationErrors", validationErrors);
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("valid", false);
            response.put("error", "Parse error: " + e.getMessage());
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Create a template hex map
     * 
     * POST /api/hex-campaign-maps/template
     * Body: { "width": 10, "height": 10, "coordinateSystem": "offset-odd-r" }
     * 
     * Returns: { "success": true, "template": {...} }
     */
    @PostMapping("/template")
    public ResponseEntity<Map<String, Object>> createTemplate(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            Integer width = (Integer) request.getOrDefault("width", 10);
            Integer height = (Integer) request.getOrDefault("height", 10);
            String coordinateSystem = (String) request.getOrDefault("coordinateSystem", "offset-odd-r");
            
            // Create a simple template
            ParsedHexMapData template = new ParsedHexMapData();
            
            // Set header
            ParsedHexMapData.HexMapHeader header = new ParsedHexMapData.HexMapHeader();
            header.setTitle("New Hex Map");
            header.setCampaign("Campaign");
            header.setCreated(Instant.now().toString());
            template.setHeader(header);
            
            // Set map definition
            ParsedHexMapData.HexMapDefinition mapDef = new ParsedHexMapData.HexMapDefinition();
            mapDef.setCoordinateSystem(coordinateSystem);
            mapDef.setWidth(width);
            mapDef.setHeight(height);
            template.setMapDefinition(mapDef);
            
            // Create empty grid
            List<List<String>> grid = new ArrayList<>();
            for (int y = 0; y < height; y++) {
                List<String> row = new ArrayList<>();
                for (int x = 0; x < width; x++) {
                    row.add("?");
                }
                grid.add(row);
            }
            template.setHexGrid(grid);
            
            // Convert to map
            Map<String, Object> templateData = hexCampaignMapService.convertToMap(template);
            
            response.put("success", true);
            response.put("template", templateData);
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "Template creation error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get grammar information
     * 
     * GET /api/hex-campaign-maps/grammar-info
     * 
     * Returns: { "terrainCodes": [...], "coordinateSystems": [...], ... }
     */
    @GetMapping("/grammar-info")
    public ResponseEntity<Map<String, Object>> getGrammarInfo() {
        Map<String, Object> info = new HashMap<>();
        
        // Build terrain codes map
        Map<String, String> terrainCodes = new HashMap<>();
        terrainCodes.put("P", "Plains/Grassland");
        terrainCodes.put("F", "Forest");
        terrainCodes.put("M", "Mountain");
        terrainCodes.put("H", "Hills");
        terrainCodes.put("D", "Desert");
        terrainCodes.put("S", "Swamp");
        terrainCodes.put("W", "Water/Ocean");
        terrainCodes.put("R", "River");
        terrainCodes.put("T", "Tundra");
        terrainCodes.put("J", "Jungle");
        terrainCodes.put("C", "City/Settlement");
        terrainCodes.put("V", "Village");
        terrainCodes.put("r", "Ruins");
        terrainCodes.put("d", "Dungeon entrance");
        terrainCodes.put("X", "Special/Points of Interest");
        terrainCodes.put(".", "Road/Path");
        terrainCodes.put("?", "Unexplored/Unknown");
        
        info.put("terrainCodes", terrainCodes);
        
        info.put("coordinateSystems", List.of(
            "offset-odd-r",
            "offset-even-r",
            "axial",
            "cube"
        ));
        
        info.put("sections", List.of(
            "HEADER",
            "MAP_DEFINITION",
            "HEX_GRID",
            "LOCATIONS",
            "POINTS_OF_INTEREST",
            "CONNECTIONS",
            "BLOCKERS",
            "EVENTS",
            "ENCOUNTERS",
            "WEATHER",
            "RESOURCES",
            "TIME_CALENDAR",
            "VISIBILITY",
            "TRAVEL_MODIFIERS",
            "TACTICAL_INFO",
            "MAGICAL_FEATURES",
            "FACTIONS",
            "REGIONS",
            "METADATA"
        ));
        
        return ResponseEntity.ok(info);
    }

    // Helper methods
    
    private Map<String, Object> buildConfigMap(WorldGenerationConfig config) {
        Map<String, Object> configMap = new HashMap<>();
        configMap.put("width", config.getWidth());
        configMap.put("height", config.getHeight());
        configMap.put("hexScale", config.getHexScale());
        configMap.put("seed", config.getSeed());
        configMap.put("theme", config.getTheme().name());
        configMap.put("civilizationDensity", config.getCivilizationDensity().name());
        configMap.put("magicLevel", config.getMagicLevel().name());
        configMap.put("dangerLevel", config.getDangerLevel().name());
        configMap.put("terrainRoughness", config.getTerrainRoughness());
        configMap.put("moistureLevel", config.getMoistureLevel());
        configMap.put("temperatureVariation", config.getTemperatureVariation());
        return configMap;
    }
    
    private String formatEnumName(String enumName) {
        // Convert SNAKE_CASE to Title Case
        String[] words = enumName.split("_");
        return Arrays.stream(words)
                .map(word -> word.substring(0, 1).toUpperCase() + word.substring(1).toLowerCase())
                .collect(Collectors.joining(" "));
    }
}
