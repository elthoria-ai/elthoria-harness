package ai.elthoria.worldsim.atlas;

import ai.elthoria.contracts.simulation.WorldSimulationAtlas;
import ai.elthoria.worldsim.model.GoodsMarket;
import ai.elthoria.worldsim.model.OpenSchemaDimension;
import ai.elthoria.worldsim.model.OpenSchemaProfile;
import ai.elthoria.worldsim.model.PartyState;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.contracts.WorldTravelPlanProjector;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class WorldSimulationAtlasProjector {

    private WorldSimulationAtlasProjector() {
    }

    private static final int MAX_REGIONS = 240;
    private static final int MAX_SETTLEMENTS = 600;
    private static final int MAX_MANAGED_MAPS = 32;
    private static final int MAX_HEXES_PER_REGION = 256;
    private static final int MAX_SETTLEMENTS_PER_REGION = 80;
    private static final int MAX_SPECIALTIES = 12;
    private static final int MAX_GOODS = 24;
    private static final int MAX_PROFILE_DIMENSIONS = 12;
    private static final Comparator<String> TEXT =
            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER);

    public static WorldSimulationAtlas project(Long simulationId, WorldSimState state) {
        if (state == null) {
            return empty(simulationId);
        }

        Map<String, SimRegion> regionLookup = safeMap(state.getRegions());
        Map<String, SimSettlement> settlementLookup = safeMap(state.getSettlements());
        Map<String, SimFaction> factionLookup = safeMap(state.getFactions());
        Map<String, SimAgent> agentLookup = safeMap(state.getAgents());
        PartyState party = state.getParty();
        String currentRegionId = party == null ? null : party.getCurrentRegionId();
        String currentSettlementId = party == null ? null : party.getCurrentSettlementId();

        List<SimRegion> allRegions = regionLookup.values().stream()
                .filter(Objects::nonNull)
                .filter(region -> present(region.getId()))
                .toList();
        List<SimSettlement> allSettlements = settlementLookup.values().stream()
                .filter(Objects::nonNull)
                .filter(settlement -> present(settlement.getId()))
                .toList();

        List<SimRegion> selectedRegions = allRegions.stream()
                .sorted(Comparator
                        .comparing((SimRegion region) -> !Objects.equals(region.getId(), currentRegionId))
                        .thenComparing(Comparator.comparingDouble(
                                WorldSimulationAtlasProjector::regionRisk).reversed())
                        .thenComparing(SimRegion::getName, TEXT)
                        .thenComparing(SimRegion::getId, TEXT))
                .limit(MAX_REGIONS)
                .toList();
        List<SimSettlement> selectedSettlements = allSettlements.stream()
                .sorted(Comparator
                        .comparing((SimSettlement settlement) ->
                                !Objects.equals(settlement.getId(), currentSettlementId))
                        .thenComparing(Comparator.comparingDouble(
                                WorldSimulationAtlasProjector::settlementRisk).reversed())
                        .thenComparing(SimSettlement::getName, TEXT)
                        .thenComparing(SimSettlement::getId, TEXT))
                .limit(MAX_SETTLEMENTS)
                .toList();

        int stressedRegions = (int) allRegions.stream()
                .filter(region -> regionRisk(region) >= 0.6)
                .count();
        int insecureSettlements = (int) allSettlements.stream()
                .filter(settlement -> settlement.getSecurity() < 0.4 || settlement.getUnrestRisk() >= 0.6)
                .count();

        WorldSimulationAtlas.Summary summary = new WorldSimulationAtlas.Summary(
                allRegions.size(),
                selectedRegions.size(),
                allSettlements.size(),
                selectedSettlements.size(),
                stressedRegions,
                insecureSettlements);
        WorldSimulationAtlas.MapReference map = new WorldSimulationAtlas.MapReference(
                state.getMapEntityId(),
                safeList(state.getManagedMapEntityIds()).stream()
                        .filter(Objects::nonNull)
                        .distinct()
                        .limit(MAX_MANAGED_MAPS)
                        .toList(),
                state.getMapEntityId() != null || !safeList(state.getManagedMapEntityIds()).isEmpty());

        return new WorldSimulationAtlas(
                WorldSimulationAtlas.SCHEMA_VERSION,
                simulationId,
                state.getWeek(),
                state.getSeason() == null ? null : state.getSeason().name(),
                summary,
                map,
                partyLocation(party, regionLookup, settlementLookup),
                selectedRegions.stream()
                        .map(region -> region(
                                region,
                                currentRegionId,
                                settlementLookup,
                                factionLookup,
                                agentLookup))
                        .toList(),
                selectedSettlements.stream()
                        .map(settlement -> settlement(
                                settlement, currentSettlementId, regionLookup))
                        .toList());
    }

    private static WorldSimulationAtlas empty(Long simulationId) {
        return new WorldSimulationAtlas(
                WorldSimulationAtlas.SCHEMA_VERSION,
                simulationId,
                0,
                null,
                null,
                null,
                null,
                List.of(),
                List.of());
    }

    private static WorldSimulationAtlas.PartyLocation partyLocation(
            PartyState party,
            Map<String, SimRegion> regions,
            Map<String, SimSettlement> settlements
    ) {
        if (party == null) {
            return null;
        }
        return new WorldSimulationAtlas.PartyLocation(
                regionReference(party.getCurrentRegionId(), regions),
                settlementReference(party.getCurrentSettlementId(), settlements),
                party.getCurrentHexCoordinate(),
                WorldTravelPlanProjector.project(party.getActiveTravel()));
    }

    private static WorldSimulationAtlas.Region region(
            SimRegion source,
            String currentRegionId,
            Map<String, SimSettlement> settlements,
            Map<String, SimFaction> factions,
            Map<String, SimAgent> agents
    ) {
        List<String> settlementIds = regionSettlementIds(source, settlements);
        SimRegion.ProvinceHead head = source.getProvinceHead();
        return new WorldSimulationAtlas.Region(
                source.getId(),
                source.getName(),
                source.getPolityId(),
                source.getSourceRegionId(),
                factionReference(source.getControllingFactionId(), factions),
                provinceHead(head, factions, agents),
                source.getTerrainType(),
                source.getClimate(),
                Objects.equals(source.getId(), currentRegionId),
                safeList(source.getHexCoordinates()).size(),
                safeList(source.getHexCoordinates()).stream()
                        .filter(WorldSimulationAtlasProjector::present)
                        .distinct()
                        .limit(MAX_HEXES_PER_REGION)
                        .toList(),
                settlementIds.size(),
                settlementIds.stream()
                        .limit(MAX_SETTLEMENTS_PER_REGION)
                        .map(id -> settlementReference(id, settlements))
                        .filter(Objects::nonNull)
                        .toList(),
                source.getPopulation(),
                source.getHarvestQuality(),
                source.getDevastation(),
                new WorldSimulationAtlas.MarketPulse(source.getGrainSupply(), source.getGrainPrice()),
                new WorldSimulationAtlas.MarketPulse(source.getLuxurySupply(), source.getLuxuryPrice()),
                new WorldSimulationAtlas.MarketPulse(source.getMedicineSupply(), source.getMedicinePrice()),
                source.getLawOrder(),
                source.getSafety(),
                source.getLocalUnrest(),
                source.getLocalFear(),
                source.getLocalGossipHeat(),
                source.getRefugeeFlow(),
                source.getMerchantPresence(),
                source.getMilitaryPresence(),
                source.getNoblePresence(),
                source.getTemplePresence(),
                source.getServantDensity(),
                source.getServantWagePressure(),
                economy(source.getEconomy()),
                profile(source.getProfile()),
                regionRisk(source));
    }

    private static List<String> regionSettlementIds(
            SimRegion region,
            Map<String, SimSettlement> settlements
    ) {
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        safeList(region.getSettlementIds()).stream()
                .filter(WorldSimulationAtlasProjector::present)
                .forEach(ids::add);
        settlements.values().stream()
                .filter(Objects::nonNull)
                .filter(settlement -> Objects.equals(region.getId(), settlement.getRegionId()))
                .map(SimSettlement::getId)
                .filter(WorldSimulationAtlasProjector::present)
                .sorted(TEXT)
                .forEach(ids::add);
        return List.copyOf(ids);
    }

    private static WorldSimulationAtlas.ProvinceHead provinceHead(
            SimRegion.ProvinceHead source,
            Map<String, SimFaction> factions,
            Map<String, SimAgent> agents
    ) {
        if (source == null) {
            return null;
        }
        SimAgent agent = agents.get(source.getAgentId());
        String displayName = present(source.getDisplayName())
                ? source.getDisplayName()
                : agent == null ? null : agent.getName();
        return new WorldSimulationAtlas.ProvinceHead(
                named(source.getAgentId(), displayName),
                factionReference(source.getFactionId(), factions),
                displayName,
                source.getJurisdictionTitle(),
                source.getPoliticalStyle());
    }

    private static WorldSimulationAtlas.Economy economy(SimRegion.Economy source) {
        if (source == null) {
            return null;
        }
        List<WorldSimulationAtlas.Goods> goods = safeMap(source.getGoods()).entrySet().stream()
                .filter(entry -> present(entry.getKey()) && entry.getValue() != null)
                .sorted(Map.Entry.comparingByKey(TEXT))
                .limit(MAX_GOODS)
                .map(entry -> goods(entry.getKey(), entry.getValue()))
                .toList();
        return new WorldSimulationAtlas.Economy(
                safeList(source.getDominantSpecialties()).stream()
                        .filter(WorldSimulationAtlasProjector::present)
                        .distinct()
                        .limit(MAX_SPECIALTIES)
                        .toList(),
                goods,
                source.getProductionOutput(),
                source.getProductivity(),
                source.getLogisticsAccess(),
                source.getEducationAccess(),
                source.getTechnologyAdoption(),
                source.getSecurityIndex(),
                source.getWageIndex());
    }

    private static WorldSimulationAtlas.Goods goods(String key, GoodsMarket source) {
        return new WorldSimulationAtlas.Goods(
                key,
                source.getSupply(),
                source.getDemand(),
                source.getPrice(),
                source.getProduction(),
                source.getProductivity(),
                source.getScarcity(),
                source.getStrategicValue(),
                source.getWagePressure());
    }

    private static WorldSimulationAtlas.Settlement settlement(
            SimSettlement source,
            String currentSettlementId,
            Map<String, SimRegion> regions
    ) {
        return new WorldSimulationAtlas.Settlement(
                source.getId(),
                source.getName(),
                regionReference(source.getRegionId(), regions),
                source.getHexCoordinate(),
                source.getType() == null ? null : source.getType().name(),
                Objects.equals(source.getId(), currentSettlementId),
                safeList(source.getProductionSpecialties()).stream()
                        .filter(WorldSimulationAtlasProjector::present)
                        .distinct()
                        .limit(MAX_SPECIALTIES)
                        .toList(),
                source.getPopulationShare(),
                source.getDevelopmentLevel(),
                source.getModernityLevel(),
                source.getProductivity(),
                source.getMarketAccess(),
                source.getRoadAccess(),
                source.getTransportCapacity(),
                source.getRawMaterialAccess(),
                source.getEducationAccess(),
                source.getLiteracyRate(),
                source.getGuildPresence(),
                source.getTemplePresence(),
                source.getMageInfrastructure(),
                source.getSecurity(),
                source.getLawOrder(),
                source.getSanitation(),
                source.getCostOfLiving(),
                source.getWageLevel(),
                source.getSocialMobility(),
                source.getGossipDensity(),
                source.getUnrestRisk(),
                source.getAdministrativeCapacity(),
                profile(source.getProfile()),
                settlementRisk(source));
    }

    private static WorldSimulationAtlas.NarrativeProfile profile(OpenSchemaProfile source) {
        if (source == null) {
            return null;
        }
        List<WorldSimulationAtlas.Dimension> dimensions = safeMap(source.getDimensions()).entrySet().stream()
                .filter(entry -> entry.getValue() != null)
                .sorted(Map.Entry.comparingByKey(TEXT))
                .limit(MAX_PROFILE_DIMENSIONS)
                .map(entry -> dimension(entry.getKey(), entry.getValue()))
                .toList();
        return new WorldSimulationAtlas.NarrativeProfile(
                source.getShortDescription(),
                source.getLastUpdatedWeek(),
                dimensions);
    }

    private static WorldSimulationAtlas.Dimension dimension(String fallbackKey, OpenSchemaDimension source) {
        return new WorldSimulationAtlas.Dimension(
                present(source.getKey()) ? source.getKey() : fallbackKey,
                source.getValue(),
                source.getChangeability() == null ? null : source.getChangeability().name(),
                source.getConfidence(),
                source.getLastChangedWeek());
    }

    private static WorldSimulationAtlas.NamedReference regionReference(
            String id,
            Map<String, SimRegion> regions
    ) {
        if (!present(id)) {
            return null;
        }
        SimRegion region = regions.get(id);
        return named(id, region == null ? null : region.getName());
    }

    private static WorldSimulationAtlas.NamedReference settlementReference(
            String id,
            Map<String, SimSettlement> settlements
    ) {
        if (!present(id)) {
            return null;
        }
        SimSettlement settlement = settlements.get(id);
        return named(id, settlement == null ? null : settlement.getName());
    }

    private static WorldSimulationAtlas.NamedReference factionReference(
            String id,
            Map<String, SimFaction> factions
    ) {
        if (!present(id)) {
            return null;
        }
        SimFaction faction = factions.get(id);
        return named(id, faction == null ? null : faction.getName());
    }

    private static WorldSimulationAtlas.NamedReference named(String id, String label) {
        if (!present(id)) {
            return null;
        }
        return new WorldSimulationAtlas.NamedReference(id, present(label) ? label : id);
    }

    private static double regionRisk(SimRegion region) {
        return Math.max(
                Math.max(region.getLocalUnrest(), region.getLocalFear()),
                Math.max(region.getDevastation(), 1.0 - region.getSafety()));
    }

    private static double settlementRisk(SimSettlement settlement) {
        return Math.max(settlement.getUnrestRisk(), 1.0 - settlement.getSecurity());
    }

    private static boolean present(String value) {
        return value != null && !value.isBlank();
    }

    private static <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }

    private static <K, V> Map<K, V> safeMap(Map<K, V> values) {
        return values == null ? Map.of() : values;
    }
}