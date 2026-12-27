package ai.elthoria.controllers;

import ai.elthoria.application.port.GameLifecyclePort;
import ai.elthoria.application.port.WorldSimulationCatalogPort;
import ai.elthoria.application.port.WorldSimulationLifecyclePort;
import ai.elthoria.contracts.game.GameDraft;
import ai.elthoria.contracts.game.GameSummary;
import ai.elthoria.contracts.simulation.WorldSimulationCreateCommand;
import ai.elthoria.contracts.simulation.WorldSimulationSummary;
import ai.elthoria.models.Act;
import ai.elthoria.models.Alignment;
import ai.elthoria.models.CharacterClass;
import ai.elthoria.models.CombatSession;
import ai.elthoria.models.FactionOrganization;
import ai.elthoria.models.Game;
import ai.elthoria.models.HexCampaignMapEntity;
import ai.elthoria.models.JournalEntry;
import ai.elthoria.models.PlotElement;
import ai.elthoria.models.PointOfInterest;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.Region;
import ai.elthoria.models.SavedGrid;
import ai.elthoria.models.StatBlock;
import ai.elthoria.repositories.ActRepository;
import ai.elthoria.repositories.BuffRepository;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.CombatSessionRepository;
import ai.elthoria.repositories.FactionOrganizationRepository;
import ai.elthoria.repositories.FeatRepository;
import ai.elthoria.repositories.GameRepository;
import ai.elthoria.repositories.HexCampaignMapRepository;
import ai.elthoria.repositories.ItemRepository;
import ai.elthoria.repositories.JournalEntryRepository;
import ai.elthoria.repositories.NoteRepository;
import ai.elthoria.repositories.PlotElementRepository;
import ai.elthoria.repositories.PointOfInterestRepository;
import ai.elthoria.repositories.RPGClassRepository;
import ai.elthoria.repositories.RaceRepository;
import ai.elthoria.repositories.RegionRepository;
import ai.elthoria.repositories.SavedGridRepository;
import ai.elthoria.repositories.SpellRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Self-discovering workspace catalog and quick-create endpoints for the Elthoria Pathfinder 1e
 * tabletop environment and play panels.
 *
 * <p>Surfaces the full campaign environment (party &amp; NPCs, story acts, plot hooks, journal,
 * factions, regions, points of interest, active combat sessions, Pathfinder 1e compendium counts,
 * living world simulations, hex region maps, and tactical battlemaps) so the web harness feels
 * like a complete browsable tabletop environment.</p>
 */
@RestController
@RequestMapping("/api/play-workspace")
public class PlayWorkspaceController {

    public static final String PATHFINDER_1E = "Pathfinder 1e";

    private static final int MIN_TACTICAL_SIZE = 4;
    private static final int MAX_TACTICAL_SIZE = 40;
    private static final int MIN_HEX_SIZE = 3;
    private static final int MAX_HEX_SIZE = 40;
    private static final int MAX_NAME_LENGTH = 160;
    private static final int MAX_DESC_LENGTH = 1000;

    private static final Map<String, String> TERRAIN_NAME_TO_CODE = Map.ofEntries(
            Map.entry("plains", "P"),
            Map.entry("forest", "F"),
            Map.entry("mountain", "M"),
            Map.entry("hills", "H"),
            Map.entry("desert", "D"),
            Map.entry("swamp", "S"),
            Map.entry("water", "W"),
            Map.entry("river", "R"),
            Map.entry("tundra", "T"),
            Map.entry("jungle", "J"),
            Map.entry("city", "C"),
            Map.entry("village", "V"),
            Map.entry("ruins", "r"),
            Map.entry("dungeon", "d"),
            Map.entry("special", "X"),
            Map.entry("road", ".")
    );

    private final GameLifecyclePort gameLifecyclePort;
    private final GameRepository gameRepository;
    private final WorldSimulationCatalogPort worldSimulationCatalogPort;
    private final WorldSimulationLifecyclePort worldSimulationLifecyclePort;
    private final SavedGridRepository savedGridRepository;
    private final HexCampaignMapRepository hexCampaignMapRepository;
    private final ObjectMapper objectMapper;

    // Campaign environment repositories (injected by Spring; optional for lightweight unit tests)
    @Autowired(required = false) private CharacterRepository characterRepository;
    @Autowired(required = false) private ActRepository actRepository;
    @Autowired(required = false) private PlotElementRepository plotElementRepository;
    @Autowired(required = false) private JournalEntryRepository journalEntryRepository;
    @Autowired(required = false) private FactionOrganizationRepository factionRepository;
    @Autowired(required = false) private RegionRepository regionRepository;
    @Autowired(required = false) private PointOfInterestRepository poiRepository;
    @Autowired(required = false) private CombatSessionRepository combatSessionRepository;
    @Autowired(required = false) private RaceRepository raceRepository;
    @Autowired(required = false) private RPGClassRepository rpgClassRepository;
    @Autowired(required = false) private SpellRepository spellRepository;
    @Autowired(required = false) private FeatRepository featRepository;
    @Autowired(required = false) private ItemRepository itemRepository;
    @Autowired(required = false) private BuffRepository buffRepository;
    @Autowired(required = false) private NoteRepository noteRepository;

    @Autowired
    public PlayWorkspaceController(
            GameLifecyclePort gameLifecyclePort,
            GameRepository gameRepository,
            WorldSimulationCatalogPort worldSimulationCatalogPort,
            WorldSimulationLifecyclePort worldSimulationLifecyclePort,
            SavedGridRepository savedGridRepository,
            HexCampaignMapRepository hexCampaignMapRepository,
            ObjectMapper objectMapper
    ) {
        this.gameLifecyclePort = gameLifecyclePort;
        this.gameRepository = gameRepository;
        this.worldSimulationCatalogPort = worldSimulationCatalogPort;
        this.worldSimulationLifecyclePort = worldSimulationLifecyclePort;
        this.savedGridRepository = savedGridRepository;
        this.hexCampaignMapRepository = hexCampaignMapRepository;
        this.objectMapper = objectMapper;
    }

    /** Package-private wiring helper for unit tests. */
    void setEnvironmentRepositories(
            CharacterRepository characterRepository,
            ActRepository actRepository,
            PlotElementRepository plotElementRepository,
            JournalEntryRepository journalEntryRepository,
            FactionOrganizationRepository factionRepository,
            RegionRepository regionRepository,
            PointOfInterestRepository poiRepository,
            CombatSessionRepository combatSessionRepository,
            RaceRepository raceRepository,
            RPGClassRepository rpgClassRepository,
            SpellRepository spellRepository,
            FeatRepository featRepository,
            ItemRepository itemRepository,
            BuffRepository buffRepository,
            NoteRepository noteRepository
    ) {
        this.characterRepository = characterRepository;
        this.actRepository = actRepository;
        this.plotElementRepository = plotElementRepository;
        this.journalEntryRepository = journalEntryRepository;
        this.factionRepository = factionRepository;
        this.regionRepository = regionRepository;
        this.poiRepository = poiRepository;
        this.combatSessionRepository = combatSessionRepository;
        this.raceRepository = raceRepository;
        this.rpgClassRepository = rpgClassRepository;
        this.spellRepository = spellRepository;
        this.featRepository = featRepository;
        this.itemRepository = itemRepository;
        this.buffRepository = buffRepository;
        this.noteRepository = noteRepository;
    }

    @GetMapping("/catalog")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> catalog(
            @RequestParam(value = "campaignId", required = false) Long requestedCampaignId
    ) {
        List<GameSummary> games = gameLifecyclePort.list("lastPlayed");
        List<Map<String, Object>> campaignItems = new ArrayList<>(games.size());
        Long selectedCampaignId = null;

        for (GameSummary game : games) {
            if (game == null || game.id() == null) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", game.id());
            item.put("name", safeText(game.name(), "Campaign #" + game.id()));
            item.put("gameSystem", PATHFINDER_1E);
            item.put("description", game.description() == null ? "" : game.description());
            item.put("characterCount", game.characterCount());
            item.put("actCount", game.actCount());
            campaignItems.add(item);

            if (requestedCampaignId != null && requestedCampaignId.equals(game.id())) {
                selectedCampaignId = game.id();
            }
        }
        if (selectedCampaignId == null && !campaignItems.isEmpty()) {
            selectedCampaignId = (Long) campaignItems.get(0).get("id");
        }

        List<Map<String, Object>> simulationItems = new ArrayList<>();
        List<Map<String, Object>> boardItems = new ArrayList<>();
        List<Map<String, Object>> hexMapItems = new ArrayList<>();
        Map<String, Object> environment = emptyEnvironment();

        if (selectedCampaignId != null) {
            List<WorldSimulationSummary> sims = worldSimulationCatalogPort.listForGame(selectedCampaignId);
            if (sims != null) {
                for (WorldSimulationSummary sim : sims) {
                    if (sim == null || sim.id() == null) {
                        continue;
                    }
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", sim.id());
                    item.put("name", safeText(sim.name(), "Simulation #" + sim.id()));
                    item.put("currentWeek", sim.currentWeek());
                    item.put("season", safeText(sim.season(), "Spring"));
                    item.put("status", safeText(sim.status(), "ACTIVE"));
                    item.put("primary", sim.primary());
                    if (sim.mapEntityId() != null) {
                        item.put("mapEntityId", sim.mapEntityId());
                    }
                    if (sim.metrics() != null) {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("activeAgents", sim.metrics().activeAgents());
                        m.put("activeRumors", sim.metrics().activeRumors());
                        m.put("activeSecrets", sim.metrics().activeSecrets());
                        m.put("activeSituations", sim.metrics().activeSituations());
                        m.put("activeIncidents", sim.metrics().activeIncidents());
                        item.put("metrics", m);
                    }
                    simulationItems.add(item);
                }
            }

            List<SavedGrid> grids = savedGridRepository.findAllByGameId(selectedCampaignId);
            if (grids != null) {
                for (SavedGrid grid : grids) {
                    if (grid == null || grid.getId() == null || !grid.isTacticalManaged()) {
                        continue;
                    }
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", grid.getId());
                    item.put("name", safeText(grid.getName(), "Tactical Board #" + grid.getId()));
                    item.put("width", grid.getWidth());
                    item.put("height", grid.getHeight());
                    item.put("gridType", safeText(grid.getGridType(), "square"));
                    item.put("description", grid.getDescription() == null ? "" : grid.getDescription());
                    item.put("preset", extractPresetLabel(grid.getAlgorithm()));
                    List<String> entityNames = extractBoardEntityNames(grid.getGridData());
                    item.put("entityCount", entityNames.size());
                    item.put("entityNames", entityNames);
                    boardItems.add(item);
                }
            }

            List<HexCampaignMapEntity> maps = hexCampaignMapRepository.findAllByGameId(selectedCampaignId);
            if (maps != null) {
                for (HexCampaignMapEntity map : maps) {
                    if (map == null || map.getId() == null) {
                        continue;
                    }
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", map.getId());
                    item.put("title", safeText(map.getTitle(), "Hex Map #" + map.getId()));
                    int mw = map.getWidth() == null ? 0 : map.getWidth();
                    int mh = map.getHeight() == null ? 0 : map.getHeight();
                    item.put("width", mw);
                    item.put("height", mh);
                    item.put("hexCount", mw * mh);
                    Map<String, Object> summary = summarizeHexMapData(map.getMapData());
                    item.put("terrainBreakdown", summary.get("terrainBreakdown"));
                    item.put("locationNames", summary.get("locationNames"));
                    hexMapItems.add(item);
                }
            }

            environment = loadCampaignEnvironment(selectedCampaignId);
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("rulesSystem", PATHFINDER_1E);
        body.put("selectedCampaignId", selectedCampaignId);
        body.put("campaigns", campaignItems);
        body.put("simulations", simulationItems);
        body.put("tacticalBoards", boardItems);
        body.put("hexMaps", hexMapItems);
        body.put("environment", environment);
        return ResponseEntity.ok(body);
    }

    @PostMapping("/campaigns")
    public ResponseEntity<Map<String, Object>> createCampaign(@RequestBody(required = false) Map<String, Object> payload) {
        Map<String, Object> input = payload == null ? Map.of() : payload;
        String name = trimBounded(asString(input.get("name")), MAX_NAME_LENGTH);
        if (name.isEmpty()) {
            return badRequest("Campaign name is required.");
        }
        String description = trimBounded(asString(input.get("description")), MAX_DESC_LENGTH);

        GameSummary created = gameLifecyclePort.create(new GameDraft(name, description, null, PATHFINDER_1E, null));
        gameLifecyclePort.select(created.id());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", created.id());
        body.put("name", created.name());
        body.put("description", created.description() == null ? "" : created.description());
        body.put("gameSystem", PATHFINDER_1E);
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @PostMapping("/characters")
    @Transactional
    public ResponseEntity<Map<String, Object>> createCharacter(@RequestBody(required = false) Map<String, Object> payload) {
        if (characterRepository == null) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("code", "characters_unavailable", "message", "Character repository is unavailable."));
        }
        Map<String, Object> input = payload == null ? Map.of() : payload;
        Long campaignId = asPositiveLong(input.get("campaignId"));
        if (campaignId == null) {
            return badRequest("Select a campaign before creating a character.");
        }
        Optional<Game> gameOpt = gameRepository.findById(campaignId);
        if (gameOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("code", "campaign_not_found", "message", "Campaign not found."));
        }
        String name = trimBounded(asString(input.get("name")), MAX_NAME_LENGTH);
        if (name.isEmpty()) {
            return badRequest("Character name is required.");
        }
        String description = trimBounded(asString(input.get("description")), MAX_DESC_LENGTH);
        int maxHp = clampInt(asInt(input.get("hitPoints"), 12), 1, 999);
        int ac = clampInt(asInt(input.get("armorClass"), 12), 1, 99);
        Alignment alignment = parseAlignment(asString(input.get("alignment")));

        StatBlock statBlock = StatBlock.builder()
                .hitPoints(maxHp)
                .maximumHitPoints(maxHp)
                .armorClass(ac)
                .baseSpeed(30)
                .speed(30)
                .size("Medium")
                .alignment(alignment.name())
                .build();

        RPGCharacter character = RPGCharacter.builder()
                .game(gameOpt.get())
                .name(name)
                .description(description.isEmpty() ? null : description)
                .alignment(alignment)
                .statBlock(statBlock)
                .build();

        RPGCharacter saved = characterRepository.save(character);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", saved.getId());
        body.put("campaignId", campaignId);
        body.put("name", saved.getName());
        body.put("alignment", alignment.name());
        body.put("hp", maxHp);
        body.put("maxHp", maxHp);
        body.put("ac", ac);
        body.put("description", saved.getDescription() == null ? "" : saved.getDescription());
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @PostMapping("/simulations")
    public ResponseEntity<Map<String, Object>> createSimulation(@RequestBody(required = false) Map<String, Object> payload) {
        Map<String, Object> input = payload == null ? Map.of() : payload;
        Long campaignId = asPositiveLong(input.get("campaignId"));
        if (campaignId == null) {
            return badRequest("Select a campaign before creating a world simulation.");
        }
        String name = trimBounded(asString(input.get("name")), MAX_NAME_LENGTH);
        if (name.isEmpty()) {
            return badRequest("World simulation name is required.");
        }
        String seed = trimBounded(asString(input.get("seed")), 120);
        if (seed.isEmpty()) {
            seed = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-") + "-" + (System.currentTimeMillis() % 10000);
        }
        String difficultyPreset = trimBounded(asString(input.get("difficultyPreset")), 64);
        if (difficultyPreset.isEmpty()) {
            difficultyPreset = "Balanced";
        }
        String worldTheme = trimBounded(asString(input.get("worldTheme")), 120);
        boolean generateWorldMap = !Boolean.FALSE.equals(input.get("generateWorldMap"));
        int mapWidth = clampInt(asInt(input.get("mapWidth"), 12), MIN_HEX_SIZE, MAX_HEX_SIZE);
        int mapHeight = clampInt(asInt(input.get("mapHeight"), 10), MIN_HEX_SIZE, MAX_HEX_SIZE);

        try {
            WorldSimulationCreateCommand command = new WorldSimulationCreateCommand(
                    WorldSimulationCreateCommand.SCHEMA_VERSION,
                    name,
                    seed,
                    difficultyPreset,
                    60,
                    true,
                    generateWorldMap,
                    false,
                    true,
                    true,
                    worldTheme.isEmpty() ? null : worldTheme,
                    mapWidth,
                    mapHeight,
                    null
            );
            WorldSimulationSummary created = worldSimulationLifecyclePort.create(campaignId, command);
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("id", created.id());
            body.put("campaignId", created.gameId() != null ? created.gameId() : campaignId);
            body.put("name", safeText(created.name(), name));
            body.put("currentWeek", created.currentWeek());
            body.put("season", safeText(created.season(), "Spring"));
            body.put("status", safeText(created.status(), "ACTIVE"));
            if (created.mapEntityId() != null) {
                body.put("mapEntityId", created.mapEntityId());
            }
            return ResponseEntity.status(HttpStatus.CREATED).body(body);
        } catch (IllegalArgumentException e) {
            return badRequest(e.getMessage());
        }
    }

    @PostMapping("/tactical-boards")
    public ResponseEntity<Map<String, Object>> createTacticalBoard(@RequestBody(required = false) Map<String, Object> payload) {
        Map<String, Object> input = payload == null ? Map.of() : payload;
        Long campaignId = asPositiveLong(input.get("campaignId"));
        if (campaignId == null) {
            return badRequest("Select a campaign before creating a tactical board.");
        }
        Optional<Game> gameOpt = gameRepository.findById(campaignId);
        if (gameOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("code", "campaign_not_found", "message", "Campaign not found."));
        }
        Game game = gameOpt.get();

        String name = trimBounded(asString(input.get("name")), MAX_NAME_LENGTH);
        if (name.isEmpty()) {
            return badRequest("Tactical board name is required.");
        }
        String description = trimBounded(asString(input.get("description")), MAX_DESC_LENGTH);
        int width = clampInt(asInt(input.get("width"), 12), MIN_TACTICAL_SIZE, MAX_TACTICAL_SIZE);
        int height = clampInt(asInt(input.get("height"), 10), MIN_TACTICAL_SIZE, MAX_TACTICAL_SIZE);
        String preset = trimBounded(asString(input.get("preset")), 40).toLowerCase(Locale.ROOT);
        if (preset.isEmpty()) {
            preset = "dungeon_chamber";
        }

        String cells = buildTacticalCells(width, height, preset);
        int heroX = Math.min(2, width - 2);
        int heroY = Math.min(2, height - 2);
        String gridDataJson = buildCanonicalTacticalGridJson(width, height, cells, heroX, heroY);

        SavedGrid grid = SavedGrid.builder()
                .game(game)
                .gridId("tb-" + UUID.randomUUID())
                .name(name)
                .description(description.isEmpty() ? null : description)
                .campaign(game.getName())
                .gridType("square")
                .width(width)
                .height(height)
                .seed(1L)
                .algorithm("workspace:" + preset)
                .gridData(gridDataJson)
                .tacticalManaged(true)
                .build();

        SavedGrid saved = savedGridRepository.save(grid);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", saved.getId());
        body.put("campaignId", campaignId);
        body.put("name", saved.getName());
        body.put("width", saved.getWidth());
        body.put("height", saved.getHeight());
        body.put("gridType", saved.getGridType());
        body.put("description", saved.getDescription() == null ? "" : saved.getDescription());
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @PostMapping("/hex-maps")
    public ResponseEntity<Map<String, Object>> createHexMap(@RequestBody(required = false) Map<String, Object> payload) {
        Map<String, Object> input = payload == null ? Map.of() : payload;
        Long campaignId = asPositiveLong(input.get("campaignId"));
        if (campaignId == null) {
            return badRequest("Select a campaign before creating a hex map.");
        }
        Optional<Game> gameOpt = gameRepository.findById(campaignId);
        if (gameOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("code", "campaign_not_found", "message", "Campaign not found."));
        }
        Game game = gameOpt.get();

        String title = trimBounded(asString(input.get("title")), MAX_NAME_LENGTH);
        if (title.isEmpty()) {
            return badRequest("Hex map title is required.");
        }
        int width = clampInt(asInt(input.get("width"), 10), MIN_HEX_SIZE, MAX_HEX_SIZE);
        int height = clampInt(asInt(input.get("height"), 8), MIN_HEX_SIZE, MAX_HEX_SIZE);
        String preset = trimBounded(asString(input.get("preset")), 40).toLowerCase(Locale.ROOT);
        String defaultTerrain = trimBounded(asString(input.get("defaultTerrain")), 40).toLowerCase(Locale.ROOT);
        String baseCode = resolveTerrainCode(defaultTerrain);

        String mapDataJson = buildCanonicalHexMapJson(title, game.getName(), width, height, preset, baseCode);

        HexCampaignMapEntity entity = HexCampaignMapEntity.builder()
                .game(game)
                .title(title)
                .campaign(game.getName())
                .width(width)
                .height(height)
                .mapData(mapDataJson)
                .build();

        HexCampaignMapEntity saved = hexCampaignMapRepository.save(entity);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", saved.getId());
        body.put("campaignId", campaignId);
        body.put("title", saved.getTitle());
        body.put("width", saved.getWidth());
        body.put("height", saved.getHeight());
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    private Map<String, Object> emptyEnvironment() {
        Map<String, Object> env = new LinkedHashMap<>();
        env.put("characters", List.of());
        env.put("acts", List.of());
        env.put("plotElements", List.of());
        env.put("journalEntries", List.of());
        env.put("factions", List.of());
        env.put("regions", List.of());
        env.put("pointsOfInterest", List.of());
        env.put("combatSessions", List.of());
        env.put("compendium", Map.of(
                "races", 0L, "classes", 0L, "spells", 0L, "feats", 0L,
                "items", 0L, "buffs", 0L, "notes", 0L
        ));
        return env;
    }

    private Map<String, Object> loadCampaignEnvironment(Long campaignId) {
        Map<String, Object> env = new LinkedHashMap<>();

        List<Map<String, Object>> charItems = new ArrayList<>();
        if (characterRepository != null) {
            List<RPGCharacter> chars = safeList(() -> characterRepository.findAllByGameId(campaignId));
            int limit = Math.min(chars.size(), 30);
            for (int i = 0; i < limit; i++) {
                RPGCharacter c = chars.get(i);
                if (c == null) continue;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", c.getId());
                item.put("name", safeText(c.getName(), "Character #" + c.getId()));
                item.put("race", c.getRace() != null ? safeText(c.getRace().getName(), "") : "");
                List<String> classLabels = new ArrayList<>();
                int totalLevel = 0;
                if (c.getCharacterClasses() != null) {
                    for (CharacterClass cc : c.getCharacterClasses()) {
                        if (cc == null) continue;
                        totalLevel += Math.max(0, cc.getLevel());
                        String clsName = cc.getRpgClass() != null ? cc.getRpgClass().getName() : null;
                        if (clsName != null && !clsName.isBlank()) {
                            classLabels.add(clsName + " " + cc.getLevel());
                        }
                    }
                }
                item.put("classes", String.join(" / ", classLabels));
                item.put("level", totalLevel);
                StatBlock sb = c.getStatBlock();
                item.put("hp", sb != null ? sb.getHitPoints() : 0);
                item.put("maxHp", sb != null ? (sb.getMaximumHitPoints() != null ? sb.getMaximumHitPoints() : sb.getHitPoints()) : 0);
                item.put("ac", sb != null ? sb.getArmorClass() : 10);
                item.put("alignment", c.getAlignment() != null ? c.getAlignment().name() : "");
                item.put("description", trimBounded(c.getDescription(), 180));
                charItems.add(item);
            }
        }
        env.put("characters", charItems);

        List<Map<String, Object>> actItems = new ArrayList<>();
        if (actRepository != null) {
            List<Act> acts = safeList(() -> actRepository.findAllByGameIdOrderByOrderInCampaign(campaignId));
            int limit = Math.min(acts.size(), 25);
            for (int i = 0; i < limit; i++) {
                Act a = acts.get(i);
                if (a == null) continue;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", a.getId());
                item.put("name", safeText(a.getName(), "Act " + (i + 1)));
                item.put("orderInCampaign", a.getOrderInCampaign());
                item.put("description", trimBounded(a.getDescription(), 180));
                actItems.add(item);
            }
        }
        env.put("acts", actItems);

        List<Map<String, Object>> plotItems = new ArrayList<>();
        if (plotElementRepository != null) {
            List<PlotElement> plots = safeList(() -> plotElementRepository.findByGameIdOrderByCreatedAtDesc(campaignId));
            int limit = Math.min(plots.size(), 20);
            for (int i = 0; i < limit; i++) {
                PlotElement p = plots.get(i);
                if (p == null) continue;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", p.getId());
                item.put("title", safeText(p.getTitle(), "Plot Hook #" + p.getId()));
                item.put("type", p.getType() != null ? p.getType().name() : "PLOT_HOOK");
                item.put("status", safeText(p.getStatus(), "proposed"));
                item.put("description", trimBounded(p.getDescription(), 180));
                plotItems.add(item);
            }
        }
        env.put("plotElements", plotItems);

        List<Map<String, Object>> journalItems = new ArrayList<>();
        if (journalEntryRepository != null) {
            List<JournalEntry> entries = safeList(() -> journalEntryRepository.findByGameIdOrderByCreatedAtDesc(campaignId));
            int limit = Math.min(entries.size(), 15);
            for (int i = 0; i < limit; i++) {
                JournalEntry j = entries.get(i);
                if (j == null) continue;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", j.getId());
                item.put("title", safeText(j.getTitle(), "Journal Entry #" + j.getId()));
                item.put("entryType", j.getEntryType() != null ? j.getEntryType().name() : "GENERAL");
                item.put("excerpt", trimBounded(j.getContent(), 160));
                journalItems.add(item);
            }
        }
        env.put("journalEntries", journalItems);

        List<Map<String, Object>> factionItems = new ArrayList<>();
        if (factionRepository != null) {
            List<FactionOrganization> factions = safeList(() -> factionRepository.findAllByGameId(campaignId));
            int limit = Math.min(factions.size(), 25);
            for (int i = 0; i < limit; i++) {
                FactionOrganization f = factions.get(i);
                if (f == null) continue;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", f.getId());
                item.put("name", safeText(f.getName(), "Faction #" + f.getId()));
                item.put("alignment", safeText(f.getAlignment(), ""));
                item.put("influence", f.getInfluence());
                item.put("status", safeText(f.getStatus(), "Active"));
                item.put("leader", safeText(f.getLeader(), ""));
                item.put("headquarters", safeText(f.getHeadquarters(), ""));
                item.put("goals", trimBounded(f.getGoals(), 160));
                factionItems.add(item);
            }
        }
        env.put("factions", factionItems);

        List<Map<String, Object>> regionItems = new ArrayList<>();
        if (regionRepository != null) {
            List<Region> regions = safeList(() -> regionRepository.findAllByGameId(campaignId));
            int limit = Math.min(regions.size(), 25);
            for (int i = 0; i < limit; i++) {
                Region r = regions.get(i);
                if (r == null) continue;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", r.getId());
                item.put("name", safeText(r.getName(), "Region #" + r.getId()));
                item.put("terrainType", safeText(r.getTerrainType(), ""));
                item.put("climate", safeText(r.getClimate(), ""));
                item.put("dangerLevel", r.getDangerLevel());
                item.put("ruler", safeText(r.getRuler(), ""));
                item.put("status", safeText(r.getStatus(), ""));
                item.put("description", trimBounded(r.getDescription(), 160));
                regionItems.add(item);
            }
        }
        env.put("regions", regionItems);

        List<Map<String, Object>> poiItems = new ArrayList<>();
        if (poiRepository != null) {
            List<PointOfInterest> pois = safeList(() -> poiRepository.findAllByGameId(campaignId));
            int limit = Math.min(pois.size(), 30);
            for (int i = 0; i < limit; i++) {
                PointOfInterest p = pois.get(i);
                if (p == null) continue;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", p.getId());
                item.put("name", safeText(p.getName(), "Landmark #" + p.getId()));
                item.put("poiType", safeText(p.getPoiType(), ""));
                item.put("coordinate", safeText(p.getCoordinate(), ""));
                item.put("dangerRating", p.getDangerRating());
                item.put("status", safeText(p.getStatus(), ""));
                item.put("description", trimBounded(p.getDescription(), 160));
                poiItems.add(item);
            }
        }
        env.put("pointsOfInterest", poiItems);

        List<Map<String, Object>> combatItems = new ArrayList<>();
        if (combatSessionRepository != null) {
            List<CombatSession> sessions = safeList(() -> combatSessionRepository.findByGameIdOrderByUpdatedAtDesc(campaignId));
            int limit = Math.min(sessions.size(), 15);
            for (int i = 0; i < limit; i++) {
                CombatSession cs = sessions.get(i);
                if (cs == null) continue;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", cs.getId());
                item.put("name", safeText(cs.getName(), "Combat #" + cs.getId()));
                item.put("active", Boolean.TRUE.equals(cs.getIsActive()));
                item.put("currentRound", cs.getCurrentRound() == null ? 1 : cs.getCurrentRound());
                item.put("currentTurn", cs.getCurrentTurn() == null ? 0 : cs.getCurrentTurn());
                item.put("description", trimBounded(cs.getDescription(), 160));
                combatItems.add(item);
            }
        }
        env.put("combatSessions", combatItems);

        Map<String, Object> compendium = new LinkedHashMap<>();
        compendium.put("races", safeCount(() -> raceRepository != null ? raceRepository.countByGameId(campaignId) : 0L));
        compendium.put("classes", safeCount(() -> rpgClassRepository != null ? rpgClassRepository.countByGameId(campaignId) : 0L));
        compendium.put("spells", safeCount(() -> spellRepository != null ? spellRepository.countByGameId(campaignId) : 0L));
        compendium.put("feats", safeCount(() -> featRepository != null ? featRepository.countByGameId(campaignId) : 0L));
        compendium.put("items", safeCount(() -> itemRepository != null ? itemRepository.countByGameId(campaignId) : 0L));
        compendium.put("buffs", safeCount(() -> buffRepository != null ? buffRepository.countByGameId(campaignId) : 0L));
        compendium.put("notes", safeCount(() -> noteRepository != null ? noteRepository.countByGameId(campaignId) : 0L));
        env.put("compendium", compendium);

        return env;
    }

    private static <T> List<T> safeList(java.util.function.Supplier<List<T>> supplier) {
        try {
            List<T> result = supplier.get();
            return result == null ? List.of() : result;
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private static long safeCount(java.util.function.LongSupplier supplier) {
        try {
            return supplier.getAsLong();
        } catch (Exception ignored) {
            return 0L;
        }
    }

    private static Alignment parseAlignment(String raw) {
        if (raw == null || raw.isBlank()) {
            return Alignment.TRUE_NEUTRAL;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        try {
            return Alignment.valueOf(normalized);
        } catch (IllegalArgumentException ignored) {
            return Alignment.TRUE_NEUTRAL;
        }
    }

    private String buildTacticalCells(int width, int height, String preset) {
        char[][] grid = new char[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                boolean border = x == 0 || y == 0 || x == width - 1 || y == height - 1;
                grid[y][x] = border ? '#' : '.';
            }
        }
        switch (preset) {
            case "open_field" -> {
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        grid[y][x] = '.';
                    }
                }
            }
            case "pillared_hall" -> {
                for (int y = 2; y < height - 2; y += 3) {
                    for (int x = 3; x < width - 2; x += 3) {
                        grid[y][x] = '#';
                    }
                }
                if (width > 4) {
                    grid[0][width / 2] = '+';
                    grid[height - 1][width / 2] = '+';
                }
            }
            case "tavern" -> {
                int barY = Math.max(2, height / 3);
                for (int x = 2; x < width - 3; x++) {
                    if (x != width / 2) {
                        grid[barY][x] = '#';
                    }
                }
                grid[height - 1][width / 2] = '+';
            }
            default -> {
                grid[0][width / 2] = '+';
                grid[height - 1][width / 2] = '+';
            }
        }
        int heroX = Math.min(2, width - 2);
        int heroY = Math.min(2, height - 2);
        grid[heroY][heroX] = '.';

        StringBuilder sb = new StringBuilder(height * (width + 1));
        for (int y = 0; y < height; y++) {
            if (y > 0) {
                sb.append('\n');
            }
            sb.append(grid[y]);
        }
        return sb.toString();
    }

    private String buildCanonicalTacticalGridJson(int width, int height, String cells, int heroX, int heroY) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("width", width);
            root.put("height", height);
            root.put("gridType", "square");
            ObjectNode gridConfig = objectMapper.createObjectNode();
            gridConfig.put("gridType", "square");
            root.set("gridConfig", gridConfig);
            root.put("cells", cells);
            root.put("baseCells", cells);

            ObjectNode entities = objectMapper.createObjectNode();
            ObjectNode party = objectMapper.createObjectNode();
            party.put("id", "party-1");
            party.put("name", "Party");
            ObjectNode pos = objectMapper.createObjectNode();
            pos.put("x", heroX);
            pos.put("y", heroY);
            party.set("position", pos);
            entities.set(heroX + "," + heroY, party);
            root.set("entities", entities);

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize canonical tactical board JSON", e);
        }
    }

    private String buildCanonicalHexMapJson(
            String title,
            String campaignName,
            int width,
            int height,
            String preset,
            String baseCode
    ) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            ObjectNode header = objectMapper.createObjectNode();
            header.put("title", title);
            header.put("campaign", campaignName == null ? "" : campaignName);
            root.set("header", header);

            ObjectNode definition = objectMapper.createObjectNode();
            definition.put("width", width);
            definition.put("height", height);
            definition.put("coordinateSystem", "odd-q");
            root.set("mapDefinition", definition);

            boolean frontier = "frontier".equals(preset);
            int cx = width / 2;
            int cy = height / 2;
            ArrayNode hexGrid = objectMapper.createArrayNode();
            for (int y = 0; y < height; y++) {
                ArrayNode row = objectMapper.createArrayNode();
                for (int x = 0; x < width; x++) {
                    String code = baseCode;
                    if (frontier) {
                        if (x == cx && y == cy) {
                            code = "V";
                        } else if (y == 0 || (y == 1 && (x + y) % 3 == 0)) {
                            code = "M";
                        } else if (x == width - 1) {
                            code = "W";
                        } else if (x == cx - 1 && y > 0 && y < height - 1) {
                            code = "R";
                        } else if ((x + y * 2) % 3 == 0) {
                            code = "F";
                        } else if ((x + y) % 4 == 0) {
                            code = "H";
                        } else {
                            code = "P";
                        }
                    }
                    row.add(code);
                }
                hexGrid.add(row);
            }
            root.set("hexGrid", hexGrid);

            ArrayNode locations = objectMapper.createArrayNode();
            ObjectNode startLoc = objectMapper.createObjectNode();
            startLoc.put("coordinate", cx + "," + cy);
            startLoc.put("name", title + " Haven");
            startLoc.put("playerVisible", true);
            locations.add(startLoc);
            root.set("locations", locations);

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize canonical hex map JSON", e);
        }
    }

    private static String resolveTerrainCode(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "P";
        }
        String mapped = TERRAIN_NAME_TO_CODE.get(raw);
        if (mapped != null) {
            return mapped;
        }
        if (TERRAIN_NAME_TO_CODE.containsValue(raw)) {
            return raw;
        }
        return "P";
    }

    private static String resolveTerrainName(String codeOrName) {
        if (codeOrName == null || codeOrName.isBlank()) {
            return "plains";
        }
        String lower = codeOrName.toLowerCase(Locale.ROOT);
        if (TERRAIN_NAME_TO_CODE.containsKey(lower)) {
            return lower;
        }
        for (Map.Entry<String, String> entry : TERRAIN_NAME_TO_CODE.entrySet()) {
            if (entry.getValue().equals(codeOrName)) {
                return entry.getKey();
            }
        }
        return "plains";
    }

    private static String extractPresetLabel(String algorithm) {
        if (algorithm == null || algorithm.isBlank()) {
            return "custom";
        }
        return algorithm.startsWith("workspace:") ? algorithm.substring("workspace:".length()) : algorithm;
    }

    private List<String> extractBoardEntityNames(String gridData) {
        List<String> names = new ArrayList<>();
        if (gridData == null || gridData.isBlank()) {
            return names;
        }
        try {
            var root = objectMapper.readTree(gridData);
            var entities = root.get("entities");
            if (entities != null && entities.isObject()) {
                entities.fields().forEachRemaining(entry -> {
                    var node = entry.getValue();
                    if (node != null && node.isObject()) {
                        String label = node.path("name").asText("").trim();
                        if (label.isEmpty()) {
                            label = node.path("id").asText("").trim();
                        }
                        if (!label.isEmpty() && names.size() < 12) {
                            names.add(label);
                        }
                    }
                });
            }
        } catch (Exception ignored) {
            // Best-effort summary
        }
        return names;
    }

    private Map<String, Object> summarizeHexMapData(String mapData) {
        List<Map<String, Object>> breakdown = new ArrayList<>();
        List<String> locations = new ArrayList<>();
        if (mapData != null && !mapData.isBlank()) {
            try {
                var root = objectMapper.readTree(mapData);
                Map<String, Integer> counts = new LinkedHashMap<>();
                var grid = root.get("hexGrid");
                if (grid != null && grid.isArray()) {
                    for (var row : grid) {
                        if (row != null && row.isArray()) {
                            for (var cell : row) {
                                if (cell != null && cell.isTextual()) {
                                    String name = resolveTerrainName(cell.asText());
                                    counts.merge(name, 1, Integer::sum);
                                }
                            }
                        }
                    }
                }
                counts.entrySet().stream()
                        .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                        .limit(5)
                        .forEach(entry -> breakdown.add(Map.of("terrain", entry.getKey(), "count", entry.getValue())));

                var locs = root.get("locations");
                if (locs != null && locs.isArray()) {
                    for (var loc : locs) {
                        if (loc != null && loc.isObject() && loc.path("playerVisible").asBoolean(false)) {
                            String name = loc.path("name").asText("").trim();
                            if (!name.isEmpty() && locations.size() < 8) {
                                locations.add(name);
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
                // Best-effort summary
            }
        }
        return Map.of("terrainBreakdown", breakdown, "locationNames", locations);
    }

    private static ResponseEntity<Map<String, Object>> badRequest(String message) {
        return ResponseEntity.badRequest().body(Map.of("code", "invalid_request", "message", message));
    }

    private static String asString(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static String trimBounded(String value, int maxLen) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.length() > maxLen ? trimmed.substring(0, maxLen) : trimmed;
    }

    private static String safeText(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value;
    }

    private static Long asPositiveLong(Object value) {
        if (value instanceof Number n) {
            long v = n.longValue();
            return v > 0 ? v : null;
        }
        if (value instanceof String s && !s.isBlank()) {
            try {
                long v = Long.parseLong(s.trim());
                return v > 0 ? v : null;
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private static int asInt(Object value, int defaultValue) {
        if (value instanceof Number n) {
            return n.intValue();
        }
        if (value instanceof String s && !s.isBlank()) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException ignored) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
