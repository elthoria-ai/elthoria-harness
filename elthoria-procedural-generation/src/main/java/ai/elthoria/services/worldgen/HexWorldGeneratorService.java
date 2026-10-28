package ai.elthoria.services.worldgen;

import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.models.dto.ParsedHexMapData.*;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Main orchestrator for hex world generation
 * Implements the hybrid generation strategy combining multiple approaches
 */
@Service
public class HexWorldGeneratorService {
    
    /**
     * Generate a complete hex world
     */
    public ParsedHexMapData generateWorld(WorldGenerationConfig config) {
        System.out.println("Starting world generation with seed: " + config.getSeed());
        
        // Phase 1: Terrain Generation (Strategy 1 - Procedural)
        System.out.println("Phase 1: Generating terrain...");
        TerrainGenerator terrainGen = new TerrainGenerator(config);
        terrainGen.generate();
        
        // Phase 1b: Hydrology (Strategy 1 - Simulation)
        System.out.println("Phase 1b: Simulating rivers...");
        HydrologySimulator hydrology = new HydrologySimulator(terrainGen, config);
        hydrology.generateRivers();
        
        // Initialize name generator
        NameGenerator nameGen = new NameGenerator(config.getSeed());
        
        // Phase 2: Region Generation (Strategy 2 + 4 - Templates + Constraints)
        System.out.println("Phase 2: Creating regions...");
        RegionGenerator regionGen = new RegionGenerator(terrainGen, hydrology, config, nameGen);
        regionGen.generateRegions();
        
        // Phase 3: Settlement Placement (Strategy 3 elements - Resource-based)
        System.out.println("Phase 3: Placing settlements...");
        SettlementGenerator settlementGen = new SettlementGenerator(
            terrainGen, hydrology, regionGen, config, nameGen);
        settlementGen.generateSettlements();
        
        // Phase 4: Generate factions
        System.out.println("Phase 4: Creating factions...");
        FactionGenerator factionGen = new FactionGenerator(
            regionGen, settlementGen, config, nameGen);
        factionGen.generateFactions();
        
        // Phase 5: Generate connections (roads)
        System.out.println("Phase 5: Building road network...");
        ConnectionGenerator connectionGen = new ConnectionGenerator(
            terrainGen, settlementGen, config, nameGen);
        connectionGen.generateConnections();
        
        // Phase 6: Populate details (POIs, resources, events)
        System.out.println("Phase 6: Adding points of interest...");
        DetailPopulator detailGen = new DetailPopulator(
            terrainGen, hydrology, regionGen, settlementGen, config, nameGen);
        detailGen.populateDetails();
        
        // Assemble final parsed data
        System.out.println("Assembling world data...");
        ParsedHexMapData worldData = assembleWorldData(
            config, terrainGen, hydrology, regionGen, settlementGen,
            factionGen, connectionGen, detailGen, nameGen);
        
        System.out.println("World generation complete!");
        return worldData;
    }
    
    /**
     * Assemble all generated data into ParsedHexMapData format
     */
    private ParsedHexMapData assembleWorldData(
            WorldGenerationConfig config,
            TerrainGenerator terrainGen,
            HydrologySimulator hydrology,
            RegionGenerator regionGen,
            SettlementGenerator settlementGen,
            FactionGenerator factionGen,
            ConnectionGenerator connectionGen,
            DetailPopulator detailGen,
            NameGenerator nameGen) {
        
        ParsedHexMapData data = new ParsedHexMapData();
        
        // Header
        data.setHeader(createHeader(config));
        
        // Map Definition
        data.setMapDefinition(createMapDefinition(config));
        
        // Hex Grid
        data.setHexGrid(createHexGrid(terrainGen, settlementGen));
        
        // Locations (Cities and Villages)
        data.setLocations(createLocations(settlementGen, factionGen));
        
        // Points of Interest
        data.setPointsOfInterest(detailGen.getPointsOfInterest());
        
        // Connections (Roads)
        data.setConnections(connectionGen.getConnections());
        
        // Blockers
        data.setBlockers(detailGen.getBlockers());
        
        // Resources
        data.setResources(detailGen.getResources());
        
        // Regions
        data.setRegions(createRegions(regionGen, factionGen));
        
        // Factions
        data.setFactions(createFactions(factionGen));
        
        // Events (optional, can be empty for now)
        data.setEvents(new HashMap<>());
        
        // Encounters
        data.setEncounters(detailGen.getEncounters());
        
        // Weather (optional)
        data.setWeather(new HashMap<>());
        
        return data;
    }
    
    /**
     * Create header section
     */
    private HexMapHeader createHeader(WorldGenerationConfig config) {
        HexMapHeader header = new HexMapHeader();
        header.setTitle(config.getWorldTitle());
        header.setCampaign(config.getCampaignName());
        
        // Set current date/time
        LocalDateTime now = LocalDateTime.now();
        header.setCreated(now.format(DateTimeFormatter.ISO_DATE_TIME));
        
        // Scale
        ScaleInfo scale = new ScaleInfo(config.getHexScale(), "miles");
        header.setScale(scale);
        
        header.setSeason(config.getCurrentSeason());
        header.setDate(config.getCurrentDate());
        
        return header;
    }
    
    /**
     * Create map definition section
     */
    private HexMapDefinition createMapDefinition(WorldGenerationConfig config) {
        HexMapDefinition mapDef = new HexMapDefinition();
        mapDef.setCoordinateSystem(config.getCoordinateSystem());
        mapDef.setWidth(config.getWidth());
        mapDef.setHeight(config.getHeight());
        return mapDef;
    }
    
    /**
     * Create hex grid with terrain
     */
    private List<List<String>> createHexGrid(TerrainGenerator terrainGen,
                                              SettlementGenerator settlementGen) {
        List<List<String>> grid = new ArrayList<>();
        String[][] terrain = terrainGen.getTerrain();
        Map<String, SettlementGenerator.Settlement> settlements = settlementGen.getHexToSettlement();
        
        for (int y = 0; y < terrain.length; y++) {
            List<String> row = new ArrayList<>();
            for (int x = 0; x < terrain[y].length; x++) {
                String coord = x + "," + y;
                
                // Check if there's a settlement here
                if (settlements.containsKey(coord)) {
                    SettlementGenerator.Settlement settlement = settlements.get(coord);
                    row.add(settlement.getType().equals("city") ? "C" : "V");
                } else {
                    row.add(terrain[y][x]);
                }
            }
            grid.add(row);
        }
        
        return grid;
    }
    
    /**
     * Create locations from settlements
     */
    private Map<String, HexLocation> createLocations(SettlementGenerator settlementGen,
                                                      FactionGenerator factionGen) {
        Map<String, HexLocation> locations = new HashMap<>();
        
        int idCounter = 1;
        for (SettlementGenerator.Settlement settlement : settlementGen.getAllSettlements()) {
            HexLocation location = new HexLocation();
            location.setId("loc_" + idCounter++);
            location.setCoordinate(settlement.getCoordinate());
            location.setName(settlement.getName());
            location.setType(settlement.getType());
            location.setDescription(settlement.getDescription());
            location.setPopulation(settlement.getPopulation());
            location.setNotableNpcs(settlement.getNotableNpcs());
            location.setServices(settlement.getServices());
            location.setDangerLevel(settlement.getDangerLevel());
            location.setAccessibility(settlement.getAccessibility());
            
            // Set faction control if available
            if (settlement.getFactionControl() != null) {
                location.setFactionControl(settlement.getFactionControl());
            }
            
            locations.put(location.getId(), location);
        }
        
        return locations;
    }
    
    /**
     * Create regions
     */
    private Map<String, Region> createRegions(RegionGenerator regionGen,
                                              FactionGenerator factionGen) {
        Map<String, Region> regions = new HashMap<>();
        
        for (RegionGenerator.GeneratedRegion genRegion : regionGen.getRegions()) {
            Region region = new Region();
            region.setId(genRegion.getId());
            region.setName(genRegion.getName());
            region.setDescription(genRegion.getDescription());
            region.setHexes(genRegion.getHexes());
            region.setTerrainType(genRegion.getTerrainType());
            region.setClimate(genRegion.getClimate());
            region.setDangerLevel(genRegion.getDangerLevel());
            
            // Set ruler if available
            if (genRegion.getRuler() != null) {
                region.setRuler(genRegion.getRuler());
            }
            
            regions.put(region.getId(), region);
        }
        
        return regions;
    }
    
    /**
     * Create factions
     */
    private Map<String, Faction> createFactions(FactionGenerator factionGen) {
        Map<String, Faction> factions = new HashMap<>();
        
        for (FactionGenerator.GeneratedFaction genFaction : factionGen.getFactions()) {
            Faction faction = new Faction();
            faction.setId(genFaction.getId());
            faction.setName(genFaction.getName());
            faction.setDescription(genFaction.getDescription());
            faction.setTerritory(genFaction.getTerritory());
            faction.setAlignment(genFaction.getAlignment());
            faction.setRelationships(genFaction.getRelationships());
            faction.setGoals(genFaction.getGoals());
            faction.setInfluence(genFaction.getInfluence());
            
            factions.put(faction.getId(), faction);
        }
        
        return factions;
    }
}
