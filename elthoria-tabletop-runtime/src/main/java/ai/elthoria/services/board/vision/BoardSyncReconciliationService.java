package ai.elthoria.services.board.vision;

import ai.elthoria.contracts.board.BoardCalibrationProfile;
import ai.elthoria.contracts.board.BoardMovementProfile;
import ai.elthoria.contracts.board.BoardPerceptionProfile;
import ai.elthoria.contracts.board.BoardVisionContracts.*;
import ai.elthoria.contracts.board.MiniVisualBinding;
import ai.elthoria.contracts.board.TacticalBoardCommand;
import ai.elthoria.contracts.board.TacticalBoardSnapshot;
import ai.elthoria.contracts.board.TacticalBoardSnapshot.Position;
import ai.elthoria.models.JournalEntry;
import ai.elthoria.models.initiative.InitiativeTracker;
import ai.elthoria.repositories.InitiativeTrackerRepository;
import ai.elthoria.rules.SquareMovementGeometry;
import ai.elthoria.services.JournalEntryService;
import ai.elthoria.services.board.TacticalBoardException;
import ai.elthoria.services.board.TacticalBoardService;
import ai.elthoria.services.combat.CombatCommandService;
import ai.elthoria.services.combat.CombatCommands;
import ai.elthoria.worldsim.WorldSimGraphAndBotFacadeService;
import ai.elthoria.worldsim.engine.reasoning.WorldBotStateHookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

/**
 * Reconciles physical-tabletop or VTT visual board observations (from Kompile Computer Use + VLMs)
 * against Elthoria's canonical 5-ft square board, combat rules, stealth perception, session journal,
 * and living-world simulation graph.
 */
@Service
public class BoardSyncReconciliationService {

    public static final double AUTO_COMMIT_CONFIDENCE_THRESHOLD = 0.80;

    private final TacticalBoardService boards;
    private final CombatCommandService combat;
    private final InitiativeTrackerRepository trackers;
    private final JournalEntryService journals;
    private final WorldSimGraphAndBotFacadeService worldSimFacade;
    private final BoardFrameProcessor frameProcessor;
    private final BoardVisionStateStore store;

    @Autowired
    public BoardSyncReconciliationService(
            TacticalBoardService boards,
            CombatCommandService combat,
            InitiativeTrackerRepository trackers,
            JournalEntryService journals,
            @Autowired(required = false) WorldSimGraphAndBotFacadeService worldSimFacade,
            BoardFrameProcessor frameProcessor,
            BoardVisionStateStore store) {
        this.boards = boards;
        this.combat = combat;
        this.trackers = trackers;
        this.journals = journals;
        this.worldSimFacade = worldSimFacade;
        this.frameProcessor = frameProcessor;
        this.store = store;
    }

    public BoardCalibrationProfile calibrateBoard(BoardCalibrationProfile request) {
        if (request == null) throw new IllegalArgumentException("Calibration profile is required");
        if (request.feetPerCell() != BoardCalibrationProfile.STANDARD_FEET_PER_CELL) {
            throw new IllegalArgumentException("Standard tabletop scale requires feetPerCell = 5");
        }
        TacticalBoardSnapshot board = boards.get(request.savedGridId(), request.campaignId());
        if (!"square".equals(board.layout().gridType())) {
            throw new IllegalArgumentException("Board vision calibration currently requires a square 5-ft grid");
        }
        if (request.width() != board.width() || request.height() != board.height()) {
            throw new IllegalArgumentException(
                    "Calibration grid dimensions (" + request.width() + "x" + request.height()
                            + ") must match persisted board (" + board.width() + "x" + board.height() + ")");
        }
        // Validate non-degenerate homography
        BoardHomographyGeometry.fromCalibration(request);
        String digest = sha256(request.savedGridId() + ":" + request.campaignId() + ":"
                + request.width() + "x" + request.height() + ":" + request.corners());
        BoardCalibrationProfile stored = new BoardCalibrationProfile(
                BoardCalibrationProfile.SCHEMA_VERSION,
                request.savedGridId(),
                request.campaignId(),
                request.sourceKind() == null || request.sourceKind().isBlank() ? "DESKTOP_WINDOW" : request.sourceKind(),
                request.width(),
                request.height(),
                BoardCalibrationProfile.STANDARD_FEET_PER_CELL,
                request.corners(),
                request.arucoCornerIds(),
                digest);
        BoardVisionStateStore.GridVisionState state = store.load(request.campaignId(), request.savedGridId());
        state.calibration = stored;
        store.save(request.campaignId(), request.savedGridId(), state);
        return stored;
    }

    public BoardCalibrationProfile getCalibration(long campaignId, long savedGridId) {
        boards.get(savedGridId, campaignId);
        return store.load(campaignId, savedGridId).calibration;
    }

    public MiniVisualBinding registerMini(long campaignId, long savedGridId, MiniVisualBinding binding) {
        if (binding == null || binding.subjectId() == null || binding.subjectId().isBlank()) {
            throw new IllegalArgumentException("Mini binding requires a non-blank subjectId");
        }
        TacticalBoardSnapshot board = boards.get(savedGridId, campaignId);
        boolean exists = board.subjects().stream().anyMatch(s -> s.id().equals(binding.subjectId()));
        if (!exists) {
            throw new IllegalArgumentException("Subject '" + binding.subjectId() + "' does not exist on board " + savedGridId);
        }
        String miniId = (binding.miniId() == null || binding.miniId().isBlank())
                ? "mini:" + binding.subjectId()
                : binding.miniId().trim();
        String displayName = (binding.displayName() == null || binding.displayName().isBlank())
                ? board.subjects().stream().filter(s -> s.id().equals(binding.subjectId()))
                        .map(TacticalBoardSnapshot.Subject::name).findFirst().orElse(binding.subjectId())
                : binding.displayName().trim();
        MiniVisualBinding normalized = new MiniVisualBinding(
                MiniVisualBinding.SCHEMA_VERSION,
                miniId,
                binding.subjectId(),
                displayName,
                binding.characterId(),
                binding.encounterEntryId(),
                binding.stealthNpcId(),
                binding.worldSimEntityId(),
                binding.worldSimulationId(),
                binding.sizeClass(),
                binding.baseColor(),
                binding.baseTag(),
                binding.visualCue(),
                binding.referenceImagePath());
        BoardVisionStateStore.GridVisionState state = store.load(campaignId, savedGridId);
        state.minis.put(miniId, normalized);
        store.save(campaignId, savedGridId, state);
        return normalized;
    }

    public List<MiniVisualBinding> listMinis(long campaignId, long savedGridId) {
        boards.get(savedGridId, campaignId);
        return new ArrayList<>(store.load(campaignId, savedGridId).minis.values());
    }

    public FramePrepResult prepareFrame(
            long campaignId, long savedGridId, Path sourceImage,
            Integer focusCellX, Integer focusCellY, int cellPx) throws IOException {
        boards.get(savedGridId, campaignId);
        BoardVisionStateStore.GridVisionState state = store.load(campaignId, savedGridId);
        if (state.calibration == null) {
            throw new IllegalStateException("Board " + savedGridId + " is not calibrated yet; call calibrate_physical_board first");
        }
        Path previous = state.lastRectifiedFramePath == null ? null : Path.of(state.lastRectifiedFramePath);
        Path outDir = store.framesDir(campaignId, savedGridId);
        FramePrepResult prep = frameProcessor.prepareFrame(
                sourceImage, previous, state.calibration, outDir, focusCellX, focusCellY, cellPx);
        if (!prep.handOcclusionDetected()) {
            // Keep raw rectified path (sibling of labeled image) as baseline for next frame diff
            Path labeled = Path.of(prep.rectifiedLabeledImagePath());
            String rawName = labeled.getFileName().toString().replace("rectified-labeled-", "rectified-raw-");
            Path rawSibling = labeled.resolveSibling(rawName);
            state.lastRectifiedFramePath = rawSibling.toAbsolutePath().toString();
            store.save(campaignId, savedGridId, state);
        }
        return prep;
    }

    public BoardSyncProposal ingestObservation(BoardObservationRequest request) {
        if (request == null) throw new IllegalArgumentException("Board observation request is required");
        TacticalBoardSnapshot board = boards.get(request.savedGridId(), request.campaignId());
        BoardVisionStateStore.GridVisionState visionState = store.load(request.campaignId(), request.savedGridId());
        BoardHomographyGeometry homography = visionState.calibration != null
                ? BoardHomographyGeometry.fromCalibration(visionState.calibration)
                : null;

        // Resolve mode: COMBAT if explicit or if an active initiative tracker exists for this campaign
        Long resolvedTrackerId = request.trackerId();
        CombatCommands.State combatState = null;
        String resolvedMode = request.mode();
        if ("AUTO".equals(resolvedMode) || "COMBAT".equals(resolvedMode)) {
            if (resolvedTrackerId == null && trackers != null) {
                resolvedTrackerId = trackers.findFirstByGameIdAndIsActiveTrueOrderByUpdatedAtDescIdDesc(request.campaignId())
                        .map(InitiativeTracker::getId)
                        .orElse(null);
            }
            if (resolvedTrackerId != null && combat != null) {
                try {
                    CombatCommands.State candidate = combat.get(resolvedTrackerId, request.campaignId());
                    if (candidate.active()) {
                        combatState = candidate;
                    }
                } catch (Exception ignored) {
                    if ("COMBAT".equals(resolvedMode)) {
                        throw new IllegalStateException("Active combat tracker " + resolvedTrackerId + " could not be loaded");
                    }
                }
            }
            if ("AUTO".equals(resolvedMode)) {
                resolvedMode = combatState != null ? "COMBAT" : "ROLEPLAY";
            }
        }

        // Index minis by subjectId and miniId
        Map<String, MiniVisualBinding> bindingBySubject = new LinkedHashMap<>();
        Map<String, MiniVisualBinding> bindingByMiniId = new LinkedHashMap<>();
        for (MiniVisualBinding b : visionState.minis.values()) {
            bindingBySubject.put(b.subjectId(), b);
            bindingByMiniId.put(b.miniId(), b);
        }

        // Project every observation into (cellX, cellY)
        List<ResolvedObs> projected = new ArrayList<>();
        List<ObservedOccupant> unmatched = new ArrayList<>();
        for (ObservedOccupant occ : request.occupants()) {
            if (occ == null) continue;
            Integer cx = occ.cellX();
            Integer cy = occ.cellY();
            if ((cx == null || cy == null) && occ.pixelX() != null && occ.pixelY() != null && homography != null) {
                var proj = homography.pixelToGrid(occ.pixelX(), occ.pixelY());
                if (!proj.inBounds()) {
                    unmatched.add(occ);
                    continue;
                }
                cx = proj.cellX();
                cy = proj.cellY();
            }
            if (cx == null || cy == null || cx < 0 || cx >= board.width() || cy < 0 || cy >= board.height()) {
                unmatched.add(occ);
                continue;
            }
            projected.add(new ResolvedObs(occ, new Position(cx, cy)));
        }

        // Build traversability & terrain sets from canonical board + optional movement profile
        BoardMovementProfile moveProfile = board.movementProfile();
        Set<SquareMovementGeometry.Cell> traversable = buildTraversableCells(board, moveProfile);
        Set<SquareMovementGeometry.Cell> difficult = buildDifficultCells(moveProfile);
        Set<SquareMovementGeometry.Cell> allOccupied = new HashSet<>();
        for (TacticalBoardSnapshot.Subject s : board.subjects()) {
            allOccupied.add(new SquareMovementGeometry.Cell(s.position().x(), s.position().y()));
        }

        // Match observations to board subjects cleanly (deterministic greedy best score)
        Set<String> claimedSubjects = new HashSet<>();
        List<PlannedBoardDelta> deltas = new ArrayList<>();
        int deltaCounter = 1;
        int moveCount = 0;
        int illegalCount = 0;
        int ambiguousCount = 0;

        for (ResolvedObs obs : projected) {
            TacticalBoardSnapshot.Subject matched = matchSubject(obs, board.subjects(), bindingBySubject, bindingByMiniId, claimedSubjects);
            if (matched == null) {
                unmatched.add(obs.raw());
                continue;
            }
            claimedSubjects.add(matched.id());
            MiniVisualBinding binding = bindingBySubject.get(matched.id());
            String miniId = binding != null ? binding.miniId() : null;
            String displayName = binding != null ? binding.displayName() : matched.name();

            if (obs.raw().occluded()) {
                ambiguousCount++;
                deltas.add(new PlannedBoardDelta(
                        "d-" + (deltaCounter++), "OCCLUDED", matched.id(), miniId, displayName,
                        matched.position(), obs.pos(), List.of(), 0, 0, obs.raw().confidence(),
                        false, "Mini is partially occluded; re-capture or zoom before committing",
                        "REVIEW_REQUIRED",
                        binding != null ? binding.characterId() : null,
                        binding != null ? binding.encounterEntryId() : null,
                        binding != null ? binding.stealthNpcId() : null,
                        binding != null ? binding.worldSimEntityId() : null,
                        binding != null ? binding.worldSimulationId() : null));
                continue;
            }

            if (matched.position().equals(obs.pos())) {
                continue; // Unchanged cell — no delta needed
            }

            moveCount++;
            Set<SquareMovementGeometry.Cell> occupiedWithoutSelf = new HashSet<>(allOccupied);
            occupiedWithoutSelf.remove(new SquareMovementGeometry.Cell(matched.position().x(), matched.position().y()));

            var pathSol = BoardHomographyGeometry.findShortestPath(
                    board.width(), board.height(), matched.position(), obs.pos(),
                    traversable, occupiedWithoutSelf, difficult, 0, 1_000);

            int distanceFeet = pathSol.map(BoardHomographyGeometry.PathSolution::distanceFeet)
                    .orElseGet(() -> BoardHomographyGeometry.openGroundDistanceFeet(matched.position(), obs.pos()));
            int diagonals = pathSol.map(BoardHomographyGeometry.PathSolution::diagonalSteps).orElse(0);
            List<Position> path = pathSol.map(BoardHomographyGeometry.PathSolution::path).orElse(List.of());

            boolean legal = pathSol.isPresent();
            String ruleIssue = pathSol.isPresent() ? null : "No legal unobstructed 5-ft square path to destination (wall or occupied cell)";
            String target = "TACTICAL_BOARD_MOVE";

            Long characterId = binding != null ? binding.characterId() : null;
            Long encounterEntryId = binding != null ? binding.encounterEntryId() : null;
            if (moveProfile != null && (characterId == null && encounterEntryId == null)) {
                for (BoardMovementProfile.Binding mb : moveProfile.bindings()) {
                    if (mb.subjectId().equals(matched.id())) {
                        characterId = mb.characterId();
                        encounterEntryId = mb.encounterEntryId();
                        break;
                    }
                }
            }

            if ("COMBAT".equals(resolvedMode) && combatState != null) {
                CombatCommands.Actor combatActor = findCombatActor(combatState, characterId, encounterEntryId);
                if (combatActor == null) {
                    legal = false;
                    ruleIssue = "Subject '" + matched.id() + "' is not bound to a combatant in active tracker " + combatState.trackerId();
                    target = "REVIEW_REQUIRED";
                } else {
                    target = combatActor.player() ? "COMBAT_PC_MOVE" : "COMBAT_NPC_MOVE";
                    if (!Objects.equals(combatState.activeEntryId(), combatActor.entryId())) {
                        legal = false;
                        ruleIssue = displayName + " moved out of turn (active initiative entry is " + combatState.activeEntryId() + ")";
                    } else if (moveProfile == null) {
                        legal = false;
                        ruleIssue = "Board movementProfile (square-single-cell-ground.v1/v2) must be configured for combat movement";
                    } else if (combatActor.ordinaryGroundAllowanceFeet() != null
                            && distanceFeet > combatActor.ordinaryGroundAllowanceFeet()) {
                        legal = false;
                        ruleIssue = displayName + " moved " + distanceFeet + " ft, exceeding ordinary ground speed allowance of "
                                + combatActor.ordinaryGroundAllowanceFeet() + " ft";
                    }
                }
            }

            if (!legal) {
                illegalCount++;
                target = "REVIEW_REQUIRED";
            } else if (obs.raw().confidence() < AUTO_COMMIT_CONFIDENCE_THRESHOLD) {
                ambiguousCount++;
            }

            deltas.add(new PlannedBoardDelta(
                    "d-" + (deltaCounter++),
                    "MOVE",
                    matched.id(),
                    miniId,
                    displayName,
                    matched.position(),
                    obs.pos(),
                    path,
                    distanceFeet,
                    diagonals,
                    obs.raw().confidence(),
                    legal,
                    ruleIssue,
                    target,
                    characterId,
                    encounterEntryId,
                    binding != null ? binding.stealthNpcId() : null,
                    binding != null ? binding.worldSimEntityId() : null,
                    binding != null ? binding.worldSimulationId() : null));
        }

        boolean autoEligible = !deltas.isEmpty() && illegalCount == 0 && ambiguousCount == 0 && unmatched.isEmpty();
        String proposalId = "bsync-" + UUID.randomUUID().toString().substring(0, 12);
        String summary = String.format(
                "Mode=%s | %d move(s), %d illegal, %d ambiguous, %d unmatched | autoCommitEligible=%s",
                resolvedMode, moveCount, illegalCount, ambiguousCount, unmatched.size(), autoEligible);

        BoardSyncProposal proposal = new BoardSyncProposal(
                ai.elthoria.contracts.board.BoardVisionContracts.PROPOSAL_SCHEMA,
                proposalId,
                request.savedGridId(),
                request.campaignId(),
                board.revision(),
                resolvedMode,
                combatState != null ? Long.valueOf(combatState.trackerId()) : resolvedTrackerId,
                combatState != null ? combatState.revision() : null,
                request.simulationId(),
                BoardCalibrationProfile.STANDARD_FEET_PER_CELL,
                request.replayFrameId(),
                request.playerUtterance(),
                deltas,
                unmatched,
                moveCount,
                illegalCount,
                ambiguousCount,
                autoEligible,
                summary);

        visionState.proposals.put(proposalId, proposal);
        store.save(request.campaignId(), request.savedGridId(), visionState);
        return proposal;
    }

    public BoardSyncCommitResult commitSync(BoardSyncCommitRequest request) {
        if (request == null || request.proposalId() == null || request.proposalId().isBlank()) {
            throw new IllegalArgumentException("proposalId is required");
        }
        BoardVisionStateStore.GridVisionState visionState = store.load(request.campaignId(), request.savedGridId());
        BoardSyncProposal proposal = visionState.proposals.get(request.proposalId());
        if (proposal == null) {
            throw new IllegalArgumentException("Unknown or expired board sync proposal: " + request.proposalId());
        }
        TacticalBoardSnapshot initialBoard = boards.get(request.savedGridId(), request.campaignId());
        String beforeRevision = initialBoard.revision();
        Set<String> approvedSet = request.approvedDeltaIds() == null ? null : new HashSet<>(request.approvedDeltaIds());

        List<AppliedDeltaOutcome> applied = new ArrayList<>();
        List<AppliedDeltaOutcome> rejected = new ArrayList<>();
        int worldSimCommitted = 0;

        for (PlannedBoardDelta delta : proposal.deltas()) {
            if (!"MOVE".equals(delta.kind())) {
                rejected.add(new AppliedDeltaOutcome(delta.deltaId(), delta.subjectId(), delta.displayName(),
                        delta.executionTarget(), false, null, delta.distanceFeet(),
                        delta.ruleIssue() != null ? delta.ruleIssue() : "Non-move delta requires manual review"));
                continue;
            }
            if (approvedSet != null && !approvedSet.contains(delta.deltaId())) {
                continue;
            }
            if (!delta.legal()) {
                rejected.add(new AppliedDeltaOutcome(delta.deltaId(), delta.subjectId(), delta.displayName(),
                        delta.executionTarget(), false, null, delta.distanceFeet(),
                        delta.ruleIssue() != null ? delta.ruleIssue() : "Move failed 5-ft rule validation"));
                continue;
            }

            String cmdId = "vision-" + proposal.proposalId() + "-" + delta.deltaId();
            try {
                TacticalBoardSnapshot liveBoard = boards.get(request.savedGridId(), request.campaignId());
                if ("COMBAT_PC_MOVE".equals(delta.executionTarget()) || "COMBAT_NPC_MOVE".equals(delta.executionTarget())) {
                    if (proposal.trackerId() == null) {
                        throw new IllegalStateException("Combat trackerId is required for combat movement");
                    }
                    CombatCommands.State liveCombat = combat.get(proposal.trackerId(), request.campaignId());
                    CombatCommands.Actor actor = findCombatActor(liveCombat, delta.characterId(), delta.encounterEntryId());
                    if (actor == null) {
                        throw new IllegalStateException("Combatant binding not found in live initiative tracker");
                    }
                    String moveType = "COMBAT_PC_MOVE".equals(delta.executionTarget())
                            ? "adjudicate_pc_move" : "adjudicate_npc_move";
                    CombatCommands.Command cmd = new CombatCommands.Command(
                            CombatCommands.SCHEMA,
                            request.campaignId(),
                            cmdId,
                            liveCombat.revision(),
                            moveType,
                            actor.entryId(),
                            null, null, null, null, null,
                            new CombatCommands.Movement(request.savedGridId(), liveBoard.revision(), delta.subjectId(), delta.path()));
                    combat.execute(proposal.trackerId(), cmd);
                    applied.add(new AppliedDeltaOutcome(delta.deltaId(), delta.subjectId(), delta.displayName(),
                            delta.executionTarget(), true, cmdId, delta.distanceFeet(),
                            "Committed " + delta.distanceFeet() + " ft combat move (" + moveType + ")"));
                } else {
                    TacticalBoardCommand cmd = new TacticalBoardCommand(
                            TacticalBoardCommand.SCHEMA_VERSION,
                            request.campaignId(),
                            liveBoard.revision(),
                            cmdId,
                            "move",
                            null,
                            null,
                            delta.subjectId(),
                            delta.from(),
                            delta.to());
                    boards.apply(request.savedGridId(), cmd);
                    applied.add(new AppliedDeltaOutcome(delta.deltaId(), delta.subjectId(), delta.displayName(),
                            delta.executionTarget(), true, cmdId, delta.distanceFeet(),
                            "Moved " + delta.distanceFeet() + " ft on tactical board ("
                                    + delta.from().x() + "," + delta.from().y() + ") -> ("
                                    + delta.to().x() + "," + delta.to().y() + ")"));
                }

                // Optionally push board movement + player utterance into the living-world simulation graph
                Long targetSimId = delta.worldSimulationId() != null ? delta.worldSimulationId() : proposal.simulationId();
                if (request.syncWorldSim() && worldSimFacade != null && targetSimId != null
                        && delta.worldSimEntityId() != null && !delta.worldSimEntityId().isBlank()) {
                    String claim = delta.displayName() + " moved " + delta.distanceFeet() + " ft to square ("
                            + delta.to().x() + "," + delta.to().y() + ") on board #" + request.savedGridId()
                            + (proposal.playerUtterance() != null && !proposal.playerUtterance().isBlank()
                                    ? ": \"" + proposal.playerUtterance().trim() + "\"" : "");
                    var obsReq = new WorldBotStateHookService.BotObservationRequest(
                            "elthoria-board-vision",
                            delta.worldSimEntityId(),
                            delta.displayName(),
                            "agent",
                            List.of(delta.subjectId()),
                            null,
                            "observed_at_position",
                            claim,
                            Math.max(0.5, Math.min(1.0, delta.confidence())),
                            0.95,
                            0.25,
                            "BOARD_OBSERVATION",
                            true);
                    Map<String, Object> simRes = worldSimFacade.processBotObservation(targetSimId, obsReq);
                    if (Boolean.TRUE.equals(simRes.get("committed"))) {
                        worldSimCommitted++;
                    }
                }
            } catch (CombatCommands.Failure | TacticalBoardException | IllegalArgumentException | IllegalStateException e) {
                rejected.add(new AppliedDeltaOutcome(delta.deltaId(), delta.subjectId(), delta.displayName(),
                        delta.executionTarget(), false, cmdId, delta.distanceFeet(), e.getMessage()));
            }
        }

        TacticalBoardSnapshot afterBoard = boards.get(request.savedGridId(), request.campaignId());
        String afterRevision = afterBoard.revision();

        // Evaluate 5-ft line-of-sight stealth alerts when a perception profile is configured
        List<StealthSightAlert> stealthAlerts = evaluateStealthAlerts(afterBoard, request.savedGridId(), request.campaignId());

        // Record session journal beat if requested
        Long journalEntryId = null;
        if (request.recordJournal() && journals != null
                && (!applied.isEmpty() || (proposal.playerUtterance() != null && !proposal.playerUtterance().isBlank()))) {
            StringBuilder content = new StringBuilder();
            content.append("Mode: ").append(proposal.resolvedMode())
                    .append(" | Board #").append(request.savedGridId())
                    .append(" (rev ").append(beforeRevision).append(" -> ").append(afterRevision).append(")\n");
            if (proposal.replayFrameId() != null && !proposal.replayFrameId().isBlank()) {
                content.append("Replay frame: ").append(proposal.replayFrameId()).append("\n");
            }
            if (proposal.playerUtterance() != null && !proposal.playerUtterance().isBlank()) {
                content.append("Player input: \"").append(proposal.playerUtterance().trim()).append("\"\n");
            }
            for (AppliedDeltaOutcome a : applied) {
                content.append("- ").append(a.displayName()).append(": ").append(a.detail()).append("\n");
            }
            if (!stealthAlerts.isEmpty()) {
                content.append("Perception / Stealth checks:\n");
                for (StealthSightAlert s : stealthAlerts) {
                    content.append("- ").append(s.observerSubjectId()).append(" <-> ").append(s.targetSubjectId())
                            .append(": ").append(s.distanceInFeet()).append(" ft (LOS ")
                            .append(s.lineOfSightBlocked() ? "BLOCKED" : "CLEAR").append(")\n");
                }
            }
            if (request.gmNotes() != null && !request.gmNotes().isBlank()) {
                content.append("GM notes: ").append(request.gmNotes().trim()).append("\n");
            }
            JournalEntry entry = JournalEntry.builder()
                    .gameId(request.campaignId())
                    .actId(request.actId())
                    .title("Board Sync (" + proposal.resolvedMode() + ") — " + applied.size() + " move(s)")
                    .content(content.toString().trim())
                    .entryType(JournalEntry.EntryType.SESSION_NOTES)
                    .build();
            JournalEntry saved = journals.createJournalEntry(entry);
            journalEntryId = saved.getId();
        }

        String summary = String.format(
                "Committed %d move(s), rejected %d, %d stealth LOS check(s), %d world-sim observation(s)%s",
                applied.size(), rejected.size(), stealthAlerts.size(), worldSimCommitted,
                journalEntryId != null ? ", journal #" + journalEntryId : "");

        SessionLogEntry logEntry = new SessionLogEntry(
                visionState.nextSequence++,
                Instant.now().toString(),
                proposal.proposalId(),
                proposal.resolvedMode(),
                beforeRevision,
                afterRevision,
                proposal.replayFrameId(),
                proposal.playerUtterance(),
                journalEntryId,
                applied.size(),
                rejected.size(),
                worldSimCommitted,
                summary);
        visionState.sessionLog.add(logEntry);
        store.save(request.campaignId(), request.savedGridId(), visionState);

        return new BoardSyncCommitResult(
                ai.elthoria.contracts.board.BoardVisionContracts.COMMIT_SCHEMA,
                proposal.proposalId(),
                request.savedGridId(),
                request.campaignId(),
                proposal.resolvedMode(),
                beforeRevision,
                afterRevision,
                proposal.replayFrameId(),
                applied,
                rejected,
                stealthAlerts,
                journalEntryId,
                worldSimCommitted,
                summary);
    }

    public List<SessionLogEntry> getSessionLog(long campaignId, long savedGridId, int limit) {
        boards.get(savedGridId, campaignId);
        List<SessionLogEntry> all = store.load(campaignId, savedGridId).sessionLog;
        int cap = Math.max(1, Math.min(200, limit <= 0 ? 50 : limit));
        int from = Math.max(0, all.size() - cap);
        return List.copyOf(all.subList(from, all.size()));
    }

    private List<StealthSightAlert> evaluateStealthAlerts(TacticalBoardSnapshot board, long savedGridId, long campaignId) {
        BoardPerceptionProfile profile = board.perceptionProfile();
        if (profile == null || profile.bindings() == null || profile.bindings().isEmpty()) {
            return List.of();
        }
        List<BoardPerceptionProfile.Binding> pcs = profile.bindings().stream()
                .filter(b -> b.characterId() != null).toList();
        List<BoardPerceptionProfile.Binding> stealths = profile.bindings().stream()
                .filter(b -> b.stealthNpcId() != null).toList();
        List<StealthSightAlert> alerts = new ArrayList<>();
        for (var pc : pcs) {
            for (var st : stealths) {
                try {
                    var ev = boards.perception(savedGridId, campaignId, board.revision(), pc.characterId(), st.stealthNpcId());
                    alerts.add(new StealthSightAlert(
                            pc.characterId(), st.stealthNpcId(), ev.observerSubjectId(), ev.targetSubjectId(),
                            ev.distanceInFeet(), ev.blocked()));
                } catch (Exception ignored) {
                }
            }
        }
        return alerts;
    }

    private static TacticalBoardSnapshot.Subject matchSubject(
            ResolvedObs obs,
            List<TacticalBoardSnapshot.Subject> subjects,
            Map<String, MiniVisualBinding> bySubject,
            Map<String, MiniVisualBinding> byMiniId,
            Set<String> claimed) {
        ObservedOccupant raw = obs.raw();
        if (raw.matchedSubjectId() != null && !raw.matchedSubjectId().isBlank()) {
            for (var s : subjects) {
                if (s.id().equals(raw.matchedSubjectId()) && !claimed.contains(s.id())) return s;
            }
        }
        if (raw.matchedMiniId() != null && !raw.matchedMiniId().isBlank()) {
            MiniVisualBinding b = byMiniId.get(raw.matchedMiniId());
            if (b != null && !claimed.contains(b.subjectId())) {
                for (var s : subjects) if (s.id().equals(b.subjectId())) return s;
            }
        }
        if (raw.baseTag() != null && !raw.baseTag().isBlank()) {
            String tag = raw.baseTag().trim().toLowerCase(Locale.ROOT);
            for (var s : subjects) {
                if (claimed.contains(s.id())) continue;
                MiniVisualBinding b = bySubject.get(s.id());
                if (b != null && b.baseTag() != null && b.baseTag().trim().toLowerCase(Locale.ROOT).equals(tag)) {
                    return s;
                }
            }
        }

        // Combined visual + name + spatial-continuity scoring
        TacticalBoardSnapshot.Subject best = null;
        double bestScore = -1.0;
        for (var s : subjects) {
            if (claimed.contains(s.id())) continue;
            MiniVisualBinding b = bySubject.get(s.id());
            double score = 0.0;
            if (raw.label() != null && !raw.label().isBlank()) {
                String lbl = raw.label().trim().toLowerCase(Locale.ROOT);
                String name = s.name() == null ? "" : s.name().trim().toLowerCase(Locale.ROOT);
                if (lbl.equals(name) || lbl.equals(s.id().toLowerCase(Locale.ROOT))) score += 10.0;
                else if (!name.isEmpty() && (name.contains(lbl) || lbl.contains(name))) score += 6.0;
                if (b != null && b.displayName() != null && b.displayName().trim().toLowerCase(Locale.ROOT).equals(lbl)) {
                    score += 10.0;
                }
            }
            if (b != null && raw.baseColor() != null && b.baseColor() != null
                    && raw.baseColor().trim().equalsIgnoreCase(b.baseColor().trim())) {
                score += 4.0;
            }
            int distFeet = BoardHomographyGeometry.openGroundDistanceFeet(s.position(), obs.pos());
            // Strong continuity prior when within typical move reach (<= 60 ft)
            double proximity = Math.max(0.0, 3.0 - (distFeet / 30.0));
            score += proximity;
            if (score > bestScore && score >= 2.0) {
                bestScore = score;
                best = s;
            }
        }
        return best;
    }

    private static CombatCommands.Actor findCombatActor(
            CombatCommands.State state, Long characterId, Long encounterEntryId) {
        for (CombatCommands.Actor actor : state.actors()) {
            if (characterId != null && Objects.equals(actor.characterId(), characterId)) return actor;
            if (encounterEntryId != null && Objects.equals(actor.encounterEntryId(), encounterEntryId)) return actor;
        }
        return null;
    }

    private static Set<SquareMovementGeometry.Cell> buildTraversableCells(
            TacticalBoardSnapshot board, BoardMovementProfile profile) {
        Set<SquareMovementGeometry.Cell> out = new HashSet<>();
        if (profile != null && profile.traversableCells() != null && !profile.traversableCells().isEmpty()) {
            for (Position p : profile.traversableCells()) {
                out.add(new SquareMovementGeometry.Cell(p.x(), p.y()));
            }
            return out;
        }
        String[] rows = board.cells().split("\\n", -1);
        for (int y = 0; y < board.height() && y < rows.length; y++) {
            String row = rows[y];
            for (int x = 0; x < board.width() && x < row.length(); x++) {
                if (row.charAt(x) != '#') {
                    out.add(new SquareMovementGeometry.Cell(x, y));
                }
            }
        }
        return out;
    }

    private static Set<SquareMovementGeometry.Cell> buildDifficultCells(BoardMovementProfile profile) {
        Set<SquareMovementGeometry.Cell> out = new HashSet<>();
        if (profile != null && profile.difficultCells() != null) {
            for (Position p : profile.difficultCells()) {
                out.add(new SquareMovementGeometry.Cell(p.x(), p.y()));
            }
        }
        return out;
    }

    private static String sha256(String text) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private record ResolvedObs(ObservedOccupant raw, Position pos) {}
}
