package ai.elthoria.services;

import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.models.dto.ParsedHexMapData.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.*;

/**
 * Service for parsing, generating, and managing hex campaign maps using the HexMap grammar.
 * Uses HexMapParserService for ANTLR-based parsing.
 */
@Service
public class HexCampaignMapService {

    @Autowired
    private HexMapParserService hexMapParserService;

    /**
     * Parse a hex campaign map from text format using ANTLR
     */
    public ParsedHexMapData parseHexMap(String mapText) throws IOException {
        return hexMapParserService.parseHexMapText(mapText);
    }

    /**
     * Convert from Map structure (JSON) back to ParsedHexMapData
     */
    @SuppressWarnings("unchecked")
    public ParsedHexMapData convertFromMap(Map<String, Object> data) {
        ParsedHexMapData result = new ParsedHexMapData();
        
        // Convert header
        if (data.containsKey("header")) {
            Map<String, Object> headerMap = (Map<String, Object>) data.get("header");
            HexMapHeader header = new HexMapHeader();
            if (headerMap.containsKey("title")) header.setTitle((String) headerMap.get("title"));
            if (headerMap.containsKey("created")) header.setCreated((String) headerMap.get("created"));
            if (headerMap.containsKey("campaign")) header.setCampaign((String) headerMap.get("campaign"));
            if (headerMap.containsKey("scale")) {
                Map<String, Object> scaleMap = (Map<String, Object>) headerMap.get("scale");
                Integer value = ((Number) scaleMap.get("value")).intValue();
                String unit = (String) scaleMap.get("unit");
                header.setScale(new ScaleInfo(value, unit));
            }
            if (headerMap.containsKey("season")) header.setSeason((String) headerMap.get("season"));
            if (headerMap.containsKey("date")) header.setDate((String) headerMap.get("date"));
            result.setHeader(header);
        }
        
        // Convert map definition
        if (data.containsKey("mapDefinition")) {
            Map<String, Object> mapDefMap = (Map<String, Object>) data.get("mapDefinition");
            HexMapDefinition mapDef = new HexMapDefinition();
            if (mapDefMap.containsKey("coordinateSystem")) mapDef.setCoordinateSystem((String) mapDefMap.get("coordinateSystem"));
            if (mapDefMap.containsKey("width")) mapDef.setWidth(((Number) mapDefMap.get("width")).intValue());
            if (mapDefMap.containsKey("height")) mapDef.setHeight(((Number) mapDefMap.get("height")).intValue());
            result.setMapDefinition(mapDef);
        }
        
        // Convert hex grid
        if (data.containsKey("hexGrid")) {
            List<List<String>> grid = (List<List<String>>) data.get("hexGrid");
            result.setHexGrid(grid);
        }
        
        // Convert locations (from List to Map)
        if (data.containsKey("locations")) {
            List<Map<String, Object>> locationsList = (List<Map<String, Object>>) data.get("locations");
            Map<String, HexLocation> locations = new HashMap<>();
            for (Map<String, Object> locMap : locationsList) {
                HexLocation location = new HexLocation();
                if (locMap.containsKey("id")) location.setId((String) locMap.get("id"));
                if (locMap.containsKey("coordinate")) location.setCoordinate((String) locMap.get("coordinate"));
                if (locMap.containsKey("name")) location.setName((String) locMap.get("name"));
                if (locMap.containsKey("type")) location.setType((String) locMap.get("type"));
                if (locMap.containsKey("description")) location.setDescription((String) locMap.get("description"));
                if (locMap.containsKey("population")) location.setPopulation(((Number) locMap.get("population")).intValue());
                if (locMap.containsKey("notableNpcs")) location.setNotableNpcs((List<String>) locMap.get("notableNpcs"));
                if (locMap.containsKey("quests")) location.setQuests((List<String>) locMap.get("quests"));
                if (locMap.containsKey("services")) location.setServices((List<String>) locMap.get("services"));
                if (locMap.containsKey("dangerLevel")) location.setDangerLevel(((Number) locMap.get("dangerLevel")).intValue());
                if (locMap.containsKey("factionControl")) location.setFactionControl((String) locMap.get("factionControl"));
                if (locMap.containsKey("accessibility")) location.setAccessibility((String) locMap.get("accessibility"));
                if (locMap.containsKey("resources")) location.setResources((List<String>) locMap.get("resources"));
                if (locMap.containsKey("magicalProperties")) location.setMagicalProperties((List<String>) locMap.get("magicalProperties"));
                if (locMap.containsKey("history")) location.setHistory((String) locMap.get("history"));
                if (locMap.containsKey("rumor")) location.setRumor((String) locMap.get("rumor"));
                locations.put(location.getId(), location);
            }
            result.setLocations(locations);
        }
        
        // Convert points of interest (from List to Map)
        if (data.containsKey("pointsOfInterest")) {
            List<Map<String, Object>> poisList = (List<Map<String, Object>>) data.get("pointsOfInterest");
            Map<String, PointOfInterest> pois = new HashMap<>();
            for (Map<String, Object> poiMap : poisList) {
                PointOfInterest poi = new PointOfInterest();
                if (poiMap.containsKey("id")) poi.setId((String) poiMap.get("id"));
                if (poiMap.containsKey("name")) poi.setName((String) poiMap.get("name"));
                if (poiMap.containsKey("coordinate")) poi.setCoordinate((String) poiMap.get("coordinate"));
                if (poiMap.containsKey("poiType")) poi.setPoiType((String) poiMap.get("poiType"));
                if (poiMap.containsKey("categories")) poi.setCategories((List<String>) poiMap.get("categories"));
                if (poiMap.containsKey("description")) poi.setDescription((String) poiMap.get("description"));
                pois.put(poi.getId(), poi);
            }
            result.setPointsOfInterest(pois);
        }
        
        // Convert connections (from List to Map)
        if (data.containsKey("connections")) {
            List<Map<String, Object>> connectionsList = (List<Map<String, Object>>) data.get("connections");
            Map<String, Connection> connections = new HashMap<>();
            for (Map<String, Object> connMap : connectionsList) {
                Connection connection = new Connection();
                if (connMap.containsKey("id")) connection.setId((String) connMap.get("id"));
                if (connMap.containsKey("from")) connection.setFrom((String) connMap.get("from"));
                if (connMap.containsKey("to")) connection.setTo((String) connMap.get("to"));
                if (connMap.containsKey("type")) connection.setType((String) connMap.get("type"));
                if (connMap.containsKey("travelTime")) connection.setTravelTime((String) connMap.get("travelTime"));
                if (connMap.containsKey("difficulty")) connection.setDifficulty((String) connMap.get("difficulty"));
                if (connMap.containsKey("condition")) connection.setCondition((String) connMap.get("condition"));
                if (connMap.containsKey("encounterRate")) connection.setEncounterRate((String) connMap.get("encounterRate"));
                connections.put(connection.getId(), connection);
            }
            result.setConnections(connections);
        }
        
        // Convert blockers (from List to Map)
        if (data.containsKey("blockers")) {
            List<Map<String, Object>> blockersList = (List<Map<String, Object>>) data.get("blockers");
            Map<String, Blocker> blockers = new HashMap<>();
            for (Map<String, Object> blockerMap : blockersList) {
                Blocker blocker = new Blocker();
                if (blockerMap.containsKey("id")) blocker.setId((String) blockerMap.get("id"));
                if (blockerMap.containsKey("name")) blocker.setName((String) blockerMap.get("name"));
                if (blockerMap.containsKey("blockerType")) blocker.setBlockerType((String) blockerMap.get("blockerType"));
                if (blockerMap.containsKey("description")) blocker.setDescription((String) blockerMap.get("description"));
                if (blockerMap.containsKey("hexes")) blocker.setHexes((List<String>) blockerMap.get("hexes"));
                if (blockerMap.containsKey("directions")) blocker.setDirections((List<String>) blockerMap.get("directions"));
                if (blockerMap.containsKey("passConditions")) blocker.setPassConditions((List<String>) blockerMap.get("passConditions"));
                if (blockerMap.containsKey("severity")) blocker.setSeverity((String) blockerMap.get("severity"));
                if (blockerMap.containsKey("bypassMethods")) blocker.setBypassMethods((List<String>) blockerMap.get("bypassMethods"));
                blockers.put(blocker.getId(), blocker);
            }
            result.setBlockers(blockers);
        }
        
        // Convert events (from List to Map)
        if (data.containsKey("events")) {
            List<Map<String, Object>> eventsList = (List<Map<String, Object>>) data.get("events");
            Map<String, Event> events = new HashMap<>();
            for (Map<String, Object> eventMap : eventsList) {
                Event event = new Event();
                if (eventMap.containsKey("id")) event.setId((String) eventMap.get("id"));
                if (eventMap.containsKey("name")) event.setName((String) eventMap.get("name"));
                if (eventMap.containsKey("eventType")) event.setEventType((String) eventMap.get("eventType"));
                if (eventMap.containsKey("description")) event.setDescription((String) eventMap.get("description"));
                if (eventMap.containsKey("hexes")) event.setHexes((List<String>) eventMap.get("hexes"));
                if (eventMap.containsKey("trigger")) event.setTrigger((String) eventMap.get("trigger"));
                if (eventMap.containsKey("scheduledTime")) event.setScheduledTime((String) eventMap.get("scheduledTime"));
                if (eventMap.containsKey("duration")) event.setDuration((String) eventMap.get("duration"));
                if (eventMap.containsKey("frequency")) event.setFrequency((String) eventMap.get("frequency"));
                if (eventMap.containsKey("conditions")) event.setConditions((List<String>) eventMap.get("conditions"));
                if (eventMap.containsKey("effects")) event.setEffects((List<String>) eventMap.get("effects"));
                if (eventMap.containsKey("outcome")) event.setOutcome((String) eventMap.get("outcome"));
                if (eventMap.containsKey("repeating")) event.setRepeating((Boolean) eventMap.get("repeating"));
                if (eventMap.containsKey("questRelated")) event.setQuestRelated((List<String>) eventMap.get("questRelated"));
                if (eventMap.containsKey("participants")) event.setParticipants((List<String>) eventMap.get("participants"));
                events.put(event.getId(), event);
            }
            result.setEvents(events);
        }
        
        // Convert encounters (from List to Map)
        if (data.containsKey("encounters")) {
            List<Map<String, Object>> encountersList = (List<Map<String, Object>>) data.get("encounters");
            Map<String, EncounterTable> encounters = new HashMap<>();
            for (Map<String, Object> encMap : encountersList) {
                EncounterTable encounter = new EncounterTable();
                if (encMap.containsKey("id")) encounter.setId((String) encMap.get("id"));
                if (encMap.containsKey("hexes")) encounter.setHexes((List<String>) encMap.get("hexes"));
                if (encMap.containsKey("encounters")) encounter.setEncounters((List<String>) encMap.get("encounters"));
                encounters.put(encounter.getId(), encounter);
            }
            result.setEncounters(encounters);
        }
        
        // Convert weather (from List to Map)
        if (data.containsKey("weather")) {
            List<Map<String, Object>> weatherList = (List<Map<String, Object>>) data.get("weather");
            Map<String, Weather> weather = new HashMap<>();
            for (Map<String, Object> weatherMap : weatherList) {
                Weather w = new Weather();
                if (weatherMap.containsKey("id")) w.setId((String) weatherMap.get("id"));
                if (weatherMap.containsKey("name")) w.setName((String) weatherMap.get("name"));
                if (weatherMap.containsKey("weatherType")) w.setWeatherType((String) weatherMap.get("weatherType"));
                if (weatherMap.containsKey("hexes")) w.setHexes((List<String>) weatherMap.get("hexes"));
                if (weatherMap.containsKey("seasons")) w.setSeasons((List<String>) weatherMap.get("seasons"));
                if (weatherMap.containsKey("duration")) w.setDuration((String) weatherMap.get("duration"));
                if (weatherMap.containsKey("intensity")) w.setIntensity(((Number) weatherMap.get("intensity")).intValue());
                if (weatherMap.containsKey("travelImpact")) w.setTravelImpact((String) weatherMap.get("travelImpact"));
                if (weatherMap.containsKey("visibilityImpact")) w.setVisibilityImpact((String) weatherMap.get("visibilityImpact"));
                if (weatherMap.containsKey("encounterModifier")) w.setEncounterModifier((String) weatherMap.get("encounterModifier"));
                if (weatherMap.containsKey("damage")) w.setDamage((String) weatherMap.get("damage"));
                if (weatherMap.containsKey("specialEffects")) w.setSpecialEffects((List<String>) weatherMap.get("specialEffects"));
                weather.put(w.getId(), w);
            }
            result.setWeather(weather);
        }
        
        // Convert resources (from List to Map)
        if (data.containsKey("resources")) {
            List<Map<String, Object>> resourcesList = (List<Map<String, Object>>) data.get("resources");
            Map<String, Resource> resources = new HashMap<>();
            for (Map<String, Object> resourceMap : resourcesList) {
                Resource resource = new Resource();
                if (resourceMap.containsKey("id")) resource.setId((String) resourceMap.get("id"));
                if (resourceMap.containsKey("name")) resource.setName((String) resourceMap.get("name"));
                if (resourceMap.containsKey("resourceType")) resource.setResourceType((String) resourceMap.get("resourceType"));
                if (resourceMap.containsKey("hexes")) resource.setHexes((List<String>) resourceMap.get("hexes"));
                if (resourceMap.containsKey("abundance")) resource.setAbundance((String) resourceMap.get("abundance"));
                if (resourceMap.containsKey("quality")) resource.setQuality((String) resourceMap.get("quality"));
                if (resourceMap.containsKey("harvestDc")) resource.setHarvestDc(((Number) resourceMap.get("harvestDc")).intValue());
                if (resourceMap.containsKey("baseValue")) resource.setBaseValue((String) resourceMap.get("baseValue"));
                if (resourceMap.containsKey("renewable")) resource.setRenewable((Boolean) resourceMap.get("renewable"));
                if (resourceMap.containsKey("seasonal")) resource.setSeasonal((List<String>) resourceMap.get("seasonal"));
                if (resourceMap.containsKey("ownership")) resource.setOwnership((String) resourceMap.get("ownership"));
                if (resourceMap.containsKey("extractionMethod")) resource.setExtractionMethod((String) resourceMap.get("extractionMethod"));
                resources.put(resource.getId(), resource);
            }
            result.setResources(resources);
        }
        
        // Convert factions (from List to Map)
        if (data.containsKey("factions")) {
            List<Map<String, Object>> factionsList = (List<Map<String, Object>>) data.get("factions");
            Map<String, Faction> factions = new HashMap<>();
            for (Map<String, Object> factionMap : factionsList) {
                Faction faction = new Faction();
                if (factionMap.containsKey("id")) faction.setId((String) factionMap.get("id"));
                if (factionMap.containsKey("name")) faction.setName((String) factionMap.get("name"));
                if (factionMap.containsKey("description")) faction.setDescription((String) factionMap.get("description"));
                if (factionMap.containsKey("territory")) faction.setTerritory((List<String>) factionMap.get("territory"));
                if (factionMap.containsKey("alignment")) faction.setAlignment((String) factionMap.get("alignment"));
                factions.put(faction.getId(), faction);
            }
            result.setFactions(factions);
        }
        
        // Convert regions (from List to Map)
        if (data.containsKey("regions")) {
            List<Map<String, Object>> regionsList = (List<Map<String, Object>>) data.get("regions");
            Map<String, Region> regions = new HashMap<>();
            for (Map<String, Object> regionMap : regionsList) {
                Region region = new Region();
                if (regionMap.containsKey("id")) region.setId((String) regionMap.get("id"));
                if (regionMap.containsKey("name")) region.setName((String) regionMap.get("name"));
                if (regionMap.containsKey("description")) region.setDescription((String) regionMap.get("description"));
                if (regionMap.containsKey("hexes")) region.setHexes((List<String>) regionMap.get("hexes"));
                if (regionMap.containsKey("terrainType")) region.setTerrainType((String) regionMap.get("terrainType"));
                if (regionMap.containsKey("climate")) region.setClimate((String) regionMap.get("climate"));
                regions.put(region.getId(), region);
            }
            result.setRegions(regions);
        }
        
        return result;
    }

    /**
     * Convert parsed hex map data to generic Map structure (for JSON serialization)
     */
    public Map<String, Object> convertToMap(ParsedHexMapData parsedData) {
        Map<String, Object> result = new HashMap<>();
        
        // Header
        if (parsedData.getHeader() != null) {
            Map<String, Object> header = new HashMap<>();
            HexMapHeader h = parsedData.getHeader();
            if (h.getTitle() != null) header.put("title", h.getTitle());
            if (h.getCreated() != null) header.put("created", h.getCreated());
            if (h.getCampaign() != null) header.put("campaign", h.getCampaign());
            if (h.getScale() != null) {
                Map<String, Object> scale = new HashMap<>();
                scale.put("value", h.getScale().getValue());
                scale.put("unit", h.getScale().getUnit());
                header.put("scale", scale);
            }
            if (h.getSeason() != null) header.put("season", h.getSeason());
            if (h.getDate() != null) header.put("date", h.getDate());
            result.put("header", header);
        }
        
        // Map Definition
        if (parsedData.getMapDefinition() != null) {
            Map<String, Object> mapDef = new HashMap<>();
            HexMapDefinition md = parsedData.getMapDefinition();
            if (md.getCoordinateSystem() != null) mapDef.put("coordinateSystem", md.getCoordinateSystem());
            if (md.getWidth() != null) mapDef.put("width", md.getWidth());
            if (md.getHeight() != null) mapDef.put("height", md.getHeight());
            result.put("mapDefinition", mapDef);
        }
        
        // Hex Grid
        if (parsedData.getHexGrid() != null && !parsedData.getHexGrid().isEmpty()) {
            result.put("hexGrid", parsedData.getHexGrid());
        }
        
        // Locations
        if (!parsedData.getLocations().isEmpty()) {
            List<Map<String, Object>> locations = new ArrayList<>();
            for (Map.Entry<String, HexLocation> entry : parsedData.getLocations().entrySet()) {
                locations.add(convertLocationToMap(entry.getValue()));
            }
            result.put("locations", locations);
        }
        
        // Points of Interest
        if (!parsedData.getPointsOfInterest().isEmpty()) {
            List<Map<String, Object>> pois = new ArrayList<>();
            for (Map.Entry<String, PointOfInterest> entry : parsedData.getPointsOfInterest().entrySet()) {
                pois.add(convertPoiToMap(entry.getValue()));
            }
            result.put("pointsOfInterest", pois);
        }
        
        // Connections
        if (!parsedData.getConnections().isEmpty()) {
            List<Map<String, Object>> connections = new ArrayList<>();
            for (Map.Entry<String, Connection> entry : parsedData.getConnections().entrySet()) {
                connections.add(convertConnectionToMap(entry.getValue()));
            }
            result.put("connections", connections);
        }
        
        // Blockers
        if (!parsedData.getBlockers().isEmpty()) {
            List<Map<String, Object>> blockers = new ArrayList<>();
            for (Map.Entry<String, Blocker> entry : parsedData.getBlockers().entrySet()) {
                blockers.add(convertBlockerToMap(entry.getValue()));
            }
            result.put("blockers", blockers);
        }
        
        // Events
        if (!parsedData.getEvents().isEmpty()) {
            List<Map<String, Object>> events = new ArrayList<>();
            for (Map.Entry<String, Event> entry : parsedData.getEvents().entrySet()) {
                events.add(convertEventToMap(entry.getValue()));
            }
            result.put("events", events);
        }
        
        // Encounters
        if (!parsedData.getEncounters().isEmpty()) {
            List<Map<String, Object>> encounters = new ArrayList<>();
            for (Map.Entry<String, EncounterTable> entry : parsedData.getEncounters().entrySet()) {
                encounters.add(convertEncounterTableToMap(entry.getValue()));
            }
            result.put("encounters", encounters);
        }
        
        // Weather
        if (!parsedData.getWeather().isEmpty()) {
            List<Map<String, Object>> weather = new ArrayList<>();
            for (Map.Entry<String, Weather> entry : parsedData.getWeather().entrySet()) {
                weather.add(convertWeatherToMap(entry.getValue()));
            }
            result.put("weather", weather);
        }
        
        // Resources
        if (!parsedData.getResources().isEmpty()) {
            List<Map<String, Object>> resources = new ArrayList<>();
            for (Map.Entry<String, Resource> entry : parsedData.getResources().entrySet()) {
                resources.add(convertResourceToMap(entry.getValue()));
            }
            result.put("resources", resources);
        }
        
        // Factions
        if (!parsedData.getFactions().isEmpty()) {
            List<Map<String, Object>> factions = new ArrayList<>();
            for (Map.Entry<String, Faction> entry : parsedData.getFactions().entrySet()) {
                factions.add(convertFactionToMap(entry.getValue()));
            }
            result.put("factions", factions);
        }
        
        // Regions
        if (!parsedData.getRegions().isEmpty()) {
            List<Map<String, Object>> regions = new ArrayList<>();
            for (Map.Entry<String, Region> entry : parsedData.getRegions().entrySet()) {
                regions.add(convertRegionToMap(entry.getValue()));
            }
            result.put("regions", regions);
        }
        
        return result;
    }

    /**
     * Generate text format from parsed hex map data
     */
    public String generateHexMapText(ParsedHexMapData parsedData) {
        StringBuilder sb = new StringBuilder();

        generateHeaderSection(sb, parsedData.getHeader());
        generateMapDefinitionSection(sb, parsedData.getMapDefinition());
        generateHexGridSection(sb, parsedData.getHexGrid());
        generateLocationsSection(sb, parsedData.getLocations());
        generatePOISection(sb, parsedData.getPointsOfInterest());
        generateConnectionsSection(sb, parsedData.getConnections());
        generateBlockersSection(sb, parsedData.getBlockers());
        generateEventsSection(sb, parsedData.getEvents());
        generateEncountersSection(sb, parsedData.getEncounters());
        generateWeatherSection(sb, parsedData.getWeather());
        generateResourcesSection(sb, parsedData.getResources());
        generateRegionsSection(sb, parsedData.getRegions());
        generateFactionsSection(sb, parsedData.getFactions());
        generateTimeCalendarSection(sb, parsedData.getTimeCalendar());
        generateVisibilitySection(sb, parsedData.getVisibility());
        generateTravelModifiersSection(sb, parsedData.getTravelModifiers());
        generateTacticalInfoSection(sb, parsedData.getTacticalInfo());
        generateMagicalFeaturesSection(sb, parsedData.getMagicalFeatures());
        generateMetadataSection(sb, parsedData.getMetadata());

        return sb.toString();
    }

    /**
     * Validate hex map structure
     */
    public List<String> validateHexMap(ParsedHexMapData parsedData) {
        List<String> errors = new ArrayList<>();
        
        // Validate header
        if (parsedData.getHeader() == null || parsedData.getHeader().getTitle() == null) {
            errors.add("Missing header title");
        }
        
        // Validate map definition
        HexMapDefinition mapDef = parsedData.getMapDefinition();
        if (mapDef == null) {
            errors.add("Missing map definition section");
        } else {
            if (mapDef.getWidth() == null || mapDef.getHeight() == null) {
                errors.add("Map definition must include width and height");
            }
            if (mapDef.getCoordinateSystem() == null) {
                errors.add("Map definition must include coordinate system");
            }
        }
        
        // Validate hex grid
        List<List<String>> grid = parsedData.getHexGrid();
        if (grid == null || grid.isEmpty()) {
            errors.add("Missing hex grid section");
        } else if (mapDef != null && mapDef.getHeight() != null && mapDef.getWidth() != null) {
            int expectedHeight = mapDef.getHeight();
            int expectedWidth = mapDef.getWidth();
            
            if (grid.size() != expectedHeight) {
                errors.add("Grid height mismatch: expected " + expectedHeight + ", got " + grid.size());
            }
            
            for (int i = 0; i < grid.size(); i++) {
                if (grid.get(i).size() != expectedWidth) {
                    errors.add("Grid row " + i + " width mismatch: expected " + expectedWidth + 
                               ", got " + grid.get(i).size());
                }
            }
        }
        
        // Validate locations have valid coordinates
        for (HexLocation loc : parsedData.getLocations().values()) {
            if (loc.getCoordinate() == null || loc.getCoordinate().isEmpty()) {
                errors.add("Location " + loc.getId() + " missing coordinate");
            }
        }
        
        return errors;
    }

    // ============================================================================
    // PRIVATE HELPER METHODS - Conversion to Map
    // ============================================================================
    
    private Map<String, Object> convertLocationToMap(HexLocation loc) {
        Map<String, Object> map = new HashMap<>();
        if (loc.getId() != null) map.put("id", loc.getId());
        if (loc.getCoordinate() != null) map.put("coordinate", loc.getCoordinate());
        if (loc.getName() != null) map.put("name", loc.getName());
        if (loc.getType() != null) map.put("type", loc.getType());
        if (loc.getDescription() != null) map.put("description", loc.getDescription());
        if (loc.getPopulation() != null) map.put("population", loc.getPopulation());
        if (!loc.getNotableNpcs().isEmpty()) map.put("notableNpcs", loc.getNotableNpcs());
        if (!loc.getQuests().isEmpty()) map.put("quests", loc.getQuests());
        if (!loc.getServices().isEmpty()) map.put("services", loc.getServices());
        if (loc.getDangerLevel() != null) map.put("dangerLevel", loc.getDangerLevel());
        if (loc.getFactionControl() != null) map.put("factionControl", loc.getFactionControl());
        if (loc.getAccessibility() != null) map.put("accessibility", loc.getAccessibility());
        if (!loc.getResources().isEmpty()) map.put("resources", loc.getResources());
        if (!loc.getMagicalProperties().isEmpty()) map.put("magicalProperties", loc.getMagicalProperties());
        if (loc.getHistory() != null) map.put("history", loc.getHistory());
        if (loc.getRumor() != null) map.put("rumor", loc.getRumor());
        map.putAll(loc.getAdditionalProperties());
        return map;
    }
    
    private Map<String, Object> convertPoiToMap(PointOfInterest poi) {
        Map<String, Object> map = new HashMap<>();
        if (poi.getId() != null) map.put("id", poi.getId());
        if (poi.getName() != null) map.put("name", poi.getName());
        if (poi.getCoordinate() != null) map.put("coordinate", poi.getCoordinate());
        if (poi.getPoiType() != null) map.put("poiType", poi.getPoiType());
        if (!poi.getCategories().isEmpty()) map.put("categories", poi.getCategories());
        if (poi.getDescription() != null) map.put("description", poi.getDescription());
        if (poi.getVisibilityDistance() != null) map.put("visibilityDistance", poi.getVisibilityDistance());
        if (poi.getInteractable() != null) map.put("interactable", poi.getInteractable());
        if (poi.getDangerRating() != null) map.put("dangerRating", poi.getDangerRating());
        if (poi.getDiscoveryDc() != null) map.put("discoveryDc", poi.getDiscoveryDc());
        if (poi.getLootTable() != null) map.put("lootTable", poi.getLootTable());
        if (!poi.getInhabitants().isEmpty()) map.put("inhabitants", poi.getInhabitants());
        if (poi.getSizeScale() != null) map.put("sizeScale", poi.getSizeScale());
        if (!poi.getNotableFeatures().isEmpty()) map.put("notableFeatures", poi.getNotableFeatures());
        if (!poi.getQuestHooks().isEmpty()) map.put("questHooks", poi.getQuestHooks());
        if (!poi.getSecrets().isEmpty()) map.put("secrets", poi.getSecrets());
        map.putAll(poi.getAdditionalProperties());
        return map;
    }
    
    private Map<String, Object> convertConnectionToMap(Connection conn) {
        Map<String, Object> map = new HashMap<>();
        if (conn.getId() != null) map.put("id", conn.getId());
        if (conn.getFrom() != null) map.put("from", conn.getFrom());
        if (conn.getTo() != null) map.put("to", conn.getTo());
        if (conn.getType() != null) map.put("type", conn.getType());
        if (conn.getTravelTime() != null) map.put("travelTime", conn.getTravelTime());
        if (conn.getDifficulty() != null) map.put("difficulty", conn.getDifficulty());
        if (conn.getCondition() != null) map.put("condition", conn.getCondition());
        if (conn.getEncounterRate() != null) map.put("encounterRate", conn.getEncounterRate());
        map.putAll(conn.getAdditionalProperties());
        return map;
    }
    
    private Map<String, Object> convertBlockerToMap(Blocker blocker) {
        Map<String, Object> map = new HashMap<>();
        if (blocker.getId() != null) map.put("id", blocker.getId());
        if (blocker.getName() != null) map.put("name", blocker.getName());
        if (blocker.getBlockerType() != null) map.put("blockerType", blocker.getBlockerType());
        if (blocker.getDescription() != null) map.put("description", blocker.getDescription());
        if (!blocker.getHexes().isEmpty()) map.put("hexes", blocker.getHexes());
        if (!blocker.getDirections().isEmpty()) map.put("directions", blocker.getDirections());
        if (!blocker.getPassConditions().isEmpty()) map.put("passConditions", blocker.getPassConditions());
        if (blocker.getSeverity() != null) map.put("severity", blocker.getSeverity());
        if (!blocker.getBypassMethods().isEmpty()) map.put("bypassMethods", blocker.getBypassMethods());
        map.putAll(blocker.getAdditionalProperties());
        return map;
    }
    
    private Map<String, Object> convertEventToMap(Event event) {
        Map<String, Object> map = new HashMap<>();
        if (event.getId() != null) map.put("id", event.getId());
        if (event.getName() != null) map.put("name", event.getName());
        if (event.getEventType() != null) map.put("eventType", event.getEventType());
        if (event.getDescription() != null) map.put("description", event.getDescription());
        if (!event.getHexes().isEmpty()) map.put("hexes", event.getHexes());
        if (event.getTrigger() != null) map.put("trigger", event.getTrigger());
        if (event.getScheduledTime() != null) map.put("scheduledTime", event.getScheduledTime());
        if (event.getDuration() != null) map.put("duration", event.getDuration());
        if (event.getFrequency() != null) map.put("frequency", event.getFrequency());
        if (!event.getConditions().isEmpty()) map.put("conditions", event.getConditions());
        if (!event.getEffects().isEmpty()) map.put("effects", event.getEffects());
        if (event.getOutcome() != null) map.put("outcome", event.getOutcome());
        if (event.getRepeating() != null) map.put("repeating", event.getRepeating());
        if (!event.getQuestRelated().isEmpty()) map.put("questRelated", event.getQuestRelated());
        if (!event.getParticipants().isEmpty()) map.put("participants", event.getParticipants());
        map.putAll(event.getAdditionalProperties());
        return map;
    }
    
    private Map<String, Object> convertEncounterTableToMap(EncounterTable enc) {
        Map<String, Object> map = new HashMap<>();
        if (enc.getId() != null) map.put("id", enc.getId());
        if (!enc.getHexes().isEmpty()) map.put("hexes", enc.getHexes());
        if (!enc.getEncounters().isEmpty()) map.put("encounters", enc.getEncounters());
        return map;
    }
    
    private Map<String, Object> convertWeatherToMap(Weather weather) {
        Map<String, Object> map = new HashMap<>();
        if (weather.getId() != null) map.put("id", weather.getId());
        if (weather.getName() != null) map.put("name", weather.getName());
        if (weather.getWeatherType() != null) map.put("weatherType", weather.getWeatherType());
        if (!weather.getHexes().isEmpty()) map.put("hexes", weather.getHexes());
        if (!weather.getSeasons().isEmpty()) map.put("seasons", weather.getSeasons());
        if (weather.getDuration() != null) map.put("duration", weather.getDuration());
        if (weather.getIntensity() != null) map.put("intensity", weather.getIntensity());
        if (weather.getTravelImpact() != null) map.put("travelImpact", weather.getTravelImpact());
        if (weather.getVisibilityImpact() != null) map.put("visibilityImpact", weather.getVisibilityImpact());
        if (weather.getEncounterModifier() != null) map.put("encounterModifier", weather.getEncounterModifier());
        if (weather.getDamage() != null) map.put("damage", weather.getDamage());
        if (!weather.getSpecialEffects().isEmpty()) map.put("specialEffects", weather.getSpecialEffects());
        map.putAll(weather.getAdditionalProperties());
        return map;
    }
    
    private Map<String, Object> convertResourceToMap(Resource resource) {
        Map<String, Object> map = new HashMap<>();
        if (resource.getId() != null) map.put("id", resource.getId());
        if (resource.getName() != null) map.put("name", resource.getName());
        if (resource.getResourceType() != null) map.put("resourceType", resource.getResourceType());
        if (!resource.getHexes().isEmpty()) map.put("hexes", resource.getHexes());
        if (resource.getAbundance() != null) map.put("abundance", resource.getAbundance());
        if (resource.getQuality() != null) map.put("quality", resource.getQuality());
        if (resource.getHarvestDc() != null) map.put("harvestDc", resource.getHarvestDc());
        if (resource.getBaseValue() != null) map.put("baseValue", resource.getBaseValue());
        if (resource.getRenewable() != null) map.put("renewable", resource.getRenewable());
        if (!resource.getSeasonal().isEmpty()) map.put("seasonal", resource.getSeasonal());
        if (resource.getOwnership() != null) map.put("ownership", resource.getOwnership());
        if (resource.getExtractionMethod() != null) map.put("extractionMethod", resource.getExtractionMethod());
        map.putAll(resource.getAdditionalProperties());
        return map;
    }
    
    private Map<String, Object> convertFactionToMap(Faction faction) {
        Map<String, Object> map = new HashMap<>();
        if (faction.getId() != null) map.put("id", faction.getId());
        if (faction.getName() != null) map.put("name", faction.getName());
        if (faction.getDescription() != null) map.put("description", faction.getDescription());
        if (!faction.getTerritory().isEmpty()) map.put("territory", faction.getTerritory());
        if (faction.getAlignment() != null) map.put("alignment", faction.getAlignment());
        if (!faction.getRelationships().isEmpty()) map.put("relationships", faction.getRelationships());
        if (!faction.getGoals().isEmpty()) map.put("goals", faction.getGoals());
        if (!faction.getResources().isEmpty()) map.put("resources", faction.getResources());
        if (faction.getInfluence() != null) map.put("influence", faction.getInfluence());
        map.putAll(faction.getAdditionalProperties());
        return map;
    }
    
    private Map<String, Object> convertRegionToMap(Region region) {
        Map<String, Object> map = new HashMap<>();
        if (region.getId() != null) map.put("id", region.getId());
        if (region.getName() != null) map.put("name", region.getName());
        if (region.getDescription() != null) map.put("description", region.getDescription());
        if (!region.getHexes().isEmpty()) map.put("hexes", region.getHexes());
        if (!region.getBorders().isEmpty()) map.put("borders", region.getBorders());
        if (!region.getRegionGroups().isEmpty()) map.put("regionGroups", region.getRegionGroups());
        if (region.getParentRegion() != null) map.put("parentRegion", region.getParentRegion());
        if (!region.getSubRegions().isEmpty()) map.put("subRegions", region.getSubRegions());
        if (region.getTerrainType() != null) map.put("terrainType", region.getTerrainType());
        if (region.getClimate() != null) map.put("climate", region.getClimate());
        if (region.getDangerLevel() != null) map.put("dangerLevel", region.getDangerLevel());
        if (region.getRuler() != null) map.put("ruler", region.getRuler());
        if (!region.getSpecialRules().isEmpty()) map.put("specialRules", region.getSpecialRules());
        map.putAll(region.getAdditionalProperties());
        return map;
    }

    // ============================================================================
    // PRIVATE HELPER METHODS - Text Generation
    // ============================================================================
    
    private void generateHeaderSection(StringBuilder sb, HexMapHeader header) {
        if (header == null) return;
        
        sb.append("## HEADER\n");
        if (header.getTitle() != null) {
            sb.append("Title: \"").append(header.getTitle()).append("\"\n");
        }
        if (header.getCreated() != null) {
            sb.append("Created: ").append(header.getCreated()).append("\n");
        }
        if (header.getCampaign() != null) {
            sb.append("Campaign: \"").append(header.getCampaign()).append("\"\n");
        }
        if (header.getScale() != null) {
            sb.append("Scale: ").append(header.getScale().getValue())
              .append(" ").append(header.getScale().getUnit()).append(" per hex\n");
        }
        if (header.getSeason() != null) {
            sb.append("Season: ").append(header.getSeason()).append("\n");
        }
        if (header.getDate() != null) {
            sb.append("Date: \"").append(header.getDate()).append("\"\n");
        }
        sb.append("\n");
    }
    
    private void generateMapDefinitionSection(StringBuilder sb, HexMapDefinition mapDef) {
        if (mapDef == null) return;
        
        sb.append("## MAP_DEFINITION\n");
        if (mapDef.getCoordinateSystem() != null) {
            sb.append("coordinate_system=").append(mapDef.getCoordinateSystem()).append("\n");
        }
        if (mapDef.getWidth() != null) {
            sb.append("width=").append(mapDef.getWidth()).append("\n");
        }
        if (mapDef.getHeight() != null) {
            sb.append("height=").append(mapDef.getHeight()).append("\n");
        }
        sb.append("\n");
    }
    
    private void generateHexGridSection(StringBuilder sb, List<List<String>> grid) {
        if (grid == null || grid.isEmpty()) return;
        
        sb.append("## HEX_GRID\n");
        for (List<String> row : grid) {
            sb.append(String.join("", row)).append("\n");
        }
        sb.append("\n");
    }
    
    private void generateLocationsSection(StringBuilder sb, Map<String, HexLocation> locations) {
        if (locations == null || locations.isEmpty()) return;

        sb.append("## LOCATIONS\n");
        for (HexLocation loc : locations.values()) {
            sb.append(loc.getId()).append(": ").append(loc.getCoordinate()).append("\n");
            appendQuoted(sb, "  name", loc.getName());
            appendValue(sb, "  type", loc.getType());
            appendQuoted(sb, "  description", loc.getDescription());
            if (loc.getPopulation() != null) {
                sb.append("  population=").append(loc.getPopulation()).append("\n");
            }
            appendStringList(sb, "  notable_npcs", loc.getNotableNpcs());
            appendStringList(sb, "  quests", loc.getQuests());
            appendStringList(sb, "  services", loc.getServices());
            if (loc.getDangerLevel() != null) {
                sb.append("  danger_level=").append(loc.getDangerLevel()).append("\n");
            }
            appendValue(sb, "  faction_control", loc.getFactionControl());
            appendQuoted(sb, "  accessibility", loc.getAccessibility());
            appendStringList(sb, "  resources", loc.getResources());
            appendStringList(sb, "  magical_properties", loc.getMagicalProperties());
            appendQuoted(sb, "  history", loc.getHistory());
            appendQuoted(sb, "  rumor", loc.getRumor());
            sb.append("\n");
        }
        sb.append("\n");
    }

    private void generatePOISection(StringBuilder sb, Map<String, PointOfInterest> pois) {
        if (pois == null || pois.isEmpty()) return;

        sb.append("## POINTS_OF_INTEREST\n");
        for (PointOfInterest poi : pois.values()) {
            sb.append(poi.getId()).append(":");
            if (poi.getCoordinate() != null) {
                sb.append(" ").append(poi.getCoordinate());
            }
            sb.append("\n");
            appendQuoted(sb, "  name", poi.getName());
            appendValue(sb, "  poi_type", poi.getPoiType());
            appendStringList(sb, "  poi_category", poi.getCategories());
            appendQuoted(sb, "  description", poi.getDescription());
            appendQuoted(sb, "  visibility_distance", poi.getVisibilityDistance());
            if (poi.getInteractable() != null) {
                sb.append("  interactable=").append(poi.getInteractable()).append("\n");
            }
            if (poi.getDangerRating() != null) {
                sb.append("  danger_rating=").append(poi.getDangerRating()).append("\n");
            }
            if (poi.getDiscoveryDc() != null) {
                sb.append("  discovery_dc=").append(poi.getDiscoveryDc()).append("\n");
            }
            appendQuoted(sb, "  loot_table", poi.getLootTable());
            appendStringList(sb, "  inhabitants", poi.getInhabitants());
            appendQuoted(sb, "  size_scale", poi.getSizeScale());
            appendStringList(sb, "  notable_features", poi.getNotableFeatures());
            appendStringList(sb, "  quest_hooks", poi.getQuestHooks());
            appendStringList(sb, "  secrets", poi.getSecrets());
            sb.append("\n");
        }
        sb.append("\n");
    }

    private void generateConnectionsSection(StringBuilder sb, Map<String, Connection> connections) {
        if (connections == null || connections.isEmpty()) return;

        sb.append("## CONNECTIONS\n");
        for (Connection conn : connections.values()) {
            sb.append(conn.getId()).append(":\n");
            appendValue(sb, "  from", conn.getFrom());
            appendValue(sb, "  to", conn.getTo());
            appendValue(sb, "  type", conn.getType());
            appendQuoted(sb, "  travel_time", conn.getTravelTime());
            appendValue(sb, "  difficulty", conn.getDifficulty());
            appendValue(sb, "  condition", conn.getCondition());
            appendQuoted(sb, "  encounter_rate", conn.getEncounterRate());
            sb.append("\n");
        }
        sb.append("\n");
    }

    private void generateBlockersSection(StringBuilder sb, Map<String, Blocker> blockers) {
        if (blockers == null || blockers.isEmpty()) return;

        sb.append("## BLOCKERS\n");
        for (Blocker blocker : blockers.values()) {
            sb.append(blocker.getId()).append(":\n");
            appendQuoted(sb, "  name", blocker.getName());
            appendValue(sb, "  blocker_type", blocker.getBlockerType());
            appendQuoted(sb, "  description", blocker.getDescription());
            appendIdentifierList(sb, "  hexes", blocker.getHexes());
            appendIdentifierList(sb, "  directions", blocker.getDirections());
            appendStringList(sb, "  pass_conditions", blocker.getPassConditions());
            appendValue(sb, "  severity", blocker.getSeverity());
            appendStringList(sb, "  bypass_methods", blocker.getBypassMethods());
            sb.append("\n");
        }
        sb.append("\n");
    }

    private void generateEventsSection(StringBuilder sb, Map<String, Event> events) {
        if (events == null || events.isEmpty()) return;

        sb.append("## EVENTS\n");
        for (Event event : events.values()) {
            sb.append(event.getId()).append(":\n");
            appendQuoted(sb, "  name", event.getName());
            appendValue(sb, "  event_type", event.getEventType());
            appendQuoted(sb, "  description", event.getDescription());
            appendIdentifierList(sb, "  hexes", event.getHexes());
            appendQuoted(sb, "  trigger", event.getTrigger());
            appendQuoted(sb, "  scheduled_time", event.getScheduledTime());
            appendQuoted(sb, "  duration", event.getDuration());
            appendValue(sb, "  frequency", event.getFrequency());
            appendStringList(sb, "  conditions", event.getConditions());
            appendStringList(sb, "  effects", event.getEffects());
            appendQuoted(sb, "  outcome", event.getOutcome());
            if (event.getRepeating() != null) {
                sb.append("  repeating=").append(event.getRepeating()).append("\n");
            }
            appendIdentifierList(sb, "  quest_related", event.getQuestRelated());
            appendStringList(sb, "  participants", event.getParticipants());
            sb.append("\n");
        }
        sb.append("\n");
    }

    private void generateEncountersSection(StringBuilder sb, Map<String, EncounterTable> encounters) {
        if (encounters == null || encounters.isEmpty()) return;

        sb.append("## ENCOUNTERS\n");
        for (EncounterTable enc : encounters.values()) {
            sb.append(enc.getId()).append(":\n");
            appendIdentifierList(sb, "  hexes", enc.getHexes());
            appendStringList(sb, "  encounters", enc.getEncounters());
            sb.append("\n");
        }
        sb.append("\n");
    }

    private void generateWeatherSection(StringBuilder sb, Map<String, Weather> weather) {
        if (weather == null || weather.isEmpty()) return;

        sb.append("## WEATHER\n");
        for (Weather w : weather.values()) {
            sb.append(w.getId()).append(":\n");
            appendQuoted(sb, "  name", w.getName());
            appendValue(sb, "  weather_type", w.getWeatherType());
            appendIdentifierList(sb, "  hexes", w.getHexes());
            appendIdentifierList(sb, "  season", w.getSeasons());
            appendQuoted(sb, "  duration", w.getDuration());
            if (w.getIntensity() != null) {
                sb.append("  intensity=").append(w.getIntensity()).append("\n");
            }
            appendQuoted(sb, "  travel_impact", w.getTravelImpact());
            appendQuoted(sb, "  visibility_impact", w.getVisibilityImpact());
            appendQuoted(sb, "  encounter_modifier", w.getEncounterModifier());
            appendQuoted(sb, "  damage", w.getDamage());
            appendStringList(sb, "  special_effects", w.getSpecialEffects());
            sb.append("\n");
        }
        sb.append("\n");
    }

    private void generateResourcesSection(StringBuilder sb, Map<String, Resource> resources) {
        if (resources == null || resources.isEmpty()) return;

        sb.append("## RESOURCES\n");
        for (Resource resource : resources.values()) {
            sb.append(resource.getId()).append(":\n");
            appendQuoted(sb, "  name", resource.getName());
            appendValue(sb, "  resource_type", resource.getResourceType());
            appendIdentifierList(sb, "  hexes", resource.getHexes());
            appendValue(sb, "  abundance", resource.getAbundance());
            appendValue(sb, "  quality", resource.getQuality());
            if (resource.getHarvestDc() != null) {
                sb.append("  harvest_dc=").append(resource.getHarvestDc()).append("\n");
            }
            appendQuoted(sb, "  base_value", resource.getBaseValue());
            if (resource.getRenewable() != null) {
                sb.append("  renewable=").append(resource.getRenewable()).append("\n");
            }
            appendIdentifierList(sb, "  seasonal", resource.getSeasonal());
            appendQuoted(sb, "  ownership", resource.getOwnership());
            appendQuoted(sb, "  extraction_method", resource.getExtractionMethod());
            sb.append("\n");
        }
        sb.append("\n");
    }

    private void generateRegionsSection(StringBuilder sb, Map<String, Region> regions) {
        if (regions == null || regions.isEmpty()) return;

        sb.append("## REGIONS\n");
        for (Region region : regions.values()) {
            sb.append(region.getId()).append(":\n");
            appendQuoted(sb, "  name", region.getName());
            appendQuoted(sb, "  description", region.getDescription());
            appendIdentifierList(sb, "  hexes", region.getHexes());
            appendIdentifierList(sb, "  region_group", region.getRegionGroups());
            appendValue(sb, "  parent_region", region.getParentRegion());
            appendIdentifierList(sb, "  sub_regions", region.getSubRegions());
            appendValue(sb, "  terrain_type", region.getTerrainType());
            appendValue(sb, "  climate", region.getClimate());
            if (region.getDangerLevel() != null) {
                sb.append("  danger_level=").append(region.getDangerLevel()).append("\n");
            }
            appendQuoted(sb, "  ruler", region.getRuler());
            appendStringList(sb, "  special_rules", region.getSpecialRules());
            sb.append("\n");
        }
        sb.append("\n");
    }

    private void generateFactionsSection(StringBuilder sb, Map<String, Faction> factions) {
        if (factions == null || factions.isEmpty()) return;

        sb.append("## FACTIONS\n");
        for (Faction faction : factions.values()) {
            sb.append(faction.getId()).append(":\n");
            appendQuoted(sb, "  name", faction.getName());
            appendQuoted(sb, "  description", faction.getDescription());
            appendIdentifierList(sb, "  territory", faction.getTerritory());
            appendValue(sb, "  alignment", faction.getAlignment());
            if (faction.getRelationships() != null && !faction.getRelationships().isEmpty()) {
                sb.append("  relationships=[");
                boolean first = true;
                for (Map.Entry<String, String> entry : faction.getRelationships().entrySet()) {
                    if (!first) sb.append(",");
                    sb.append("\"").append(entry.getKey()).append(":").append(entry.getValue()).append("\"");
                    first = false;
                }
                sb.append("]\n");
            }
            appendStringList(sb, "  goals", faction.getGoals());
            appendStringList(sb, "  resources", faction.getResources());
            if (faction.getInfluence() != null) {
                sb.append("  influence=").append(faction.getInfluence()).append("\n");
            }
            sb.append("\n");
        }
        sb.append("\n");
    }

    private void generateTimeCalendarSection(StringBuilder sb, Map<String, TimeCalendar> timeCalendar) {
        if (timeCalendar == null || timeCalendar.isEmpty()) return;

        sb.append("## TIME_CALENDAR\n");
        for (TimeCalendar tc : timeCalendar.values()) {
            sb.append(tc.getId()).append(":\n");
            appendQuoted(sb, "  current_date", tc.getCurrentDate());
            appendQuoted(sb, "  current_time", tc.getCurrentTime());
            appendValue(sb, "  calendar_system", tc.getCalendarSystem());
            appendStringList(sb, "  months", tc.getMonths());
            if (tc.getDaysPerMonth() != null) {
                sb.append("  days_per_month=").append(tc.getDaysPerMonth()).append("\n");
            }
            if (tc.getDaysPerWeek() != null) {
                sb.append("  days_per_week=").append(tc.getDaysPerWeek()).append("\n");
            }
            if (tc.getHoursPerDay() != null) {
                sb.append("  hours_per_day=").append(tc.getHoursPerDay()).append("\n");
            }
            if (tc.getSeasonLengths() != null && !tc.getSeasonLengths().isEmpty()) {
                for (Map.Entry<String, Integer> entry : tc.getSeasonLengths().entrySet()) {
                    sb.append("  season_lengths=").append(entry.getKey()).append(":").append(entry.getValue()).append("\n");
                }
            }
            appendStringList(sb, "  special_dates", tc.getSpecialDates());
            appendQuoted(sb, "  time_flow_rate", tc.getTimeFlowRate());
            sb.append("\n");
        }
        sb.append("\n");
    }

    private void generateVisibilitySection(StringBuilder sb, Map<String, Visibility> visibility) {
        if (visibility == null || visibility.isEmpty()) return;

        sb.append("## VISIBILITY\n");
        for (Visibility v : visibility.values()) {
            sb.append(v.getId()).append(":\n");
            appendIdentifierList(sb, "  hexes", v.getHexes());
            appendValue(sb, "  exploration_status", v.getExplorationStatus());
            if (v.getKnowledgeLevel() != null) {
                sb.append("  knowledge_level=").append(v.getKnowledgeLevel()).append("\n");
            }
            appendQuoted(sb, "  last_visited", v.getLastVisited());
            if (v.getMapAccuracy() != null) {
                sb.append("  map_accuracy=").append(v.getMapAccuracy()).append("\n");
            }
            appendStringList(sb, "  rumors_known", v.getRumorsKnown());
            appendStringList(sb, "  hidden_features", v.getHiddenFeatures());
            sb.append("\n");
        }
        sb.append("\n");
    }

    private void generateTravelModifiersSection(StringBuilder sb, Map<String, TravelModifier> travelModifiers) {
        if (travelModifiers == null || travelModifiers.isEmpty()) return;

        sb.append("## TRAVEL_MODIFIERS\n");
        for (TravelModifier tm : travelModifiers.values()) {
            sb.append(tm.getId()).append(":\n");
            appendIdentifierList(sb, "  hexes", tm.getHexes());
            appendValue(sb, "  terrain_type", tm.getTerrainType());
            if (tm.getMovementCost() != null) {
                sb.append("  movement_cost=").append(tm.getMovementCost()).append("\n");
            }
            appendValue(sb, "  road_quality", tm.getRoadQuality());
            if (tm.getWeatherModifier() != null) {
                sb.append("  weather_modifier=").append(tm.getWeatherModifier()).append("\n");
            }
            if (tm.getMountedModifier() != null) {
                sb.append("  mounted_modifier=").append(tm.getMountedModifier()).append("\n");
            }
            if (tm.getVehicleModifier() != null) {
                sb.append("  vehicle_modifier=").append(tm.getVehicleModifier()).append("\n");
            }
            if (tm.getMagicalModifier() != null) {
                sb.append("  magical_modifier=").append(tm.getMagicalModifier()).append("\n");
            }
            sb.append("\n");
        }
        sb.append("\n");
    }

    private void generateTacticalInfoSection(StringBuilder sb, Map<String, TacticalInfo> tacticalInfo) {
        if (tacticalInfo == null || tacticalInfo.isEmpty()) return;

        sb.append("## TACTICAL_INFO\n");
        for (TacticalInfo ti : tacticalInfo.values()) {
            sb.append(ti.getId()).append(":\n");
            appendIdentifierList(sb, "  hexes", ti.getHexes());
            if (ti.getElevation() != null) {
                sb.append("  elevation=").append(ti.getElevation()).append("\n");
            }
            appendValue(sb, "  cover_type", ti.getCoverType());
            if (ti.getChokepoint() != null) {
                sb.append("  chokepoint=").append(ti.getChokepoint()).append("\n");
            }
            if (ti.getDefensivePosition() != null) {
                sb.append("  defensive_position=").append(ti.getDefensivePosition()).append("\n");
            }
            appendIdentifierList(sb, "  line_of_sight", ti.getLineOfSight());
            appendIdentifierList(sb, "  ambush_sites", ti.getAmbushSites());
            if (ti.getStrategicValue() != null) {
                sb.append("  strategic_value=").append(ti.getStrategicValue()).append("\n");
            }
            sb.append("\n");
        }
        sb.append("\n");
    }

    private void generateMagicalFeaturesSection(StringBuilder sb, Map<String, MagicalFeature> magicalFeatures) {
        if (magicalFeatures == null || magicalFeatures.isEmpty()) return;

        sb.append("## MAGICAL_FEATURES\n");
        for (MagicalFeature mf : magicalFeatures.values()) {
            sb.append(mf.getId()).append(":\n");
            appendQuoted(sb, "  name", mf.getName());
            appendValue(sb, "  magical_feature_type", mf.getMagicalFeatureType());
            appendIdentifierList(sb, "  hexes", mf.getHexes());
            if (mf.getMagicIntensity() != null) {
                sb.append("  magic_intensity=").append(mf.getMagicIntensity()).append("\n");
            }
            appendIdentifierList(sb, "  magic_school", mf.getMagicSchools());
            appendStringList(sb, "  effects", mf.getEffects());
            appendIdentifierList(sb, "  ley_line_connections", mf.getLeyLineConnections());
            appendValue(sb, "  planar_influence", mf.getPlanarInfluence());
            appendValue(sb, "  divine_presence", mf.getDivinePresence());
            if (mf.getArcaneRadiation() != null) {
                sb.append("  arcane_radiation=").append(mf.getArcaneRadiation()).append("\n");
            }
            if (mf.getDeadMagic() != null) {
                sb.append("  dead_magic=").append(mf.getDeadMagic()).append("\n");
            }
            if (mf.getWildMagic() != null) {
                sb.append("  wild_magic=").append(mf.getWildMagic()).append("\n");
            }
            sb.append("\n");
        }
        sb.append("\n");
    }

    private void generateMetadataSection(StringBuilder sb, Map<String, Metadata> metadata) {
        if (metadata == null || metadata.isEmpty()) return;

        sb.append("## METADATA\n");
        for (Metadata m : metadata.values()) {
            sb.append(m.getId()).append(":\n");
            appendIdentifierList(sb, "  hexes", m.getHexes());
            appendQuoted(sb, "  dm_notes", m.getDmNotes());
            appendStringList(sb, "  session_history", m.getSessionHistory());
            appendStringList(sb, "  player_discoveries", m.getPlayerDiscoveries());
            appendStringList(sb, "  unresolved_plots", m.getUnresolvedPlots());
            appendStringList(sb, "  npcs_met", m.getNpcsMet());
            appendStringList(sb, "  important_dates", m.getImportantDates());
            appendStringList(sb, "  tags", m.getTags());
            sb.append("\n");
        }
        sb.append("\n");
    }

    // ============================================================================
    // PRIVATE HELPER METHODS - Text Formatting Utilities
    // ============================================================================

    private void appendQuoted(StringBuilder sb, String key, String value) {
        if (value != null && !value.isEmpty()) {
            sb.append(key).append("=\"").append(value).append("\"\n");
        }
    }

    private void appendValue(StringBuilder sb, String key, String value) {
        if (value != null && !value.isEmpty()) {
            sb.append(key).append("=").append(value).append("\n");
        }
    }

    private void appendStringList(StringBuilder sb, String key, List<String> values) {
        if (values != null && !values.isEmpty()) {
            sb.append(key).append("=[");
            for (int i = 0; i < values.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append("\"").append(values.get(i)).append("\"");
            }
            sb.append("]\n");
        }
    }

    private void appendIdentifierList(StringBuilder sb, String key, List<String> values) {
        if (values != null && !values.isEmpty()) {
            sb.append(key).append("=[");
            sb.append(String.join(",", values));
            sb.append("]\n");
        }
    }
}
