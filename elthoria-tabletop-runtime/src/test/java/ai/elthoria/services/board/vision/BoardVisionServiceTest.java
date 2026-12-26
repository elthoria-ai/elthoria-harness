package ai.elthoria.services.board.vision;

import ai.elthoria.contracts.board.BoardCalibrationProfile;
import ai.elthoria.contracts.board.BoardCalibrationProfile.PixelPoint;
import ai.elthoria.contracts.board.BoardMovementProfile;
import ai.elthoria.contracts.board.BoardPerceptionProfile;
import ai.elthoria.contracts.board.BoardVisionContracts.*;
import ai.elthoria.contracts.board.MiniVisualBinding;
import ai.elthoria.contracts.board.TacticalBoardCommand;
import ai.elthoria.contracts.board.TacticalBoardResult;
import ai.elthoria.contracts.board.TacticalBoardSnapshot;
import ai.elthoria.contracts.board.TacticalBoardSnapshot.Layout;
import ai.elthoria.contracts.board.TacticalBoardSnapshot.Position;
import ai.elthoria.contracts.board.TacticalBoardSnapshot.Subject;
import ai.elthoria.models.JournalEntry;
import ai.elthoria.repositories.InitiativeTrackerRepository;
import ai.elthoria.rules.ActionType;
import ai.elthoria.rules.SquareMovementGeometry;
import ai.elthoria.services.JournalEntryService;
import ai.elthoria.services.board.TacticalBoardService;
import ai.elthoria.services.combat.CombatCommandService;
import ai.elthoria.services.combat.CombatCommands;
import ai.elthoria.worldsim.WorldSimGraphAndBotFacadeService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BoardVisionServiceTest {

    @Test
    void homographyMapsSkewedCameraPixelsAndComputes5FtPathWithWallsAndDiagonals() {
        BoardCalibrationProfile profile = new BoardCalibrationProfile(
                BoardCalibrationProfile.SCHEMA_VERSION, 10L, 1L, "CAMERA_OVERHEAD",
                8, 6, 5,
                List.of(
                        new PixelPoint(120, 80),
                        new PixelPoint(760, 100),
                        new PixelPoint(820, 560),
                        new PixelPoint(60, 540)),
                List.of(1, 2, 3, 4), null);

        BoardHomographyGeometry geom = BoardHomographyGeometry.fromCalibration(profile);
        PixelPoint center = geom.cellCenterToPixel(4, 2);
        BoardHomographyGeometry.GridProjection back = geom.pixelToGrid(center.x(), center.y());
        assertTrue(back.inBounds());
        assertEquals(4, back.cellX());
        assertEquals(2, back.cellY());

        // 5-ft square path around a wall at (2,1) and (2,2)
        Set<SquareMovementGeometry.Cell> open = new HashSet<>();
        for (int y = 0; y < 6; y++) {
            for (int x = 0; x < 8; x++) {
                if (!(x == 2 && (y == 1 || y == 2))) {
                    open.add(new SquareMovementGeometry.Cell(x, y));
                }
            }
        }
        Set<SquareMovementGeometry.Cell> difficult = Set.of(new SquareMovementGeometry.Cell(3, 0));
        var sol = BoardHomographyGeometry.findShortestPath(
                8, 6, new Position(1, 1), new Position(3, 1), open, Set.of(), difficult, 0, 100);
        assertTrue(sol.isPresent());
        assertEquals(new Position(1, 1), sol.get().path().get(0));
        assertEquals(new Position(3, 1), sol.get().path().get(sol.get().path().size() - 1));
        assertTrue(sol.get().distanceFeet() >= 15);
        assertFalse(sol.get().path().contains(new Position(2, 1)));
    }

    @Test
    void frameProcessorRectifiesDiffsMovedMiniAndDetectsHandOcclusion(@TempDir Path tempDir) throws Exception {
        BoardCalibrationProfile cal = new BoardCalibrationProfile(
                BoardCalibrationProfile.SCHEMA_VERSION, 11L, 1L, "CAMERA_OVERHEAD",
                6, 4, 5,
                List.of(
                        new PixelPoint(0, 0),
                        new PixelPoint(384, 0),
                        new PixelPoint(384, 256),
                        new PixelPoint(0, 256)),
                null, null);

        Path frame1 = tempDir.resolve("f1.png");
        Path frame2 = tempDir.resolve("f2.png");
        Path frameHand = tempDir.resolve("f3-hand.png");
        writeBoardImage(frame1, 384, 256, 64, 1, 1, false);
        writeBoardImage(frame2, 384, 256, 64, 4, 2, false);
        writeBoardImage(frameHand, 384, 256, 64, 4, 2, true);

        BoardFrameProcessor processor = new BoardFrameProcessor();
        Path outDir = tempDir.resolve("frames");

        FramePrepResult r1 = processor.prepareFrame(frame1, null, cal, outDir, null, null, 64);
        assertTrue(Files.isRegularFile(Path.of(r1.rectifiedLabeledImagePath())));
        assertFalse(r1.handOcclusionDetected());

        Path raw1 = Path.of(r1.rectifiedLabeledImagePath().replace("rectified-labeled-", "rectified-raw-"));
        FramePrepResult r2 = processor.prepareFrame(frame2, raw1, cal, outDir, 4, 2, 64);
        assertFalse(r2.handOcclusionDetected());
        assertTrue(r2.changedCells().contains(new Position(1, 1)));
        assertTrue(r2.changedCells().contains(new Position(4, 2)));
        assertNotNull(r2.cropImagePath());
        assertTrue(Files.isRegularFile(Path.of(r2.cropImagePath())));

        FramePrepResult r3 = processor.prepareFrame(frameHand, raw1, cal, outDir, null, null, 64);
        assertTrue(r3.handOcclusionDetected(), "Expected hand occlusion warning when >35% of cells change");
    }

    @Test
    void roleplayVisionSyncProjectsPixelsMovesBoardChecksStealthJournalsAndSyncsWorldSim(@TempDir Path tempDir) {
        TacticalBoardService boards = mock(TacticalBoardService.class);
        CombatCommandService combat = mock(CombatCommandService.class);
        InitiativeTrackerRepository trackers = mock(InitiativeTrackerRepository.class);
        JournalEntryService journals = mock(JournalEntryService.class);
        WorldSimGraphAndBotFacadeService worldSim = mock(WorldSimGraphAndBotFacadeService.class);

        BoardPerceptionProfile perception = new BoardPerceptionProfile(
                BoardPerceptionProfile.SIGHT_MODEL, 5,
                List.of(
                        new BoardPerceptionProfile.Binding("pc-1", 101L, null),
                        new BoardPerceptionProfile.Binding("npc-1", null, "stealth-goblin")),
                List.of());

        String cells = "........\n........\n........\n........\n........\n........";
        TacticalBoardSnapshot before = new TacticalBoardSnapshot(
                TacticalBoardSnapshot.SCHEMA_VERSION, 20L, 1L, "g20", "rev-1", "GM", false,
                8, 6, new Layout("square", null), cells,
                List.of(
                        new Subject("CHARACTER", "pc-1", "Valeros", new Position(1, 1)),
                        new Subject("NPC", "npc-1", "Goblin Scout", new Position(6, 1))),
                perception, null);
        TacticalBoardSnapshot after = new TacticalBoardSnapshot(
                TacticalBoardSnapshot.SCHEMA_VERSION, 20L, 1L, "g20", "rev-2", "GM", false,
                8, 6, new Layout("square", null), cells,
                List.of(
                        new Subject("CHARACTER", "pc-1", "Valeros", new Position(4, 1)),
                        new Subject("NPC", "npc-1", "Goblin Scout", new Position(6, 1))),
                perception, null);

        when(boards.get(20L, 1L)).thenReturn(before, before, before, before, before, after, after);
        when(boards.apply(eq(20L), any(TacticalBoardCommand.class)))
                .thenReturn(new TacticalBoardResult(TacticalBoardResult.SCHEMA_VERSION, "cmd", after));
        when(boards.perception(eq(20L), eq(1L), eq("rev-2"), eq(101L), eq("stealth-goblin")))
                .thenReturn(new TacticalBoardService.SightEvidence(
                        20L, "rev-2", BoardPerceptionProfile.SIGHT_MODEL, "pc-1", "npc-1", 10, false, List.of()));
        when(trackers.findFirstByGameIdAndIsActiveTrueOrderByUpdatedAtDescIdDesc(1L)).thenReturn(Optional.empty());
        when(journals.createJournalEntry(any(JournalEntry.class))).thenAnswer(inv -> {
            JournalEntry e = inv.getArgument(0);
            e.setId(77L);
            return e;
        });
        when(worldSim.processBotObservation(eq(9L), any())).thenReturn(Map.of("committed", true));

        BoardSyncReconciliationService service = new BoardSyncReconciliationService(
                boards, combat, trackers, journals, worldSim,
                new BoardFrameProcessor(), new BoardVisionStateStore(tempDir));

        service.calibrateBoard(new BoardCalibrationProfile(
                BoardCalibrationProfile.SCHEMA_VERSION, 20L, 1L, "CAMERA_OVERHEAD",
                8, 6, 5,
                List.of(new PixelPoint(0, 0), new PixelPoint(800, 0), new PixelPoint(800, 600), new PixelPoint(0, 600)),
                null, null));

        service.registerMini(1L, 20L, new MiniVisualBinding(
                MiniVisualBinding.SCHEMA_VERSION, "mini-valeros", "pc-1", "Valeros",
                101L, null, null, "agent.valeros", 9L, "MEDIUM", "blue", "V1", "Blue base knight", null));

        // Pixel (450, 150) on 800x600 over 8x6 -> cell (4, 1) -> 15 ft move from (1, 1)
        BoardSyncProposal proposal = service.ingestObservation(new BoardObservationRequest(
                20L, 1L, "AUTO", null, 9L, "replay-frame-0042", null,
                "Valeros steps down the hallway toward the shadows.",
                List.of(new ObservedOccupant(
                        null, null, 450.0, 150.0, null, null, null, "blue", "V1", "knight mini", 0.94, false))));

        assertEquals("ROLEPLAY", proposal.resolvedMode());
        assertEquals(1, proposal.moveCount());
        assertEquals(0, proposal.illegalMoveCount());
        assertTrue(proposal.autoCommitEligible());
        assertEquals(15, proposal.deltas().get(0).distanceFeet());
        assertEquals("TACTICAL_BOARD_MOVE", proposal.deltas().get(0).executionTarget());

        BoardSyncCommitResult commit = service.commitSync(new BoardSyncCommitRequest(
                20L, 1L, proposal.proposalId(), null, true, null, true, "Table verified"));

        assertEquals(1, commit.applied().size());
        assertEquals(0, commit.rejected().size());
        assertEquals(1, commit.stealthAlerts().size());
        assertEquals(10, commit.stealthAlerts().get(0).distanceInFeet());
        assertFalse(commit.stealthAlerts().get(0).lineOfSightBlocked());
        assertEquals(77L, commit.journalEntryId());
        assertEquals(1, commit.worldSimObservationsCommitted());
        assertEquals(1, service.getSessionLog(1L, 20L, 10).size());
        assertEquals("replay-frame-0042", service.getSessionLog(1L, 20L, 10).get(0).replayFrameId());
    }

    @Test
    void combatVisionSyncEnforces5FtSpeedAllowanceAndRoutesLegalMovesToCombatCommandService(@TempDir Path tempDir) {
        TacticalBoardService boards = mock(TacticalBoardService.class);
        CombatCommandService combat = mock(CombatCommandService.class);
        InitiativeTrackerRepository trackers = mock(InitiativeTrackerRepository.class);
        JournalEntryService journals = mock(JournalEntryService.class);

        List<Position> allOpen = new ArrayList<>();
        for (int y = 0; y < 4; y++) for (int x = 0; x < 10; x++) allOpen.add(new Position(x, y));
        BoardMovementProfile movement = new BoardMovementProfile(
                BoardMovementProfile.MOVEMENT_MODEL, 5,
                List.of(new BoardMovementProfile.Binding("pc-1", 101L, null)),
                allOpen);
        String cells = "..........\n..........\n..........\n..........";
        TacticalBoardSnapshot board = new TacticalBoardSnapshot(
                TacticalBoardSnapshot.SCHEMA_VERSION, 30L, 1L, "g30", "rev-c1", "GM", false,
                10, 4, new Layout("square", null), cells,
                List.of(new Subject("CHARACTER", "pc-1", "Valeros", new Position(0, 1))),
                null, movement);

        CombatCommands.Actor pcActor = new CombatCommands.Actor(
                501L, true, 101L, null, 101L, "Valeros", 1, 1, 18, 30, 30, 0, List.of(), null, 30);
        CombatCommands.State combatState = new CombatCommands.State(
                CombatCommands.SCHEMA, 88L, 1L, "crev-1", true, 1, 0, 501L, 1L,
                List.of(ActionType.STANDARD, ActionType.MOVE), List.of(pcActor));

        when(boards.get(30L, 1L)).thenReturn(board);
        when(combat.get(88L, 1L)).thenReturn(combatState);
        when(combat.execute(eq(88L), any(CombatCommands.Command.class)))
                .thenReturn(new CombatCommands.Result(CombatCommands.SCHEMA, "cmd", "crev-1", Map.of(), combatState));

        BoardSyncReconciliationService service = new BoardSyncReconciliationService(
                boards, combat, trackers, journals, null,
                new BoardFrameProcessor(), new BoardVisionStateStore(tempDir));

        // 1. Illegal 40-ft move (0,1 -> 8,1) exceeds Valeros's 30-ft speed allowance
        BoardSyncProposal illegal = service.ingestObservation(new BoardObservationRequest(
                30L, 1L, "COMBAT", 88L, null, "f-01", null, "I sprint across the room",
                List.of(new ObservedOccupant(8, 1, null, null, null, "pc-1", "Valeros", null, null, null, 0.95, false))));

        assertEquals(1, illegal.illegalMoveCount());
        assertFalse(illegal.autoCommitEligible());
        assertFalse(illegal.deltas().get(0).legal());
        assertTrue(illegal.deltas().get(0).ruleIssue().contains("40 ft"));
        assertTrue(illegal.deltas().get(0).ruleIssue().contains("30 ft"));

        // 2. Legal 25-ft move (0,1 -> 5,1) commits through CombatCommandService.execute(adjudicate_pc_move)
        BoardSyncProposal legal = service.ingestObservation(new BoardObservationRequest(
                30L, 1L, "COMBAT", 88L, null, "f-02", null, "I advance 25 feet",
                List.of(new ObservedOccupant(5, 1, null, null, null, "pc-1", "Valeros", null, null, null, 0.96, false))));

        assertEquals(0, legal.illegalMoveCount());
        assertTrue(legal.autoCommitEligible());
        assertEquals("COMBAT_PC_MOVE", legal.deltas().get(0).executionTarget());
        assertEquals(25, legal.deltas().get(0).distanceFeet());

        BoardSyncCommitResult committed = service.commitSync(new BoardSyncCommitRequest(
                30L, 1L, legal.proposalId(), null, false, null, false, null));
        assertEquals(1, committed.applied().size());
        verify(combat, times(1)).execute(eq(88L), argThat(cmd ->
                "adjudicate_pc_move".equals(cmd.type()) && cmd.movement().path().size() == 6));
    }

    private static void writeBoardImage(
            Path out, int width, int height, int cellPx, int miniX, int miniY, boolean drawHand) throws Exception {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setColor(new Color(220, 215, 200));
            g.fillRect(0, 0, width, height);
            g.setColor(new Color(180, 175, 160));
            for (int x = 0; x < width; x += cellPx) g.drawLine(x, 0, x, height);
            for (int y = 0; y < height; y += cellPx) g.drawLine(0, y, width, y);

            // Draw bright blue miniature disk at (miniX, miniY)
            g.setColor(new Color(20, 60, 220));
            g.fillOval(miniX * cellPx + 12, miniY * cellPx + 12, cellPx - 24, cellPx - 24);

            if (drawHand) {
                g.setColor(new Color(40, 20, 15));
                g.fillRect(0, 0, width * 2 / 3, height * 2 / 3);
            }
        } finally {
            g.dispose();
        }
        ImageIO.write(img, "png", out.toFile());
    }
}
