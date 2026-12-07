package ai.elthoria.worldsim.mapping;

import ai.elthoria.models.HexCampaignMapEntity;
import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.repositories.GameRepository;
import ai.elthoria.repositories.HexCampaignMapRepository;
import ai.elthoria.services.GridService;
import ai.elthoria.services.HexCampaignMapService;
import ai.elthoria.services.worldgen.HexWorldGeneratorService;
import ai.elthoria.services.worldgen.WorldGenerationConfig;
import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WorldSimState;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Hex map (and optional tactical grid) FROM a simulator scene: a smaller regional map whose
 * generator config derives from the scene's sim-region state (theme, danger, magic, climate),
 * with the scene's participants, incident event, and related rumors injected. Always saved as
 * a NEW HexCampaignMapEntity. Tactical grids route through the existing seeded
 * GridService.generateTTRPGMapDirect path so the hex UI's linked-grid flow works unchanged.
 */
@Slf4j
@Component
public class SceneMapGenerator {

    @Autowired
    private HexWorldGeneratorService worldGeneratorService;
    @Autowired
    private HexCampaignMapService hexCampaignMapService;
    @Autowired
    private HexCampaignMapRepository hexCampaignMapRepository;
    @Autowired
    private GameRepository gameRepository;
    @Autowired
    private GridService gridService;
    @Autowired
    private ObjectMapper objectMapper;

    public Long generateSceneMap(Long gameId, WorldSimState state, String sceneRef,
                                 int width, int height) {
        Scene scene = resolveScene(state, sceneRef);
        SimRegion region = scene.regionId != null ? state.getRegions().get(scene.regionId) : null;

        WorldGenerationConfig config = WorldGenerationConfig.builder()
                .seed(SimRng.xmur3(state.getSeed() + ":scene:" + sceneRef) & 0xFFFFFFFFL)
                .width(width > 0 ? width : 16)
                .height(height > 0 ? height : 12)
                .theme(themeForRegion(state, region))
                .worldTitle("Scene: " + scene.title)
                .campaignName("World Simulation Scene")
                .build();
        ParsedHexMapData map = worldGeneratorService.generateWorld(config);

        // Inject the scene at a focal hex.
        String focal = focalHex(config.getWidth(), config.getHeight());
        ParsedHexMapData.Event event = new ParsedHexMapData.Event();
        event.setName(scene.title);
        event.setDescription(scene.description);
        ArrayList<String> hexes = new ArrayList<>();
        hexes.add(focal);
        event.setHexes(hexes);
        ArrayList<String> participants = new ArrayList<>();
        for (String participantId : scene.participantIds) {
            SimAgent agent = state.getAgents().get(participantId);
            participants.add(agent != null && agent.getName() != null ? agent.getName() : participantId);
        }
        event.setParticipants(participants);
        Map<String, ParsedHexMapData.Event> events = new LinkedHashMap<>(map.getEvents());
        events.put("scene_focus", event);
        map.setEvents(events);

        ParsedHexMapData.HexLocation focalLocation =
                map.getLocations().computeIfAbsent(focal, key -> new ParsedHexMapData.HexLocation());
        if (focalLocation.getName() == null) {
            focalLocation.setName(scene.title);
        }
        if (focalLocation.getType() == null) {
            focalLocation.setType("landmark");
        }
        focalLocation.setDescription(scene.description);
        focalLocation.setNotableNpcs(participants);
        focalLocation.setDangerLevel((int) Math.round(scene.severity * 10));
        // Related rumor colors the location.
        state.sortedRumorIds().stream()
                .map(id -> state.getRumors().get(id))
                .filter(rumor -> scene.participantIds.contains(rumor.getSubject()))
                .findFirst()
                .ifPresent(rumor -> focalLocation.setRumor(rumor.getSummary()));

        try {
            HexCampaignMapEntity entity = new HexCampaignMapEntity();
            entity.setTitle("Scene: " + scene.title + " — Week " + state.getWeek());
            entity.setCampaign("World Simulation Scene");
            entity.setWidth(config.getWidth());
            entity.setHeight(config.getHeight());
            entity.setMapData(objectMapper.writeValueAsString(
                    hexCampaignMapService.convertToMap(map)));
            gameRepository.findById(gameId).ifPresent(entity::setGame);
            entity = hexCampaignMapRepository.save(entity);
            return entity.getId();
        } catch (Exception e) {
            log.error("Scene map generation failed: {}", e.getMessage());
            throw new IllegalStateException("Scene map generation failed", e);
        }
    }

    /** Seeded tactical grid for a scene through the existing direct grid generation path. */
    public String generateSceneGrid(WorldSimState state, String sceneRef,
                                    int width, int height, String algorithm) {
        Scene scene = resolveScene(state, sceneRef);
        SimRegion region = scene.regionId != null ? state.getRegions().get(scene.regionId) : null;
        Map<String, Object> parameters = new LinkedHashMap<>();
        if (region != null) {
            parameters.put("terrainType", region.getTerrainType() == null
                    ? "plains" : region.getTerrainType());
            parameters.put("climate", region.getClimate() == null
                    ? "temperate" : region.getClimate());
            parameters.put("dangerLevel", (int) Math.round(scene.severity * 10));
        }
        long seed = SimRng.xmur3(state.getSeed() + ":grid:" + sceneRef) & 0xFFFFFFFFL;
        return gridService.generateTTRPGMapDirect(
                width > 0 ? width : 20,
                height > 0 ? height : 20,
                "Scene Grid: " + scene.title,
                "World Simulator",
                "World Simulation Scene",
                seed,
                algorithm == null || algorithm.isBlank() ? "default" : algorithm,
                parameters);
    }

    // ------------------------------------------------------------------

    private static final class Scene {
        final String title;
        final String description;
        final String regionId;
        final java.util.List<String> participantIds;
        final double severity;

        Scene(String title, String description, String regionId,
              java.util.List<String> participantIds, double severity) {
            this.title = title;
            this.description = description;
            this.regionId = regionId;
            this.participantIds = participantIds;
            this.severity = severity;
        }
    }

    private Scene resolveScene(WorldSimState state, String sceneRef) {
        for (ObservableIncident incident : state.getActiveIncidents()) {
            if (incident.getId().equals(sceneRef)) {
                return new Scene(
                        humanize(incident.getType()),
                        "Severity " + Math.round(incident.getSeverity() * 100)
                                + "% incident, week " + incident.getWeek(),
                        incident.getLocationId(),
                        incident.getParticipants(),
                        incident.getSeverity());
            }
        }
        for (CharacterSituation situation : state.getActiveSituations()) {
            if (situation.getId().equals(sceneRef)) {
                return new Scene(
                        situation.getTitle() == null ? situation.getId() : situation.getTitle(),
                        situation.getSummary() == null ? "" : situation.getSummary(),
                        situation.getAffectedRegions().isEmpty()
                                ? null : situation.getAffectedRegions().get(0),
                        situation.getAffectedCharacterIds(),
                        situation.getIntensity());
            }
        }
        if (state.getPredicamentHierarchy() != null) {
            for (var node : state.getPredicamentHierarchy().getNodes()) {
                if (node.getId().equals(sceneRef)) {
                    return new Scene(
                            node.getLabel(),
                            node.getEffectSummary() == null ? "" : node.getEffectSummary(),
                            node.getAffectedRegionIds().isEmpty()
                                    ? null : node.getAffectedRegionIds().get(0),
                            node.getAffectedCharacterIds(),
                            node.getIntensity());
                }
            }
        }
        throw new IllegalArgumentException("Unknown scene reference: " + sceneRef);
    }

    private WorldGenerationConfig.WorldTheme themeForRegion(WorldSimState state, SimRegion region) {
        if (region == null) {
            return WorldGenerationConfig.WorldTheme.BALANCED;
        }
        if (region.getDevastation() > 0.4) {
            return WorldGenerationConfig.WorldTheme.POST_APOCALYPTIC;
        }
        if (region.getLocalUnrest() > 0.45 || state.getMacro().getWarPrevalence() > 0.4) {
            return WorldGenerationConfig.WorldTheme.WAR_TORN;
        }
        boolean mythic = region.getSettlementIds().stream()
                .map(id -> state.getSettlements().get(id))
                .anyMatch(s -> s != null && s.getMageInfrastructure() > 0.4);
        if (mythic) {
            return WorldGenerationConfig.WorldTheme.MYTHIC;
        }
        if (region.getLocalFear() > 0.45) {
            return WorldGenerationConfig.WorldTheme.GRIM_DARK;
        }
        return WorldGenerationConfig.WorldTheme.BALANCED;
    }

    private String focalHex(int width, int height) {
        return (width / 2) + "," + (height / 2);
    }

    private String humanize(String raw) {
        if (raw == null) {
            return "Scene";
        }
        StringBuilder sb = new StringBuilder();
        for (char c : raw.toCharArray()) {
            if (Character.isUpperCase(c) && sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(c);
        }
        return sb.toString();
    }
}
