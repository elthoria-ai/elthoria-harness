package ai.elthoria.worldsim;

import ai.elthoria.models.HexCampaignMapEntity;
import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.repositories.HexCampaignMapRepository;
import ai.elthoria.repositories.SavedGridRepository;
import ai.elthoria.repositories.WorldSimulationRepository;
import ai.elthoria.services.HexCampaignMapService;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.SimStatus;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.application.port.WorldSimulationMapPort;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Host-side coordinator for binding campaign and tactical map artifacts to simulations.
 *
 * <p>Map repositories, parser conversion, state persistence, and managed-map refresh remain
 * executable-host concerns; the public simulation facade only delegates map commands here.</p>
 */
@Service
@RequiredArgsConstructor
public class WorldSimulationMapIntegrationCoordinator {

    private final WorldSimulationRepository simulationRepository;
    private final HexCampaignMapRepository hexCampaignMapRepository;
    private final SavedGridRepository savedGridRepository;
    private final WorldSimSeeder seeder;
    private final WorldSimArtifactService artifactService;
    private final WorldSimulationMapPort mapPort;
    private final WorldSimLoreSync loreSync;
    private final HexCampaignMapService hexCampaignMapService;
    private final ObjectMapper objectMapper;

    @Transactional
    public Map<String, Object> integrateCampaignMap(Long simulationId, Long mapEntityId,
                                                      boolean managed, String worldTheme) {
        return integrateCampaignMapIntoSimulation(require(simulationId), mapEntityId, managed, worldTheme);
    }

    @Transactional
    public Map<String, Object> integrateCampaignMapForGame(Long gameId, Long mapEntityId,
                                                             boolean managed, String worldTheme) {
        WorldSimulation active = activeSimForGame(gameId);
        if (active == null) {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("integrated", false);
            result.put("reason", "no_running_world_sim");
            result.put("gameId", gameId);
            result.put("mapEntityId", mapEntityId);
            return result;
        }
        return integrateCampaignMapIntoSimulation(active, mapEntityId, managed, worldTheme);
    }

    @Transactional
    public Map<String, Object> integrateTacticalMapForCampaignMap(Long campaignMapId, Long savedGridId,
                                                                    String runtimeGridId, String gridName,
                                                                    String antlrText, Integer hexX, Integer hexY) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("integrated", false);
        result.put("campaignMapId", campaignMapId);
        result.put("savedGridId", savedGridId);
        if (campaignMapId == null || antlrText == null || antlrText.isBlank()) {
            result.put("reason", "missing_campaign_map_or_antlr_text");
            return result;
        }
        HexCampaignMapEntity mapEntity = hexCampaignMapRepository.findById(campaignMapId).orElse(null);
        if (mapEntity == null || mapEntity.getGame() == null) {
            result.put("reason", "campaign_map_has_no_game");
            return result;
        }
        if (savedGridId != null) {
            savedGridRepository.findById(savedGridId).ifPresent(savedGrid -> {
                savedGrid.setGame(mapEntity.getGame());
                savedGridRepository.save(savedGrid);
            });
        }
        WorldSimulation active = activeSimForGame(mapEntity.getGame().getId());
        if (active == null) {
            result.put("reason", "no_running_world_sim");
            result.put("gameId", mapEntity.getGame().getId());
            return result;
        }

        WorldSimState state = readState(active);
        String linkedHex = hexX == null || hexY == null ? null : hexX + "," + hexY;
        seeder.importTacticalMapIntoState(state, antlrText, savedGridId, runtimeGridId, gridName, linkedHex);
        persistStateAndSyncLore(active, state);

        result.put("integrated", true);
        result.put("simulationId", active.getId());
        result.put("gameId", active.getGameId());
        result.put("linkedHex", linkedHex);
        result.put("tacticalGridCount", tacticalGridCount(state));
        result.put("tacticalCellCount", state.getTacticalCellAttributes() == null
                ? 0 : state.getTacticalCellAttributes().size());
        return result;
    }

    private Map<String, Object> integrateCampaignMapIntoSimulation(WorldSimulation entity, Long mapEntityId,
                                                                     boolean managed, String worldTheme) {
        HexCampaignMapEntity mapEntity = hexCampaignMapRepository.findById(mapEntityId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown campaign map: " + mapEntityId));
        if (mapEntity.getGame() != null && entity.getGameId() != null
                && !entity.getGameId().equals(mapEntity.getGame().getId())) {
            throw new IllegalArgumentException("Campaign map " + mapEntityId
                    + " belongs to game " + mapEntity.getGame().getId()
                    + ", not simulation game " + entity.getGameId());
        }

        WorldSimState state = readState(entity);
        int regionCountBefore = state.getRegions().size();
        int settlementCountBefore = state.getSettlements().size();
        int factionCountBefore = state.getFactions().size();

        seeder.importMapIntoState(state, readCampaignMap(mapEntity), worldTheme, mapEntityId);
        if (managed && !state.getManagedMapEntityIds().contains(mapEntityId)) {
            state.getManagedMapEntityIds().add(mapEntityId);
        }
        entity.setMapEntityId(mapEntityId);
        entity.setStateJson(writeJson(state));
        simulationRepository.save(entity);
        artifactService.persistSimulationState(entity, state);
        if (managed) {
            mapPort.refreshManagedMap(entity.getId(), mapEntityId);
        }
        if (entity.isPrimary()) {
            loreSync.syncLore(entity, state);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("integrated", true);
        result.put("simulationId", entity.getId());
        result.put("gameId", entity.getGameId());
        result.put("mapEntityId", mapEntityId);
        result.put("managed", managed);
        result.put("regions", state.getRegions().size());
        result.put("settlements", state.getSettlements().size());
        result.put("factions", state.getFactions().size());
        result.put("addedRegions", Math.max(0, state.getRegions().size() - regionCountBefore));
        result.put("addedSettlements", Math.max(0, state.getSettlements().size() - settlementCountBefore));
        result.put("addedFactions", Math.max(0, state.getFactions().size() - factionCountBefore));
        return result;
    }

    private ParsedHexMapData readCampaignMap(HexCampaignMapEntity entity) {
        try {
            Map<String, Object> raw = objectMapper.readValue(entity.getMapData(),
                    new TypeReference<Map<String, Object>>() {
                    });
            return hexCampaignMapService.convertFromMap(raw);
        } catch (Exception e) {
            throw new IllegalArgumentException("Could not parse campaign map " + entity.getId()
                    + ": " + e.getMessage(), e);
        }
    }

    private WorldSimulation require(Long simulationId) {
        return simulationRepository.findById(simulationId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown world simulation: " + simulationId));
    }

    private WorldSimulation activeSimForGame(Long gameId) {
        return simulationRepository.findByGameIdAndPrimaryTrue(gameId).stream()
                .filter(sim -> sim.getStatus() == SimStatus.RUNNING)
                .max((a, b) -> Long.compare(a.getId(), b.getId()))
                .orElseGet(() -> simulationRepository.findByGameIdAndStatus(gameId, SimStatus.RUNNING).stream()
                        .max((a, b) -> Long.compare(a.getId(), b.getId()))
                        .orElse(null));
    }

    private void persistStateAndSyncLore(WorldSimulation entity, WorldSimState state) {
        entity.setStateJson(writeJson(state));
        simulationRepository.save(entity);
        artifactService.persistSimulationState(entity, state);
        if (entity.isPrimary()) {
            loreSync.syncLore(entity, state);
        }
    }

    private WorldSimState readState(WorldSimulation entity) {
        WorldSimState state = readJson(entity.getStateJson(), WorldSimState.class);
        if (state == null) {
            throw new IllegalStateException("Corrupt state for simulation " + entity.getId());
        }
        return state;
    }

    private int tacticalGridCount(WorldSimState state) {
        return state.getTacticalMapAttributes() == null ? 0 : state.getTacticalMapAttributes().size();
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("World sim serialization failed", e);
        }
    }

    private <T> T readJson(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (Exception e) {
            return null;
        }
    }
}
