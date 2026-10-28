package ai.elthoria.worldsim.seeding;

import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.List;
import java.util.Locale;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Reusable policy for projecting campaign hex metadata and named locations into
 * the simulation snapshot. Repository traversal and entity adaptation stay at
 * the application boundary.
 */
public final class WorldSimulationCampaignWorldProjector {

    public record HexLocationInput(
            String coordinate,
            String climate,
            String terrainType,
            Integer dangerLevel,
            String poiType,
            String name) {
    }

    public record NamedLocationInput(
            String name,
            String worldStatus,
            String security) {
    }

    public void projectHex(WorldSimState state, HexLocationInput input) {
        if (state == null || input == null || input.coordinate() == null) {
            return;
        }
        String regionId = regionForHex(state, input.coordinate());
        SimRegion region = regionId == null ? null : state.getRegions().get(regionId);
        if (region != null) {
            if (region.getClimate() == null && input.climate() != null) {
                region.setClimate(input.climate());
            }
            if (region.getTerrainType() == null && input.terrainType() != null) {
                region.setTerrainType(input.terrainType());
            }
            if (input.dangerLevel() != null && input.dangerLevel() >= 6) {
                region.setSafety(clamp01(region.getSafety() - input.dangerLevel() / 40.0));
                region.setLocalFear(clamp01(region.getLocalFear() + input.dangerLevel() / 50.0));
            }
        }

        String poiType = input.poiType() == null ? "" : input.poiType().toLowerCase(Locale.ROOT);
        boolean habitation = isHabitation(poiType);
        boolean occupied = state.getSettlements().values().stream()
                .anyMatch(settlement -> input.coordinate().equals(settlement.getHexCoordinate()));
        if (!habitation || occupied || input.name() == null || input.name().isBlank()) {
            return;
        }

        String id = "settlement." + slug(input.name());
        if (state.getSettlements().containsKey(id)) {
            return;
        }
        SimSettlement settlement = SimSettlement.builder()
                .id(id)
                .name(input.name())
                .hexCoordinate(input.coordinate())
                .regionId(regionId)
                .type(poiType.contains("city") ? SimSettlement.Type.MarketTown
                        : poiType.contains("keep") ? SimSettlement.Type.FortressTown
                        : SimSettlement.Type.Village)
                .security(input.dangerLevel() != null
                        ? clamp01(1.0 - input.dangerLevel() / 10.0) : 0.5)
                .build();
        state.getSettlements().put(id, settlement);
        if (region != null && !region.getSettlementIds().contains(id)) {
            region.getSettlementIds().add(id);
        }
    }

    public void projectNamedLocation(WorldSimState state, NamedLocationInput input) {
        if (state == null || input == null || input.name() == null || input.name().isBlank()) {
            return;
        }
        String id = "settlement." + slug(input.name());
        SimSettlement settlement = state.getSettlements().get(id);
        if (settlement == null) {
            return;
        }

        String status = input.worldStatus() == null
                ? "" : input.worldStatus().toLowerCase(Locale.ROOT);
        switch (status) {
            case "destroyed" -> {
                settlement.setDevelopmentLevel(clamp01(settlement.getDevelopmentLevel() * 0.3));
                settlement.setUnrestRisk(clamp01(settlement.getUnrestRisk() + 0.3));
                SimRegion region = settlement.getRegionId() == null
                        ? null : state.getRegions().get(settlement.getRegionId());
                if (region != null) {
                    region.setDevastation(clamp01(region.getDevastation() + 0.2));
                }
            }
            case "damaged" -> settlement.setDevelopmentLevel(
                    clamp01(settlement.getDevelopmentLevel() * 0.7));
            case "hidden" -> settlement.setGossipDensity(
                    clamp01(settlement.getGossipDensity() * 0.5));
            default -> {
            }
        }
        if ("low".equalsIgnoreCase(input.security() == null ? "" : input.security())) {
            settlement.setSecurity(clamp01(settlement.getSecurity() - 0.15));
        }
    }

    private boolean isHabitation(String poiType) {
        return poiType.contains("town") || poiType.contains("village")
                || poiType.contains("city") || poiType.contains("keep")
                || poiType.contains("settlement");
    }

    private String regionForHex(WorldSimState state, String hex) {
        for (String regionId : state.sortedRegionIds()) {
            if (state.getRegions().get(regionId).getHexCoordinates().contains(hex)) {
                return regionId;
            }
        }
        List<String> ids = state.sortedRegionIds();
        return ids.isEmpty() ? null : ids.get(0);
    }

    private String slug(String input) {
        String slug = input.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        return slug.isEmpty() ? "unnamed" : slug;
    }
}
