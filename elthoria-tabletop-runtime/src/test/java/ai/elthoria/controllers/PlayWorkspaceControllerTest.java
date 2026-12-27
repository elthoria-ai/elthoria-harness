package ai.elthoria.controllers;

import ai.elthoria.application.port.GameLifecyclePort;
import ai.elthoria.application.port.WorldSimulationCatalogPort;
import ai.elthoria.application.port.WorldSimulationLifecyclePort;
import ai.elthoria.contracts.board.HexBoardSnapshot;
import ai.elthoria.contracts.board.TacticalBoardSnapshot;
import ai.elthoria.contracts.game.GameDraft;
import ai.elthoria.contracts.game.GameSummary;
import ai.elthoria.contracts.simulation.WorldSimulationCreateCommand;
import ai.elthoria.contracts.simulation.WorldSimulationSummary;
import ai.elthoria.models.Act;
import ai.elthoria.models.Alignment;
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
import ai.elthoria.services.board.HexBoardService;
import ai.elthoria.services.board.TacticalBoardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlayWorkspaceControllerTest {

    private GameLifecyclePort gameLifecyclePort;
    private GameRepository gameRepository;
    private WorldSimulationCatalogPort simCatalogPort;
    private WorldSimulationLifecyclePort simLifecyclePort;
    private SavedGridRepository savedGridRepository;
    private HexCampaignMapRepository hexCampaignMapRepository;
    private ObjectMapper objectMapper;
    private PlayWorkspaceController controller;
    private PlatformTransactionManager txManager;

    @BeforeEach
    void setUp() {
        gameLifecyclePort = mock(GameLifecyclePort.class);
        gameRepository = mock(GameRepository.class);
        simCatalogPort = mock(WorldSimulationCatalogPort.class);
        simLifecyclePort = mock(WorldSimulationLifecyclePort.class);
        savedGridRepository = mock(SavedGridRepository.class);
        hexCampaignMapRepository = mock(HexCampaignMapRepository.class);
        objectMapper = new ObjectMapper();
        txManager = new PlatformTransactionManager() {
            @Override
            public TransactionStatus getTransaction(TransactionDefinition definition) {
                return new SimpleTransactionStatus();
            }

            @Override
            public void commit(TransactionStatus status) {
            }

            @Override
            public void rollback(TransactionStatus status) {
            }
        };
        controller = new PlayWorkspaceController(
                gameLifecyclePort,
                gameRepository,
                simCatalogPort,
                simLifecyclePort,
                savedGridRepository,
                hexCampaignMapRepository,
                objectMapper
        );
    }

    @Test
    void catalogAutoSelectsFirstCampaignAndListsOwnedResources() {
        GameSummary g1 = new GameSummary(7L, "Eldermere", "Dark frontier", LocalDateTime.now(),
                LocalDateTime.now(), null, "Pathfinder 1e", null, 3, 1);
        WorldSimulationSummary sim = new WorldSimulationSummary(
                WorldSimulationSummary.SCHEMA_VERSION, 11L, 7L, "Eldermere Sim", "seed-1",
                4, "Autumn", "ACTIVE", 22L, true, null, LocalDateTime.now(), LocalDateTime.now());
        SavedGrid managedGrid = SavedGrid.builder()
                .id(31L).gridId("tb-1").name("Sunken Crypt").width(12).height(10)
                .gridType("square").tacticalManaged(true).build();
        SavedGrid unmanagedGrid = SavedGrid.builder()
                .id(32L).gridId("legacy-1").name("Legacy Draft").width(8).height(8)
                .gridType("square").tacticalManaged(false).build();
        HexCampaignMapEntity hexMap = HexCampaignMapEntity.builder()
                .id(22L).title("Westmarch").width(10).height(8).build();

        when(gameLifecyclePort.list("lastPlayed")).thenReturn(List.of(g1));
        when(simCatalogPort.listForGame(7L)).thenReturn(List.of(sim));
        when(savedGridRepository.findAllByGameId(7L)).thenReturn(List.of(managedGrid, unmanagedGrid));
        when(hexCampaignMapRepository.findAllByGameId(7L)).thenReturn(List.of(hexMap));

        ResponseEntity<Map<String, Object>> response = controller.catalog(null);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertEquals(7L, body.get("selectedCampaignId"));
        assertEquals(1, ((List<?>) body.get("campaigns")).size());
        assertEquals(1, ((List<?>) body.get("simulations")).size());
        // Unmanaged legacy grid is filtered out so dropdown selection never fails with activation_required
        assertEquals(1, ((List<?>) body.get("tacticalBoards")).size());
        assertEquals(1, ((List<?>) body.get("hexMaps")).size());
    }

    @Test
    void createCampaignSelectsAndReturnsPathfinder1eSummary() {
        GameSummary created = new GameSummary(9L, "Ironhold", "Border keeps", LocalDateTime.now(),
                LocalDateTime.now(), null, "Pathfinder 1e", null, 0, 0);
        when(gameLifecyclePort.create(any(GameDraft.class))).thenReturn(created);

        ResponseEntity<Map<String, Object>> response = controller.createCampaign(Map.of(
                "name", "Ironhold",
                "description", "Border keeps"
        ));
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(9L, response.getBody().get("id"));
        assertEquals("Pathfinder 1e", response.getBody().get("gameSystem"));
    }

    @Test
    void createSimulationDelegatesToLifecyclePort() {
        WorldSimulationSummary created = new WorldSimulationSummary(
                WorldSimulationSummary.SCHEMA_VERSION, 14L, 9L, "Northern Marches", "north-1",
                1, "Spring", "ACTIVE", 55L, true, null, LocalDateTime.now(), LocalDateTime.now());
        when(simLifecyclePort.create(eq(9L), any(WorldSimulationCreateCommand.class))).thenReturn(created);

        ResponseEntity<Map<String, Object>> response = controller.createSimulation(Map.of(
                "campaignId", 9,
                "name", "Northern Marches",
                "difficultyPreset", "Balanced",
                "generateWorldMap", true
        ));
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(14L, response.getBody().get("id"));
        assertEquals(55L, response.getBody().get("mapEntityId"));
    }

    @Test
    void createdTacticalBoardIsImmediatelyReadableByTacticalBoardService() {
        Game game = new Game();
        game.setId(7L);
        game.setName("Eldermere");
        when(gameRepository.findById(7L)).thenReturn(Optional.of(game));

        AtomicReference<SavedGrid> persisted = new AtomicReference<>();
        when(savedGridRepository.save(any(SavedGrid.class))).thenAnswer(inv -> {
            SavedGrid g = inv.getArgument(0);
            g.setId(41L);
            persisted.set(g);
            return g;
        });

        ResponseEntity<Map<String, Object>> response = controller.createTacticalBoard(Map.of(
                "campaignId", 7,
                "name", "Pillared Crypt",
                "width", 10,
                "height", 8,
                "preset", "pillared_hall"
        ));
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(41L, response.getBody().get("id"));
        assertTrue(persisted.get().isTacticalManaged());

        when(savedGridRepository.findById(41L)).thenReturn(Optional.of(persisted.get()));
        TacticalBoardService boardService = new TacticalBoardService(savedGridRepository, objectMapper, txManager);
        TacticalBoardSnapshot snapshot = boardService.get(41L, 7L);
        assertEquals(10, snapshot.width());
        assertEquals(8, snapshot.height());
        assertEquals(1, snapshot.subjects().size());
        assertEquals("party-1", snapshot.subjects().get(0).id());
    }

    @Test
    void createdHexMapIsImmediatelyReadableByHexBoardService() {
        Game game = new Game();
        game.setId(7L);
        game.setName("Eldermere");
        when(gameRepository.findById(7L)).thenReturn(Optional.of(game));

        AtomicReference<HexCampaignMapEntity> persisted = new AtomicReference<>();
        when(hexCampaignMapRepository.save(any(HexCampaignMapEntity.class))).thenAnswer(inv -> {
            HexCampaignMapEntity e = inv.getArgument(0);
            e.setId(52L);
            persisted.set(e);
            return e;
        });

        ResponseEntity<Map<String, Object>> response = controller.createHexMap(Map.of(
                "campaignId", 7,
                "title", "Westmarch Frontier",
                "width", 8,
                "height", 6,
                "preset", "frontier"
        ));
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(52L, response.getBody().get("id"));

        when(hexCampaignMapRepository.findById(52L)).thenReturn(Optional.of(persisted.get()));
        HexBoardService hexBoardService = new HexBoardService(hexCampaignMapRepository, objectMapper, txManager);
        HexBoardSnapshot snapshot = hexBoardService.get(52L, 7L);
        assertEquals("Westmarch Frontier", snapshot.title());
        assertEquals(48, snapshot.tiles().size());
    }

    @Test
    @SuppressWarnings("unchecked")
    void catalogIncludesFullPathfinder1eCampaignEnvironmentAndCreatesCharacters() {
        CharacterRepository charRepo = mock(CharacterRepository.class);
        ActRepository actRepo = mock(ActRepository.class);
        PlotElementRepository plotRepo = mock(PlotElementRepository.class);
        JournalEntryRepository journalRepo = mock(JournalEntryRepository.class);
        FactionOrganizationRepository factionRepo = mock(FactionOrganizationRepository.class);
        RegionRepository regionRepo = mock(RegionRepository.class);
        PointOfInterestRepository poiRepo = mock(PointOfInterestRepository.class);
        CombatSessionRepository combatRepo = mock(CombatSessionRepository.class);
        RaceRepository raceRepo = mock(RaceRepository.class);
        RPGClassRepository classRepo = mock(RPGClassRepository.class);
        SpellRepository spellRepo = mock(SpellRepository.class);
        FeatRepository featRepo = mock(FeatRepository.class);
        ItemRepository itemRepo = mock(ItemRepository.class);
        BuffRepository buffRepo = mock(BuffRepository.class);
        NoteRepository noteRepo = mock(NoteRepository.class);

        controller.setEnvironmentRepositories(
                charRepo, actRepo, plotRepo, journalRepo, factionRepo, regionRepo, poiRepo,
                combatRepo, raceRepo, classRepo, spellRepo, featRepo, itemRepo, buffRepo, noteRepo
        );

        GameSummary g1 = new GameSummary(7L, "Eldermere", "Borderlands", LocalDateTime.now(),
                LocalDateTime.now(), null, "Pathfinder 1e", null, 1, 1);
        when(gameLifecyclePort.list("lastPlayed")).thenReturn(List.of(g1));
        when(simCatalogPort.listForGame(7L)).thenReturn(List.of());
        when(savedGridRepository.findAllByGameId(7L)).thenReturn(List.of());
        when(hexCampaignMapRepository.findAllByGameId(7L)).thenReturn(List.of());

        RPGCharacter hero = RPGCharacter.builder()
                .id(101L).name("Valeros").alignment(Alignment.NEUTRAL_GOOD)
                .statBlock(StatBlock.builder().hitPoints(14).maximumHitPoints(14).armorClass(17).build())
                .build();
        when(charRepo.findAllByGameId(7L)).thenReturn(List.of(hero));
        when(actRepo.findAllByGameIdOrderByOrderInCampaign(7L))
                .thenReturn(List.of(Act.builder().id(1L).name("Act I: Ashfall").orderInCampaign(1).build()));
        when(plotRepo.findByGameIdOrderByCreatedAtDesc(7L))
                .thenReturn(List.of(PlotElement.builder().id(2L).title("Missing Caravan").status("active").build()));
        when(journalRepo.findByGameIdOrderByCreatedAtDesc(7L))
                .thenReturn(List.of(JournalEntry.builder().id(3L).title("Session 1").content("Arrived at keep").build()));
        when(factionRepo.findAllByGameId(7L))
                .thenReturn(List.of(FactionOrganization.builder().id(4L).name("Iron Watch").influence(70).build()));
        when(regionRepo.findAllByGameId(7L))
                .thenReturn(List.of(Region.builder().id(5L).name("Westmarch").terrainType("Hills").build()));
        when(poiRepo.findAllByGameId(7L))
                .thenReturn(List.of(PointOfInterest.builder().id(6L).name("Sunken Keep").coordinate("4,3").build()));
        when(combatRepo.findByGameIdOrderByUpdatedAtDesc(7L))
                .thenReturn(List.of(CombatSession.builder().id(7L).name("Ambush at Ford").isActive(true).currentRound(2).build()));
        when(raceRepo.countByGameId(7L)).thenReturn(7L);
        when(classRepo.countByGameId(7L)).thenReturn(11L);
        when(spellRepo.countByGameId(7L)).thenReturn(420L);
        when(featRepo.countByGameId(7L)).thenReturn(310L);
        when(itemRepo.countByGameId(7L)).thenReturn(150L);
        when(buffRepo.countByGameId(7L)).thenReturn(24L);
        when(noteRepo.countByGameId(7L)).thenReturn(8L);

        ResponseEntity<Map<String, Object>> catalogResp = controller.catalog(7L);
        assertEquals(HttpStatus.OK, catalogResp.getStatusCode());
        assertEquals("Pathfinder 1e", catalogResp.getBody().get("rulesSystem"));
        Map<String, Object> env = (Map<String, Object>) catalogResp.getBody().get("environment");
        assertNotNull(env);
        assertEquals(1, ((List<?>) env.get("characters")).size());
        assertEquals(1, ((List<?>) env.get("factions")).size());
        assertEquals(1, ((List<?>) env.get("regions")).size());
        assertEquals(1, ((List<?>) env.get("pointsOfInterest")).size());
        assertEquals(1, ((List<?>) env.get("acts")).size());
        assertEquals(1, ((List<?>) env.get("combatSessions")).size());
        Map<String, Object> compendium = (Map<String, Object>) env.get("compendium");
        assertEquals(420L, compendium.get("spells"));

        Game game = new Game();
        game.setId(7L);
        when(gameRepository.findById(7L)).thenReturn(Optional.of(game));
        when(charRepo.save(any(RPGCharacter.class))).thenAnswer(inv -> {
            RPGCharacter saved = inv.getArgument(0);
            saved.setId(102L);
            return saved;
        });

        ResponseEntity<Map<String, Object>> charResp = controller.createCharacter(Map.of(
                "campaignId", 7,
                "name", "Seoni",
                "alignment", "LAWFUL_NEUTRAL",
                "hitPoints", 9,
                "armorClass", 13
        ));
        assertEquals(HttpStatus.CREATED, charResp.getStatusCode());
        assertEquals(102L, charResp.getBody().get("id"));
        assertEquals("Seoni", charResp.getBody().get("name"));
    }
}
