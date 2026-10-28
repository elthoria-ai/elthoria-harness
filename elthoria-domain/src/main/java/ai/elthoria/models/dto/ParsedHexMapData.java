package ai.elthoria.models.dto;

import java.util.*;

/**
 * Data Transfer Object for parsed hex campaign map data from ANTLR grammar.
 * Follows the structure defined in HexMap.g4
 */
public class ParsedHexMapData {
    private HexMapHeader header = new HexMapHeader();
    private HexMapDefinition mapDefinition = new HexMapDefinition();
    private List<List<String>> hexGrid = new ArrayList<>();
    private Map<String, HexLocation> locations = new HashMap<>();
    private Map<String, PointOfInterest> pointsOfInterest = new HashMap<>();
    private Map<String, Connection> connections = new HashMap<>();
    private Map<String, Blocker> blockers = new HashMap<>();
    private Map<String, Event> events = new HashMap<>();
    private Map<String, EncounterTable> encounters = new HashMap<>();
    private Map<String, Weather> weather = new HashMap<>();
    private Map<String, Resource> resources = new HashMap<>();
    private Map<String, TimeCalendar> timeCalendar = new HashMap<>();
    private Map<String, Visibility> visibility = new HashMap<>();
    private Map<String, TravelModifier> travelModifiers = new HashMap<>();
    private Map<String, TacticalInfo> tacticalInfo = new HashMap<>();
    private Map<String, MagicalFeature> magicalFeatures = new HashMap<>();
    private Map<String, Faction> factions = new HashMap<>();
    private Map<String, Region> regions = new HashMap<>();
    private Map<String, Metadata> metadata = new HashMap<>();

    // Inner classes for structured data
    public static class HexMapHeader {
        private String title;
        private String created;
        private String campaign;
        private ScaleInfo scale;
        private String season;
        private String date;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getCreated() { return created; }
        public void setCreated(String created) { this.created = created; }
        public String getCampaign() { return campaign; }
        public void setCampaign(String campaign) { this.campaign = campaign; }
        public ScaleInfo getScale() { return scale; }
        public void setScale(ScaleInfo scale) { this.scale = scale; }
        public String getSeason() { return season; }
        public void setSeason(String season) { this.season = season; }
        public String getDate() { return date; }
        public void setDate(String date) { this.date = date; }
    }

    public static class ScaleInfo {
        private Integer value;
        private String unit;

        public ScaleInfo() {}
        public ScaleInfo(Integer value, String unit) {
            this.value = value;
            this.unit = unit;
        }

        public Integer getValue() { return value; }
        public void setValue(Integer value) { this.value = value; }
        public String getUnit() { return unit; }
        public void setUnit(String unit) { this.unit = unit; }
    }

    public static class HexMapDefinition {
        private String coordinateSystem;
        private Integer width;
        private Integer height;

        public String getCoordinateSystem() { return coordinateSystem; }
        public void setCoordinateSystem(String coordinateSystem) { this.coordinateSystem = coordinateSystem; }
        public Integer getWidth() { return width; }
        public void setWidth(Integer width) { this.width = width; }
        public Integer getHeight() { return height; }
        public void setHeight(Integer height) { this.height = height; }
    }

    public static class HexLocation {
        private String id;
        private String coordinate;
        private String name;
        private String type;
        private String description;
        private Integer population;
        private List<String> notableNpcs = new ArrayList<>();
        private List<String> quests = new ArrayList<>();
        private List<String> services = new ArrayList<>();
        private Integer dangerLevel;
        private String factionControl;
        private String accessibility;
        private List<String> resources = new ArrayList<>();
        private List<String> magicalProperties = new ArrayList<>();
        private String history;
        private String rumor;
        private Map<String, Object> additionalProperties = new HashMap<>();

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getCoordinate() { return coordinate; }
        public void setCoordinate(String coordinate) { this.coordinate = coordinate; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Integer getPopulation() { return population; }
        public void setPopulation(Integer population) { this.population = population; }
        public List<String> getNotableNpcs() { return notableNpcs; }
        public void setNotableNpcs(List<String> notableNpcs) { this.notableNpcs = notableNpcs; }
        public List<String> getQuests() { return quests; }
        public void setQuests(List<String> quests) { this.quests = quests; }
        public List<String> getServices() { return services; }
        public void setServices(List<String> services) { this.services = services; }
        public Integer getDangerLevel() { return dangerLevel; }
        public void setDangerLevel(Integer dangerLevel) { this.dangerLevel = dangerLevel; }
        public String getFactionControl() { return factionControl; }
        public void setFactionControl(String factionControl) { this.factionControl = factionControl; }
        public String getAccessibility() { return accessibility; }
        public void setAccessibility(String accessibility) { this.accessibility = accessibility; }
        public List<String> getResources() { return resources; }
        public void setResources(List<String> resources) { this.resources = resources; }
        public List<String> getMagicalProperties() { return magicalProperties; }
        public void setMagicalProperties(List<String> magicalProperties) { this.magicalProperties = magicalProperties; }
        public String getHistory() { return history; }
        public void setHistory(String history) { this.history = history; }
        public String getRumor() { return rumor; }
        public void setRumor(String rumor) { this.rumor = rumor; }
        public Map<String, Object> getAdditionalProperties() { return additionalProperties; }
        public void setAdditionalProperties(Map<String, Object> additionalProperties) { this.additionalProperties = additionalProperties; }
    }

    public static class PointOfInterest {
        private String id;
        private String name;
        private String coordinate;
        private String poiType;
        private List<String> categories = new ArrayList<>();
        private String description;
        private String visibilityDistance;
        private Boolean interactable;
        private Integer dangerRating;
        private Integer discoveryDc;
        private String lootTable;
        private List<String> inhabitants = new ArrayList<>();
        private String sizeScale;
        private List<String> notableFeatures = new ArrayList<>();
        private List<String> questHooks = new ArrayList<>();
        private List<String> secrets = new ArrayList<>();
        private Map<String, Object> additionalProperties = new HashMap<>();

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getCoordinate() { return coordinate; }
        public void setCoordinate(String coordinate) { this.coordinate = coordinate; }
        public String getPoiType() { return poiType; }
        public void setPoiType(String poiType) { this.poiType = poiType; }
        public List<String> getCategories() { return categories; }
        public void setCategories(List<String> categories) { this.categories = categories; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getVisibilityDistance() { return visibilityDistance; }
        public void setVisibilityDistance(String visibilityDistance) { this.visibilityDistance = visibilityDistance; }
        public Boolean getInteractable() { return interactable; }
        public void setInteractable(Boolean interactable) { this.interactable = interactable; }
        public Integer getDangerRating() { return dangerRating; }
        public void setDangerRating(Integer dangerRating) { this.dangerRating = dangerRating; }
        public Integer getDiscoveryDc() { return discoveryDc; }
        public void setDiscoveryDc(Integer discoveryDc) { this.discoveryDc = discoveryDc; }
        public String getLootTable() { return lootTable; }
        public void setLootTable(String lootTable) { this.lootTable = lootTable; }
        public List<String> getInhabitants() { return inhabitants; }
        public void setInhabitants(List<String> inhabitants) { this.inhabitants = inhabitants; }
        public String getSizeScale() { return sizeScale; }
        public void setSizeScale(String sizeScale) { this.sizeScale = sizeScale; }
        public List<String> getNotableFeatures() { return notableFeatures; }
        public void setNotableFeatures(List<String> notableFeatures) { this.notableFeatures = notableFeatures; }
        public List<String> getQuestHooks() { return questHooks; }
        public void setQuestHooks(List<String> questHooks) { this.questHooks = questHooks; }
        public List<String> getSecrets() { return secrets; }
        public void setSecrets(List<String> secrets) { this.secrets = secrets; }
        public Map<String, Object> getAdditionalProperties() { return additionalProperties; }
        public void setAdditionalProperties(Map<String, Object> additionalProperties) { this.additionalProperties = additionalProperties; }
    }

    public static class Connection {
        private String id;
        private String from;
        private String to;
        private String type;
        private String travelTime;
        private String difficulty;
        private String condition;
        private String encounterRate;
        private Map<String, Object> additionalProperties = new HashMap<>();

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getFrom() { return from; }
        public void setFrom(String from) { this.from = from; }
        public String getTo() { return to; }
        public void setTo(String to) { this.to = to; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getTravelTime() { return travelTime; }
        public void setTravelTime(String travelTime) { this.travelTime = travelTime; }
        public String getDifficulty() { return difficulty; }
        public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
        public String getCondition() { return condition; }
        public void setCondition(String condition) { this.condition = condition; }
        public String getEncounterRate() { return encounterRate; }
        public void setEncounterRate(String encounterRate) { this.encounterRate = encounterRate; }
        public Map<String, Object> getAdditionalProperties() { return additionalProperties; }
        public void setAdditionalProperties(Map<String, Object> additionalProperties) { this.additionalProperties = additionalProperties; }
    }

    public static class Blocker {
        private String id;
        private String name;
        private String blockerType;
        private String description;
        private List<String> hexes = new ArrayList<>();
        private List<String> directions = new ArrayList<>();
        private List<String> passConditions = new ArrayList<>();
        private String severity;
        private List<String> bypassMethods = new ArrayList<>();
        private Map<String, Object> additionalProperties = new HashMap<>();

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getBlockerType() { return blockerType; }
        public void setBlockerType(String blockerType) { this.blockerType = blockerType; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public List<String> getHexes() { return hexes; }
        public void setHexes(List<String> hexes) { this.hexes = hexes; }
        public List<String> getDirections() { return directions; }
        public void setDirections(List<String> directions) { this.directions = directions; }
        public List<String> getPassConditions() { return passConditions; }
        public void setPassConditions(List<String> passConditions) { this.passConditions = passConditions; }
        public String getSeverity() { return severity; }
        public void setSeverity(String severity) { this.severity = severity; }
        public List<String> getBypassMethods() { return bypassMethods; }
        public void setBypassMethods(List<String> bypassMethods) { this.bypassMethods = bypassMethods; }
        public Map<String, Object> getAdditionalProperties() { return additionalProperties; }
        public void setAdditionalProperties(Map<String, Object> additionalProperties) { this.additionalProperties = additionalProperties; }
    }

    public static class Event {
        private String id;
        private String name;
        private String eventType;
        private String description;
        private List<String> hexes = new ArrayList<>();
        private String trigger;
        private String scheduledTime;
        private String duration;
        private String frequency;
        private List<String> conditions = new ArrayList<>();
        private List<String> effects = new ArrayList<>();
        private String outcome;
        private Boolean repeating;
        private List<String> questRelated = new ArrayList<>();
        private List<String> participants = new ArrayList<>();
        private Map<String, Object> additionalProperties = new HashMap<>();

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getEventType() { return eventType; }
        public void setEventType(String eventType) { this.eventType = eventType; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public List<String> getHexes() { return hexes; }
        public void setHexes(List<String> hexes) { this.hexes = hexes; }
        public String getTrigger() { return trigger; }
        public void setTrigger(String trigger) { this.trigger = trigger; }
        public String getScheduledTime() { return scheduledTime; }
        public void setScheduledTime(String scheduledTime) { this.scheduledTime = scheduledTime; }
        public String getDuration() { return duration; }
        public void setDuration(String duration) { this.duration = duration; }
        public String getFrequency() { return frequency; }
        public void setFrequency(String frequency) { this.frequency = frequency; }
        public List<String> getConditions() { return conditions; }
        public void setConditions(List<String> conditions) { this.conditions = conditions; }
        public List<String> getEffects() { return effects; }
        public void setEffects(List<String> effects) { this.effects = effects; }
        public String getOutcome() { return outcome; }
        public void setOutcome(String outcome) { this.outcome = outcome; }
        public Boolean getRepeating() { return repeating; }
        public void setRepeating(Boolean repeating) { this.repeating = repeating; }
        public List<String> getQuestRelated() { return questRelated; }
        public void setQuestRelated(List<String> questRelated) { this.questRelated = questRelated; }
        public List<String> getParticipants() { return participants; }
        public void setParticipants(List<String> participants) { this.participants = participants; }
        public Map<String, Object> getAdditionalProperties() { return additionalProperties; }
        public void setAdditionalProperties(Map<String, Object> additionalProperties) { this.additionalProperties = additionalProperties; }
    }

    public static class EncounterTable {
        private String id;
        private List<String> hexes = new ArrayList<>();
        private List<String> encounters = new ArrayList<>();

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public List<String> getHexes() { return hexes; }
        public void setHexes(List<String> hexes) { this.hexes = hexes; }
        public List<String> getEncounters() { return encounters; }
        public void setEncounters(List<String> encounters) { this.encounters = encounters; }
    }

    public static class Weather {
        private String id;
        private String name;
        private String weatherType;
        private List<String> hexes = new ArrayList<>();
        private List<String> seasons = new ArrayList<>();
        private String duration;
        private Integer intensity;
        private String travelImpact;
        private String visibilityImpact;
        private String encounterModifier;
        private String damage;
        private List<String> specialEffects = new ArrayList<>();
        private Map<String, Object> additionalProperties = new HashMap<>();

        // Getters and setters omitted for brevity - add as needed
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getWeatherType() { return weatherType; }
        public void setWeatherType(String weatherType) { this.weatherType = weatherType; }
        public List<String> getHexes() { return hexes; }
        public void setHexes(List<String> hexes) { this.hexes = hexes; }
        public List<String> getSeasons() { return seasons; }
        public void setSeasons(List<String> seasons) { this.seasons = seasons; }
        public String getDuration() { return duration; }
        public void setDuration(String duration) { this.duration = duration; }
        public Integer getIntensity() { return intensity; }
        public void setIntensity(Integer intensity) { this.intensity = intensity; }
        public String getTravelImpact() { return travelImpact; }
        public void setTravelImpact(String travelImpact) { this.travelImpact = travelImpact; }
        public String getVisibilityImpact() { return visibilityImpact; }
        public void setVisibilityImpact(String visibilityImpact) { this.visibilityImpact = visibilityImpact; }
        public String getEncounterModifier() { return encounterModifier; }
        public void setEncounterModifier(String encounterModifier) { this.encounterModifier = encounterModifier; }
        public String getDamage() { return damage; }
        public void setDamage(String damage) { this.damage = damage; }
        public List<String> getSpecialEffects() { return specialEffects; }
        public void setSpecialEffects(List<String> specialEffects) { this.specialEffects = specialEffects; }
        public Map<String, Object> getAdditionalProperties() { return additionalProperties; }
        public void setAdditionalProperties(Map<String, Object> additionalProperties) { this.additionalProperties = additionalProperties; }
    }

    public static class Resource {
        private String id;
        private String name;
        private String resourceType;
        private List<String> hexes = new ArrayList<>();
        private String abundance;
        private String quality;
        private Integer harvestDc;
        private String baseValue;
        private Boolean renewable;
        private List<String> seasonal = new ArrayList<>();
        private String ownership;
        private String extractionMethod;
        private Map<String, Object> additionalProperties = new HashMap<>();

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getResourceType() { return resourceType; }
        public void setResourceType(String resourceType) { this.resourceType = resourceType; }
        public List<String> getHexes() { return hexes; }
        public void setHexes(List<String> hexes) { this.hexes = hexes; }
        public String getAbundance() { return abundance; }
        public void setAbundance(String abundance) { this.abundance = abundance; }
        public String getQuality() { return quality; }
        public void setQuality(String quality) { this.quality = quality; }
        public Integer getHarvestDc() { return harvestDc; }
        public void setHarvestDc(Integer harvestDc) { this.harvestDc = harvestDc; }
        public String getBaseValue() { return baseValue; }
        public void setBaseValue(String baseValue) { this.baseValue = baseValue; }
        public Boolean getRenewable() { return renewable; }
        public void setRenewable(Boolean renewable) { this.renewable = renewable; }
        public List<String> getSeasonal() { return seasonal; }
        public void setSeasonal(List<String> seasonal) { this.seasonal = seasonal; }
        public String getOwnership() { return ownership; }
        public void setOwnership(String ownership) { this.ownership = ownership; }
        public String getExtractionMethod() { return extractionMethod; }
        public void setExtractionMethod(String extractionMethod) { this.extractionMethod = extractionMethod; }
        public Map<String, Object> getAdditionalProperties() { return additionalProperties; }
        public void setAdditionalProperties(Map<String, Object> additionalProperties) { this.additionalProperties = additionalProperties; }
    }

    public static class TimeCalendar {
        private String id;
        private String currentDate;
        private String currentTime;
        private String calendarSystem;
        private List<String> months = new ArrayList<>();
        private Integer daysPerMonth;
        private Integer daysPerWeek;
        private Integer hoursPerDay;
        private Map<String, String> moonPhases = new HashMap<>();
        private Map<String, Integer> seasonLengths = new HashMap<>();
        private List<String> specialDates = new ArrayList<>();
        private String timeFlowRate;
        private Map<String, Object> additionalProperties = new HashMap<>();

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getCurrentDate() { return currentDate; }
        public void setCurrentDate(String currentDate) { this.currentDate = currentDate; }
        public String getCurrentTime() { return currentTime; }
        public void setCurrentTime(String currentTime) { this.currentTime = currentTime; }
        public String getCalendarSystem() { return calendarSystem; }
        public void setCalendarSystem(String calendarSystem) { this.calendarSystem = calendarSystem; }
        public List<String> getMonths() { return months; }
        public void setMonths(List<String> months) { this.months = months; }
        public Integer getDaysPerMonth() { return daysPerMonth; }
        public void setDaysPerMonth(Integer daysPerMonth) { this.daysPerMonth = daysPerMonth; }
        public Integer getDaysPerWeek() { return daysPerWeek; }
        public void setDaysPerWeek(Integer daysPerWeek) { this.daysPerWeek = daysPerWeek; }
        public Integer getHoursPerDay() { return hoursPerDay; }
        public void setHoursPerDay(Integer hoursPerDay) { this.hoursPerDay = hoursPerDay; }
        public Map<String, String> getMoonPhases() { return moonPhases; }
        public void setMoonPhases(Map<String, String> moonPhases) { this.moonPhases = moonPhases; }
        public Map<String, Integer> getSeasonLengths() { return seasonLengths; }
        public void setSeasonLengths(Map<String, Integer> seasonLengths) { this.seasonLengths = seasonLengths; }
        public List<String> getSpecialDates() { return specialDates; }
        public void setSpecialDates(List<String> specialDates) { this.specialDates = specialDates; }
        public String getTimeFlowRate() { return timeFlowRate; }
        public void setTimeFlowRate(String timeFlowRate) { this.timeFlowRate = timeFlowRate; }
        public Map<String, Object> getAdditionalProperties() { return additionalProperties; }
        public void setAdditionalProperties(Map<String, Object> additionalProperties) { this.additionalProperties = additionalProperties; }
    }

    public static class Visibility {
        private String id;
        private List<String> hexes = new ArrayList<>();
        private String explorationStatus;
        private Integer knowledgeLevel;
        private String lastVisited;
        private Integer mapAccuracy;
        private List<String> rumorsKnown = new ArrayList<>();
        private List<String> hiddenFeatures = new ArrayList<>();
        private Map<String, Object> additionalProperties = new HashMap<>();

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public List<String> getHexes() { return hexes; }
        public void setHexes(List<String> hexes) { this.hexes = hexes; }
        public String getExplorationStatus() { return explorationStatus; }
        public void setExplorationStatus(String explorationStatus) { this.explorationStatus = explorationStatus; }
        public Integer getKnowledgeLevel() { return knowledgeLevel; }
        public void setKnowledgeLevel(Integer knowledgeLevel) { this.knowledgeLevel = knowledgeLevel; }
        public String getLastVisited() { return lastVisited; }
        public void setLastVisited(String lastVisited) { this.lastVisited = lastVisited; }
        public Integer getMapAccuracy() { return mapAccuracy; }
        public void setMapAccuracy(Integer mapAccuracy) { this.mapAccuracy = mapAccuracy; }
        public List<String> getRumorsKnown() { return rumorsKnown; }
        public void setRumorsKnown(List<String> rumorsKnown) { this.rumorsKnown = rumorsKnown; }
        public List<String> getHiddenFeatures() { return hiddenFeatures; }
        public void setHiddenFeatures(List<String> hiddenFeatures) { this.hiddenFeatures = hiddenFeatures; }
        public Map<String, Object> getAdditionalProperties() { return additionalProperties; }
        public void setAdditionalProperties(Map<String, Object> additionalProperties) { this.additionalProperties = additionalProperties; }
    }

    public static class TravelModifier {
        private String id;
        private List<String> hexes = new ArrayList<>();
        private String terrainType;
        private Double movementCost;
        private String roadQuality;
        private Double weatherModifier;
        private Double mountedModifier;
        private Double vehicleModifier;
        private Double magicalModifier;
        private Map<String, Object> additionalProperties = new HashMap<>();

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public List<String> getHexes() { return hexes; }
        public void setHexes(List<String> hexes) { this.hexes = hexes; }
        public String getTerrainType() { return terrainType; }
        public void setTerrainType(String terrainType) { this.terrainType = terrainType; }
        public Double getMovementCost() { return movementCost; }
        public void setMovementCost(Double movementCost) { this.movementCost = movementCost; }
        public String getRoadQuality() { return roadQuality; }
        public void setRoadQuality(String roadQuality) { this.roadQuality = roadQuality; }
        public Double getWeatherModifier() { return weatherModifier; }
        public void setWeatherModifier(Double weatherModifier) { this.weatherModifier = weatherModifier; }
        public Double getMountedModifier() { return mountedModifier; }
        public void setMountedModifier(Double mountedModifier) { this.mountedModifier = mountedModifier; }
        public Double getVehicleModifier() { return vehicleModifier; }
        public void setVehicleModifier(Double vehicleModifier) { this.vehicleModifier = vehicleModifier; }
        public Double getMagicalModifier() { return magicalModifier; }
        public void setMagicalModifier(Double magicalModifier) { this.magicalModifier = magicalModifier; }
        public Map<String, Object> getAdditionalProperties() { return additionalProperties; }
        public void setAdditionalProperties(Map<String, Object> additionalProperties) { this.additionalProperties = additionalProperties; }
    }

    public static class TacticalInfo {
        private String id;
        private List<String> hexes = new ArrayList<>();
        private Integer elevation;
        private String coverType;
        private Boolean chokepoint;
        private Integer defensivePosition;
        private List<String> lineOfSight = new ArrayList<>();
        private List<String> ambushSites = new ArrayList<>();
        private Integer strategicValue;
        private Map<String, Object> additionalProperties = new HashMap<>();

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public List<String> getHexes() { return hexes; }
        public void setHexes(List<String> hexes) { this.hexes = hexes; }
        public Integer getElevation() { return elevation; }
        public void setElevation(Integer elevation) { this.elevation = elevation; }
        public String getCoverType() { return coverType; }
        public void setCoverType(String coverType) { this.coverType = coverType; }
        public Boolean getChokepoint() { return chokepoint; }
        public void setChokepoint(Boolean chokepoint) { this.chokepoint = chokepoint; }
        public Integer getDefensivePosition() { return defensivePosition; }
        public void setDefensivePosition(Integer defensivePosition) { this.defensivePosition = defensivePosition; }
        public List<String> getLineOfSight() { return lineOfSight; }
        public void setLineOfSight(List<String> lineOfSight) { this.lineOfSight = lineOfSight; }
        public List<String> getAmbushSites() { return ambushSites; }
        public void setAmbushSites(List<String> ambushSites) { this.ambushSites = ambushSites; }
        public Integer getStrategicValue() { return strategicValue; }
        public void setStrategicValue(Integer strategicValue) { this.strategicValue = strategicValue; }
        public Map<String, Object> getAdditionalProperties() { return additionalProperties; }
        public void setAdditionalProperties(Map<String, Object> additionalProperties) { this.additionalProperties = additionalProperties; }
    }

    public static class MagicalFeature {
        private String id;
        private String name;
        private String magicalFeatureType;
        private List<String> hexes = new ArrayList<>();
        private Integer magicIntensity;
        private List<String> magicSchools = new ArrayList<>();
        private List<String> effects = new ArrayList<>();
        private List<String> leyLineConnections = new ArrayList<>();
        private String planarInfluence;
        private String divinePresence;
        private Integer arcaneRadiation;
        private Boolean deadMagic;
        private Boolean wildMagic;
        private Map<String, Object> additionalProperties = new HashMap<>();

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getMagicalFeatureType() { return magicalFeatureType; }
        public void setMagicalFeatureType(String magicalFeatureType) { this.magicalFeatureType = magicalFeatureType; }
        public List<String> getHexes() { return hexes; }
        public void setHexes(List<String> hexes) { this.hexes = hexes; }
        public Integer getMagicIntensity() { return magicIntensity; }
        public void setMagicIntensity(Integer magicIntensity) { this.magicIntensity = magicIntensity; }
        public List<String> getMagicSchools() { return magicSchools; }
        public void setMagicSchools(List<String> magicSchools) { this.magicSchools = magicSchools; }
        public List<String> getEffects() { return effects; }
        public void setEffects(List<String> effects) { this.effects = effects; }
        public List<String> getLeyLineConnections() { return leyLineConnections; }
        public void setLeyLineConnections(List<String> leyLineConnections) { this.leyLineConnections = leyLineConnections; }
        public String getPlanarInfluence() { return planarInfluence; }
        public void setPlanarInfluence(String planarInfluence) { this.planarInfluence = planarInfluence; }
        public String getDivinePresence() { return divinePresence; }
        public void setDivinePresence(String divinePresence) { this.divinePresence = divinePresence; }
        public Integer getArcaneRadiation() { return arcaneRadiation; }
        public void setArcaneRadiation(Integer arcaneRadiation) { this.arcaneRadiation = arcaneRadiation; }
        public Boolean getDeadMagic() { return deadMagic; }
        public void setDeadMagic(Boolean deadMagic) { this.deadMagic = deadMagic; }
        public Boolean getWildMagic() { return wildMagic; }
        public void setWildMagic(Boolean wildMagic) { this.wildMagic = wildMagic; }
        public Map<String, Object> getAdditionalProperties() { return additionalProperties; }
        public void setAdditionalProperties(Map<String, Object> additionalProperties) { this.additionalProperties = additionalProperties; }
    }

    public static class Faction {
        private String id;
        private String name;
        private String description;
        private List<String> territory = new ArrayList<>();
        private String alignment;
        private Map<String, String> relationships = new HashMap<>();
        private List<String> goals = new ArrayList<>();
        private List<String> resources = new ArrayList<>();
        private Integer influence;
        private Map<String, Object> additionalProperties = new HashMap<>();

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public List<String> getTerritory() { return territory; }
        public void setTerritory(List<String> territory) { this.territory = territory; }
        public String getAlignment() { return alignment; }
        public void setAlignment(String alignment) { this.alignment = alignment; }
        public Map<String, String> getRelationships() { return relationships; }
        public void setRelationships(Map<String, String> relationships) { this.relationships = relationships; }
        public List<String> getGoals() { return goals; }
        public void setGoals(List<String> goals) { this.goals = goals; }
        public List<String> getResources() { return resources; }
        public void setResources(List<String> resources) { this.resources = resources; }
        public Integer getInfluence() { return influence; }
        public void setInfluence(Integer influence) { this.influence = influence; }
        public Map<String, Object> getAdditionalProperties() { return additionalProperties; }
        public void setAdditionalProperties(Map<String, Object> additionalProperties) { this.additionalProperties = additionalProperties; }
    }

    public static class Region {
        private String id;
        private String name;
        private String description;
        private List<String> hexes = new ArrayList<>();
        private List<Object> borders = new ArrayList<>();
        private List<String> regionGroups = new ArrayList<>();
        private String parentRegion;
        private List<String> subRegions = new ArrayList<>();
        private String terrainType;
        private String climate;
        private Integer dangerLevel;
        private String ruler;
        private List<String> specialRules = new ArrayList<>();
        private Map<String, Object> additionalProperties = new HashMap<>();

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public List<String> getHexes() { return hexes; }
        public void setHexes(List<String> hexes) { this.hexes = hexes; }
        public List<Object> getBorders() { return borders; }
        public void setBorders(List<Object> borders) { this.borders = borders; }
        public List<String> getRegionGroups() { return regionGroups; }
        public void setRegionGroups(List<String> regionGroups) { this.regionGroups = regionGroups; }
        public String getParentRegion() { return parentRegion; }
        public void setParentRegion(String parentRegion) { this.parentRegion = parentRegion; }
        public List<String> getSubRegions() { return subRegions; }
        public void setSubRegions(List<String> subRegions) { this.subRegions = subRegions; }
        public String getTerrainType() { return terrainType; }
        public void setTerrainType(String terrainType) { this.terrainType = terrainType; }
        public String getClimate() { return climate; }
        public void setClimate(String climate) { this.climate = climate; }
        public Integer getDangerLevel() { return dangerLevel; }
        public void setDangerLevel(Integer dangerLevel) { this.dangerLevel = dangerLevel; }
        public String getRuler() { return ruler; }
        public void setRuler(String ruler) { this.ruler = ruler; }
        public List<String> getSpecialRules() { return specialRules; }
        public void setSpecialRules(List<String> specialRules) { this.specialRules = specialRules; }
        public Map<String, Object> getAdditionalProperties() { return additionalProperties; }
        public void setAdditionalProperties(Map<String, Object> additionalProperties) { this.additionalProperties = additionalProperties; }
    }

    public static class Metadata {
        private String id;
        private List<String> hexes = new ArrayList<>();
        private String dmNotes;
        private List<String> sessionHistory = new ArrayList<>();
        private List<String> playerDiscoveries = new ArrayList<>();
        private List<String> unresolvedPlots = new ArrayList<>();
        private List<String> npcsMet = new ArrayList<>();
        private List<String> importantDates = new ArrayList<>();
        private List<String> tags = new ArrayList<>();
        private Map<String, Object> additionalProperties = new HashMap<>();

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public List<String> getHexes() { return hexes; }
        public void setHexes(List<String> hexes) { this.hexes = hexes; }
        public String getDmNotes() { return dmNotes; }
        public void setDmNotes(String dmNotes) { this.dmNotes = dmNotes; }
        public List<String> getSessionHistory() { return sessionHistory; }
        public void setSessionHistory(List<String> sessionHistory) { this.sessionHistory = sessionHistory; }
        public List<String> getPlayerDiscoveries() { return playerDiscoveries; }
        public void setPlayerDiscoveries(List<String> playerDiscoveries) { this.playerDiscoveries = playerDiscoveries; }
        public List<String> getUnresolvedPlots() { return unresolvedPlots; }
        public void setUnresolvedPlots(List<String> unresolvedPlots) { this.unresolvedPlots = unresolvedPlots; }
        public List<String> getNpcsMet() { return npcsMet; }
        public void setNpcsMet(List<String> npcsMet) { this.npcsMet = npcsMet; }
        public List<String> getImportantDates() { return importantDates; }
        public void setImportantDates(List<String> importantDates) { this.importantDates = importantDates; }
        public List<String> getTags() { return tags; }
        public void setTags(List<String> tags) { this.tags = tags; }
        public Map<String, Object> getAdditionalProperties() { return additionalProperties; }
        public void setAdditionalProperties(Map<String, Object> additionalProperties) { this.additionalProperties = additionalProperties; }
    }

    // Main getters and setters
    public HexMapHeader getHeader() { return header; }
    public void setHeader(HexMapHeader header) { this.header = header; }
    public HexMapDefinition getMapDefinition() { return mapDefinition; }
    public void setMapDefinition(HexMapDefinition mapDefinition) { this.mapDefinition = mapDefinition; }
    public List<List<String>> getHexGrid() { return hexGrid; }
    public void setHexGrid(List<List<String>> hexGrid) { this.hexGrid = hexGrid; }
    public Map<String, HexLocation> getLocations() { return locations; }
    public void setLocations(Map<String, HexLocation> locations) { this.locations = locations; }
    public Map<String, PointOfInterest> getPointsOfInterest() { return pointsOfInterest; }
    public void setPointsOfInterest(Map<String, PointOfInterest> pointsOfInterest) { this.pointsOfInterest = pointsOfInterest; }
    public Map<String, Connection> getConnections() { return connections; }
    public void setConnections(Map<String, Connection> connections) { this.connections = connections; }
    public Map<String, Blocker> getBlockers() { return blockers; }
    public void setBlockers(Map<String, Blocker> blockers) { this.blockers = blockers; }
    public Map<String, Event> getEvents() { return events; }
    public void setEvents(Map<String, Event> events) { this.events = events; }
    public Map<String, EncounterTable> getEncounters() { return encounters; }
    public void setEncounters(Map<String, EncounterTable> encounters) { this.encounters = encounters; }
    public Map<String, Weather> getWeather() { return weather; }
    public void setWeather(Map<String, Weather> weather) { this.weather = weather; }
    public Map<String, Resource> getResources() { return resources; }
    public void setResources(Map<String, Resource> resources) { this.resources = resources; }
    public Map<String, TimeCalendar> getTimeCalendar() { return timeCalendar; }
    public void setTimeCalendar(Map<String, TimeCalendar> timeCalendar) { this.timeCalendar = timeCalendar; }
    public Map<String, Visibility> getVisibility() { return visibility; }
    public void setVisibility(Map<String, Visibility> visibility) { this.visibility = visibility; }
    public Map<String, TravelModifier> getTravelModifiers() { return travelModifiers; }
    public void setTravelModifiers(Map<String, TravelModifier> travelModifiers) { this.travelModifiers = travelModifiers; }
    public Map<String, TacticalInfo> getTacticalInfo() { return tacticalInfo; }
    public void setTacticalInfo(Map<String, TacticalInfo> tacticalInfo) { this.tacticalInfo = tacticalInfo; }
    public Map<String, MagicalFeature> getMagicalFeatures() { return magicalFeatures; }
    public void setMagicalFeatures(Map<String, MagicalFeature> magicalFeatures) { this.magicalFeatures = magicalFeatures; }
    public Map<String, Faction> getFactions() { return factions; }
    public void setFactions(Map<String, Faction> factions) { this.factions = factions; }
    public Map<String, Region> getRegions() { return regions; }
    public void setRegions(Map<String, Region> regions) { this.regions = regions; }
    public Map<String, Metadata> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Metadata> metadata) { this.metadata = metadata; }
}
