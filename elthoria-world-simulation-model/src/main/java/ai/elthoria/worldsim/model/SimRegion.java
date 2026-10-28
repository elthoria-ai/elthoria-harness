package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SimRegion {

    private String id;

    private String name;

    private String polityId;

    private String controllingFactionId;

    /** Campaign linkage when seeded from the Region JPA entity. */
    private Long sourceRegionId;

    /** Terrain type label (forest, mountains, plains, ...). */
    private String terrainType;

    /** Climate label (temperate, arctic, tropical, arid, ...) — feeds harvest + encounter flavor. */
    private String climate;

    /** Hex coordinates ("x,y") covered by this region on the campaign map. */
    @Builder.Default
    private List<String> hexCoordinates = new ArrayList<>();

    @Builder.Default
    private List<String> settlementIds = new ArrayList<>();

    private ProvinceHead provinceHead;

    @Builder.Default
    private double population = 0.5;

    @Builder.Default
    private double harvestQuality = 0.6;

    @Builder.Default
    private double devastation = 0.0;

    @Builder.Default
    private double grainSupply = 0.6;

    @Builder.Default
    private double grainPrice = 0.4;

    @Builder.Default
    private double luxurySupply = 0.4;

    @Builder.Default
    private double luxuryPrice = 0.5;

    @Builder.Default
    private double medicineSupply = 0.5;

    @Builder.Default
    private double medicinePrice = 0.4;

    @Builder.Default
    private double lawOrder = 0.6;

    @Builder.Default
    private double safety = 0.6;

    @Builder.Default
    private double localUnrest = 0.1;

    @Builder.Default
    private double localFear = 0.1;

    @Builder.Default
    private double localGossipHeat = 0.2;

    @Builder.Default
    private double refugeeFlow = 0.05;

    @Builder.Default
    private double merchantPresence = 0.4;

    @Builder.Default
    private double militaryPresence = 0.3;

    @Builder.Default
    private double noblePresence = 0.3;

    @Builder.Default
    private double templePresence = 0.3;

    @Builder.Default
    private double servantDensity = 0.4;

    @Builder.Default
    private double servantWagePressure = 0.3;

    @Builder.Default
    private Economy economy = new Economy();

    /**
     * Open-schema profile for the region as an acting unit (EvolvingWorld §3.1.1). The vectors
     * above stay authoritative for mechanics — harvest, prices, law and order and unrest are the
     * macro layer's to move. This is the narrative read of what the province has become, and it
     * evolves off what actually happened in scenes staged inside it.
     */
    @Builder.Default
    private OpenSchemaProfile profile = new OpenSchemaProfile();

    /** Sub-threshold evidence about the region, awaiting promotion into {@link #profile}. */
    @Builder.Default
    private HiddenTracker hiddenTracker = new HiddenTracker();

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ProvinceHead {
        private String agentId;
        private String displayName;
        private String factionId;
        private String jurisdictionTitle;
        private String politicalStyle;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Economy {
        @Builder.Default
        private List<String> dominantSpecialties = new ArrayList<>();
        /** goodsKey -> local market state. */
        @Builder.Default
        private Map<String, GoodsMarket> goods = new LinkedHashMap<>();
        @Builder.Default
        private double productionOutput = 0.4;
        @Builder.Default
        private double productivity = 0.4;
        @Builder.Default
        private double logisticsAccess = 0.4;
        @Builder.Default
        private double educationAccess = 0.3;
        @Builder.Default
        private double technologyAdoption = 0.3;
        @Builder.Default
        private double securityIndex = 0.5;
        @Builder.Default
        private double wageIndex = 0.4;
    }
}
