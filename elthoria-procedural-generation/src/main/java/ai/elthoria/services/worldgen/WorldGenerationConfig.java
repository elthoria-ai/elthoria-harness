package ai.elthoria.services.worldgen;

import lombok.Builder;
import lombok.Data;

/**
 * Configuration for world generation parameters
 */
@Data
@Builder
public class WorldGenerationConfig {
    
    // Map dimensions
    @Builder.Default
    private int width = 30;
    
    @Builder.Default
    private int height = 20;
    
    @Builder.Default
    private String coordinateSystem = "offset-odd-r";
    
    @Builder.Default
    private int hexScale = 6; // miles per hex
    
    // Random seed for reproducibility
    @Builder.Default
    private long seed = System.currentTimeMillis();
    
    // World theme
    @Builder.Default
    private WorldTheme theme = WorldTheme.BALANCED;
    
    // Civilization density
    @Builder.Default
    private CivilizationDensity civilizationDensity = CivilizationDensity.MODERATE;
    
    // Magic level
    @Builder.Default
    private MagicLevel magicLevel = MagicLevel.MEDIUM;
    
    // Overall danger level
    @Builder.Default
    private DangerLevel dangerLevel = DangerLevel.MODERATE;
    
    // Terrain generation parameters
    @Builder.Default
    private double terrainRoughness = 0.5; // 0.0-1.0, affects mountain frequency
    
    @Builder.Default
    private double moistureLevel = 0.5; // 0.0-1.0, affects water/forest frequency
    
    @Builder.Default
    private double temperatureVariation = 0.5; // 0.0-1.0, affects climate diversity
    
    // Faction parameters
    @Builder.Default
    private int minFactions = 2;
    
    @Builder.Default
    private int maxFactions = 5;
    
    // Settlement parameters
    @Builder.Default
    private int minCities = 2;
    
    @Builder.Default
    private int maxCities = 6;
    
    @Builder.Default
    private int minVillages = 5;
    
    @Builder.Default
    private int maxVillages = 15;
    
    // Feature density
    @Builder.Default
    private double poiDensity = 0.15; // % of hexes with POIs
    
    @Builder.Default
    private double ruinDensity = 0.05; // % of hexes with ruins
    
    @Builder.Default
    private double dungeonDensity = 0.03; // % of hexes with dungeons
    
    // Campaign metadata
    @Builder.Default
    private String campaignName = "Generated Campaign";
    
    @Builder.Default
    private String worldTitle = "Unnamed World";
    
    @Builder.Default
    private String currentSeason = "spring";
    
    @Builder.Default
    private String currentDate = "Year 1, Day 1";
    
    public enum WorldTheme {
        PEACEFUL,           // Low conflict, abundant resources
        BALANCED,          // Mix of civilized and wild areas
        WAR_TORN,          // Active conflicts, faction warfare
        EXPLORATION,       // Lots of unexplored areas, mysteries
        POST_APOCALYPTIC,  // Ruins, scarcity, danger
        MYTHIC,            // High magic, legendary features
        GRIM_DARK,         // Dark, oppressive, dangerous
        FRONTIER           // New settlements, pioneering
    }
    
    public enum CivilizationDensity {
        SPARSE(0.5),      // Few settlements, mostly wilderness
        MODERATE(1.0),    // Balanced civilization/wilderness
        DENSE(1.5);       // Many settlements, less wilderness
        
        public final double multiplier;
        CivilizationDensity(double multiplier) { this.multiplier = multiplier; }
    }
    
    public enum MagicLevel {
        NONE(0.0),        // No magical features
        LOW(0.3),         // Rare magical elements
        MEDIUM(1.0),      // Moderate magical presence
        HIGH(2.0),        // Abundant magical features
        UBIQUITOUS(3.0);  // Magic everywhere
        
        public final double multiplier;
        MagicLevel(double multiplier) { this.multiplier = multiplier; }
    }
    
    public enum DangerLevel {
        SAFE(0.5),        // Low danger, few threats
        MODERATE(1.0),    // Balanced danger
        DANGEROUS(1.5),   // High danger
        DEADLY(2.0);      // Extreme danger everywhere
        
        public final double multiplier;
        DangerLevel(double multiplier) { this.multiplier = multiplier; }
    }
}
