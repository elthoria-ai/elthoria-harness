package ai.elthoria.worldsim.seeding;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.List;
import java.util.Locale;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Reusable campaign-to-simulation overlay policy for authoring entities.
 *
 * <p>The projector accepts neutral records so persistence entities stay at the
 * application boundary. Provenance matching, deterministic naming, and the
 * region/faction/POI semantics are shared by seed-time and live-sync callers.</p>
 */
public final class WorldSimulationCampaignOverlayProjector {

    private static final String MODULE = "sim.seed.campaign";

    public record CampaignRegionInput(
            Long sourceId,
            String name,
            String terrainType,
            String climate,
            List<String> hexes,
            Integer dangerLevel) {
        public CampaignRegionInput {
            hexes = hexes == null ? List.of() : List.copyOf(hexes);
        }
    }

    public record CampaignFactionInput(
            Long sourceId,
            String name,
            String alignment,
            Integer influence,
            String goals) {
    }

    public record CampaignPoiInput(
            String name,
            String coordinate,
            String poiType,
            Integer dangerRating,
            String status) {
    }

    public SimRegion upsertRegion(WorldSimState state, CampaignRegionInput input) {
        if (state == null || input == null || input.name() == null || input.name().isBlank()) {
            return null;
        }
        SimRegion region = input.sourceId() == null ? null
                : state.getRegions().values().stream()
                        .filter(candidate -> input.sourceId().equals(candidate.getSourceRegionId()))
                        .findFirst().orElse(null);
        if (region != null) {
            region.setName(input.name());
        } else {
            String id = "region." + slug(input.name());
            region = state.getRegions().computeIfAbsent(id, key -> SimRegion.builder()
                    .id(key)
                    .name(input.name())
                    .build());
        }
        region.setSourceRegionId(input.sourceId());
        if (input.terrainType() != null) {
            region.setTerrainType(input.terrainType());
        }
        if (input.climate() != null) {
            region.setClimate(input.climate());
        }
        for (String hex : input.hexes()) {
            if (!region.getHexCoordinates().contains(hex)) {
                region.getHexCoordinates().add(hex);
            }
        }
        if (input.dangerLevel() != null) {
            region.setSafety(clamp01(1.0 - input.dangerLevel() / 10.0));
        }
        return region;
    }

    public SimFaction upsertFaction(WorldSimState state, CampaignFactionInput input) {
        if (state == null || input == null || input.name() == null || input.name().isBlank()) {
            return null;
        }
        Long sourceId = input.sourceId();
        SimFaction faction = state.getFactions().values().stream()
                .filter(candidate -> sourceId != null && sourceId.equals(candidate.getSourceFactionOrganizationId()))
                .findFirst().orElse(null);
        if (faction != null) {
            faction.setName(input.name());
        } else {
            String id = "faction." + slug(input.name());
            faction = state.getFactions().computeIfAbsent(id, key -> SimFaction.builder()
                    .id(key)
                    .name(input.name())
                    .build());
        }
        faction.setSourceFactionOrganizationId(sourceId);
        faction.setType(guessFactionType(input.name(), input.alignment()));
        if (input.influence() != null) {
            faction.setPower(clamp01(input.influence() / 10.0));
            faction.setInfluence(clamp01(input.influence() / 10.0));
        }
        if (input.goals() != null && !input.goals().isBlank()) {
            faction.getAgendaVector().put(slug(input.goals()), 0.6);
        }
        return faction;
    }

    public void upsertPointOfInterest(WorldSimState state, CampaignPoiInput input, SimRng rng) {
        if (state == null || input == null || input.name() == null || input.name().isBlank()) {
            return;
        }
        String coordinate = input.coordinate();
        String regionId = coordinate != null ? regionForHex(state, coordinate) : firstRegionId(state);
        SimRegion region = regionId == null ? null : state.getRegions().get(regionId);
        String type = input.poiType() == null ? "" : input.poiType().toLowerCase(Locale.ROOT);
        boolean habitation = type.contains("town") || type.contains("village")
                || type.contains("city") || type.contains("keep") || type.contains("settlement");
        if (habitation) {
            String id = "settlement." + slug(input.name());
            if (!state.getSettlements().containsKey(id)) {
                state.getSettlements().put(id, SimSettlement.builder()
                        .id(id)
                        .name(input.name())
                        .hexCoordinate(coordinate)
                        .regionId(regionId)
                        .type(SimSettlement.Type.Village)
                        .security(input.dangerRating() != null
                                ? clamp01(1.0 - input.dangerRating() / 10.0) : 0.5)
                        .build());
                if (region != null) {
                    region.getSettlementIds().add(id);
                }
            }
        } else if (region != null && input.dangerRating() != null && input.dangerRating() >= 5
                && !"cleared".equalsIgnoreCase(input.status() == null ? "" : input.status())) {
            region.setLocalFear(clamp01(region.getLocalFear() + input.dangerRating() / 40.0));
            String rumorId = "rum.seed.poi." + slug(input.name());
            if (!state.getRumors().containsKey(rumorId)) {
                double virality = rng == null
                        ? 0.3
                        : 0.3 + rng.rollFloat(MODULE, rumorId, "virality") * 0.2;
                state.getRumors().put(rumorId, Rumor.builder()
                        .id(rumorId)
                        .claimType(Rumor.ClaimType.partial_truth)
                        .summary("Travelers whisper of danger near " + input.name())
                        .subject(regionId)
                        .truthValue(0.7)
                        .virality(virality)
                        .scandalValue(0.2)
                        .createdWeek(0)
                        .build());
            }
        }
    }

    private String regionForHex(WorldSimState state, String hex) {
        for (String regionId : state.sortedRegionIds()) {
            if (state.getRegions().get(regionId).getHexCoordinates().contains(hex)) {
                return regionId;
            }
        }
        return firstRegionId(state);
    }

    private String firstRegionId(WorldSimState state) {
        List<String> ids = state.sortedRegionIds();
        return ids.isEmpty() ? null : ids.get(0);
    }

    private String guessFactionType(String name, String alignment) {
        String lower = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (lower.contains("temple") || lower.contains("church") || lower.contains("faith")) {
            return "temple";
        }
        if (lower.contains("guild") || lower.contains("merchant") || lower.contains("trade")) {
            return "merchant_guild";
        }
        if (lower.contains("guard") || lower.contains("legion") || lower.contains("army")
                || lower.contains("knight")) {
            return "military";
        }
        if (lower.contains("thie") || lower.contains("shadow") || lower.contains("underworld")
                || (alignment != null && alignment.toLowerCase(Locale.ROOT).contains("evil"))) {
            return "criminal_network";
        }
        if (lower.contains("court") || lower.contains("crown") || lower.contains("royal")) {
            return "royal_court";
        }
        if (lower.contains("mage") || lower.contains("arcane") || lower.contains("academy")) {
            return "mage_tower";
        }
        if (lower.contains("house")) {
            return "noble_house";
        }
        return "guild";
    }

    private String slug(String input) {
        if (input == null) {
            return "unnamed";
        }
        String slug = input.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        return slug.isEmpty() ? "unnamed" : slug;
    }
}
