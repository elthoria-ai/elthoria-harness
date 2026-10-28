package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Request DTO for procedural exploration generation.
 * Mirrors the frontend ExplorationAIRequest structure but targets procedural generation.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProceduralExplorationRequest {

    // Environment context
    private String terrainType;
    private String climate;
    private String currentWeather;
    private String season;
    private int dangerLevel;
    private String poiType;
    private String poiName;
    private String poiDescription;

    // Party info
    private int partySize;
    private int averageLevel;
    private int totalHP;
    private int averageAC;
    private List<PartyMemberDTO> partyMembers;

    // Preferences
    private String desiredDifficulty; // easy, medium, hard, deadly
    private String encounterType;     // combat, exploration, social, mixed
    private boolean includeTraps;
    private boolean includePuzzles;
    private boolean includeLoot;

    // Generation mode
    private String generationMode; // suggestions, full-antlr, hybrid

    // Procedural-specific options
    private Long seed; // null = random seed
    private List<String> enabledTableCategories;
    private List<String> specificTables;

    // Grid options
    private Integer gridWidth;
    private Integer gridHeight;
    private String gridAlgorithm; // default, cellular_automata

    // Extended grid generation params
    private String biomeType;
    private String roomSizePreset; // small, medium, large, huge
    private Integer maxRooms;
    private String connectionDensity; // sparse, normal, dense
    private Integer passageWidth;
    private Integer numTraps;
    private Integer numPuzzles;
    private Integer numLoot;
    private Integer numEntities;
    private Integer numObstacles;
    private Integer numFurniture;
    private Integer numMagicalFeatures;
    private Integer numNaturalFeatures;
    private Integer numResourceNodes;
    private String entityDistribution; // clustered, spread, random
    private Boolean includeBosses;
    private Double bossChance;
    private String defaultFloorTerrain;
    private String storyMode; // none, light, full
    private String storyTheme;
    private String questMode; // none, simple, complex
    private Integer numQuests;
    private Integer questDifficulty;

    // Hex location context
    private String hexId;
    private String controllingFaction;
    private Integer factionInfluence; // 0-100
    private List<HexResourceDTO> resources;
    private List<HexConnectionDTO> connections;
    private List<HexEventDTO> events;
    private List<String> existingNpcNames;

    // Campaign context - journal entries for thematic generation
    private List<JournalEntryContextDTO> journalEntries;

    // NPC filter context
    private List<String> creatureTypes;
    private List<Long> specificNpcIds;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class JournalEntryContextDTO {
        private Long id;
        private String title;
        private String content;
        private String entryType;
        private boolean includeFullContent;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PartyMemberDTO {
        private long id;
        private String name;
        private int level;
        private int currentHP;
        private int maxHP;
        private int ac;
        private int initiativeBonus;
        private String className;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HexResourceDTO {
        private String type;
        private String name;
        private String abundance;
        private Integer harvestDifficulty;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HexConnectionDTO {
        private String type; // road, path, river, trail
        private String targetName;
        private String travelTime;
        private String difficulty;
        private String condition;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HexEventDTO {
        private String name;
        private String type;
        private String trigger;
        private String description;
    }
}
