package ai.elthoria.worldsim;

import ai.elthoria.models.Act;
import ai.elthoria.models.FactionOrganization;
import ai.elthoria.models.HexCampaignMapEntity;
import ai.elthoria.models.HexLocation;
import ai.elthoria.models.JournalEntry;
import ai.elthoria.models.Location;
import ai.elthoria.models.NpcAgent;
import ai.elthoria.models.PointOfInterest;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.Region;
import ai.elthoria.models.SavedGrid;
import ai.elthoria.models.dto.ParsedAntlrData;
import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.repositories.ActRepository;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.FactionOrganizationRepository;
import ai.elthoria.repositories.GameRepository;
import ai.elthoria.repositories.HexCampaignMapRepository;
import ai.elthoria.repositories.HexLocationRepository;
import ai.elthoria.repositories.JournalEntryRepository;
import ai.elthoria.repositories.LocationRepository;
import ai.elthoria.repositories.NPCRepository;
import ai.elthoria.repositories.NpcAgentRepository;
import ai.elthoria.repositories.PointOfInterestRepository;
import ai.elthoria.repositories.RegionRepository;
import ai.elthoria.repositories.SavedGridRepository;
import ai.elthoria.services.AntlrParserService;
import ai.elthoria.services.HexCampaignMapService;
import ai.elthoria.services.worldgen.HexWorldGeneratorService;
import ai.elthoria.services.worldgen.WorldGenerationConfig;
import ai.elthoria.worldsim.dto.WorldSimCreateRequest;
import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.engine.lore.LoreConstraintManifest;
import ai.elthoria.worldsim.engine.lore.LoreConstraintValidator;
import ai.elthoria.worldsim.lore.WorldLoreSeedProjectionPolicy;
import ai.elthoria.worldsim.model.Season;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.map.WorldSimulationTacticalMapStateProjector;
import ai.elthoria.worldsim.map.WorldSimulationTacticalMapStateProjector.TacticalMapInput;
import ai.elthoria.worldsim.map.WorldSimulationTacticalMapStateProjector.TacticalMapState;
import ai.elthoria.worldsim.seeding.WorldSeedOptions;
import ai.elthoria.worldsim.seeding.WorldSeedPolicy;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignNpcProjector;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignNpcProjector.CampaignNpcInput;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignChangePolicy;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignChangePolicy.Action;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignChangePolicy.CampaignChangeDecision;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignChangePolicy.CampaignChangeInput;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignOverlayProjector;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignWorldProjector;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignWorldProjector.HexLocationInput;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignWorldProjector.NamedLocationInput;
import ai.elthoria.worldsim.seeding.WorldSimulationPartyProjector;
import ai.elthoria.worldsim.seeding.WorldSimulationPartyProjector.PartyMemberInput;
import ai.elthoria.worldsim.seeding.WorldSimulationStoryNpcProjector;
import ai.elthoria.worldsim.seeding.WorldSimulationStoryNpcProjector.StoryNpcInput;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignOverlayProjector.CampaignFactionInput;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignOverlayProjector.CampaignPoiInput;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignOverlayProjector.CampaignRegionInput;
import ai.elthoria.worldsim.seeding.WorldSimulationMapSeedProjector;
import ai.elthoria.worldsim.settings.GameSettings;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Map-first world seeding: the sim world IS the map world. Seeds from the game's
 * HexCampaignMapEntity when present (or generates one through the existing
 * HexWorldGeneratorService), overlays campaign DB entities (NpcAgents, FactionOrganizations,
 * Regions), then deterministically fills the rest (polity, party, institutional factions,
 * filler agents, relationships, markets) through SimRng at week 0.
 */
@Slf4j
@Component
public class WorldSimSeeder {

    private static final String MODULE = "sim.seed";

    private final WorldSeedPolicy seedPolicy = new WorldSeedPolicy();
    private final WorldLoreSeedProjectionPolicy loreSeedProjectionPolicy =
            new WorldLoreSeedProjectionPolicy(new LoreConstraintValidator());
    private final WorldSimulationTacticalMapStateProjector tacticalMapProjector =
            new WorldSimulationTacticalMapStateProjector();
    private final WorldSimulationMapSeedProjector mapSeedProjector = new WorldSimulationMapSeedProjector();
    private final WorldSimulationCampaignOverlayProjector campaignOverlayProjector =
            new WorldSimulationCampaignOverlayProjector();
    private final WorldSimulationCampaignNpcProjector campaignNpcProjector =
            new WorldSimulationCampaignNpcProjector();
    private final WorldSimulationCampaignChangePolicy campaignChangePolicy =
            new WorldSimulationCampaignChangePolicy();
    private final WorldSimulationCampaignWorldProjector campaignWorldProjector =
            new WorldSimulationCampaignWorldProjector();
    private final WorldSimulationPartyProjector partyProjector =
            new WorldSimulationPartyProjector();
    private final WorldSimulationStoryNpcProjector storyNpcProjector =
            new WorldSimulationStoryNpcProjector();

    /** Upper bound on auto-promoted story NPCs so a journal-heavy campaign can't flood the sim. */
    private static final int MAX_STORY_NPC_PROMOTIONS = 24;

    @Autowired
    private NpcAgentRepository npcAgentRepository;
    @Autowired
    private NPCRepository npcRepository;
    @Autowired
    private FactionOrganizationRepository factionOrganizationRepository;

    @Autowired
    private WorldSimManualEditor manualEditor;
    @Autowired
    private RegionRepository regionRepository;
    @Autowired
    private HexCampaignMapRepository hexCampaignMapRepository;
    @Autowired
    private CharacterRepository characterRepository;
    @Autowired
    private ActRepository actRepository;
    @Autowired
    private HexLocationRepository hexLocationRepository;
    @Autowired
    private PointOfInterestRepository pointOfInterestRepository;
    @Autowired
    private LocationRepository locationRepository;
    @Autowired
    private SavedGridRepository savedGridRepository;
    @Autowired
    private JournalEntryRepository journalEntryRepository;
    @Autowired
    private AntlrParserService antlrParserService;
    @Autowired
    private HexCampaignMapService hexCampaignMapService;
    @Autowired
    private HexWorldGeneratorService worldGeneratorService;
    @Autowired
    private GameRepository gameRepository;
    @Autowired
    private WorldSimLoreReconciliationService loreReconciliationService;
    @Autowired
    private ObjectMapper objectMapper;

    public WorldSimState seed(Long gameId, WorldSimCreateRequest request, GameSettings settings) {
        String seed = request.getSeed() == null || request.getSeed().isBlank()
                ? "seed_" + gameId + "_" + request.getName() : request.getSeed();
        WorldSimState state = WorldSimState.builder()
                .runId("run_" + gameId + "_" + Integer.toHexString(SimRng.xmur3(seed)))
                .seed(seed)
                .gameId(gameId)
                .week(0)
                .season(Season.SPRING)
                .gameSettings(settings)
                .build();
        SimRng rng = new SimRng(seed, state.getSimConfigVersion(), 0);
        WorldSeedOptions seedOptions = new WorldSeedOptions(request.getName(), request.getMaxAgents());

        if (request.isBlankCanvas()) {
            seedPolicy.initializeBlankCanvas(state, seedOptions, rng);
            seedPartyMembers(state, gameId);
            syncTacticalMapAttributes(state, gameId);
            log.info("Seeded BLANK-CANVAS world sim for game {} (add content via Builder/MCP)", gameId);
            return state;
        }

        ParsedHexMapData map = resolveMap(gameId, request, state, rng);
        if (map != null) {
            mapSeedProjector.project(state, map, request.getWorldTheme(), rng,
                    objectMapper.convertValue(map, new TypeReference<Map<String, Object>>() {
                    }));
        }
        overlayCampaignEntities(state, gameId, rng);
        if (request.isIncludeStoryNpcs()) {
            blendStoryNpcs(state, gameId, rng);
        }
        overlayCampaignWorld(state, gameId, rng);
        LoreConstraintManifest loreManifest = loadLoreConstraintManifest(gameId);
        seedLoreRequiredEntities(state, loreManifest, rng);
        seedPolicy.completeGeneratedWorld(state, seedOptions, rng);
        applyLoreRequiredRelations(state, loreManifest);
        seedPolicy.seedRelationships(state, rng);
        recordLoreConstraintValidation(state, loreManifest);
        seedPartyMembers(state, gameId);
        syncTacticalMapAttributes(state, gameId);
        log.info("Seeded world sim for game {}: {} agents, {} factions, {} regions, {} settlements",
                gameId, state.getAgents().size(), state.getFactions().size(),
                state.getRegions().size(), state.getSettlements().size());
        return state;
    }

    // ------------------------------------------------------------------
    // Map source
    // ------------------------------------------------------------------

    private ParsedHexMapData resolveMap(Long gameId, WorldSimCreateRequest request,
                                        WorldSimState state, SimRng rng) {
        List<HexCampaignMapEntity> existing = hexCampaignMapRepository.findAllByGameId(gameId);
        if (!existing.isEmpty()) {
            HexCampaignMapEntity entity = existing.get(0);
            state.setMapEntityId(entity.getId());
            try {
                Map<String, Object> raw = objectMapper.readValue(entity.getMapData(),
                        new TypeReference<Map<String, Object>>() {
                        });
                return hexCampaignMapService.convertFromMap(raw);
            } catch (Exception e) {
                log.warn("Could not parse existing campaign map {}: {}", entity.getId(), e.getMessage());
                return null;
            }
        }
        if (!request.isGenerateWorldMap()) {
            return null;
        }
        // Generate a world through the existing procedural generator, seeded from the sim seed.
        WorldGenerationConfig config = WorldGenerationConfig.builder()
                .seed(SimRng.xmur3(state.getSeed() + ":worldgen") & 0xFFFFFFFFL)
                .width(request.getMapWidth() > 0 ? request.getMapWidth() : 30)
                .height(request.getMapHeight() > 0 ? request.getMapHeight() : 20)
                .theme(themeFor(request.getWorldTheme()))
                .campaignName(request.getName() == null ? "World Simulation" : request.getName())
                .worldTitle((request.getName() == null ? "Simulated World" : request.getName()))
                .build();
        ParsedHexMapData generated = worldGeneratorService.generateWorld(config);
        try {
            HexCampaignMapEntity entity = new HexCampaignMapEntity();
            entity.setTitle(config.getWorldTitle());
            entity.setCampaign(config.getCampaignName());
            entity.setWidth(config.getWidth());
            entity.setHeight(config.getHeight());
            entity.setMapData(objectMapper.writeValueAsString(
                    hexCampaignMapService.convertToMap(generated)));
            gameRepository.findById(gameId).ifPresent(entity::setGame);
            entity = hexCampaignMapRepository.save(entity);
            state.setMapEntityId(entity.getId());
            // Sim-generated map: the sim owns it and keeps it refreshed after every advance.
            state.getManagedMapEntityIds().add(entity.getId());
        } catch (Exception e) {
            log.warn("Could not persist generated world map: {}", e.getMessage());
        }
        return generated;
    }

    private WorldGenerationConfig.WorldTheme themeFor(String theme) {
        if (theme == null) {
            return WorldGenerationConfig.WorldTheme.BALANCED;
        }
        try {
            return WorldGenerationConfig.WorldTheme.valueOf(theme.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return WorldGenerationConfig.WorldTheme.BALANCED;
        }
    }

    // ------------------------------------------------------------------
    // Tactical map projection
    // ------------------------------------------------------------------

    private void syncTacticalMapAttributes(WorldSimState state, Long gameId) {
        if (state == null || gameId == null) {
            return;
        }
        TacticalMapState projected = new TacticalMapState(new LinkedHashMap<>(), new LinkedHashMap<>());

        for (SavedGrid savedGrid : savedGridRepository.findAllByGameId(gameId)) {
            if (savedGrid.getTtrpgMapContent() == null || savedGrid.getTtrpgMapContent().isBlank()) {
                continue;
            }
            try {
                ParsedAntlrData parsed = antlrParserService.parseAntlrText(savedGrid.getTtrpgMapContent());
                String key = WorldSimulationTacticalMapStateProjector.keyFor(
                        savedGrid.getId(), savedGrid.getGridId());
                Map<String, Object> metadata = WorldSimulationTacticalMapStateProjector.metadata(
                        savedGrid.getId(), savedGrid.getGridId(),
                        savedGrid.getName(), savedGrid.getCampaign(), savedGrid.getGridType(),
                        savedGrid.getWidth(), savedGrid.getHeight(), null);
                projected = tacticalMapProjector.merge(projected.attributes(), projected.cells(),
                        new TacticalMapInput(key, metadata, parsed,
                                objectMapper.convertValue(parsed, new TypeReference<Map<String, Object>>() {
                                })));
            } catch (RuntimeException e) {
                log.warn("Could not parse tactical grid {} into world sim: {}", savedGrid.getId(), e.getMessage());
            }
        }

        state.setTacticalMapAttributes(projected.attributes());
        state.setTacticalCellAttributes(projected.cells());
    }

    public void importTacticalMapIntoState(WorldSimState state, String antlrText, Long savedGridId,
                                           String runtimeGridId, String name, String linkedHex) {
        if (state == null || antlrText == null || antlrText.isBlank()) {
            return;
        }
        ParsedAntlrData parsed = antlrParserService.parseAntlrText(antlrText);
        String key = WorldSimulationTacticalMapStateProjector.keyFor(savedGridId, runtimeGridId);
        Map<String, Object> metadata = WorldSimulationTacticalMapStateProjector.metadata(
                savedGridId, runtimeGridId, name, null, null, 0, 0, linkedHex);
        TacticalMapState projected = tacticalMapProjector.merge(
                state.getTacticalMapAttributes(), state.getTacticalCellAttributes(),
                new TacticalMapInput(key, metadata, parsed,
                        objectMapper.convertValue(parsed, new TypeReference<Map<String, Object>>() {
                        })));
        state.setTacticalMapAttributes(projected.attributes());
        state.setTacticalCellAttributes(projected.cells());
    }

    public void importMapIntoState(WorldSimState state, ParsedHexMapData map,
                                   String worldTheme, Long mapEntityId) {
        if (map == null) {
            return;
        }
        if (mapEntityId != null) {
            state.setMapEntityId(mapEntityId);
        }
        WorldSimCreateRequest request = new WorldSimCreateRequest();
        request.setWorldTheme(worldTheme);
        String seed = state.getSeed() == null ? "map_import" : state.getSeed();
        SimRng rng = new SimRng(seed, state.getSimConfigVersion(), state.getWeek());
        mapSeedProjector.project(state, map, worldTheme, rng,
                objectMapper.convertValue(map, new TypeReference<Map<String, Object>>() {
                }));
    }

    // Campaign DB overlay
    // ------------------------------------------------------------------

    private void overlayCampaignEntities(WorldSimState state, Long gameId, SimRng rng) {
        // Regions from DB merge with map-derived by name.
        for (Region dbRegion : sortById(regionRepository.findAllByGameId(gameId), Region::getId)) {
            upsertCampaignRegion(state, dbRegion);
        }

        // Factions from DB merge by name (DB narrative fields win).
        for (FactionOrganization dbFaction : sortById(
                factionOrganizationRepository.findAllByGameId(gameId), f -> f.getId())) {
            upsertCampaignFaction(state, dbFaction);
        }

        // NPC agents -> sim agents.
        List<NpcAgent> npcAgents = sortById(
                npcAgentRepository.findByCampaignIdAndEnabledTrue(gameId), NpcAgent::getId);
        for (NpcAgent npcAgent : npcAgents) {
            upsertCampaignNpcAgent(state, npcAgent, rng);
        }
    }

    /**
     * Merge one registered NpcAgent into sim state as "agent.npc.&lt;npcId&gt;". At seed
     * time the id never pre-exists, so this is exactly the original full build; on live
     * registration updates an existing agent keeps its accrued development and only the
     * registration-driven fields (name, role, tier, predisposition, goal) refresh.
     */
    public SimAgent upsertCampaignNpcAgent(WorldSimState state, NpcAgent npcAgent, SimRng rng) {
        if (npcAgent == null || npcAgent.getNpcId() == null) {
            return null;
        }
        NPC npc = npcRepository.findById(npcAgent.getNpcId()).orElse(null);
        String skillHints = npc == null ? "" : String.join(" ",
                safeText(npc.getSkillDescriptions()),
                safeText(npc.getSpellLikeAbilities()),
                safeText(npc.getSpellsKnown()),
                safeText(npc.getSpellsPrepared()),
                safeText(npc.getSpellDomains()),
                safeText(npc.getType()),
                safeText(npc.getMonsterClass()),
                safeText(npc.getDescription()));
        return campaignNpcProjector.upsert(state, new CampaignNpcInput(
                npcAgent.getNpcId(),
                npcAgent.getId(),
                npc != null && npc.getName() != null ? npc.getName() : "NPC " + npcAgent.getNpcId(),
                npcAgent.getAgentType() == null ? null : npcAgent.getAgentType().name(),
                npcAgent.getDispositionToParty(),
                npcAgent.getPrimaryGoal(),
                npcAgent.getCurrentActivity(),
                npcAgent.getCurrentPlan(),
                npcAgent.getKnownFacts(),
                npcAgent.getSecrets(),
                npcAgent.getRelationships(),
                npcAgent.getAutonomyLevel() == null ? null : npcAgent.getAutonomyLevel().name(),
                npcAgent.getDecisionFrequency() == null ? null : npcAgent.getDecisionFrequency().name(),
                npc != null && npc.isCharacterFlag(),
                npc != null && npc.isCompanionFlag(),
                npc != null && npc.isUniqueMonster(),
                npc != null && npc.isMythic(),
                npc == null ? 0 : npc.getEffectiveCR(),
                skillHints), rng);
    }

    /**
     * Read-only dry-run of what a new simulation would seed from this game: campaign
     * entity counts plus the compiled lore-constraint manifest summary. Powers the
     * New Sim form's "what will be seeded" line.
     */
    public Map<String, Object> seedPreview(Long gameId) {
        Map<String, Object> preview = new LinkedHashMap<>();
        preview.put("campaignFactions", factionOrganizationRepository.findAllByGameId(gameId).size());
        preview.put("campaignRegions", regionRepository.findAllByGameId(gameId).size());
        preview.put("campaignPois", pointOfInterestRepository.findAllByGameId(gameId).size());
        preview.put("registeredNpcAgents", npcAgentRepository.findByCampaignIdAndEnabledTrue(gameId).size());
        LoreConstraintManifest manifest = loadLoreConstraintManifest(gameId);
        Map<String, Integer> loreEntitiesByType = new LinkedHashMap<>();
        for (LoreConstraintManifest.RequiredEntity entity : manifest.requiredEntities()) {
            loreEntitiesByType.merge(entity.ontologyType(), 1, Integer::sum);
        }
        preview.put("loreEntityCount", manifest.requiredEntities().size());
        preview.put("loreEntitiesByType", loreEntitiesByType);
        preview.put("loreRelationCount", manifest.requiredRelations().size());
        preview.put("loreEntityNames", manifest.requiredEntities().stream()
                .limit(12)
                .map(LoreConstraintManifest.RequiredEntity::displayName)
                .toList());
        return preview;
    }

    // ------------------------------------------------------------------
    // Campaign lore entities: shared upserts for seed-time overlay and live sync
    // ------------------------------------------------------------------

    /**
     * Merge one campaign Region into sim state. Matches by provenance id first (so live
     * renames follow the same sim region instead of duplicating), then by name slug —
     * which at seed time is exactly the original merge-by-name behavior.
     */
    public SimRegion upsertCampaignRegion(WorldSimState state, Region dbRegion) {
        if (dbRegion == null) {
            return null;
        }
        return campaignOverlayProjector.upsertRegion(state, new CampaignRegionInput(
                dbRegion.getId(),
                dbRegion.getName(),
                dbRegion.getTerrainType(),
                dbRegion.getClimate(),
                dbRegion.getHexes(),
                dbRegion.getDangerLevel()));
    }

    /**
     * Merge one campaign FactionOrganization into sim state (DB narrative fields win).
     * Provenance-first matching keeps live renames on the same sim faction.
     */
    public SimFaction upsertCampaignFaction(WorldSimState state, FactionOrganization dbFaction) {
        if (dbFaction == null) {
            return null;
        }
        return campaignOverlayProjector.upsertFaction(state, new CampaignFactionInput(
                dbFaction.getId(),
                dbFaction.getName(),
                dbFaction.getAlignment(),
                dbFaction.getInfluence(),
                dbFaction.getGoals()));
    }

    /** Merge one campaign POI into sim state: habitations become settlements; dangerous sites raise fear + rumors. */
    public void upsertCampaignPoi(WorldSimState state, PointOfInterest poi, SimRng rng) {
        if (poi == null) {
            return;
        }
        campaignOverlayProjector.upsertPointOfInterest(state, new CampaignPoiInput(
                poi.getName(),
                poi.getCoordinate(),
                poi.getPoiType(),
                poi.getDangerRating(),
                poi.getStatus()), rng);
    }

    /**
     * Live campaign→sim propagation: apply one lore-entity change (kind: faction | region
     * | poi | npc_agent) to a running world using the exact seed-time mapping, so an
     * entity created mid-campaign looks identical to one present at creation. Deletions
     * only remove factions and npc-agents, and only via provenance ids — regions are
     * structural and POI-derived settlements/rumors persist as world history.
     * Returns true when the state changed.
     */
    public boolean applyCampaignEntityChange(WorldSimState state, String kind, Long entityId, boolean deleted) {
        if (state == null || entityId == null) {
            return false;
        }
        boolean npcChange = kind != null && "npc_agent".equalsIgnoreCase(kind);
        NpcAgent npcAgent = npcChange && !deleted
                ? npcAgentRepository.findById(entityId).orElse(null) : null;
        CampaignChangeDecision decision = campaignChangePolicy.decide(state,
                new CampaignChangeInput(kind, entityId, deleted,
                        !npcChange || npcAgent != null,
                        !npcChange || npcAgent != null && npcAgent.isEnabled()));
        switch (decision.action()) {
            case REMOVE_FACTION, REMOVE_NPC_AGENT -> {
                manualEditor.removeEntity(state, decision.simulationEntityId());
                return true;
            }
            case UPSERT_FACTION -> {
                FactionOrganization dbFaction = factionOrganizationRepository.findById(entityId).orElse(null);
                return upsertCampaignFaction(state, dbFaction) != null;
            }
            case UPSERT_REGION -> {
                Region dbRegion = regionRepository.findById(entityId).orElse(null);
                return upsertCampaignRegion(state, dbRegion) != null;
            }
            case UPSERT_POI -> {
                PointOfInterest poi = pointOfInterestRepository.findById(entityId).orElse(null);
                if (poi == null || poi.getName() == null || poi.getName().isBlank()) {
                    return false;
                }
                SimRng rng = new SimRng(state.getSeed(), state.getSimConfigVersion(), state.getWeek());
                upsertCampaignPoi(state, poi, rng);
                return true;
            }
            case UPSERT_NPC_AGENT -> {
                SimRng rng = new SimRng(state.getSeed(), state.getSimConfigVersion(), state.getWeek());
                return upsertCampaignNpcAgent(state, npcAgent, rng) != null;
            }
            case NOOP -> {
                return false;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Story-NPC blending: backstory + world-touched NPCs, minus the bestiary
    // ------------------------------------------------------------------

    /**
     * Blends the campaign's three NPC populations into one seeded world without
     * manual NpcAgent registration. The global NPC table mixes a bestiary
     * (statblocks the party fights) with story NPCs (hand-created, often derived
     * from character backstories). An NPC auto-promotes into a sim agent when it
     * carries a story signal for THIS game:
     * <ul>
     *   <li>an NPC_BACKGROUND journal entry (backstory-derived NPCs), or</li>
     *   <li>a non-blank worldStatus plus journal presence in this game
     *       (NPCs the party fought or the GM/sim already statused), or</li>
     *   <li>a companion/character-sheet flag plus journal presence in this game
     *       (hand-built companions and PC-like NPCs). The journal-presence guard
     *       matters: NPCPopulator imports flagged statblocks from CSV datasets,
     *       so the flags alone can't distinguish "my companion" from "someone
     *       else's dataset".</li>
     * </ul>
     * Bestiary rows with neither signal never enter the political sim. Promoted
     * agents reuse the "agent.npc.&lt;npcId&gt;" id scheme so status propagation and
     * narration grounding treat them exactly like registered NpcAgents, and their
     * party predisposition feeds the later seedRelationships pass, which turns it
     * into a week-0 party relationship. Runs before generatedFill, so story NPCs
     * occupy seats generic filler agents would otherwise take.
     */
    private void blendStoryNpcs(WorldSimState state, Long gameId, SimRng rng) {
        Map<Long, JournalEntry> backgrounds = new LinkedHashMap<>();
        for (JournalEntry entry : sortById(
                journalEntryRepository.findByGameIdAndEntryType(gameId, JournalEntry.EntryType.NPC_BACKGROUND),
                JournalEntry::getId)) {
            if (entry.getNpcId() != null) {
                backgrounds.putIfAbsent(entry.getNpcId(), entry);
            }
        }
        TreeSet<Long> journaledNpcIds = new TreeSet<>();
        for (JournalEntry entry : journalEntryRepository.findByGameIdAndNpcIdIsNotNull(gameId)) {
            journaledNpcIds.add(entry.getNpcId());
        }

        LinkedHashSet<Long> candidates = new LinkedHashSet<>(backgrounds.keySet());
        candidates.addAll(journaledNpcIds);

        int promoted = 0;
        for (Long npcId : candidates) {
            if (promoted >= MAX_STORY_NPC_PROMOTIONS) {
                log.info("Story-NPC blend hit the promotion cap ({}) for game {}; "
                        + "remaining candidates stay campaign-only", MAX_STORY_NPC_PROMOTIONS, gameId);
                break;
            }
            NPC npc = npcRepository.findById(npcId).orElse(null);
            boolean hasBackground = backgrounds.containsKey(npcId);
            if (npc == null) {
                continue;
            }
            SimAgent agent = storyNpcProjector.promote(state, new StoryNpcInput(
                    npcId,
                    npc.getName(),
                    npc.getWorldStatus(),
                    hasBackground,
                    npc.isCharacterFlag(),
                    npc.isCompanionFlag(),
                    npc.isUniqueMonster(),
                    npc.isMythic(),
                    npc.getEffectiveCR(),
                    String.join(" ",
                            safeText(npc.getSkillDescriptions()),
                            safeText(npc.getSpellLikeAbilities()),
                            safeText(npc.getSpellsKnown()),
                            safeText(npc.getSpellsPrepared()),
                            safeText(npc.getSpellDomains()),
                            safeText(npc.getType()),
                            safeText(npc.getMonsterClass()),
                            safeText(npc.getDescription()))), rng);
            if (agent != null) {
                promoted++;
            }
        }
        if (promoted > 0) {
            log.info("Story-NPC blend promoted {} campaign NPCs into the sim for game {}",
                    promoted, gameId);
        }
    }

    // ------------------------------------------------------------------
    // Campaign world overlay: hex locations, POIs, named locations
    // ------------------------------------------------------------------

    /**
     * Extends the sim world with the campaign's pre-existing places: per-hex location
     * metadata (terrain/climate/danger/exploration), game POIs (dungeons, ruins,
     * habitations), and named Location entities with a worldStatus. All read-only inputs —
     * the sim never mutates these campaign rows.
     */
    private void overlayCampaignWorld(WorldSimState state, Long gameId, SimRng rng) {
        List<HexLocation> hexLocations = new ArrayList<>();
        for (Act act : sortById(actRepository.findAllByGameId(gameId), Act::getId)) {
            hexLocations.addAll(hexLocationRepository.findByAct_Id(act.getId()));
        }
        for (HexLocation hex : sortById(hexLocations, HexLocation::getId)) {
            campaignWorldProjector.projectHex(state, new HexLocationInput(
                    hex.getX() + "," + hex.getY(),
                    hex.getClimate(),
                    hex.getTerrainType(),
                    hex.getDangerLevel(),
                    hex.getPoiType(),
                    hex.getName()));
        }

        for (PointOfInterest poi : sortById(pointOfInterestRepository.findAllByGameId(gameId),
                PointOfInterest::getId)) {
            upsertCampaignPoi(state, poi, rng);
        }

        for (Location location : sortById(locationRepository.findAll(), Location::getId)) {
            campaignWorldProjector.projectNamedLocation(state, new NamedLocationInput(
                    location.getName(), location.getWorldStatus(), location.getSecurity()));
        }
    }


    /** Party members from the game's actual characters: names, level, and skill scaling. */
    private void seedPartyMembers(WorldSimState state, Long gameId) {
        List<PartyMemberInput> members = sortById(
                characterRepository.findAllByGameId(gameId), RPGCharacter::getId).stream()
                .map(character -> new PartyMemberInput(
                        character.getId(),
                        character.getName(),
                        character.getCharacterClasses() == null ? 0
                                : character.getCharacterClasses().stream()
                                .mapToInt(cc -> cc.getLevel()).sum()))
                .toList();
        partyProjector.project(state, members);
    }


    private LoreConstraintManifest loadLoreConstraintManifest(Long gameId) {
        if (loreReconciliationService == null) {
            return LoreConstraintManifest.empty();
        }
        return loreReconciliationService.loadManifest(gameId);
    }

    private void seedLoreRequiredEntities(WorldSimState state, LoreConstraintManifest manifest, SimRng rng) {
        loreSeedProjectionPolicy.seedRequiredEntities(state, manifest, rng,
                (agent, agentRng) -> seedPolicy.initializeAgentVectors(agent, agentRng));
    }

    private void applyLoreRequiredRelations(WorldSimState state, LoreConstraintManifest manifest) {
        loreSeedProjectionPolicy.applyRequiredRelations(state, manifest);
    }

    private void recordLoreConstraintValidation(WorldSimState state, LoreConstraintManifest manifest) {
        loreSeedProjectionPolicy.recordValidation(state, manifest);
    }






    private void addImportanceTag(SimAgent agent, String tag) {
        if (tag != null && !tag.isBlank() && !agent.getImportanceTags().contains(tag)) {
            agent.getImportanceTags().add(tag);
        }
    }

    private String safeText(String value) {
        return value == null ? "" : value;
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

    private double harvestForClimate(String climate, SimRng rng, String entityId) {
        double base = climate == null ? 0.6 : switch (climate.toLowerCase(Locale.ROOT)) {
            case "arctic", "cold", "tundra" -> 0.4;
            case "arid", "desert" -> 0.35;
            case "tropical" -> 0.65;
            default -> 0.62;
        };
        return clamp01(base + (rng.rollFloat(MODULE, entityId, "harvest") - 0.5) * 0.1);
    }

    private <T> List<T> sortById(List<T> items, java.util.function.Function<T, ? extends Comparable> idOf) {
        return items.stream()
                .sorted(Comparator.comparing(item -> (Comparable<Object>) idOf.apply(item)))
                .toList();
    }

    static String slug(String input) {
        if (input == null) {
            return "unnamed";
        }
        String slug = input.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        return slug.isEmpty() ? "unnamed" : slug;
    }
}
