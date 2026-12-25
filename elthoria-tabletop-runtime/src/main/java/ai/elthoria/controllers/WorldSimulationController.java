package ai.elthoria.controllers;

import ai.elthoria.application.port.IntegrationDiscoveryPort;
import ai.elthoria.application.port.MediaGenerationPort;
import ai.elthoria.application.port.QuestGenerationPort;
import ai.elthoria.application.port.WorldEntityCommandPort;
import ai.elthoria.application.port.WorldEntityReadPort;
import ai.elthoria.application.port.WorldLoreCommandPort;
import ai.elthoria.application.port.WorldLoreReadPort;
import ai.elthoria.application.port.RuleWeightFeedbackPort;
import ai.elthoria.application.port.RuleWeightHistoryReadPort;
import ai.elthoria.application.port.SceneExperienceEventPort;
import ai.elthoria.application.port.SceneMapGenerationPort;
import ai.elthoria.application.port.SimulationCommandPort;
import ai.elthoria.application.port.SceneExperiencePort;
import ai.elthoria.application.port.WorldEventLogReadPort;
import ai.elthoria.application.port.WorldFactExplanationPort;
import ai.elthoria.application.port.WorldOracleCommandPort;
import ai.elthoria.application.port.WorldOracleReadPort;
import ai.elthoria.application.port.WorldSimulationArtifactReadPort;
import ai.elthoria.application.port.WorldSimulationCatalogPort;
import ai.elthoria.application.port.WorldSimulationReferencePort;
import ai.elthoria.contracts.simulation.WorldSimulationReference;
import ai.elthoria.application.port.WorldSimulationChronologyPort;
import ai.elthoria.application.port.WorldSimulationLatestWeekPort;
import ai.elthoria.application.port.WorldSimulationSettingsCommandPort;
import ai.elthoria.application.port.WorldSimulationSettingsReadPort;
import ai.elthoria.application.port.WorldSimulationConflictPort;
import ai.elthoria.application.port.WorldSimulationDecisionWorkbenchPort;
import ai.elthoria.application.port.WorldSimulationThreadTrackerPort;
import ai.elthoria.application.port.WorldSimulationLoreWorkspacePort;
import ai.elthoria.application.port.WorldSimulationNetworkPort;
import ai.elthoria.application.port.WorldSimulationAtlasPort;
import ai.elthoria.application.port.WorldSimulationRumorFeedPort;
import ai.elthoria.application.port.WorldSimulationSocialDirectoryPort;
import ai.elthoria.application.port.WorldSimulationAdvancePort;
import ai.elthoria.application.port.WorldSimulationLifecyclePort;
import ai.elthoria.application.port.WorldSimulationOverviewPort;
import ai.elthoria.application.port.WorldSimulationMapPort;
import ai.elthoria.application.port.WorldSimulationSeedPreviewPort;
import ai.elthoria.application.port.WorldNarrativeCandidatePort;
import ai.elthoria.application.port.WorldTravelCommandPort;
import ai.elthoria.application.port.WorldTravelStatusPort;
import ai.elthoria.contracts.integration.SceneExperienceEvent;
import ai.elthoria.contracts.integration.SceneExperienceEventPage;
import ai.elthoria.contracts.integration.SceneIntegrationManifest;
import ai.elthoria.contracts.scene.SceneExperience;
import ai.elthoria.contracts.simulation.QuestHook;
import ai.elthoria.contracts.simulation.QuestMaterializationResult;
import ai.elthoria.contracts.simulation.RuleWeightFeedbackResult;
import ai.elthoria.worldsim.WorldSimGraphAndBotFacadeService;
import ai.elthoria.worldsim.engine.reasoning.WorldBotStateHookService;
import ai.elthoria.worldsim.engine.reasoning.WorldLiveGraphQueryService;
import ai.elthoria.worldsim.realization.NarrativeRealizationRequest;
import ai.elthoria.worldsim.realization.NarrativeRealizationResult;
import ai.elthoria.contracts.simulation.WorldNarrativeCandidateSet;
import ai.elthoria.contracts.simulation.RuleWeightFeedbackSignal;
import ai.elthoria.contracts.simulation.RuleWeightVersionHistory;
import ai.elthoria.contracts.simulation.SceneGridGenerationRequest;
import ai.elthoria.contracts.simulation.SceneGridGenerationResult;
import ai.elthoria.contracts.simulation.SceneMapGenerationRequest;
import ai.elthoria.contracts.simulation.SceneMapGenerationResult;
import ai.elthoria.contracts.simulation.SimulationCommandResult;
import ai.elthoria.contracts.simulation.SimulationCommandSpec;
import ai.elthoria.contracts.simulation.WorldEventLogEntry;
import ai.elthoria.contracts.simulation.WorldFactExplanation;
import ai.elthoria.contracts.simulation.WorldEntityMutationCommand;
import ai.elthoria.contracts.simulation.WorldEntityMutationResult;
import ai.elthoria.contracts.simulation.WorldEntityCatalog;
import ai.elthoria.contracts.simulation.WorldLoreApplyCommand;
import ai.elthoria.contracts.simulation.WorldLoreApplyResult;
import ai.elthoria.contracts.simulation.WorldLoreConstraintReport;
import ai.elthoria.contracts.simulation.WorldLoreConstraintResolutionCommand;
import ai.elthoria.contracts.simulation.WorldLoreConstraintResolutionResult;
import ai.elthoria.contracts.simulation.WorldLoreIntakePreview;
import ai.elthoria.contracts.simulation.WorldLorePreviewCommand;
import ai.elthoria.contracts.simulation.WorldOracleChaosCommand;
import ai.elthoria.contracts.simulation.WorldOracleChaosState;
import ai.elthoria.contracts.simulation.WorldOracleFateCheckCommand;
import ai.elthoria.contracts.simulation.WorldOracleFateResult;
import ai.elthoria.contracts.simulation.WorldOracleSnapshot;
import ai.elthoria.contracts.simulation.WorldOracleTableInjectionCommand;
import ai.elthoria.contracts.simulation.WorldOracleTableResult;
import ai.elthoria.contracts.simulation.WorldOracleTableUpdateCommand;
import ai.elthoria.contracts.simulation.WorldSimulationAdvanceCommand;
import ai.elthoria.contracts.simulation.WorldSimulationAdvanceResult;
import ai.elthoria.contracts.simulation.WorldSimulationArtifact;
import ai.elthoria.contracts.simulation.WorldSimulationChronology;
import ai.elthoria.contracts.simulation.WorldSimulationLatestWeek;
import ai.elthoria.contracts.simulation.WorldSimulationSettingUpdate;
import ai.elthoria.contracts.simulation.WorldSimulationSettingsPresetCommand;
import ai.elthoria.contracts.simulation.WorldSimulationSettingsWorkspace;
import ai.elthoria.contracts.simulation.WorldSimulationConflict;
import ai.elthoria.contracts.simulation.WorldSimulationDecisionWorkbench;
import ai.elthoria.contracts.simulation.WorldSimulationThreadTracker;
import ai.elthoria.contracts.simulation.WorldSimulationLoreWorkspace;
import ai.elthoria.contracts.simulation.WorldSimulationNetwork;
import ai.elthoria.contracts.simulation.WorldSimulationAtlas;
import ai.elthoria.contracts.simulation.WorldSimulationRumorFeed;
import ai.elthoria.contracts.simulation.WorldSimulationSocialDirectory;
import ai.elthoria.contracts.simulation.WorldSimulationCreateCommand;
import ai.elthoria.contracts.simulation.WorldSimulationDeleteResult;
import ai.elthoria.contracts.simulation.WorldSimulationOverview;
import ai.elthoria.contracts.simulation.WorldSimulationMapExportResult;
import ai.elthoria.contracts.simulation.WorldSimulationSeedPreview;
import ai.elthoria.contracts.simulation.WorldSimulationSetPrimaryCommand;
import ai.elthoria.contracts.simulation.WorldSimulationSummary;
import ai.elthoria.contracts.simulation.WorldTravelCommandResult;
import ai.elthoria.contracts.simulation.WorldTravelPlanCommand;
import ai.elthoria.contracts.simulation.WorldTravelStatus;
import ai.elthoria.worldsim.WorldNarrativeCandidateService;
import ai.elthoria.worldsim.WorldNarrativePreviewService;
import ai.elthoria.worldsim.WorldNarrativeRealizationService;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.dto.AdvanceWeekRequest;
import ai.elthoria.worldsim.dto.HexOverlayDTO;
import ai.elthoria.worldsim.dto.WorldSimCreateRequest;
import ai.elthoria.worldsim.dto.WorldSimSummaryDTO;
import ai.elthoria.worldsim.model.InboundWorldEvent;
import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SceneTrajectory;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.SimStatus;
import ai.elthoria.worldsim.model.SimSummaryMetrics;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import ai.elthoria.worldsim.settings.GameSettingsCatalog;
import ai.elthoria.worldsim.settings.GameSettingsService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@RestController
@RequestMapping("/api/world-sim")
// Trusted local UI origins only. CORS and campaign scope checks are not authentication.
@CrossOrigin(origins = {"http://localhost:4200", "http://127.0.0.1:4200",
        "http://localhost:8090", "http://127.0.0.1:8090",
        "${elthoria.world-sim.localhost-origin:http://localhost:8090}",
        "${elthoria.world-sim.loopback-origin:http://127.0.0.1:8090}"}, maxAge = 600)
public class WorldSimulationController {

    @Autowired
    private WorldSimulationService service;
    @Autowired
    private WorldSimulationLifecyclePort lifecyclePort;
    @Autowired
    private WorldSimulationAdvancePort advancePort;
    @Autowired
    private WorldSimulationCatalogPort catalogPort;
    @Autowired
    private WorldSimulationReferencePort simulationReferencePort;
    @Autowired
    private WorldSimulationChronologyPort chronologyPort;
    @Autowired
    private WorldSimulationLatestWeekPort latestWeekPort;
    @Autowired
    private WorldSimulationSettingsReadPort settingsReadPort;
    @Autowired
    private WorldSimulationSettingsCommandPort settingsCommandPort;
    @Autowired
    private WorldSimulationConflictPort conflictPort;
    @Autowired
    private WorldSimulationDecisionWorkbenchPort decisionWorkbenchPort;
    @Autowired
    private WorldSimulationThreadTrackerPort threadTrackerPort;
    @Autowired
    private WorldSimulationLoreWorkspacePort loreWorkspacePort;
    @Autowired
    private WorldSimulationNetworkPort networkPort;
    @Autowired
    private WorldSimulationAtlasPort atlasPort;
    @Autowired
    private WorldSimulationRumorFeedPort rumorFeedPort;
    @Autowired
    private WorldSimulationSocialDirectoryPort socialDirectoryPort;
    @Autowired
    private WorldSimulationOverviewPort overviewPort;
    @Autowired
    private WorldSimulationSeedPreviewPort seedPreviewPort;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private SceneExperiencePort sceneExperienceService;
    @Autowired
    private SceneExperienceEventPort sceneExperienceEventService;
    @Autowired
    private MediaGenerationPort mediaGenerationService;
    @Autowired(required = false)
    private IntegrationDiscoveryPort integrationDiscoveryPort;
    @Autowired
    private SimulationCommandPort commandService;
    @Autowired
    private QuestGenerationPort questGenerationService;
    @Autowired
    private WorldNarrativeCandidatePort narrativeCandidatePort;
    @Autowired
    private WorldNarrativeCandidateService narrativeCandidateService;
    @Autowired
    private WorldNarrativePreviewService narrativePreviewService;
    @Autowired
    private WorldNarrativeRealizationService narrativeRealizationService;
    @Autowired
    private WorldEventLogReadPort eventLogService;
    @Autowired
    private WorldSimulationArtifactReadPort artifactReadPort;
    @Autowired
    private GameSettingsService settingsService;
    @Autowired
    private RuleWeightFeedbackPort weightFeedbackPort;
    @Autowired
    private RuleWeightHistoryReadPort weightHistoryReadPort;
    @Autowired
    private WorldSimulationMapPort mapPort;
    @Autowired
    private SceneMapGenerationPort sceneMapGenerationPort;
    @Autowired
    private WorldFactExplanationPort factExplanationPort;
    @Autowired
    private WorldTravelStatusPort travelStatusPort;
    @Autowired
    private WorldTravelCommandPort travelCommandPort;
    @Autowired
    private WorldOracleReadPort oracleReadPort;
    @Autowired
    private WorldOracleCommandPort oracleCommandPort;
    @Autowired
    private WorldLoreReadPort loreReadPort;
    @Autowired
    private WorldLoreCommandPort loreCommandPort;
    @Autowired
    private WorldEntityCommandPort entityCommandPort;
    @Autowired
    private WorldEntityReadPort entityReadPort;
    @Autowired
    private WorldSimGraphAndBotFacadeService graphAndBotFacade;

    // ---- lifecycle ----

    @PostMapping("/games/{gameId}")
    public ResponseEntity<WorldSimSummaryDTO> create(@PathVariable Long gameId,
                                                     @RequestBody WorldSimCreateRequest request) {
        return ResponseEntity.ok(toLegacySummary(lifecyclePort.create(gameId, toCreateCommand(request))));
    }

    @GetMapping("/games/{gameId}")
    public List<WorldSimSummaryDTO> listForGame(@PathVariable Long gameId) {
        return catalogPort.listForGame(gameId).stream()
                .map(WorldSimulationController::toLegacySummary)
                .toList();
    }

    @GetMapping("/{id}")
    public WorldSimSummaryDTO summary(@PathVariable Long id) {
        return toLegacySummary(catalogPort.summary(id));
    }

    @GetMapping("/{id}/state")
    public WorldSimState state(@PathVariable Long id) {
        return service.getState(id);
    }

    @PostMapping("/{id}/advance")
    public List<WeekResult> advance(@PathVariable Long id,
                                    @RequestBody(required = false) AdvanceWeekRequest request) {
        return service.advance(id, request == null ? new AdvanceWeekRequest() : request);
    }

    /** Deterministic sim chat command (/week, /rumors, /fate, …) — instant, no LLM. */
    @PostMapping("/{id}/command")
    public SimulationCommandResult command(@PathVariable Long id,
                                                             @RequestBody Map<String, Object> body) {
        return commandService.execute(id, String.valueOf(body.getOrDefault("text", "")));
    }

    /** Sim command catalog for chat autocomplete (global — not sim-specific). */
    @GetMapping("/commands")
    public List<SimulationCommandSpec> commandCatalog() {
        return commandService.catalog();
    }

    /** Ambient rumor whisper for a hex (empty lines = nothing overheard). */
    @GetMapping("/{id}/hex-whisper")
    public SimulationCommandResult hexWhisper(@PathVariable Long id,
                                                                @RequestParam String coordinate) {
        return commandService.hexWhisper(id, coordinate);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        lifecyclePort.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ---- primary world ----

    /** Flag/unflag the world the game is played in (injected into AI GM, lore, maps). */
    @PostMapping("/{id}/primary")
    public WorldSimSummaryDTO setPrimary(@PathVariable Long id,
                                         @RequestBody(required = false) Map<String, Object> body) {
        boolean primary = body == null || !Boolean.FALSE.equals(body.get("primary"));
        return toLegacySummary(lifecyclePort.setPrimary(id, primary));
    }

    @GetMapping("/games/{gameId}/primary")
    public ResponseEntity<WorldSimSummaryDTO> primaryForGame(@PathVariable Long gameId) {
        WorldSimSummaryDTO primary = toLegacySummary(catalogPort.primaryForGame(gameId));
        return primary == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(primary);
    }

    // ---- versioned trusted command API ----

    @PostMapping("/commands/v1/games/{gameId}")
    public WorldSimulationSummary createVersioned(
            @PathVariable Long gameId,
            @RequestBody WorldSimulationCreateCommand command
    ) {
        requireSchema(
                command.schemaVersion(),
                WorldSimulationCreateCommand.SCHEMA_VERSION,
                "create");
        if (command.name() == null || command.name().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "World-simulation create command requires a name.");
        }
        return lifecyclePort.create(gameId, command);
    }

    @PostMapping("/commands/v1/{id}/advance")
    public WorldSimulationAdvanceResult advanceVersioned(
            @PathVariable Long id,
            @RequestBody WorldSimulationAdvanceCommand command
    ) {
        requireSchema(
                command.schemaVersion(),
                WorldSimulationAdvanceCommand.SCHEMA_VERSION,
                "advance");
        if (!WorldSimulationAdvanceCommand.ACTION_IDS.contains(
                command.partyAction().actionId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported world-simulation party action: "
                            + command.partyAction().actionId());
        }
        return advancePort.advance(id, command);
    }

    @PostMapping("/commands/v1/{id}/primary")
    public WorldSimulationSummary setPrimaryVersioned(
            @PathVariable Long id,
            @RequestBody WorldSimulationSetPrimaryCommand command
    ) {
        requireSchema(
                command.schemaVersion(),
                WorldSimulationSetPrimaryCommand.SCHEMA_VERSION,
                "set-primary");
        return lifecyclePort.setPrimary(id, command.primary());
    }

    @DeleteMapping("/commands/v1/{id}")
    public WorldSimulationDeleteResult deleteVersioned(@PathVariable Long id) {
        lifecyclePort.delete(id);
        return new WorldSimulationDeleteResult(null, id, true);
    }

    private static void requireSchema(
            String actual,
            String expected,
            String operation
    ) {
        if (!expected.equals(actual)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported world-simulation " + operation
                            + " command schema: " + actual);
        }
    }

    private WorldSimulationCreateCommand toCreateCommand(WorldSimCreateRequest request) {
        return new WorldSimulationCreateCommand(
                null,
                request.getName(),
                request.getSeed(),
                request.getDifficultyPreset(),
                request.getMaxAgents(),
                request.isWriteJournal(),
                request.isGenerateWorldMap(),
                request.isBlankCanvas(),
                request.isWriteLore(),
                request.isIncludeStoryNpcs(),
                request.getWorldTheme(),
                request.getMapWidth(),
                request.getMapHeight(),
                request.getSettingsOverrides() == null
                        ? null
                        : objectMapper.convertValue(
                                request.getSettingsOverrides(),
                                new TypeReference<Map<String, Object>>() {
                                }));
    }

    private static WorldSimSummaryDTO toLegacySummary(WorldSimulationSummary summary) {
        if (summary == null) {
            return null;
        }
        return WorldSimSummaryDTO.builder()
                .id(summary.id())
                .gameId(summary.gameId())
                .name(summary.name())
                .seed(summary.seed())
                .currentWeek(summary.currentWeek())
                .season(summary.season())
                .status(summary.status() == null ? null : SimStatus.valueOf(summary.status()))
                .mapEntityId(summary.mapEntityId())
                .primary(summary.primary())
                .metrics(toLegacyMetrics(summary.metrics()))
                .createdAt(summary.createdAt())
                .updatedAt(summary.updatedAt())
                .build();
    }

    private static SimSummaryMetrics toLegacyMetrics(WorldSimulationSummary.Metrics metrics) {
        if (metrics == null) {
            return null;
        }
        return SimSummaryMetrics.builder()
                .activeAgents(metrics.activeAgents())
                .activeRumors(metrics.activeRumors())
                .activeSecrets(metrics.activeSecrets())
                .activeSituations(metrics.activeSituations())
                .activeIncidents(metrics.activeIncidents())
                .collapseRisk(metrics.collapseRisk())
                .courtStability(metrics.courtStability())
                .partyReputation(metrics.partyReputation())
                .partyScandal(metrics.partyScandal())
                .partyHouseDebt(metrics.partyHouseDebt())
                .difficultyCounterweight(metrics.difficultyCounterweight())
                .kingdomProductivity(metrics.kingdomProductivity())
                .kingdomSecurity(metrics.kingdomSecurity())
                .kingdomWages(metrics.kingdomWages())
                .goodsPriceStress(metrics.goodsPriceStress())
                .settlementUnrest(metrics.settlementUnrest())
                .settlementDevelopment(metrics.settlementDevelopment())
                .graphInfluencePeak(metrics.graphInfluencePeak())
                .informationDiscoveryPeak(metrics.informationDiscoveryPeak())
                .terminalPressurePeak(metrics.terminalPressurePeak())
                .warPrevalence(metrics.warPrevalence())
                .faminePressure(metrics.faminePressure())
                .build();
    }

    // ---- manual world building (blank-canvas editing) ----

    @GetMapping("/{id}/entities")
    public WorldEntityCatalog entityCatalog(@PathVariable Long id) {
        return entityReadPort.catalog(id);
    }

    @PostMapping("/{id}/entities")
    public Map<String, Object> addEntity(@PathVariable Long id,
                                         @RequestBody WorldEntityMutationCommand command) {
        return legacyEntityResult(entityCommandPort.create(id, command));
    }

    @PutMapping("/{id}/entities/{entityId}")
    public Map<String, Object> updateEntity(@PathVariable Long id, @PathVariable String entityId,
                                            @RequestBody WorldEntityMutationCommand command) {
        return legacyEntityResult(entityCommandPort.update(id, entityId, command));
    }

    @DeleteMapping("/{id}/entities/{entityId}")
    public ResponseEntity<Void> removeEntity(@PathVariable Long id, @PathVariable String entityId) {
        entityCommandPort.remove(id, entityId);
        return ResponseEntity.noContent().build();
    }

    private static Map<String, Object> legacyEntityResult(WorldEntityMutationResult result) {
        return Map.of("entityId", result.entityId());
    }

    /** Dry-run of what creating a simulation for this game would seed (campaign entities + lore). */
    @GetMapping("/games/{gameId}/seed-preview")
    public Map<String, Object> seedPreview(@PathVariable Long gameId) {
        return legacySeedPreview(seedPreviewPort.preview(gameId));
    }

    private static Map<String, Object> legacySeedPreview(WorldSimulationSeedPreview preview) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("campaignFactions", preview.campaignFactionCount());
        result.put("campaignRegions", preview.campaignRegionCount());
        result.put("campaignPois", preview.campaignPointOfInterestCount());
        result.put("registeredNpcAgents", preview.registeredNpcAgentCount());
        result.put("loreEntityCount", preview.loreEntityCount());
        result.put("loreEntitiesByType", preview.loreEntitiesByType());
        result.put("loreRelationCount", preview.loreRelationCount());
        result.put("loreEntityNames", preview.loreEntityNames());
        return result;
    }

    /** Extract a reviewable entity/relation proposal from pasted lore (no world mutation). */
    @PostMapping("/{id}/lore/preview")
    public Map<String, Object> previewLoreIntake(
            @PathVariable Long id,
            @RequestBody WorldLorePreviewCommand command) {
        return lorePreviewPayload(loreReadPort.preview(id, command));
    }

    /** Apply a confirmed lore-intake proposal: create/match entities, wire relations, persist lore. */
    @PostMapping("/{id}/lore/apply")
    public Map<String, Object> applyLoreIntake(
            @PathVariable Long id,
            @RequestBody WorldLoreApplyCommand command) {
        return loreApplyPayload(loreCommandPort.apply(id, command));
    }

    @GetMapping("/{id}/lore-constraints")
    public Map<String, Object> validateLoreConstraints(@PathVariable Long id) {
        return loreValidationPayload(loreReadPort.validateConstraints(id));
    }

    @PostMapping("/{id}/lore-constraints/resolve")
    public Map<String, Object> resolveLoreConstraint(
            @PathVariable Long id,
            @RequestBody WorldLoreConstraintResolutionCommand command) {
        return loreResolutionPayload(loreCommandPort.resolveConstraint(id, command));
    }

    private static Map<String, Object> lorePreviewPayload(WorldLoreIntakePreview preview) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("entities", preview.entities());
        payload.put("relations", preview.relations());
        payload.put("skippedNames", preview.skippedNames());
        payload.put("warnings", preview.warnings());
        return payload;
    }

    private static Map<String, Object> loreApplyPayload(WorldLoreApplyResult result) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("createdEntityIds", result.createdEntityIds());
        payload.put("updatedEntityIds", result.updatedEntityIds());
        payload.put("appliedRelationCount", result.appliedRelationCount());
        payload.put("failedRelationKeys", result.failedRelationKeys());
        payload.put("skippedEntityNames", result.skippedEntityNames());
        payload.put("loreEntryIds", result.loreEntryIds());
        payload.put("message", result.message());
        payload.put("validation", result.validation() == null
                ? null : loreValidationPayload(result.validation()));
        return payload;
    }

    private static Map<String, Object> loreValidationPayload(WorldLoreConstraintReport report) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("consistent", report.consistent());
        payload.put("entityCount", report.entityCount());
        payload.put("relationCount", report.relationCount());
        payload.put("issueCount", report.issueCount());
        payload.put("issues", report.issues());
        payload.put("recovery", report.recovery());
        return payload;
    }

    private static Map<String, Object> loreResolutionPayload(
            WorldLoreConstraintResolutionResult result
    ) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("resolved", result.resolved());
        payload.put("action", result.action());
        payload.put("issueType", result.issueType());
        payload.put("constraintKey", result.constraintKey());
        payload.put("sourceKey", result.sourceKey());
        payload.put("message", result.message());
        payload.put("createdEntityIds", result.createdEntityIds());
        payload.put("updatedEntityIds", result.updatedEntityIds());
        payload.put("flaggedLoreEntryIds", result.flaggedLoreEntryIds());
        payload.put("removedFactAtomKeys", result.removedFactAtomKeys());
        payload.put("remainingIssueKeys", result.remainingIssueKeys());
        return payload;
    }

    // ---- integration discovery ----

    /** Stable capability and endpoint discovery for external clients and adapters. */
    @GetMapping("/integration-manifest")
    public SceneIntegrationManifest integrationManifest() {
        if (integrationDiscoveryPort != null) {
            return integrationDiscoveryPort.current();
        }
        // Preserve direct controller embedders while the Spring adapter is optional.
        return SceneIntegrationManifest.current(mediaGenerationService.providerIds());
    }

    // ---- player presentation projections ----

    /** Stable, allowlisted dashboard projection for Play and external integrations. */
    @GetMapping("/{id}/overview")
    public WorldSimulationOverview overview(@PathVariable Long id) {
        return overviewPort.read(id);
    }

    /** Coherent pressure and predicament projection for Play and external integrations. */
    @GetMapping("/{id}/conflicts")
    public WorldSimulationConflict conflicts(@PathVariable Long id) {
        return conflictPort.read(id);
    }

    /** Trusted inspection, not a player-visibility boundary; scope checks are not authorization. */
    @GetMapping("/{id}/decision-workbench")
    public WorldSimulationDecisionWorkbench decisionWorkbench(
            @PathVariable("id") Long id,
            @RequestParam(name = "campaignId", required = false) String campaignId) {
        requireInspectionScope(id, campaignId);
        return decisionWorkbenchPort.read(id);
    }

    /** Versioned story-thread tracker for Play, plugins, and external integrations. */
    @GetMapping("/{id}/thread-tracker")
    public WorldSimulationThreadTracker threadTracker(@PathVariable Long id) {
        return threadTrackerPort.read(id);
    }

    /** Versioned campaign lore catalog for Play, plugins, and external integrations. */
    @GetMapping("/{id}/lore-workspace")
    public WorldSimulationLoreWorkspace loreWorkspace(@PathVariable Long id) {
        return loreWorkspacePort.read(id);
    }

    /** Coherent relationship and intrigue-network projection for Play and integrations. */
    @GetMapping("/{id}/network")
    public WorldSimulationNetwork network(@PathVariable Long id) {
        return networkPort.read(id);
    }

    /** Versioned living-world atlas for Play, plugins, and external integrations. */
    @GetMapping("/{id}/atlas")
    public WorldSimulationAtlas atlas(@PathVariable Long id) {
        return atlasPort.read(id);
    }

    /** Versioned rumor intelligence for Play, plugins, and external integrations. */
    @GetMapping("/{id}/rumor-feed")
    public WorldSimulationRumorFeed rumorFeed(@PathVariable Long id) {
        return rumorFeedPort.read(id);
    }

    /** Bounded people-and-factions projection for Play, plugins, and external integrations. */
    @GetMapping("/{id}/social-directory")
    public WorldSimulationSocialDirectory socialDirectory(@PathVariable Long id) {
        return socialDirectoryPort.read(id);
    }

    /** Stable, bounded timeline projection for Play and external integrations. */
    @GetMapping("/{id}/chronology")
    public WorldSimulationChronology chronology(
            @PathVariable Long id,
            @RequestParam(defaultValue = "100") int eventLimit
    ) {
        return chronologyPort.read(id, eventLimit);
    }

    /** Versioned, bounded latest-week projection for session hosts and integrations. */
    @GetMapping("/{id}/latest-week")
    public WorldSimulationLatestWeek latestWeek(@PathVariable Long id) {
        return latestWeekPort.read(id);
    }

    @GetMapping("/{id}/weeks")
    public List<WeekResult> weeks(@PathVariable Long id) {
        return service.listWeekResults(id);
    }

    @GetMapping("/{id}/weeks/{week}")
    public ResponseEntity<WeekResult> week(@PathVariable Long id, @PathVariable int week) {
        WeekResult result = service.weekResult(id, week);
        return result == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(result);
    }

    /** Stable scene read model for Play, Studio, media, and integration clients. */
    @GetMapping("/{id}/scene-experiences")
    public List<SceneExperience> sceneExperiences(@PathVariable Long id) {
        return sceneExperienceService.listForSimulation(id);
    }

    /** Stable scene read model for one persisted week. */
    @GetMapping("/{id}/weeks/{week}/scene-experiences")
    public ResponseEntity<List<SceneExperience>> sceneExperiencesForWeek(
            @PathVariable Long id, @PathVariable int week) {
        List<SceneExperience> experiences = sceneExperienceService.forWeek(id, week);
        return experiences == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(experiences);
    }

    /** Deterministic integration envelopes for polling, replay, and webhook adapters. */
    @GetMapping("/{id}/scene-events")
    public List<SceneExperienceEvent> sceneEvents(@PathVariable Long id) {
        return sceneExperienceEventService.listForSimulation(id);
    }

    /** Deterministic scene events for one persisted week. */
    @GetMapping("/{id}/weeks/{week}/scene-events")
    public ResponseEntity<List<SceneExperienceEvent>> sceneEventsForWeek(
            @PathVariable Long id, @PathVariable int week) {
        List<SceneExperienceEvent> events = sceneExperienceEventService.forWeek(id, week);
        return events == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(events);
    }

    /** Cursor page for incremental polling of integration events. */
    @GetMapping("/{id}/scene-events/page")
    public SceneExperienceEventPage sceneEventsPage(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int cursor,
            @RequestParam(defaultValue = "50") int limit) {
        return sceneExperienceEventService.pageForSimulation(id, cursor, limit);
    }

    /** Cursor page for one persisted week's integration events. */
    @GetMapping("/{id}/weeks/{week}/scene-events/page")
    public ResponseEntity<SceneExperienceEventPage> sceneEventsPageForWeek(
            @PathVariable Long id,
            @PathVariable int week,
            @RequestParam(defaultValue = "0") int cursor,
            @RequestParam(defaultValue = "50") int limit) {
        SceneExperienceEventPage page = sceneExperienceEventService.pageForWeek(id, week, cursor, limit);
        return page == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(page);
    }

    // ---- state slices ----

    @GetMapping("/{id}/agents")
    public Object agents(@PathVariable Long id) {
        return service.getState(id).getAgents();
    }

    @GetMapping("/{id}/factions")
    public Map<String, Object> factions(@PathVariable Long id) {
        WorldSimState state = service.getState(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("factions", state.getFactions());
        result.put("relations", state.getFactionRelations());
        return result;
    }

    @GetMapping("/{id}/regions")
    public Map<String, Object> regions(@PathVariable Long id) {
        WorldSimState state = service.getState(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("regions", state.getRegions());
        result.put("settlements", state.getSettlements());
        result.put("macro", state.getMacro());
        return result;
    }

    @GetMapping("/{id}/lore-objects")
    public Object loreObjects(@PathVariable Long id) {
        return service.getState(id).getLoreObjects();
    }

    @GetMapping("/{id}/pressure")
    public Map<String, Object> pressure(@PathVariable Long id) {
        WorldSimState state = service.getState(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pressurePackets", state.getPressurePackets());
        result.put("situations", state.getActiveSituations());
        result.put("deadlines", state.getActiveDeadlines());
        result.put("delayedConsequences", state.getDelayedConsequences());
        return result;
    }

    @GetMapping("/{id}/rumors")
    public Map<String, Object> rumors(@PathVariable Long id) {
        WorldSimState state = service.getState(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("rumors", state.getRumors());
        result.put("beliefs", state.getRumorBeliefs());
        result.put("secrets", state.getIntrigueSecrets());
        result.put("incidents", state.getActiveIncidents());
        return result;
    }

    @GetMapping("/{id}/relationships")
    public Map<String, Object> relationships(@PathVariable Long id) {
        WorldSimState state = service.getState(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("relationships", state.getRelationships());
        result.put("provenance", state.getRelationshipProvenance());
        result.put("party", state.getParty());
        return result;
    }

    @GetMapping("/{id}/graph")
    public Object graph(@PathVariable Long id) {
        return service.getState(id).getGraphSnapshot();
    }

    /**
     * Scene layer (EvolvingWorld, arXiv:2607.17250): the retained scene window, the open-schema
     * global state, and the trajectory metrics computed over that window.
     */
    @GetMapping("/{id}/scenes")
    public Map<String, Object> scenes(@PathVariable Long id,
                                      @RequestParam(required = false) Integer week) {
        WorldSimState state = service.getState(id);
        SceneTrajectory trajectory = state.getSceneTrajectory();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("scenes", trajectory == null ? List.of()
                : (week == null ? trajectory.getScenes() : trajectory.scenesForWeek(week)));
        result.put("totalScenes", trajectory == null ? 0 : trajectory.getTotalScenes());
        result.put("lastPlayedWeek", trajectory == null ? -1 : trajectory.getLastPlayedWeek());
        result.put("metrics", trajectory == null ? null : trajectory.getMetrics());
        result.put("globalWorldState", state.getGlobalWorldState());
        return result;
    }

    /** One scene by id, with its turns, world deltas and profile rewrites. */
    @GetMapping("/{id}/scenes/{sceneId}")
    public ResponseEntity<Scene> scene(@PathVariable Long id, @PathVariable String sceneId) {
        SceneTrajectory trajectory = service.getState(id).getSceneTrajectory();
        Scene scene = trajectory == null ? null : trajectory.getScenes().stream()
                .filter(candidate -> sceneId.equals(candidate.getId()))
                .findFirst()
                .orElse(null);
        return scene == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(scene);
    }

    /** Location-level physical state L^l: nested places, tracked entities, change logs. */
    @GetMapping("/{id}/locations")
    public Map<String, Object> locations(@PathVariable Long id) {
        WorldSimState state = service.getState(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("locations", state.getLocationStates());
        result.put("globalWorldState", state.getGlobalWorldState());
        return result;
    }

    /** An NPC's open-schema profile P^i plus the hidden tracker H^i buffering evidence against it. */
    @GetMapping("/{id}/agents/{agentId}/profile")
    public ResponseEntity<Map<String, Object>> agentProfile(@PathVariable Long id,
                                                            @PathVariable String agentId) {
        SimAgent agent = service.getState(id).getAgents().get(agentId);
        if (agent == null) {
            return ResponseEntity.notFound().build();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("agentId", agent.getId());
        result.put("name", agent.getName());
        result.put("profile", agent.getProfile());
        result.put("hiddenTracker", agent.getHiddenTracker());
        result.put("sceneMotivation", agent.getSceneMotivation());
        result.put("sceneLocationId", agent.getSceneLocationId());
        return ResponseEntity.ok(result);
    }

    /**
     * The paper's other acting unit: factions and houses carry their own open-schema profile and
     * hidden tracker, evolving off what their people did in scenes rather than off their numbers.
     */
    @GetMapping("/{id}/groups")
    public Map<String, Object> groups(@PathVariable Long id) {
        WorldSimState state = service.getState(id);
        List<Map<String, Object>> groups = new ArrayList<>();
        for (Map.Entry<String, SimFaction> entry : new TreeMap<>(state.getFactions()).entrySet()) {
            SimFaction faction = entry.getValue();
            if (faction == null) {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("groupId", "faction:" + entry.getKey());
            row.put("kind", "faction");
            row.put("name", faction.getName());
            row.put("headAgentId", faction.getHeadAgentId());
            row.put("profile", faction.getProfile());
            row.put("hiddenTracker", faction.getHiddenTracker());
            groups.add(row);
        }
        for (Map.Entry<String, SimHouse> entry : new TreeMap<>(state.getHouses()).entrySet()) {
            SimHouse house = entry.getValue();
            if (house == null) {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("groupId", "house:" + entry.getKey());
            row.put("kind", "house");
            row.put("name", house.getName());
            row.put("headAgentId", house.getHeadAgentId());
            row.put("profile", house.getProfile());
            row.put("hiddenTracker", house.getHiddenTracker());
            groups.add(row);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("groups", groups);
        result.put("evolveGroups", state.getGameSettings().getSceneLayer().isEvolveGroups());
        return result;
    }

    /**
     * The paper's environment unit at campaign scale. A {@code LocationState} holds the room for the
     * length of a scene; a settlement or region holds the arc — what the place has become over
     * weeks of scenes staged there. The numeric vectors (security, lawOrder, unrestRisk, economy,
     * harvest, prices, devastation) are still owned by the settlement and region systems and are
     * not written here; this is the narrative read alongside them.
     */
    @GetMapping("/{id}/places")
    public Map<String, Object> places(@PathVariable Long id) {
        WorldSimState state = service.getState(id);
        List<Map<String, Object>> places = new ArrayList<>();
        for (Map.Entry<String, SimSettlement> entry : new TreeMap<>(state.getSettlements()).entrySet()) {
            SimSettlement settlement = entry.getValue();
            if (settlement == null) {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("placeId", "settlement:" + entry.getKey());
            row.put("kind", "settlement");
            row.put("name", settlement.getName());
            row.put("regionId", settlement.getRegionId());
            row.put("profile", settlement.getProfile());
            row.put("hiddenTracker", settlement.getHiddenTracker());
            places.add(row);
        }
        for (Map.Entry<String, SimRegion> entry : new TreeMap<>(state.getRegions()).entrySet()) {
            SimRegion region = entry.getValue();
            if (region == null) {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("placeId", "region:" + entry.getKey());
            row.put("kind", "region");
            row.put("name", region.getName());
            row.put("profile", region.getProfile());
            row.put("hiddenTracker", region.getHiddenTracker());
            places.add(row);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("places", places);
        result.put("evolvePlaces", state.getGameSettings().getSceneLayer().isEvolvePlaces());
        return result;
    }

    /** Read one settlement or region profile without transferring the entire place catalog. */
    @GetMapping("/{id}/places/{placeId}")
    public ResponseEntity<Map<String, Object>> place(@PathVariable Long id,
                                                     @PathVariable String placeId) {
        WorldSimState state = service.getState(id);
        if (state == null || placeId == null || placeId.isBlank()) {
            return ResponseEntity.notFound().build();
        }

        String kind = placeId.startsWith("region:") ? "region" : "settlement";
        String key = placeId.contains(":") ? placeId.substring(placeId.indexOf(':') + 1) : placeId;
        if ("settlement".equals(kind) && !placeId.startsWith("settlement:")
                && (state.getSettlements() == null || !state.getSettlements().containsKey(key))) {
            kind = "region";
        }
        Map<String, Object> result = new LinkedHashMap<>();
        if ("region".equals(kind)) {
            SimRegion region = state.getRegions() == null ? null : state.getRegions().get(key);
            if (region == null) {
                return ResponseEntity.notFound().build();
            }
            result.put("placeId", "region:" + key);
            result.put("kind", "region");
            result.put("name", region.getName());
            result.put("profile", region.getProfile());
            result.put("hiddenTracker", region.getHiddenTracker());
        } else {
            SimSettlement settlement = state.getSettlements() == null ? null : state.getSettlements().get(key);
            if (settlement == null) {
                return ResponseEntity.notFound().build();
            }
            result.put("placeId", "settlement:" + key);
            result.put("kind", "settlement");
            result.put("name", settlement.getName());
            result.put("regionId", settlement.getRegionId());
            result.put("profile", settlement.getProfile());
            result.put("hiddenTracker", settlement.getHiddenTracker());
        }
        result.put("evolvePlaces", state.getGameSettings().getSceneLayer().isEvolvePlaces());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}/artifacts")
    public List<WorldSimulationArtifact> artifacts(@PathVariable Long id,
                                                   @RequestParam(required = false) String kind,
                                                   @RequestParam(required = false) Integer week) {
        return artifactReadPort.list(id, kind, week);
    }

    @GetMapping("/{id}/artifacts/{artifactId}")
    public ResponseEntity<WorldSimulationArtifact> artifact(@PathVariable Long id,
                                                            @PathVariable Long artifactId) {
        WorldSimulationArtifact artifact = artifactReadPort.artifact(id, artifactId);
        return artifact == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(artifact);
    }

    @GetMapping("/{id}/plans/{week}")
    public ResponseEntity<WorldSimulationArtifact> plans(@PathVariable Long id, @PathVariable int week) {
        WorldSimulationArtifact artifact = artifactReadPort.plans(id, week);
        return artifact == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(artifact);
    }

    @GetMapping("/{id}/graphs/{week}/archive")
    public ResponseEntity<byte[]> graphArchive(@PathVariable Long id, @PathVariable int week) {
        byte[] archive = artifactReadPort.graphArchive(id, week);
        if (archive == null || archive.length == 0) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=world-sim-" + id + "-week-" + week + ".kgraph")
                .body(archive);
    }

    @GetMapping("/{id}/predicaments")
    public Object predicaments(@PathVariable Long id) {
        return service.getState(id).getPredicamentHierarchy();
    }

    @GetMapping("/{id}/events")
    public Object events(@PathVariable Long id) {
        return service.getState(id).getEventLedger();
    }

    /**
     * The durable record of what the world did, including weeks the clock turned while
     * nobody was watching. Distinct from {@code /events}, which is the in-state ledger the
     * engine reasons over; this one is what a person reads to catch up.
     *
     * @param sinceId return everything after this log id, oldest first — for a surface
     *                that already showed the earlier lines. Omit for the newest first.
     */
    @GetMapping("/{id}/event-log")
    public List<Map<String, Object>> eventLog(@PathVariable Long id,
                                              @RequestParam(required = false) Long sinceId,
                                              @RequestParam(defaultValue = "50") int limit) {
        List<WorldEventLogEntry> entries = sinceId != null
                ? eventLogService.since(id, sinceId, limit)
                : eventLogService.recent(id, limit);
        List<Map<String, Object>> out = new ArrayList<>();
        for (WorldEventLogEntry entry : entries) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", entry.id());
            row.put("simulationId", entry.simulationId());
            row.put("gameId", entry.gameId());
            row.put("week", entry.week());
            row.put("type", entry.type());
            row.put("source", entry.source());
            row.put("severity", entry.severity());
            row.put("summary", entry.summary());
            row.put("applied", entry.applied());
            row.put("npcId", entry.npcId());
            row.put("characterId", entry.characterId());
            row.put("locationRef", entry.locationRef());
            row.put("details", entry.details());
            row.put("createdAt", entry.createdAt());
            out.add(row);
        }
        return out;
    }

    @GetMapping("/{id}/terminal-forecasts")
    public Object terminalForecasts(@PathVariable Long id) {
        List<WeekResult> results = service.listWeekResults(id);
        return results.isEmpty() ? List.of()
                : results.get(results.size() - 1).getTerminalForecasts();
    }

    @GetMapping("/{id}/emerging-ties")
    public Object emergingTies(@PathVariable Long id) {
        return service.getState(id).getEmergingTies();
    }

    @GetMapping("/{id}/hex-overlays")
    public List<HexOverlayDTO> hexOverlays(@PathVariable Long id) {
        return service.hexOverlays(id);
    }

    @GetMapping("/{id}/travel")
    public Map<String, Object> travelStatus(@PathVariable Long id) {
        return travelPayload(travelStatusPort.read(id));
    }

    @PostMapping("/{id}/travel/plan")
    public Map<String, Object> planTravel(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> body
    ) {
        WorldTravelCommandResult result = travelCommandPort.plan(
                id, WorldTravelPlanCommand.fromCompatibilityMap(body));
        Map<String, Object> payload = travelPayload(result.status());
        payload.put("plannedTravel", result.travel());
        return payload;
    }

    @PostMapping("/{id}/travel/cancel")
    public Map<String, Object> cancelTravel(@PathVariable Long id) {
        WorldTravelCommandResult result = travelCommandPort.cancel(id);
        Map<String, Object> payload = travelPayload(result.status());
        payload.put("cancelledTravel", result.travel());
        return payload;
    }

    private static Map<String, Object> travelPayload(WorldTravelStatus status) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("mapEntityId", status.mapEntityId());
        payload.put("currentRegionId", status.currentRegionId());
        payload.put("currentRegionName", status.currentRegionName());
        payload.put("currentHexCoordinate", status.currentHexCoordinate());
        payload.put("currentSettlementId", status.currentSettlementId());
        payload.put("currentSettlementName", status.currentSettlementName());
        if (!status.currentHexMapAttributes().isEmpty()) {
            payload.put("currentHexMapAttributes", status.currentHexMapAttributes());
        }
        payload.put("activeTravel", status.activeTravel());
        payload.put("travelHistory", status.travelHistory());
        payload.put("simulationId", status.simulationId());
        return payload;
    }

    private static Map<String, Object> oraclePayload(WorldOracleSnapshot snapshot) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("simulationId", snapshot.simulationId());
        payload.put("chaosFactor", snapshot.chaosFactor());
        payload.put("autoAdjustChaos", snapshot.autoAdjustChaos());
        payload.put("tables", snapshot.tables());
        payload.put("recentEvents", snapshot.recentEvents());
        return payload;
    }

    private static Map<String, Object> oracleInjectionPayload(WorldOracleTableResult result) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("tableId", result.tableId());
        payload.put("name", result.name());
        payload.put("source", result.source());
        payload.put("concept", result.concept());
        payload.put("magnitude", result.magnitude());
        payload.put("applyTo", result.applyTo());
        payload.put("entryCount", result.entryCount());
        payload.put("chaosFactor", result.chaosFactor());
        return payload;
    }

    private static Map<String, Object> oracleUpdatePayload(WorldOracleTableResult result) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("tableId", result.tableId());
        payload.put("name", result.name());
        payload.put("concept", result.concept());
        payload.put("magnitude", result.magnitude());
        payload.put("weight", result.weight());
        payload.put("applyTo", result.applyTo());
        payload.put("domains", result.domains());
        payload.put("entryCount", result.entryCount());
        return payload;
    }

    private static Map<String, Object> oracleChaosPayload(WorldOracleChaosState state) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("chaosFactor", state.chaosFactor());
        payload.put("autoAdjustChaos", state.autoAdjustChaos());
        return payload;
    }

    private static Map<String, Object> oracleFatePayload(WorldOracleFateResult result) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("question", result.question());
        payload.put("odds", result.odds());
        payload.put("chaosFactor", result.chaosFactor());
        payload.put("roll", result.roll());
        payload.put("yesTarget", result.yesTarget());
        payload.put("answer", result.answer());
        payload.put("exceptional", result.exceptional());
        payload.put("randomEvent", result.randomEvent());
        if (result.randomEventDetail() != null) {
            payload.put("randomEventDetail", result.randomEventDetail());
        }
        payload.put("loggedAsCanon", result.loggedAsCanon());
        payload.put("narration", result.narration());
        return payload;
    }

    @GetMapping("/{id}/explain")
    public Map<String, Object> explain(@PathVariable Long id, @RequestParam String atomKey) {
        return service.explain(id, atomKey);
    }

    /** Versioned explanation action for Studio, MCP, and external integrations. */
    @GetMapping("/{id}/explanation")
    public WorldFactExplanation explanation(@PathVariable Long id, @RequestParam String atomKey) {
        return factExplanationPort.explain(id, atomKey);
    }

    // ---- actions catalog ----

    @GetMapping("/actions")
    public List<Map<String, String>> actions() {
        List<Map<String, String>> catalog = new ArrayList<>();
        for (PartyAction.ActionId actionId : PartyAction.ActionId.values()) {
            Map<String, String> entry = new LinkedHashMap<>();
            entry.put("id", actionId.name());
            entry.put("label", actionId.name().replaceAll("([a-z])([A-Z])", "$1 $2"));
            catalog.add(entry);
        }
        return catalog;
    }

    // ---- settings ----

    /** Versioned reusable settings workspace for Studio and external integrations. */
    @GetMapping("/{id}/settings-workspace")
    public WorldSimulationSettingsWorkspace settingsWorkspace(@PathVariable Long id) {
        return settingsReadPort.read(id);
    }

    @PutMapping("/{id}/settings-workspace/value")
    public WorldSimulationSettingsWorkspace updateSettingsWorkspaceValue(
            @PathVariable Long id,
            @RequestBody WorldSimulationSettingUpdate command
    ) {
        return settingsCommandPort.update(id, command);
    }

    @PutMapping("/{id}/settings-workspace/preset")
    public WorldSimulationSettingsWorkspace applySettingsWorkspacePreset(
            @PathVariable Long id,
            @RequestBody WorldSimulationSettingsPresetCommand command
    ) {
        return settingsCommandPort.applyPreset(id, command);
    }

    @GetMapping("/settings/descriptors")
    public List<GameSettingsCatalog.Descriptor> settingDescriptors() {
        return GameSettingsCatalog.descriptors();
    }

    @GetMapping("/settings/presets")
    public List<String> presets() {
        return GameSettingsService.PRESETS;
    }

    @GetMapping("/{id}/settings")
    public GameSettings settings(@PathVariable Long id) {
        return service.getSettings(id);
    }

    @PutMapping("/{id}/settings")
    public GameSettings updateSettings(@PathVariable Long id,
                                       @RequestBody Map<String, Object> body) {
        return service.updateSettings(id, body);
    }

    // ---- table oracle (mythic/custom tables + chaos factor) ----

    @GetMapping("/{id}/oracle")
    public Map<String, Object> oracle(@PathVariable Long id) {
        return oraclePayload(oracleReadPort.read(id));
    }

    @PostMapping("/{id}/oracle/tables")
    public Map<String, Object> injectOracleTable(
            @PathVariable Long id,
            @RequestBody WorldOracleTableInjectionCommand command
    ) {
        return oracleInjectionPayload(oracleCommandPort.injectTable(id, command));
    }

    @PatchMapping("/{id}/oracle/tables/{tableId:.+}")
    public Map<String, Object> updateOracleTable(
            @PathVariable Long id,
            @PathVariable String tableId,
            @RequestBody WorldOracleTableUpdateCommand command
    ) {
        return oracleUpdatePayload(oracleCommandPort.updateTable(id, tableId, command));
    }

    @DeleteMapping("/{id}/oracle/tables/{tableId:.+}")
    public ResponseEntity<Void> removeOracleTable(
            @PathVariable Long id,
            @PathVariable String tableId
    ) {
        oracleCommandPort.removeTable(id, tableId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/oracle/chaos")
    public Map<String, Object> setOracleChaos(
            @PathVariable Long id,
            @RequestBody WorldOracleChaosCommand command
    ) {
        return oracleChaosPayload(oracleCommandPort.setChaos(id, command));
    }

    // ---- procedural quest generation from world state ----

    @GetMapping("/{id}/quest-hooks")
    public List<QuestHook> questHooks(@PathVariable Long id,
                                      @RequestParam(defaultValue = "5") int count) {
        return questGenerationService.generateHooks(id, count);
    }

    /**
     * Bounded candidate inspection; optional campaign scope is a consistency check, not authorization.
     * Limits 1..24 retain the engine's canonical set identity/basis and prefix ordering.
     * Other local UI ports must configure an exact world-sim loopback/localhost CORS origin.
     */
    @GetMapping("/{id}/story-candidates")
    public WorldNarrativeCandidateSet storyCandidates(
            @PathVariable("id") Long id,
            @RequestParam(name = "campaignId", required = false) String campaignId,
            @RequestParam(name = "limit", defaultValue = "12") int limit) {
        if (id == null || id <= 0 || id > 9_007_199_254_740_991L || limit < 1 || limit > 24) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid simulation id or candidate limit (1..24)");
        }
        requireInspectionScope(id, campaignId);
        return narrativeCandidatePort.candidates(id, limit);
    }

    /** Keep unknown and foreign simulations indistinguishable before either inspection projection. */
    private void requireInspectionScope(Long id, String campaignId) {
        if (id == null || id <= 0 || id > 9_007_199_254_740_991L) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "simulation id must be a positive safe integer");
        }
        Long scopedCampaignId = null;
        if (campaignId != null) {
            try {
                scopedCampaignId = Long.valueOf(campaignId);
                if (scopedCampaignId <= 0 || scopedCampaignId > 9_007_199_254_740_991L) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException invalid) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "campaignId must be a positive safe integer");
            }
        }
        WorldSimulationReference simulation;
        try {
            simulation = simulationReferencePort.simulation(id);
        } catch (IllegalArgumentException missing) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "World simulation not found");
        }
        if (simulation == null || (scopedCampaignId != null && !scopedCampaignId.equals(simulation.gameId()))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "World simulation not found");
        }
    }

    @PostMapping("/{id}/story-candidates/realize")
    public Map<String, Object> realizeStoryCandidate(
            @PathVariable Long id,
            @RequestParam(name = "candidate_id") String candidateId,
            @RequestParam(name = "candidate_set_id", required = false) String candidateSetId,
            @RequestParam(name = "audience", defaultValue = "PLAYER") String audience) {
        NarrativeRealizationRequest request = narrativeCandidateService.realizationRequest(
                id, candidateSetId, candidateId, audience);
        NarrativeRealizationResult result = narrativeRealizationService.realize(request);
        return Map.of("request", request, "result", result, "mutationAuthority", false);
    }

    @PostMapping("/{id}/story-candidates/preview")
    public Map<String, Object> previewStoryCandidate(
            @PathVariable Long id,
            @RequestParam(name = "candidate_set_id") String candidateSetId,
            @RequestParam(name = "basis_token") String basisToken,
            @RequestParam(name = "candidate_id") String candidateId,
            @RequestParam(name = "choice_id") String choiceId,
            @RequestParam(name = "intensity", defaultValue = "0.5") double intensity,
            @RequestParam(name = "horizon_weeks", defaultValue = "1") int horizonWeeks) {
        return narrativePreviewService.preview(
                id, candidateSetId, basisToken, candidateId, choiceId, intensity, horizonWeeks);
    }

    @PostMapping("/{id}/story-candidates/choose")
    public Map<String, Object> chooseStoryCandidate(
            @PathVariable Long id,
            @RequestParam(name = "candidate_set_id") String candidateSetId,
            @RequestParam(name = "basis_token") String basisToken,
            @RequestParam(name = "candidate_id") String candidateId,
            @RequestParam(name = "choice_id") String choiceId,
            @RequestParam(name = "intensity", defaultValue = "0.5") double intensity) {
        return narrativeCandidateService.choose(
                id, candidateSetId, basisToken, candidateId, choiceId, intensity);
    }

    @PostMapping("/{id}/story-candidates/reject")
    public Map<String, Object> rejectStoryCandidate(
            @PathVariable Long id,
            @RequestParam(name = "candidate_set_id") String candidateSetId,
            @RequestParam(name = "basis_token") String basisToken,
            @RequestParam(name = "candidate_id") String candidateId) {
        return narrativeCandidateService.reject(id, candidateSetId, basisToken, candidateId);
    }

    @PostMapping("/{id}/quest-hooks/materialize")
    public QuestMaterializationResult materializeQuestHook(
            @PathVariable Long id,
            @RequestBody QuestHook hook
    ) {
        return questGenerationService.materializeHook(id, hook);
    }

    @PostMapping("/{id}/oracle/fate-check")
    public Map<String, Object> fateCheck(
            @PathVariable Long id,
            @RequestBody WorldOracleFateCheckCommand command
    ) {
        return oracleFatePayload(oracleCommandPort.fateCheck(id, command));
    }

    // ---- bidirectional flows ----

    @PostMapping("/{id}/world-events")
    public ResponseEntity<Void> worldEvent(@PathVariable Long id,
                                           @RequestBody InboundWorldEvent event) {
        service.queueWorldEvent(id, event);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/{id}/bind-map/{mapEntityId}")
    public Map<String, Object> bindMap(@PathVariable Long id,
                                       @PathVariable Long mapEntityId,
                                       @RequestBody(required = false) Map<String, Object> body) {
        boolean managed = body == null || !Boolean.FALSE.equals(body.get("managed"));
        String theme = body == null || body.get("worldTheme") == null
                ? null : String.valueOf(body.get("worldTheme"));
        return service.integrateCampaignMap(id, mapEntityId, managed, theme);
    }

    @PostMapping("/{id}/export-map")
    public Map<String, Object> exportMap(@PathVariable Long id) {
        WorldSimulationMapExportResult export = mapPort.export(id);
        // Kept exports are persistent: the sim refreshes them after every advance.
        mapPort.registerManagedMap(id, export.mapEntityId());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("mapEntityId", export.mapEntityId());
        result.put("managed", true);
        return result;
    }

    /** Versioned scene-map generation action. */
    @PostMapping("/{id}/scene-map-generation")
    public SceneMapGenerationResult generateSceneMap(
            @PathVariable Long id,
            @RequestBody SceneMapGenerationRequest request) {
        return sceneMapGenerationPort.generateMap(id, request);
    }

    /** Versioned tactical-grid generation action. */
    @PostMapping("/{id}/scene-grid-generation")
    public SceneGridGenerationResult generateSceneGrid(
            @PathVariable Long id,
            @RequestBody SceneGridGenerationRequest request) {
        return sceneMapGenerationPort.generateGrid(id, request);
    }

    @PostMapping("/{id}/scene-maps")
    public Map<String, Object> sceneMap(@PathVariable Long id,
                                        @RequestBody Map<String, Object> body) {
        String sceneRef = String.valueOf(body.getOrDefault("sceneRef",
                body.getOrDefault("incidentId", body.getOrDefault("situationId", ""))));
        int width = intOf(body.get("width"), 16);
        int height = intOf(body.get("height"), 12);
        SceneMapGenerationResult generated = sceneMapGenerationPort.generateMap(
                id, new SceneMapGenerationRequest(null, sceneRef, width, height));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("mapEntityId", generated.mapEntityId());
        result.put("managed", generated.managed());
        return result;
    }

    @PostMapping("/{id}/scene-grids")
    public Map<String, Object> sceneGrid(@PathVariable Long id,
                                         @RequestBody Map<String, Object> body) {
        String sceneRef = String.valueOf(body.getOrDefault("sceneRef",
                body.getOrDefault("incidentId", "")));
        SceneGridGenerationResult generated = sceneMapGenerationPort.generateGrid(
                id, new SceneGridGenerationRequest(
                        null,
                        sceneRef,
                        intOf(body.get("width"), 20),
                        intOf(body.get("height"), 20),
                        body.get("algorithm") == null
                                ? null : String.valueOf(body.get("algorithm"))));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("gridId", generated.gridId());
        return result;
    }

    // ---- live graph, world-building diagnostics & bot state hooks ----

    @PostMapping("/{id}/graph/query")
    public Map<String, Object> queryLiveGraph(@PathVariable Long id,
                                              @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> req = body == null ? Map.of() : body;
        return graphAndBotFacade.queryLiveGraph(id, new WorldLiveGraphQueryService.LiveQueryRequest(
                strOf(req.get("intent")),
                strOf(req.get("entityId")),
                strOf(req.get("targetId")),
                strOf(req.get("relationType")),
                strOf(req.get("queryText")),
                strOf(req.get("direction")),
                nullableIntOf(req.get("maxDepth")),
                nullableIntOf(req.get("topK")),
                strOf(req.get("observerEntityId")),
                nullableIntOf(req.get("epistemicRadius")),
                strOf(req.get("targetMetricLabel")),
                strOf(req.get("controlMetricLabel")),
                nullableDoubleOf(req.get("targetValue")),
                nullableDoubleOf(req.get("minControl")),
                nullableDoubleOf(req.get("maxControl")),
                doubleMapOf(req.get("interventions"))));
    }

    @GetMapping("/{id}/graph/world-health")
    public Map<String, Object> worldHealth(@PathVariable Long id) {
        return graphAndBotFacade.analyzeWorldHealth(id);
    }

    @GetMapping("/{id}/graph/discover-relations")
    public Map<String, Object> discoverRelations(
            @PathVariable Long id,
            @RequestParam(name = "limit", defaultValue = "15") int limit) {
        return graphAndBotFacade.discoverMissingRelations(id, limit);
    }

    @PostMapping("/{id}/graph/entity-admission")
    public Map<String, Object> checkEntityAdmission(@PathVariable Long id,
                                                    @RequestBody Map<String, Object> body) {
        return graphAndBotFacade.checkEntityAdmission(
                id,
                strOf(body.get("candidateName")),
                strOf(body.get("entityKind")),
                stringListOf(body.get("aliases")),
                strOf(body.get("description")));
    }

    @GetMapping("/{id}/graph/entities/{entityId:.+}/impact")
    public Map<String, Object> previewEntityImpact(@PathVariable Long id,
                                                   @PathVariable String entityId) {
        return graphAndBotFacade.previewEntityImpact(id, entityId);
    }

    @PostMapping("/{id}/bots/observe")
    public Map<String, Object> submitBotObservation(@PathVariable Long id,
                                                    @RequestBody Map<String, Object> body) {
        return graphAndBotFacade.processBotObservation(id, new WorldBotStateHookService.BotObservationRequest(
                strOf(body.get("botId")),
                strOf(body.get("observerEntityId")),
                strOf(body.get("subjectName")),
                strOf(body.get("subjectKind")),
                stringListOf(body.get("subjectAliases")),
                strOf(body.get("targetId")),
                strOf(body.get("relationType")),
                strOf(body.get("claimSummary")),
                nullableDoubleOf(body.get("truthScore")),
                nullableDoubleOf(body.get("sourceReliability")),
                nullableDoubleOf(body.get("severity")),
                strOf(body.get("eventType")),
                Boolean.TRUE.equals(body.get("commitToState"))));
    }

    @PostMapping("/{id}/bots/evaluate-action")
    public Map<String, Object> evaluateBotAction(@PathVariable Long id,
                                                 @RequestBody Map<String, Object> body) {
        return graphAndBotFacade.evaluateBotAction(id, new WorldBotStateHookService.BotActionEvaluationRequest(
                strOf(body.get("botId")),
                strOf(body.get("actorEntityId")),
                strOf(body.get("targetEntityId")),
                strOf(body.get("actionGene")),
                strOf(body.get("actionLabel")),
                nullableDoubleOf(body.get("basePlausibility")),
                nullableDoubleOf(body.get("estimatedRisk")),
                nullableDoubleOf(body.get("riskTolerance")),
                strOf(body.get("scenarioMetricLabel")),
                doubleMapOf(body.get("scenarioInterventions"))));
    }

    @GetMapping("/{id}/bots/delta")
    public Map<String, Object> botDelta(
            @PathVariable Long id,
            @RequestParam(name = "sinceId", required = false) Long sinceId,
            @RequestParam(name = "limit", required = false) Integer limit,
            @RequestParam(name = "observerEntityId", required = false) String observerEntityId,
            @RequestParam(name = "epistemicRadius", required = false) Integer epistemicRadius) {
        return graphAndBotFacade.readBotDelta(id, sinceId, limit, observerEntityId, epistemicRadius);
    }

    private static String strOf(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static Integer nullableIntOf(Object value) {
        if (value == null) return null;
        if (value instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Double nullableDoubleOf(Object value) {
        if (value == null) return null;
        if (value instanceof Number n) return n.doubleValue();
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static List<String> stringListOf(Object value) {
        if (!(value instanceof List<?> list)) return List.of();
        return list.stream().filter(java.util.Objects::nonNull).map(String::valueOf).toList();
    }

    private static Map<String, Double> doubleMapOf(Object value) {
        if (!(value instanceof Map<?, ?> map)) return Map.of();
        Map<String, Double> out = new LinkedHashMap<>();
        map.forEach((k, v) -> {
            Double d = nullableDoubleOf(v);
            if (k != null && d != null) {
                out.put(String.valueOf(k), d);
            }
        });
        return out;
    }

    // ---- weight learning ----

    @PostMapping("/{id}/feedback")
    public Map<String, Object> feedback(@PathVariable Long id,
                                        @RequestBody List<Map<String, Object>> labels) {
        RuleWeightFeedbackResult feedback = weightFeedbackPort.applyFeedback(
                id, labels == null ? null : labels.stream()
                        .map(this::feedbackSignal)
                        .toList());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("version", feedback.version());
        return result;
    }

    @GetMapping("/{id}/weights")
    public Map<String, Object> weights(@PathVariable Long id) {
        RuleWeightVersionHistory history = weightHistoryReadPort.history(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("programId", history.programId());
        result.put("versions", history.versions());
        result.put("latestVersion", history.latestVersion());
        result.put("latestWeights", history.latestWeights());
        return result;
    }

    @PostMapping("/{id}/weights")
    public Map<String, Object> weightsAction(@PathVariable Long id,
                                             @RequestBody Map<String, Object> body) {
        Map<String, Object> result = new LinkedHashMap<>();
        String action = String.valueOf(body.getOrDefault("action", "revert"));
        if ("reset".equals(action)) {
            weightFeedbackPort.reset(id);
            result.put("reset", true);
        } else {
            int version = intOf(body.get("version"), -1);
            result.put("weights", weightFeedbackPort.revert(id, version));
        }
        return result;
    }

    private RuleWeightFeedbackSignal feedbackSignal(Map<String, Object> label) {
        String kind = String.valueOf(label.getOrDefault("kind", "rumor"));
        boolean plausible = Boolean.parseBoolean(String.valueOf(
                label.getOrDefault("plausible", "true")));
        return new RuleWeightFeedbackSignal(kind, plausible);
    }

    private int intOf(Object value, int fallback) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return value == null ? fallback : Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
