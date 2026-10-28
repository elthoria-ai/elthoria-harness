package ai.elthoria.worldsim.seeding;

import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.worldsim.map.WorldSimulationMapProjector;
import ai.elthoria.worldsim.model.FactionRelation;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.WarState;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Deterministically projects parsed campaign-map content into the simulation state.
 *
 * <p>This boundary owns map semantics and initial macro state. The executable host
 * remains responsible for loading/generating the parsed map and converting it to
 * the persisted raw map-attribute payload.</p>
 */
public final class WorldSimulationMapSeedProjector {

    private static final String MODULE = "sim.seed.map";

    private final WorldSimulationMapProjector mapProjector = new WorldSimulationMapProjector();

    public void project(
            WorldSimState state,
            ParsedHexMapData map,
            String worldTheme,
            SimRng rng,
            Map<String, Object> rawMapAttributes) {
        if (state == null || map == null || rng == null) {
            return;
        }

        state.setMapAttributes(rawMapAttributes == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(rawMapAttributes));
        state.setHexMapAttributes(mapProjector.projectHexAttributes(map));

        sortedEntries(map.getRegions()).forEach((key, mapRegion) -> {
            String id = "region." + slug(mapRegion.getName() == null ? key : mapRegion.getName());
            SimRegion region = state.getRegions().computeIfAbsent(id, regionId -> SimRegion.builder()
                    .id(regionId)
                    .harvestQuality(harvestForClimate(mapRegion.getClimate(), rng, regionId))
                    .build());
            region.setName(mapRegion.getName() == null ? key : mapRegion.getName());
            region.setTerrainType(mapRegion.getTerrainType());
            region.setClimate(mapRegion.getClimate());
            region.setHexCoordinates(new ArrayList<>(mapRegion.getHexes()));
            if (mapRegion.getRuler() != null && !mapRegion.getRuler().isBlank()) {
                region.setProvinceHead(SimRegion.ProvinceHead.builder()
                        .displayName(mapRegion.getRuler())
                        .jurisdictionTitle("Ruler")
                        .politicalStyle("hereditary")
                        .build());
            }
        });

        sortedEntries(map.getLocations()).forEach((coordinate, location) -> {
            String type = location.getType() == null ? ""
                    : location.getType().toLowerCase(Locale.ROOT);
            if (!(type.contains("city") || type.contains("town") || type.contains("village")
                    || type.contains("capital") || type.contains("port"))) {
                return;
            }
            String id = "settlement." + slug(location.getName() == null ? coordinate : location.getName());
            SimSettlement settlement = state.getSettlements().computeIfAbsent(id,
                    settlementId -> SimSettlement.builder().id(settlementId).build());
            settlement.setName(location.getName() == null ? coordinate : location.getName());
            settlement.setHexCoordinate(coordinate);
            settlement.setRegionId(regionForHex(state, coordinate));
            settlement.setType(type.contains("capital") ? SimSettlement.Type.CapitalWard
                    : type.contains("port") ? SimSettlement.Type.PortCity
                    : type.contains("city") ? SimSettlement.Type.MarketTown
                    : type.contains("town") ? SimSettlement.Type.MarketTown
                    : SimSettlement.Type.Village);
            settlement.setPopulationShare(location.getPopulation() != null
                    ? clamp01(location.getPopulation() / 20000.0) : 0.2);
            settlement.setDevelopmentLevel(type.contains("city") || type.contains("capital") ? 0.55 : 0.3);
            settlement.setSecurity(location.getDangerLevel() != null
                    ? clamp01(1.0 - location.getDangerLevel() / 10.0) : 0.5);
            if (location.getServices() != null && !location.getServices().isEmpty()) {
                settlement.setMarketAccess(clamp01(0.3 + location.getServices().size() * 0.06));
                settlement.setGuildPresence(clamp01(0.2 + location.getServices().size() * 0.05));
            }
            SimRegion region = state.getRegions().get(settlement.getRegionId());
            if (region != null && !region.getSettlementIds().contains(id)) {
                region.getSettlementIds().add(id);
            }
            if (location.getRumor() != null && !location.getRumor().isBlank()) {
                String rumorId = "rum.seed." + slug(location.getName() == null ? coordinate : location.getName());
                state.getRumors().put(rumorId, Rumor.builder()
                        .id(rumorId)
                        .claimType(Rumor.ClaimType.partial_truth)
                        .summary(location.getRumor())
                        .subject(id)
                        .truthValue(0.4 + rng.rollFloat(MODULE, rumorId, "truth") * 0.4)
                        .virality(0.35)
                        .scandalValue(0.3)
                        .createdWeek(state.getWeek())
                        .build());
            }
        });

        sortedEntries(map.getFactions()).forEach((key, mapFaction) -> {
            String name = mapFaction.getName() == null ? key : mapFaction.getName();
            String id = "faction." + slug(name);
            SimFaction faction = state.getFactions().computeIfAbsent(id,
                    factionId -> SimFaction.builder().id(factionId).build());
            faction.setName(name);
            faction.setType(guessFactionType(name, mapFaction.getAlignment()));
            if (mapFaction.getInfluence() != null) {
                faction.setPower(clamp01(mapFaction.getInfluence() / 10.0));
                faction.setInfluence(clamp01(mapFaction.getInfluence() / 10.0));
            }
            faction.getAgendaVector().put("expand_influence", 0.5);
            if (mapFaction.getGoals() != null && !mapFaction.getGoals().isEmpty()) {
                faction.getAgendaVector().put(slug(mapFaction.getGoals().get(0)), 0.6);
            }
            if (mapFaction.getTerritory() != null) {
                for (String hex : mapFaction.getTerritory()) {
                    String regionId = regionForHex(state, hex);
                    if (regionId != null && !faction.getTerritoryRegionIds().contains(regionId)) {
                        faction.getTerritoryRegionIds().add(regionId);
                        state.getRegions().get(regionId).setControllingFactionId(id);
                    }
                }
            }
            if (mapFaction.getRelationships() != null) {
                sortedEntries(mapFaction.getRelationships()).forEach((other, stance) -> {
                    String otherId = "faction." + slug(other);
                    String relationKey = id + "->" + otherId;
                    boolean hostile = stance != null && (stance.toLowerCase(Locale.ROOT).contains("hostile")
                            || stance.toLowerCase(Locale.ROOT).contains("enemy")
                            || stance.toLowerCase(Locale.ROOT).contains("war"));
                    boolean allied = stance != null && (stance.toLowerCase(Locale.ROOT).contains("ally")
                            || stance.toLowerCase(Locale.ROOT).contains("friend"));
                    state.getFactionRelations().put(relationKey, FactionRelation.builder()
                            .id(relationKey)
                            .sourceFactionId(id)
                            .targetFactionId(otherId)
                            .kind(hostile ? FactionRelation.Kind.Rivalry
                                    : allied ? FactionRelation.Kind.Alliance : FactionRelation.Kind.Neutral)
                            .stance(hostile ? FactionRelation.Stance.Hostile
                                    : allied ? FactionRelation.Stance.Allied : FactionRelation.Stance.Neutral)
                            .tension(hostile ? 0.55 : 0.15)
                            .cooperation(allied ? 0.6 : 0.3)
                            .build());
                });
            }
        });

        sortedEntries(map.getEvents()).forEach((key, event) -> {
            String tag = event.getName() == null ? key : event.getName();
            String packetId = "pp.seed." + slug(tag);
            PressurePacket packet = PressurePacket.builder()
                    .id(packetId)
                    .source(PressurePacket.Source.scheme)
                    .magnitude(0.35)
                    .urgency(0.4)
                    .visibility(0.5)
                    .createdWeek(state.getWeek())
                    .build();
            packet.getTags().add("map_event");
            packet.getTags().add(slug(tag));
            if (event.getHexes() != null) {
                for (String hex : event.getHexes()) {
                    String regionId = regionForHex(state, hex);
                    if (regionId != null) {
                        packet.getAffectedLocations().add(regionId);
                    }
                }
            }
            state.getPressurePackets().removeIf(existing -> packetId.equals(existing.getId()));
            state.getPressurePackets().add(packet);
        });

        applyTheme(state, worldTheme);
    }

    private void applyTheme(WorldSimState state, String theme) {
        if (theme == null) {
            return;
        }
        switch (theme.toUpperCase(Locale.ROOT)) {
            case "WAR_TORN" -> {
                state.getMacro().setWarPrevalence(0.45);
                state.getMacro().getActiveWars().put("war.border", WarState.builder()
                        .warId("war.border")
                        .attackerPolityId("polity.foreign")
                        .defenderPolityId("polity.primary")
                        .intensity(0.45)
                        .build());
            }
            case "PEACEFUL" -> state.getMacro().setWarPrevalence(0.03);
            case "GRIM_DARK" -> state.getRegions().values().forEach(region -> {
                region.setLocalFear(0.4);
                region.setLocalUnrest(0.3);
            });
            case "POST_APOCALYPTIC" -> state.getRegions().values()
                    .forEach(region -> region.setDevastation(0.45));
            case "MYTHIC" -> state.getSettlements().values()
                    .forEach(settlement -> settlement.setMageInfrastructure(0.5));
            case "FRONTIER" -> state.getSettlements().values().forEach(settlement -> {
                settlement.setDevelopmentLevel(0.2);
                settlement.setSocialMobility(0.6);
            });
            default -> {
            }
        }
    }

    private static <V> TreeMap<String, V> sortedEntries(Map<String, V> source) {
        TreeMap<String, V> sorted = new TreeMap<>();
        if (source != null) {
            source.forEach((key, value) -> {
                if (key != null && value != null) {
                    sorted.put(key, value);
                }
            });
        }
        return sorted;
    }

    private String regionForHex(WorldSimState state, String hex) {
        for (String regionId : state.sortedRegionIds()) {
            if (state.getRegions().get(regionId).getHexCoordinates().contains(hex)) {
                return regionId;
            }
        }
        return state.sortedRegionIds().isEmpty() ? null : state.sortedRegionIds().get(0);
    }

    private double harvestForClimate(String climate, SimRng rng, String entityId) {
        double base = climate == null ? 0.6 : switch (climate.toLowerCase(Locale.ROOT)) {
            case "arctic", "cold", "tundra" -> 0.4;
            case "arid", "desert" -> 0.35;
            case "tropical" -> 0.65;
            default -> 0.62;
        };
        return clamp01(base + (rng.rollFloat(MODULE, entityId, "harvest") - 0.5) * 0.1);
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
