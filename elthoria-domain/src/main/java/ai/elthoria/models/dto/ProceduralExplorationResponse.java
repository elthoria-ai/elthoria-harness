package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Response DTO for procedural exploration generation.
 * Mirrors the frontend ExplorationAIResponse structure.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProceduralExplorationResponse {

    private GridSuggestionsDTO gridSuggestions;
    private List<NPCRecommendationDTO> npcRecommendations;
    private NarrativeDTO narrative;
    private List<TerrainFeatureDTO> terrainFeatures;
    private List<EnvironmentObjectDTO> environmentObjects;
    private String antlrText;
    private GenerationInfoDTO generationInfo;
    private TableRollHistoryDTO tableRollHistory;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GridSuggestionsDTO {
        private String biomeType;
        private int width;
        private int height;
        private int roomCount;
        private List<String> specialTerrains;
        private String storyTheme;
        private String gridType;
        private int recommendedCellSize;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NPCRecommendationDTO {
        private Long npcId;
        private String name;
        private Object cr; // Can be number or string like "1/2"
        private String source; // "database" or "procedural"
        private String role;   // boss, elite, minion, neutral, ally
        private int quantity;
        private String generatedStatBlock;
        private Map<String, Object> scaledStats;
        private double environmentFitScore;
        private double partyFitScore;
        private List<NPCDescriptorDTO> descriptors;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NPCDescriptorDTO {
        private String tableName;
        private String category;
        private String label;
        private String result;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NarrativeDTO {
        private String description;
        private List<String> hooks;
        private List<String> secrets;
        private List<String> rewards;
        private String readAloudText;
        private String gmNotes;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TerrainFeatureDTO {
        private String type;
        private String effect;
        private Integer dcCheck;
        private String damage;
        private List<DescriptorDTO> descriptors;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EnvironmentObjectDTO {
        private String name;
        private String type; // furniture, decoration, container, feature
        private List<DescriptorDTO> descriptors;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DescriptorDTO {
        private String tag;       // Which tag category this came from (e.g., "Location", "Sensory", "Item")
        private String tableName; // Which table was rolled
        private String label;     // Human-readable label (e.g., "Appearance", "Smell")
        private String result;    // The rolled adjective/descriptor
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GenerationInfoDTO {
        private long seed;
        private long generationTimeMs;
        private int npcDatabaseMatches;
        private int npcScaled;
        private int tableRolls;
        private List<String> warnings;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TableRollResultDTO {
        private String tableName;
        private String tableType;
        private String category;
        private Object result; // String or List<String>
        private int count;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TableRollHistoryDTO {
        private List<TableRollResultDTO> rolls;
        private int totalRolls;
    }
}
