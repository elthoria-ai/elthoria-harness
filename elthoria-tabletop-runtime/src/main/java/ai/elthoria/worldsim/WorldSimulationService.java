package ai.elthoria.worldsim;

import ai.elthoria.application.port.RuleWeightRuntimeLoadPort;
import ai.elthoria.application.port.WorldSimulationMapPort;
import ai.elthoria.models.JournalEntry;
import ai.elthoria.repositories.JournalEntryRepository;
import ai.elthoria.worldsim.persistence.WorldSimWeekResultRecord;
import ai.elthoria.worldsim.persistence.WorldSimWeekResultStore;
import ai.elthoria.repositories.WorldSimulationRepository;
import ai.elthoria.worldsim.dto.AdvanceWeekRequest;
import ai.elthoria.worldsim.dto.HexOverlayDTO;
import ai.elthoria.worldsim.projection.WorldMapOverlay;
import ai.elthoria.worldsim.projection.WorldSimulationContextFormatter;
import ai.elthoria.worldsim.projection.WorldSimulationProjection;
import ai.elthoria.worldsim.projection.WorldSimulationProjectionInput;
import ai.elthoria.worldsim.dto.LoreConstraintResolutionRequest;
import ai.elthoria.worldsim.oracle.OracleTableInjectionRequest;
import ai.elthoria.worldsim.dto.LoreConstraintResolutionResult;
import ai.elthoria.worldsim.dto.LoreConstraintValidationResult;
import ai.elthoria.worldsim.dto.WorldSimArtifactDTO;
import ai.elthoria.worldsim.dto.WorldSimCreateRequest;
import ai.elthoria.worldsim.dto.WorldSimSummaryDTO;
import ai.elthoria.worldsim.engine.WorldSimEngine;
import ai.elthoria.worldsim.engine.reasoning.RuleWeightLearningService;
import ai.elthoria.worldsim.engine.reasoning.TruthMaintenanceService;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.model.AgentPersonalEvent;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.InboundWorldEvent;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.PartyState;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimStatus;
import ai.elthoria.worldsim.model.TravelPlan;
import ai.elthoria.worldsim.model.TravelStep;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.runtime.WorldSimulationChronicleFormatter;
import ai.elthoria.worldsim.runtime.WorldSimulationStateRetentionPolicy;
import ai.elthoria.worldsim.settings.GameSettings;
import ai.elthoria.worldsim.settings.GameSettingsService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;


/**
 * Lifecycle service for world simulations: create/seed, advance weeks, persist state and
 * week results, prune growth, write journal chronicles, expose state slices, settings ops,
 * hex overlays, and the inbound world-event queue.
 */
@Slf4j
@Service
public class WorldSimulationService {

    @Autowired
    private WorldSimulationRepository simulationRepository;
    @Autowired
    private WorldSimWeekResultStore weekResultStore;
    @Autowired
    private JournalEntryRepository journalEntryRepository;
    @Autowired
    private WorldSimulationQuestSynchronizer questSynchronizer;
    @Autowired
    private WorldSimSeeder seeder;
    @Autowired
    private WorldSimEngine engine;
    @Autowired
    private RuleWeightLearningService ruleWeightLearningService;
    @Autowired
    private GameSettingsService settingsService;
    @Autowired
    private RuleWeightRuntimeLoadPort weightRuntimeLoadPort;
    @Autowired
    private TruthMaintenanceService truthMaintenanceService;
    @Autowired
    private WorldSimulationMapPort mapPort;
    @Autowired
    private WorldSimLoreSync loreSync;
    @Autowired
    private WorldSimManualEditor manualEditor;
    @Autowired
    private WorldSimLoreReconciliationService loreReconciliationService;
    @Autowired
    private WorldSimLoreIntake loreIntake;
    @Autowired
    private WorldSimChronicleNotifier chronicleNotifier;
    @Autowired
    private WorldSimEventNotifier eventNotifier;
    @Autowired
    private WorldSimEventLogService eventLogService;
    @Autowired
    private WorldSimArtifactService artifactService;
    @Autowired
    private WorldSimTravelManager travelManager;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private WorldSimulationProjection simulationProjection;
    @Autowired
    private WorldSimulationContextFormatter contextFormatter;
    @Autowired
    private WorldSimulationStateRetentionPolicy stateRetentionPolicy;
    @Autowired
    private WorldSimulationChronicleFormatter chronicleFormatter;
    @Autowired
    private WorldSimulationMapIntegrationCoordinator mapIntegrationCoordinator;
    @Autowired
    private WorldSimulationOracleCoordinator oracleCoordinator;
    @Autowired
    private WorldSimulationCampaignEventCoordinator campaignEventCoordinator;

    /** Per-simulation flag persisted inside settingsJson metadata is overkill; kept in entity name suffix instead. */
    @Transactional
    public WorldSimSummaryDTO create(Long gameId, WorldSimCreateRequest request) {
        GameSettings settings = settingsService.forPreset(request.getDifficultyPreset());
        if (request.getSettingsOverrides() != null) {
            settingsService.merge(settings, objectMapper.valueToTree(request.getSettingsOverrides()));
            settingsService.clamp(settings);
        }
        WorldSimState state = seeder.seed(gameId, request, settings);
        state.setWriteLore(request.isWriteLore());
        questSynchronizer.synchronize(gameId, state);
        // The first world of a game becomes its primary world automatically —
        // the world the AI GM, lore, and maps speak about.
        boolean firstPrimary = simulationRepository.findByGameIdAndPrimaryTrue(gameId).isEmpty();
        WorldSimulation entity = WorldSimulation.builder()
                .gameId(gameId)
                .name(request.getName() == null ? "World Simulation" : request.getName())
                .seed(state.getSeed())
                .simConfigVersion(state.getSimConfigVersion())
                .currentWeek(0)
                .season(state.getSeason().name())
                .status(SimStatus.RUNNING)
                .mapEntityId(state.getMapEntityId())
                .primary(firstPrimary)
                .stateJson(writeJson(state))
                .settingsJson(writeJson(settings))
                .build();
        entity = simulationRepository.save(entity);
        artifactService.persistSimulationState(entity, state);
        if (firstPrimary) {
            loreSync.syncLore(entity, state);
        }
        return summarize(entity, null);
    }

    /** Manually add an entity to the world (Builder tab / /entities API / MCP). */
    @Transactional
    public Map<String, Object> addEntity(Long simulationId, ai.elthoria.worldsim.dto.WorldEntityRequest request) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        String entityId = manualEditor.addEntity(state, request);
        persistStateAndSyncLore(entity, state);
        return Map.of("entityId", entityId);
    }

    /** Update fields of a manually addressable world entity. */
    @Transactional
    public Map<String, Object> updateEntity(Long simulationId, String entityId,
                                            ai.elthoria.worldsim.dto.WorldEntityRequest request) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        String id = manualEditor.updateEntity(state, entityId, request);
        persistStateAndSyncLore(entity, state);
        return Map.of("entityId", id);
    }

    /** Remove a world entity by id. */
    @Transactional
    public void removeEntity(Long simulationId, String entityId) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        manualEditor.removeEntity(state, entityId);
        persistStateAndSyncLore(entity, state);
    }

    /** Dry-run report of what a new simulation would seed from this game. */
    @Transactional(readOnly = true)
    public Map<String, Object> seedPreview(Long gameId) {
        return seeder.seedPreview(gameId);
    }

    /** Extract a reviewable entity/relation proposal from pasted lore; no world mutation. */
    @Transactional(readOnly = true)
    public ai.elthoria.worldsim.dto.LoreIntakePreview previewLoreIntake(
            Long simulationId, ai.elthoria.worldsim.dto.LoreIntakeRequest request) {
        WorldSimulation entity = require(simulationId);
        return loreIntake.preview(readState(entity), request);
    }

    /** Materialize a confirmed lore-intake proposal into the live world. */
    @Transactional
    public ai.elthoria.worldsim.dto.LoreIntakeResult applyLoreIntake(
            Long simulationId, ai.elthoria.worldsim.dto.LoreIntakeApplyRequest request) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        ai.elthoria.worldsim.dto.LoreIntakeResult result =
                loreIntake.apply(state, entity.getGameId(), request);
        persistStateAndSyncLore(entity, state);
        eventNotifier.notifyChange(entity, "LORE_APPLIED",
                "New lore folded into the world.", Map.of());
        return result;
    }

    /** Read-only report of current lore constraints that the world does not satisfy. */
    @Transactional(readOnly = true)
    public LoreConstraintValidationResult validateLoreConstraints(Long simulationId) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        return loreReconciliationService.validate(entity.getGameId(), state);
    }

    /** Resolve a lore constraint diagnostic by retconning the sim, flagging lore, or dismissing it. */
    @Transactional
    public LoreConstraintResolutionResult resolveLoreConstraint(
            Long simulationId, LoreConstraintResolutionRequest request) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        LoreConstraintResolutionResult result = loreReconciliationService.resolve(entity.getGameId(), state, request);
        persistStateAndSyncLore(entity, state);
        return result;
    }

    private void persistStateAndSyncLore(WorldSimulation entity, WorldSimState state) {
        entity.setStateJson(writeJson(state));
        simulationRepository.save(entity);
        artifactService.persistSimulationState(entity, state);
        if (entity.isPrimary()) {
            loreSync.syncLore(entity, state);
        }
    }

    @Transactional
    public List<WeekResult> advance(Long simulationId, AdvanceWeekRequest request) {
        WorldSimulation entity = require(simulationId);
        if (entity.getStatus() != SimStatus.RUNNING) {
            throw new IllegalStateException("Simulation " + simulationId + " is " + entity.getStatus());
        }
        weightRuntimeLoadPort.synchronizeLatest(simulationId);
        entity = require(simulationId);
        WorldSimState state = readState(entity);
        questSynchronizer.synchronize(entity.getGameId(), state);
        int weeks = Math.max(1, Math.min(8, request.getWeeks()));
        List<WeekResult> results = new ArrayList<>();
        for (int i = 0; i < weeks; i++) {
            WeekResult result = engine.simulateWeek(state, request.getPartyAction());
            stateRetentionPolicy.retain(state);
            results.add(result);
            weekResultStore.save(new WorldSimWeekResultRecord(
                    null, simulationId, result.getWeek(), writeJson(result), null));
            artifactService.persistWeekArtifacts(entity, state, result);
            writeChronicle(entity, result);
            // Every week gets a log line, not just the one the crier pushes below —
            // advancing four weeks at once should read as four weeks afterwards.
            eventLogService.recordWeek(entity, result, chronicleNotifier.chronicleTitle(result),
                    chronicleNotifier.chronicleLines(result), request.getSource());
        }
        entity.setCurrentWeek(state.getWeek());
        entity.setSeason(state.getSeason().name());
        entity.setStateJson(writeJson(state));
        entity.setSettingsJson(writeJson(state.getGameSettings()));
        simulationRepository.save(entity);
        artifactService.persistSimulationState(entity, state);
        // Kept sim artifacts stay alive: every sim-owned map is re-painted with the
        // world's new state (danger, rumors, faction influence, events) after each advance.
        mapPort.refreshManagedMaps(entity.getId());
        // The primary world's lorebook tracks the living state week over week.
        if (entity.isPrimary()) {
            loreSync.syncLore(entity, state);
        }
        // Town crier: push the chronicle so chat surfaces feel the week turn.
        if (!results.isEmpty()) {
            chronicleNotifier.notifyWeek(entity, results.get(results.size() - 1));
        }
        return results;
    }

    /** Register a sim-created map artifact as kept: it will refresh after every advance. */
    @Transactional
    public void recordManagedMap(Long simulationId, Long mapEntityId) {
        mapPort.registerManagedMap(simulationId, mapEntityId);
    }

    @Transactional
    public Map<String, Object> integrateCampaignMap(Long simulationId, Long mapEntityId,
                                                    boolean managed, String worldTheme) {
        return mapIntegrationCoordinator.integrateCampaignMap(simulationId, mapEntityId, managed, worldTheme);
    }

    @Transactional
    public Map<String, Object> integrateCampaignMapForGame(Long gameId, Long mapEntityId,
                                                           boolean managed, String worldTheme) {
        return mapIntegrationCoordinator.integrateCampaignMapForGame(gameId, mapEntityId, managed, worldTheme);
    }

    @Transactional
    public Map<String, Object> integrateTacticalMapForCampaignMap(Long campaignMapId, Long savedGridId,
                                                                  String runtimeGridId, String gridName,
                                                                  String antlrText, Integer hexX, Integer hexY) {
        return mapIntegrationCoordinator.integrateTacticalMapForCampaignMap(
                campaignMapId, savedGridId, runtimeGridId, gridName, antlrText, hexX, hexY);
    }

    public WorldSimulation simulation(Long simulationId) {
        return require(simulationId);
    }

    public WorldSimState getState(Long simulationId) {
        return readState(require(simulationId));
    }

    /** Read-only branch baseline with the same campaign-thread synchronization as a real advance. */
    @Transactional(readOnly = true)
    public WorldSimState getPreviewState(Long simulationId) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        ruleWeightLearningService.loadLatest(simulationId, state);
        questSynchronizer.synchronize(entity.getGameId(), state);
        return state;
    }

    @Transactional
    public void saveState(Long simulationId, WorldSimState state) {
        WorldSimulation entity = require(simulationId);
        entity.setStateJson(writeJson(state));
        entity.setSettingsJson(writeJson(state.getGameSettings()));
        entity.setCurrentWeek(state.getWeek());
        simulationRepository.save(entity);
        artifactService.persistSimulationState(entity, state);
    }

    public List<WorldSimArtifactDTO> listArtifacts(Long simulationId, String kind, Integer week) {
        require(simulationId);
        return artifactService.list(simulationId, kind, week);
    }

    public WorldSimArtifactDTO artifact(Long simulationId, Long artifactId) {
        require(simulationId);
        return artifactService.read(simulationId, artifactId);
    }

    public WorldSimArtifactDTO plans(Long simulationId, int week) {
        require(simulationId);
        return artifactService.readPlans(simulationId, week);
    }

    public byte[] graphArchive(Long simulationId, int week) {
        require(simulationId);
        return artifactService.readGraphArchive(simulationId, week);
    }

    public List<WorldSimSummaryDTO> listForGame(Long gameId) {
        return simulationRepository.findByGameId(gameId).stream()
                .sorted((a, b) -> Long.compare(a.getId(), b.getId()))
                .map(entity -> summarize(entity, latestMetrics(entity)))
                .toList();
    }

    public WorldSimSummaryDTO summary(Long simulationId) {
        WorldSimulation entity = require(simulationId);
        return summarize(entity, latestMetrics(entity));
    }

    public List<WeekResult> listWeekResults(Long simulationId) {
        return weekResultStore.findBySimulationIdOrderByWeekAsc(simulationId).stream()
                .map(row -> readJson(row.resultJson(), WeekResult.class))
                .filter(result -> result != null)
                .toList();
    }

    public Optional<WeekResult> latestWeekResult(Long simulationId) {
        return weekResultStore.findFirstBySimulationIdOrderByWeekDesc(simulationId)
                .map(row -> readJson(row.resultJson(), WeekResult.class));
    }

    public WeekResult weekResult(Long simulationId, int week) {
        return weekResultStore.findBySimulationIdAndWeek(simulationId, week)
                .map(row -> readJson(row.resultJson(), WeekResult.class))
                .orElse(null);
    }

    @Transactional
    public void delete(Long simulationId) {
        simulationRepository.findById(simulationId).ifPresent(loreSync::disableLore);
        artifactService.deleteForSimulation(simulationId);
        weekResultStore.deleteBySimulationId(simulationId);
        eventLogService.deleteForSimulation(simulationId);
        simulationRepository.deleteById(simulationId);
    }

    /** Re-sync campaign Threads into the sim's quest nodes and persist (e.g. after a thread is created). */
    @Transactional
    public void refreshQuestNodes(Long simulationId) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        questSynchronizer.synchronize(entity.getGameId(), state);
        entity.setStateJson(writeJson(state));
        simulationRepository.save(entity);
    }

    /**
     * Accept a world event: write its local truth into the world now, hold its
     * consequences for the next tick, persist, and tell every listening surface.
     */
    @Transactional
    public void queueWorldEvent(Long simulationId, InboundWorldEvent event) {
        campaignEventCoordinator.queueWorldEvent(simulationId, event);
    }



    /**
     * Record what has become of a party member — death, dying, missing, retired — in
     * every RUNNING sim of the game. The status lands immediately; grief, rumor, and
     * aftershock follow at the next tick.
     */
    @Transactional
    public void propagatePartyMemberStatus(Long gameId, Long characterId, String memberName,
                                           String status, String description) {
        campaignEventCoordinator.propagatePartyMemberStatus(
                gameId, characterId, memberName, status, description);
    }

    /** Apply a GM-authored personal event to a persistent/important simulated NPC immediately. */
    @Transactional
    public Map<String, Object> applyNpcPersonalEvent(Long simulationId, String npcQuery,
                                                     AgentPersonalEvent event) {
        return campaignEventCoordinator.applyNpcPersonalEvent(simulationId, npcQuery, event);
    }



    /**
     * Mirror a campaign lore-entity change into every RUNNING sim of the game.
     */
    @Transactional
    public void propagateCampaignLoreEntity(String kind, Long gameId, Long entityId, boolean deleted) {
        campaignEventCoordinator.propagateCampaignLoreEntity(kind, gameId, entityId, deleted);
    }

    /** Enqueue an NPC status change into every RUNNING sim of the game. */
    @Transactional
    public void propagateNpcStatus(Long gameId, Long npcId, String status) {
        campaignEventCoordinator.propagateNpcStatus(gameId, npcId, status);
    }

    /** Enqueue a campaign Location status change into every RUNNING sim of the game. */
    @Transactional
    public void propagateLocationStatus(Long gameId, Long locationId, String locationName, String status) {
        campaignEventCoordinator.propagateLocationStatus(gameId, locationId, locationName, status);
    }

    /** Enqueue a campaign Thread/Quest status change into every RUNNING sim of the game. */
    @Transactional
    public void propagateQuestStatus(Long gameId, Long threadId, String threadName, String status) {
        campaignEventCoordinator.propagateQuestStatus(gameId, threadId, threadName, status);
    }

    // ------------------------------------------------------------------
    // Settings
    // ------------------------------------------------------------------

    public GameSettings getSettings(Long simulationId) {
        return readState(require(simulationId)).getGameSettings();
    }

    @Transactional
    public GameSettings updateSettings(Long simulationId, Map<String, Object> body) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        GameSettings settings = state.getGameSettings();
        Object path = body.get("path");
        if (path instanceof List<?> pathList) {
            List<String> parts = pathList.stream().map(String::valueOf).toList();
            settingsService.updateByPath(settings, parts, body.get("value"));
        } else if (body.containsKey("preset")) {
            settingsService.applyPreset(settings, String.valueOf(body.get("preset")));
        } else {
            settingsService.merge(settings, objectMapper.valueToTree(body));
        }
        settingsService.clamp(settings);
        entity.setStateJson(writeJson(state));
        entity.setSettingsJson(writeJson(settings));
        simulationRepository.save(entity);
        return settings;
    }

    // ------------------------------------------------------------------
    // Table oracle: mythic/custom table injection + chaos factor
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Map<String, Object> oracleState(Long simulationId) {
        return oracleCoordinator.oracleState(simulationId);
    }

    @Transactional
    public Map<String, Object> injectOracleTable(Long simulationId,
                                                 OracleTableInjectionRequest request) {
        return oracleCoordinator.injectOracleTable(simulationId, request);
    }

    @Transactional
    public Map<String, Object> updateOracleTable(Long simulationId, String tableId,
                                                 Map<String, Object> body) {
        return oracleCoordinator.updateOracleTable(simulationId, tableId, body);
    }

    @Transactional
    public void removeOracleTable(Long simulationId, String tableId) {
        oracleCoordinator.removeOracleTable(simulationId, tableId);
    }

    @Transactional
    public Map<String, Object> setOracleChaos(Long simulationId, Integer level, Boolean autoAdjust) {
        return oracleCoordinator.setOracleChaos(simulationId, level, autoAdjust);
    }

    @Transactional
    public Map<String, Object> fateCheck(Long simulationId, String question, String odds,
                                         boolean logAsCanon) {
        return oracleCoordinator.fateCheck(simulationId, question, odds, logAsCanon,
                event -> queueWorldEvent(simulationId, event));
    }

    public Map<String, Object> worldStateForGame(Long gameId) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("available", false);
        if (gameId == null) {
            result.put("reason", "missing_game_id");
            return result;
        }

        WorldSimulation sim = activeSimForGame(gameId);
        if (sim == null) {
            result.put("reason", "no_running_world_sim");
            result.put("gameId", gameId);
            return result;
        }

        try {
            WorldSimState state = readState(sim);
            return simulationProjection.project(new WorldSimulationProjectionInput(
                    sim.getId(),
                    sim.getGameId(),
                    sim.getName(),
                    sim.getStatus(),
                    sim.isPrimary(),
                    sim.getMapEntityId(),
                    state));
        } catch (RuntimeException e) {
            result.put("available", false);
            result.put("reason", "state_read_failed");
            result.put("simulationId", sim.getId());
            result.put("error", e.getMessage());
            return result;
        }
    }

    public List<HexOverlayDTO> hexOverlays(Long simulationId) {
        return simulationProjection.overlays(getState(simulationId)).stream()
                .map(this::toHexOverlayDto)
                .toList();
    }

    private HexOverlayDTO toHexOverlayDto(WorldMapOverlay overlay) {
        return HexOverlayDTO.builder()
                .coordinate(overlay.getCoordinate())
                .kind(overlay.getKind())
                .color(overlay.getColor())
                .label(overlay.getLabel())
                .intensity(overlay.getIntensity())
                .refId(overlay.getRefId())
                .build();
    }

    public Map<String, Object> explain(Long simulationId, String atomKey) {
        WorldSimState state = getState(simulationId);
        return truthMaintenanceService.explain(state, atomKey);
    }

    public Map<String, Object> travelStatus(Long simulationId) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        Map<String, Object> result = new LinkedHashMap<>(travelManager.status(state));
        result.put("simulationId", simulationId);
        return result;
    }

    @Transactional
    public Map<String, Object> planTravel(Long simulationId, Map<String, Object> body) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        Map<String, Object> request = body == null ? new LinkedHashMap<>() : body;
        boolean start = request.get("start") == null || Boolean.TRUE.equals(request.get("start"))
                || "true".equals(String.valueOf(request.get("start")));
        TravelPlan plan = travelManager.planTravel(state, request, start);
        if (!start) {
            state.getParty().setActiveTravel(plan);
        }
        persistStateAndSyncLore(entity, state);
        Map<String, Object> result = new LinkedHashMap<>(travelManager.status(state));
        result.put("simulationId", simulationId);
        result.put("plannedTravel", plan);
        return result;
    }

    @Transactional
    public Map<String, Object> cancelTravel(Long simulationId) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        TravelPlan cancelled = travelManager.cancelTravel(state);
        persistStateAndSyncLore(entity, state);
        Map<String, Object> result = new LinkedHashMap<>(travelManager.status(state));
        result.put("simulationId", simulationId);
        result.put("cancelledTravel", cancelled);
        return result;
    }

    /**
     * The world the game is actively played in: the primary sim when one is flagged
     * (and still RUNNING), otherwise the latest RUNNING simulation. Null when none.
     */
    public WorldSimulation activeSimForGame(Long gameId) {
        WorldSimulation primary = simulationRepository.findByGameIdAndPrimaryTrue(gameId).stream()
                .filter(sim -> sim.getStatus() == SimStatus.RUNNING)
                .max((a, b) -> Long.compare(a.getId(), b.getId()))
                .orElse(null);
        if (primary != null) {
            return primary;
        }
        return simulationRepository.findByGameIdAndStatus(gameId, SimStatus.RUNNING).stream()
                .max((a, b) -> Long.compare(a.getId(), b.getId()))
                .orElse(null);
    }

    /**
     * Flag a simulation as the game's primary world (clears the flag on every other
     * sim of the game) or unflag it. The primary world is what the AI GM, the Living
     * World lorebook, and map surfaces speak about.
     */
    @Transactional
    public WorldSimSummaryDTO setPrimary(Long simulationId, boolean primary) {
        WorldSimulation entity = require(simulationId);
        if (primary) {
            for (WorldSimulation other : simulationRepository.findByGameIdAndPrimaryTrue(entity.getGameId())) {
                if (!other.getId().equals(entity.getId())) {
                    other.setPrimary(false);
                    simulationRepository.save(other);
                    loreSync.disableLore(other);
                }
            }
        }
        entity.setPrimary(primary);
        entity = simulationRepository.save(entity);
        if (primary) {
            loreSync.syncLore(entity, readState(entity));
        } else {
            loreSync.disableLore(entity);
        }
        return summarize(entity, null);
    }

    /** The game's primary world summary, or null when none is flagged/running. */
    public WorldSimSummaryDTO primaryForGame(Long gameId) {
        WorldSimulation sim = activeSimForGame(gameId);
        return sim == null ? null : summarize(sim, null);
    }

    /**
     * Compact, token-bounded world-state block for AI GM context injection.
     * Empty string when the game has no running simulation.
     */
    /**
     * Compact, token-bounded world-state block for AI GM context injection.
     * Empty string when the game has no running simulation.
     */
    public String formatWorldStateForAiContext(Long gameId) {
        WorldSimulation sim = activeSimForGame(gameId);
        if (sim == null) {
            return "";
        }
        try {
            return contextFormatter.format(readState(sim));
        } catch (RuntimeException e) {
            log.warn("Could not format world-sim AI context: {}", e.getMessage());
            return "";
        }
    }

    private void writeChronicle(WorldSimulation entity, WeekResult result) {
        try {
            WorldSimulationChronicleFormatter.Chronicle chronicle = chronicleFormatter.format(result);
            JournalEntry entry = JournalEntry.builder()
                    .title(chronicle.title())
                    .content(chronicle.markdown())
                    .gameId(entity.getGameId())
                    .entryType(JournalEntry.EntryType.SESSION_NOTES)
                    .build();
            journalEntryRepository.save(entry);
        } catch (RuntimeException e) {
            log.warn("Could not write world-sim chronicle: {}", e.getMessage());
        }
    }

    private WorldSimSummaryDTO summarize(WorldSimulation entity,
                                         ai.elthoria.worldsim.model.SimSummaryMetrics metrics) {
        return WorldSimSummaryDTO.builder()
                .id(entity.getId())
                .gameId(entity.getGameId())
                .name(entity.getName())
                .seed(entity.getSeed())
                .currentWeek(entity.getCurrentWeek())
                .season(entity.getSeason())
                .status(entity.getStatus())
                .mapEntityId(entity.getMapEntityId())
                .primary(entity.isPrimary())
                .metrics(metrics)
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private ai.elthoria.worldsim.model.SimSummaryMetrics latestMetrics(WorldSimulation entity) {
        if (entity.getCurrentWeek() <= 0) {
            return null;
        }
        WeekResult latest = weekResult(entity.getId(), entity.getCurrentWeek() - 1);
        return latest != null ? latest.getMetrics() : null;
    }

    private WorldSimulation require(Long simulationId) {
        return simulationRepository.findById(simulationId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown world simulation: " + simulationId));
    }

    WorldSimState readState(WorldSimulation entity) {
        WorldSimState state = readJson(entity.getStateJson(), WorldSimState.class);
        if (state == null) {
            throw new IllegalStateException("Corrupt state for simulation " + entity.getId());
        }
        return state;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            log.error("World sim serialization failed: {}", e.getMessage());
            throw new IllegalStateException("World sim serialization failed", e);
        }
    }

    private <T> T readJson(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            log.error("World sim deserialization failed: {}", e.getMessage());
            return null;
        }
    }

}
