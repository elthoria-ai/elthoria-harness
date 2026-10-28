package ai.elthoria.models.dto;

import java.util.Map;
import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;

public class ParsedAntlrData {
    private Map<String, Object> header = new HashMap<>();
    private Map<String, Object> entities = new HashMap<>();
    private Map<String, EntityStatBlock> entityStats = new HashMap<>();
    private Map<String, Object> loot = new HashMap<>();
    private Map<String, Object> traps = new HashMap<>();
    private Map<String, Object> puzzles = new HashMap<>();
    private Map<String, Object> rooms = new HashMap<>();
    private Map<String, Object> passages = new HashMap<>();
    private Map<String, Object> party = null;
    private Map<String, String> terrainLegend = new HashMap<>();
    private Map<String, Object> symbolToEntity = new HashMap<>();
    private Map<String, Object> markers = new HashMap<>();
    private List<String> grid = new ArrayList<>();
    private Map<String, Object> npcs = new HashMap<>();
    private Map<String, Object> obstacles = new HashMap<>();
    private Map<String, Object> resourceNodes = new HashMap<>();
    private Map<String, Object> magicalFeatures = new HashMap<>();
    private Map<String, Object> naturalFeatures = new HashMap<>();
    private Map<String, Object> metaStatus = new HashMap<>();
    private Map<String, Object> quests = new HashMap<>();
    private Map<String, Object> questObjectives = new HashMap<>();
    private Map<String, Object> storyElements = new HashMap<>();
    private Map<String, Object> terrainMap = new HashMap<>();

    // Inner class for entity stat blocks
    public static class EntityStatBlock {
        private String id;
        private String name;
        private String cr;
        private Integer hp;
        private Integer ac;
        private String size;
        private String type;
        private String alignment;
        private Map<String, Integer> abilities = new HashMap<>();
        private Map<String, Integer> saves = new HashMap<>();
        private String speed;
        private List<String> attacks = new ArrayList<>();
        private List<String> skills = new ArrayList<>();
        private List<String> traits = new ArrayList<>();
        private List<String> actions = new ArrayList<>();
        private Map<String, Object> additionalProperties = new HashMap<>();

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getCr() { return cr; }
        public void setCr(String cr) { this.cr = cr; }

        public Integer getHp() { return hp; }
        public void setHp(Integer hp) { this.hp = hp; }

        public Integer getAc() { return ac; }
        public void setAc(Integer ac) { this.ac = ac; }

        public String getSize() { return size; }
        public void setSize(String size) { this.size = size; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getAlignment() { return alignment; }
        public void setAlignment(String alignment) { this.alignment = alignment; }

        public Map<String, Integer> getAbilities() { return abilities; }
        public void setAbilities(Map<String, Integer> abilities) { this.abilities = abilities; }

        public Map<String, Integer> getSaves() { return saves; }
        public void setSaves(Map<String, Integer> saves) { this.saves = saves; }

        public String getSpeed() { return speed; }
        public void setSpeed(String speed) { this.speed = speed; }

        public List<String> getAttacks() { return attacks; }
        public void setAttacks(List<String> attacks) { this.attacks = attacks; }

        public List<String> getSkills() { return skills; }
        public void setSkills(List<String> skills) { this.skills = skills; }

        public List<String> getTraits() { return traits; }
        public void setTraits(List<String> traits) { this.traits = traits; }

        public List<String> getActions() { return actions; }
        public void setActions(List<String> actions) { this.actions = actions; }

        public Map<String, Object> getAdditionalProperties() { return additionalProperties; }
        public void setAdditionalProperties(Map<String, Object> additionalProperties) { 
            this.additionalProperties = additionalProperties; 
        }
        
        public void addProperty(String key, Object value) {
            this.additionalProperties.put(key, value);
        }
    }

    // Getters and setters for all fields
    public Map<String, Object> getHeader() { return header; }
    public void setHeader(Map<String, Object> header) { this.header = header; }

    public Map<String, Object> getEntities() { return entities; }
    public void setEntities(Map<String, Object> entities) { this.entities = entities; }

    public Map<String, EntityStatBlock> getEntityStats() { return entityStats; }
    public void setEntityStats(Map<String, EntityStatBlock> entityStats) { this.entityStats = entityStats; }

    public Map<String, Object> getLoot() { return loot; }
    public void setLoot(Map<String, Object> loot) { this.loot = loot; }

    public Map<String, Object> getTraps() { return traps; }
    public void setTraps(Map<String, Object> traps) { this.traps = traps; }

    public Map<String, Object> getPuzzles() { return puzzles; }
    public void setPuzzles(Map<String, Object> puzzles) { this.puzzles = puzzles; }

    public Map<String, Object> getRooms() { return rooms; }
    public void setRooms(Map<String, Object> rooms) { this.rooms = rooms; }

    public Map<String, Object> getPassages() { return passages; }
    public void setPassages(Map<String, Object> passages) { this.passages = passages; }

    public Map<String, Object> getParty() { return party; }
    public void setParty(Map<String, Object> party) { this.party = party; }

    public Map<String, String> getTerrainLegend() { return terrainLegend; }
    public void setTerrainLegend(Map<String, String> terrainLegend) { this.terrainLegend = terrainLegend; }

    public Map<String, Object> getSymbolToEntity() { return symbolToEntity; }
    public void setSymbolToEntity(Map<String, Object> symbolToEntity) { this.symbolToEntity = symbolToEntity; }

    public Map<String, Object> getMarkers() { return markers; }
    public void setMarkers(Map<String, Object> markers) { this.markers = markers; }

    public List<String> getGrid() { return grid; }
    public void setGrid(List<String> grid) { this.grid = grid; }

    public Map<String, Object> getNpcs() { return npcs; }
    public void setNpcs(Map<String, Object> npcs) { this.npcs = npcs; }

    public Map<String, Object> getObstacles() { return obstacles; }
    public void setObstacles(Map<String, Object> obstacles) { this.obstacles = obstacles; }

    public Map<String, Object> getResourceNodes() { return resourceNodes; }
    public void setResourceNodes(Map<String, Object> resourceNodes) { this.resourceNodes = resourceNodes; }

    public Map<String, Object> getMagicalFeatures() { return magicalFeatures; }
    public void setMagicalFeatures(Map<String, Object> magicalFeatures) { this.magicalFeatures = magicalFeatures; }

    public Map<String, Object> getNaturalFeatures() { return naturalFeatures; }
    public void setNaturalFeatures(Map<String, Object> naturalFeatures) { this.naturalFeatures = naturalFeatures; }

    public Map<String, Object> getMetaStatus() { return metaStatus; }
    public void setMetaStatus(Map<String, Object> metaStatus) { this.metaStatus = metaStatus; }

    public Map<String, Object> getQuests() { return quests; }
    public void setQuests(Map<String, Object> quests) { this.quests = quests; }

    public Map<String, Object> getQuestObjectives() { return questObjectives; }
    public void setQuestObjectives(Map<String, Object> questObjectives) { this.questObjectives = questObjectives; }

    public Map<String, Object> getStoryElements() { return storyElements; }
    public void setStoryElements(Map<String, Object> storyElements) { this.storyElements = storyElements; }

    public Map<String, Object> getTerrainMap() { return terrainMap; }
    public void setTerrainMap(Map<String, Object> terrainMap) { this.terrainMap = terrainMap; }
}
