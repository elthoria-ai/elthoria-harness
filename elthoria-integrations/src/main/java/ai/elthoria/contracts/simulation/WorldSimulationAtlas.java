package ai.elthoria.contracts.simulation;

import java.util.List;

/**
 * Versioned, immutable player-facing atlas for a living-world simulation.
 *
 * <p>The atlas deliberately exposes bounded geographic, civic, economic, and travel context
 * without leaking the mutable simulation aggregate or its hidden narrative trackers.</p>
 */
public record WorldSimulationAtlas(
        String schemaVersion,
        Long simulationId,
        int week,
        String season,
        Summary summary,
        MapReference map,
        PartyLocation party,
        List<Region> regions,
        List<Settlement> settlements
) {
    public static final String SCHEMA_VERSION = "elthoria.world-simulation-atlas.v1";

    public WorldSimulationAtlas {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        summary = summary == null ? new Summary(0, 0, 0, 0, 0, 0) : summary;
        map = map == null ? new MapReference(null, List.of(), false) : map;
        regions = copy(regions);
        settlements = copy(settlements);
    }

    public record Summary(
            int regionCount,
            int includedRegionCount,
            int settlementCount,
            int includedSettlementCount,
            int stressedRegionCount,
            int insecureSettlementCount
    ) {}

    public record MapReference(Long primaryMapEntityId, List<Long> managedMapEntityIds, boolean bound) {
        public MapReference {
            managedMapEntityIds = copy(managedMapEntityIds);
        }
    }

    public record NamedReference(String id, String label) {}

    public record PartyLocation(
            NamedReference region,
            NamedReference settlement,
            String hexCoordinate,
            WorldTravelPlan activeTravel
    ) {}

    public record ProvinceHead(
            NamedReference agent,
            NamedReference faction,
            String displayName,
            String jurisdictionTitle,
            String politicalStyle
    ) {}

    public record MarketPulse(double supply, double price) {}

    public record Region(
            String id,
            String name,
            String polityId,
            Long sourceRegionId,
            NamedReference controller,
            ProvinceHead provinceHead,
            String terrain,
            String climate,
            boolean partyLocation,
            int hexCount,
            List<String> hexCoordinates,
            int settlementCount,
            List<NamedReference> settlements,
            double population,
            double harvestQuality,
            double devastation,
            MarketPulse grain,
            MarketPulse luxury,
            MarketPulse medicine,
            double lawOrder,
            double safety,
            double unrest,
            double fear,
            double gossipHeat,
            double refugeeFlow,
            double merchantPresence,
            double militaryPresence,
            double noblePresence,
            double templePresence,
            double servantDensity,
            double servantWagePressure,
            Economy economy,
            NarrativeProfile profile,
            double risk
    ) {
        public Region {
            hexCoordinates = copy(hexCoordinates);
            settlements = copy(settlements);
        }
    }

    public record Economy(
            List<String> dominantSpecialties,
            List<Goods> goods,
            double productionOutput,
            double productivity,
            double logisticsAccess,
            double educationAccess,
            double technologyAdoption,
            double securityIndex,
            double wageIndex
    ) {
        public Economy {
            dominantSpecialties = copy(dominantSpecialties);
            goods = copy(goods);
        }
    }

    public record Goods(
            String key,
            double supply,
            double demand,
            double price,
            double production,
            double productivity,
            double scarcity,
            double strategicValue,
            double wagePressure
    ) {}

    public record Settlement(
            String id,
            String name,
            NamedReference region,
            String hexCoordinate,
            String type,
            boolean partyLocation,
            List<String> productionSpecialties,
            double populationShare,
            double development,
            double modernity,
            double productivity,
            double marketAccess,
            double roadAccess,
            double transportCapacity,
            double rawMaterialAccess,
            double educationAccess,
            double literacyRate,
            double guildPresence,
            double templePresence,
            double mageInfrastructure,
            double security,
            double lawOrder,
            double sanitation,
            double costOfLiving,
            double wageLevel,
            double socialMobility,
            double gossipDensity,
            double unrest,
            double administrativeCapacity,
            NarrativeProfile profile,
            double risk
    ) {
        public Settlement {
            productionSpecialties = copy(productionSpecialties);
        }
    }

    public record NarrativeProfile(
            String shortDescription,
            int lastUpdatedWeek,
            List<Dimension> dimensions
    ) {
        public NarrativeProfile {
            dimensions = copy(dimensions);
        }
    }

    public record Dimension(
            String key,
            String value,
            String changeability,
            double confidence,
            int lastChangedWeek
    ) {}

    private static <T> List<T> copy(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }
}
