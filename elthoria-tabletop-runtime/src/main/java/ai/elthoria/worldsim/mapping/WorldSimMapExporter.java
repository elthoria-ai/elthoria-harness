package ai.elthoria.worldsim.mapping;

import ai.elthoria.models.HexCampaignMapEntity;
import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.repositories.GameRepository;
import ai.elthoria.repositories.HexCampaignMapRepository;
import ai.elthoria.services.HexCampaignMapService;
import ai.elthoria.services.worldgen.HexWorldGeneratorService;
import ai.elthoria.services.worldgen.WorldGenerationConfig;
import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Sim -&gt; map export: projects the current world-sim state into a NEW HexCampaignMapEntity
 * ("&lt;name&gt; — Week N snapshot"). Terrain is reused from the map the sim was seeded from when
 * available, else generated through the existing world generator with a seed-derived config;
 * semantic layers (regions, settlements, factions, events, rumors, danger) always come from
 * sim state. Never mutates existing map rows.
 */
@Slf4j
@Component
public class WorldSimMapExporter {

    @Autowired
    private HexCampaignMapRepository hexCampaignMapRepository;
    @Autowired
    private HexCampaignMapService hexCampaignMapService;
    @Autowired
    private HexWorldGeneratorService worldGeneratorService;
    @Autowired
    private GameRepository gameRepository;
    @Autowired
    private ObjectMapper objectMapper;

    public Long export(Long gameId, WorldSimState state, String simName) {
        ParsedHexMapData base = baseTerrain(state);
        overlaySimLayers(base, state);
        try {
            HexCampaignMapEntity entity = new HexCampaignMapEntity();
            entity.setTitle((simName == null ? "World Sim" : simName)
                    + " — Week " + state.getWeek() + " snapshot");
            entity.setCampaign(simName == null ? "World Simulation" : simName);
            if (base.getHexGrid() != null && !base.getHexGrid().isEmpty()) {
                entity.setHeight(base.getHexGrid().size());
                entity.setWidth(base.getHexGrid().get(0).size());
            }
            entity.setMapData(objectMapper.writeValueAsString(
                    hexCampaignMapService.convertToMap(base)));
            gameRepository.findById(gameId).ifPresent(entity::setGame);
            entity = hexCampaignMapRepository.save(entity);
            return entity.getId();
        } catch (Exception e) {
            log.error("World snapshot export failed: {}", e.getMessage());
            throw new IllegalStateException("World snapshot export failed", e);
        }
    }

    /**
     * Refresh a sim-owned map entity in place: reparse its data, re-apply the current
     * sim state's semantic layers (danger, rumors, factions, events), and save. Only
     * ever called for entities in state.managedMapEntityIds — maps the sim created.
     */
    public void refreshManagedMap(Long mapEntityId, WorldSimState state) {
        HexCampaignMapEntity entity = hexCampaignMapRepository.findById(mapEntityId).orElse(null);
        if (entity == null) {
            return;
        }
        try {
            Map<String, Object> raw = objectMapper.readValue(entity.getMapData(),
                    new TypeReference<Map<String, Object>>() {
                    });
            ParsedHexMapData map = hexCampaignMapService.convertFromMap(raw);
            overlaySimLayers(map, state);
            entity.setMapData(objectMapper.writeValueAsString(
                    hexCampaignMapService.convertToMap(map)));
            hexCampaignMapRepository.save(entity);
        } catch (Exception e) {
            log.warn("Managed map {} refresh skipped: {}", mapEntityId, e.getMessage());
        }
    }

    ParsedHexMapData baseTerrain(WorldSimState state) {
        if (state.getMapEntityId() != null) {
            HexCampaignMapEntity source = hexCampaignMapRepository
                    .findById(state.getMapEntityId()).orElse(null);
            if (source != null) {
                try {
                    Map<String, Object> raw = objectMapper.readValue(source.getMapData(),
                            new TypeReference<Map<String, Object>>() {
                            });
                    return hexCampaignMapService.convertFromMap(raw);
                } catch (Exception e) {
                    log.warn("Could not reuse source map terrain: {}", e.getMessage());
                }
            }
        }
        WorldGenerationConfig config = WorldGenerationConfig.builder()
                .seed(SimRng.xmur3(state.getSeed() + ":export:" + state.getWeek()) & 0xFFFFFFFFL)
                .width(30).height(20)
                .build();
        return worldGeneratorService.generateWorld(config);
    }

    public void overlaySimLayers(ParsedHexMapData map, WorldSimState state) {
        // Regions: sim truth wins for ruler/danger/climate.
        Map<String, ParsedHexMapData.Region> regions = new TreeMap<>();
        for (String regionId : state.sortedRegionIds()) {
            SimRegion simRegion = state.getRegions().get(regionId);
            ParsedHexMapData.Region region = new ParsedHexMapData.Region();
            region.setName(simRegion.getName());
            region.setHexes(new ArrayList<>(simRegion.getHexCoordinates()));
            region.setTerrainType(simRegion.getTerrainType());
            region.setClimate(simRegion.getClimate());
            if (simRegion.getControllingFactionId() != null) {
                SimFaction controller = state.getFactions().get(simRegion.getControllingFactionId());
                region.setRuler(controller != null ? controller.getName()
                        : simRegion.getControllingFactionId());
            } else if (simRegion.getProvinceHead() != null) {
                region.setRuler(simRegion.getProvinceHead().getDisplayName());
            }
            regions.put(regionId, region);
        }
        map.setRegions(regions);

        // Settlements as locations (danger from sim security/unrest).
        for (String settlementId : state.sortedSettlementIds()) {
            SimSettlement settlement = state.getSettlements().get(settlementId);
            if (settlement.getHexCoordinate() == null) {
                continue;
            }
            ParsedHexMapData.HexLocation location =
                    map.getLocations().computeIfAbsent(settlement.getHexCoordinate(),
                            key -> new ParsedHexMapData.HexLocation());
            location.setName(settlement.getName());
            if (location.getType() == null) {
                location.setType(settlement.getType() == SimSettlement.Type.Village
                        ? "village" : "town");
            }
            location.setDangerLevel((int) Math.round(
                    (settlement.getUnrestRisk() * 0.6 + (1.0 - settlement.getSecurity()) * 0.4) * 10));
            // Freshest rumor about this settlement's region colors the location.
            rumorAbout(state, settlementId).ifPresent(rumor ->
                    location.setRumor(rumor.getSummary()));
        }

        // Factions with live influence + territory.
        Map<String, ParsedHexMapData.Faction> factions = new TreeMap<>();
        for (String factionId : state.sortedFactionIds()) {
            SimFaction simFaction = state.getFactions().get(factionId);
            ParsedHexMapData.Faction faction = new ParsedHexMapData.Faction();
            faction.setName(simFaction.getName());
            faction.setInfluence((int) Math.round(simFaction.getInfluence() * 10));
            faction.setDescription("Power " + Math.round(simFaction.getPower() * 100)
                    + "%, morale " + Math.round(simFaction.getMorale().getCurrent() * 100) + "%");
            ArrayList<String> territory = new ArrayList<>();
            for (String regionId : simFaction.getTerritoryRegionIds()) {
                SimRegion region = state.getRegions().get(regionId);
                if (region != null) {
                    territory.addAll(region.getHexCoordinates());
                }
            }
            faction.setTerritory(territory);
            Map<String, String> relationships = new LinkedHashMap<>();
            state.getFactionRelations().values().stream()
                    .filter(rel -> factionId.equals(rel.getSourceFactionId()))
                    .forEach(rel -> {
                        SimFaction other = state.getFactions().get(rel.getTargetFactionId());
                        if (other != null) {
                            relationships.put(other.getName(), rel.getStance().name());
                        }
                    });
            faction.setRelationships(relationships);
            factions.put(factionId, faction);
        }
        map.setFactions(factions);

        // Active incidents/situations become map events at their hexes.
        // Null-safe copy: generated maps can carry null-keyed entries TreeMap rejects.
        Map<String, ParsedHexMapData.Event> events = new TreeMap<>();
        if (map.getEvents() != null) {
            map.getEvents().forEach((key, value) -> {
                if (key != null && value != null) {
                    events.put(key, value);
                }
            });
        }
        for (ObservableIncident incident : state.getActiveIncidents()) {
            if (incident.getHexCoordinate() == null) {
                continue;
            }
            ParsedHexMapData.Event event = new ParsedHexMapData.Event();
            event.setName(incident.getType());
            event.setDescription("Week " + incident.getWeek() + " incident (severity "
                    + Math.round(incident.getSeverity() * 100) + "%)");
            ArrayList<String> hexes = new ArrayList<>();
            hexes.add(incident.getHexCoordinate());
            event.setHexes(hexes);
            events.put("sim_" + incident.getId(), event);
        }
        for (CharacterSituation situation : state.getActiveSituations()) {
            ParsedHexMapData.Event event = new ParsedHexMapData.Event();
            event.setName(situation.getTitle() == null ? situation.getId() : situation.getTitle());
            event.setDescription(situation.getSummary());
            ArrayList<String> hexes = new ArrayList<>();
            for (String regionId : situation.getAffectedRegions()) {
                SimRegion region = state.getRegions().get(regionId);
                if (region != null && !region.getHexCoordinates().isEmpty()) {
                    hexes.add(region.getHexCoordinates().get(0));
                }
            }
            event.setHexes(hexes);
            events.put("sim_" + situation.getId(), event);
        }
        map.setEvents(events);
    }

    private java.util.Optional<Rumor> rumorAbout(WorldSimState state, String subjectId) {
        return state.sortedRumorIds().stream()
                .map(id -> state.getRumors().get(id))
                .filter(rumor -> subjectId.equals(rumor.getSubject()))
                .findFirst();
    }
}
