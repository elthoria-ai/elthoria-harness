package ai.elthoria.mobile;

import ai.elthoria.contracts.board.BoardCalibrationProfile;
import ai.elthoria.contracts.board.BoardCalibrationProfile.PixelPoint;
import ai.elthoria.contracts.board.BoardVisionContracts.*;
import static ai.elthoria.contracts.board.BoardVisionContracts.COMMIT_SCHEMA;
import static ai.elthoria.contracts.board.BoardVisionContracts.PROPOSAL_SCHEMA;
import static ai.elthoria.contracts.board.BoardVisionContracts.SESSION_LOG_SCHEMA;
import ai.elthoria.contracts.board.MiniVisualBinding;
import ai.elthoria.contracts.board.TacticalBoardSnapshot.Position;
import ai.elthoria.rules.SquareMovementGeometry;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

/**
 * Pure-Java, zero-AWT on-device 5-ft square board calibration, miniature tracking,
 * homography projection, Pathfinder 5/10/5 path validation, and session logging for
 * {@code elthoria-mobile-aot} (Android arm64-v8a / iOS arm64 + Simulator).
 */
final class MobileBoardVisionBridge {

    @FunctionalInterface
    interface WorldObservationSink {
        boolean recordMove(String worldId, String worldSimEntityId, String displayName,
                           String subjectId, Position to, int distanceFeet,
                           double confidence, String playerUtterance) throws IOException;
    }

    public static final class MobileSubject {
        public String id;
        public String kind;
        public String name;
        public int x;
        public int y;
        public Integer speedFeet;
    }

    public static final class MobileBoardState {
        public String boardId;
        public String name;
        public int width;
        public int height;
        public int feetPerCell = 5;
        public String cells;
        public long revision = 1L;
        public String worldId;
        public Map<String, MobileSubject> subjects = new LinkedHashMap<>();
        public BoardCalibrationProfile calibration;
        public Map<String, MiniVisualBinding> minis = new LinkedHashMap<>();
        public Map<String, BoardSyncProposal> proposals = new LinkedHashMap<>();
        public List<SessionLogEntry> sessionLog = new ArrayList<>();
        public long nextSequence = 1L;
    }

    private final Path boardsDir;
    private final ObjectMapper mapper;

    MobileBoardVisionBridge(Path dataDir, ObjectMapper mapper) throws IOException {
        this.boardsDir = dataDir.resolve("boards");
        this.mapper = mapper;
        Files.createDirectories(this.boardsDir);
    }

    synchronized Map<String, Object> createBoard(JsonNode params) throws IOException {
        String boardId = sanitizeId(textOr(params, "boardId", "board-" + System.currentTimeMillis()));
        int width = Math.max(1, Math.min(128, intOr(params, "width", 8)));
        int height = Math.max(1, Math.min(128, intOr(params, "height", 6)));
        String cells = textOr(params, "cells", defaultOpenCells(width, height));

        MobileBoardState state = new MobileBoardState();
        state.boardId = boardId;
        state.name = textOr(params, "name", boardId);
        state.width = width;
        state.height = height;
        state.feetPerCell = 5;
        state.cells = cells;
        state.worldId = textOr(params, "worldId", null);

        if (params.has("subjects") && params.get("subjects").isArray()) {
            for (JsonNode s : params.get("subjects")) {
                MobileSubject ms = new MobileSubject();
                ms.id = requiredText(s, "id");
                ms.kind = textOr(s, "kind", "CHARACTER");
                ms.name = textOr(s, "name", ms.id);
                ms.x = intOr(s, "x", 0);
                ms.y = intOr(s, "y", 0);
                ms.speedFeet = s.hasNonNull("speedFeet") ? s.get("speedFeet").asInt() : 30;
                state.subjects.put(ms.id, ms);
            }
        }
        save(boardId, state);
        return boardOverview(state);
    }

    synchronized Map<String, Object> getBoard(JsonNode params) throws IOException {
        return boardOverview(load(requiredBoardId(params)));
    }

    synchronized BoardCalibrationProfile calibrate(JsonNode params) throws IOException {
        String boardId = requiredBoardId(params);
        MobileBoardState state = load(boardId);
        int feet = intOr(params, "feetPerCell", 5);
        if (feet != 5) throw new IllegalArgumentException("Standard tabletop scale requires feetPerCell = 5");
        List<PixelPoint> corners = parseCorners(params.get("corners"));
        double[] h = solveHomography(corners, gridCorners(state.width, state.height));
        if (h.length != 9) throw new IllegalStateException("Homography solve failed");
        String digest = sha256(boardId + ":" + state.width + "x" + state.height + ":" + corners);
        BoardCalibrationProfile profile = new BoardCalibrationProfile(
                BoardCalibrationProfile.SCHEMA_VERSION,
                Math.abs((long) boardId.hashCode()),
                1L,
                textOr(params, "sourceKind", "MOBILE_PHONE"),
                state.width,
                state.height,
                5,
                corners,
                null,
                digest);
        state.calibration = profile;
        save(boardId, state);
        return profile;
    }

    synchronized MiniVisualBinding registerMini(JsonNode params) throws IOException {
        String boardId = requiredBoardId(params);
        MobileBoardState state = load(boardId);
        String subjectId = requiredText(params, "subjectId");
        MobileSubject subject = state.subjects.get(subjectId);
        if (subject == null) {
            throw new IllegalArgumentException("Unknown subjectId '" + subjectId + "' on board " + boardId);
        }
        if (params.hasNonNull("speedFeet")) {
            subject.speedFeet = params.get("speedFeet").asInt();
        }
        String miniId = textOr(params, "miniId", "mini:" + subjectId);
        MiniVisualBinding binding = new MiniVisualBinding(
                MiniVisualBinding.SCHEMA_VERSION,
                miniId,
                subjectId,
                textOr(params, "displayName", subject.name),
                params.hasNonNull("characterId") ? params.get("characterId").asLong() : null,
                params.hasNonNull("encounterEntryId") ? params.get("encounterEntryId").asLong() : null,
                textOr(params, "stealthNpcId", null),
                textOr(params, "worldSimEntityId", null),
                params.hasNonNull("worldSimulationId") ? params.get("worldSimulationId").asLong() : null,
                textOr(params, "sizeClass", "MEDIUM"),
                textOr(params, "baseColor", null),
                textOr(params, "baseTag", null),
                textOr(params, "visualCue", null),
                textOr(params, "referenceImagePath", null));
        state.minis.put(miniId, binding);
        save(boardId, state);
        return binding;
    }

    synchronized Map<String, Object> listMinis(JsonNode params) throws IOException {
        MobileBoardState state = load(requiredBoardId(params));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("boardId", state.boardId);
        out.put("calibration", state.calibration);
        out.put("minis", new ArrayList<>(state.minis.values()));
        return out;
    }

    synchronized BoardSyncProposal observe(JsonNode params) throws IOException {
        String boardId = requiredBoardId(params);
        MobileBoardState state = load(boardId);
        String mode = textOr(params, "mode", "ROLEPLAY").toUpperCase(Locale.ROOT);
        String replayFrameId = textOr(params, "replayFrameId", null);
        String utterance = textOr(params, "playerUtterance", null);
        double[] p2g = state.calibration != null
                ? solveHomography(state.calibration.corners(), gridCorners(state.width, state.height))
                : null;

        Map<String, MiniVisualBinding> bySubject = new LinkedHashMap<>();
        Map<String, MiniVisualBinding> byMini = new LinkedHashMap<>();
        for (MiniVisualBinding b : state.minis.values()) {
            bySubject.put(b.subjectId(), b);
            byMini.put(b.miniId(), b);
        }

        Set<SquareMovementGeometry.Cell> traversable = buildTraversable(state);
        Set<SquareMovementGeometry.Cell> allOccupied = new HashSet<>();
        for (MobileSubject s : state.subjects.values()) {
            allOccupied.add(new SquareMovementGeometry.Cell(s.x, s.y));
        }

        List<PlannedBoardDelta> deltas = new ArrayList<>();
        List<ObservedOccupant> unmatched = new ArrayList<>();
        Set<String> claimed = new HashSet<>();
        int deltaCounter = 1;
        int moveCount = 0;
        int illegalCount = 0;
        int ambiguousCount = 0;

        JsonNode occArray = params.get("occupants");
        if (occArray != null && occArray.isArray()) {
            for (JsonNode n : occArray) {
                ObservedOccupant raw = new ObservedOccupant(
                        n.hasNonNull("cellX") ? n.get("cellX").asInt() : null,
                        n.hasNonNull("cellY") ? n.get("cellY").asInt() : null,
                        n.hasNonNull("pixelX") ? n.get("pixelX").asDouble() : null,
                        n.hasNonNull("pixelY") ? n.get("pixelY").asDouble() : null,
                        textOr(n, "matchedMiniId", null),
                        textOr(n, "matchedSubjectId", null),
                        textOr(n, "label", null),
                        textOr(n, "baseColor", null),
                        textOr(n, "baseTag", null),
                        textOr(n, "visualDescription", null),
                        n.hasNonNull("confidence") ? n.get("confidence").asDouble() : 0.9,
                        n.hasNonNull("occluded") && n.get("occluded").asBoolean());

                Integer cx = raw.cellX();
                Integer cy = raw.cellY();
                if ((cx == null || cy == null) && raw.pixelX() != null && raw.pixelY() != null && p2g != null) {
                    double[] gp = applyHomography(p2g, raw.pixelX(), raw.pixelY());
                    cx = (int) Math.floor(gp[0]);
                    cy = (int) Math.floor(gp[1]);
                }
                if (cx == null || cy == null || cx < 0 || cx >= state.width || cy < 0 || cy >= state.height) {
                    unmatched.add(raw);
                    continue;
                }
                Position to = new Position(cx, cy);
                MobileSubject subject = matchSubject(raw, to, state.subjects.values(), bySubject, byMini, claimed);
                if (subject == null) {
                    unmatched.add(raw);
                    continue;
                }
                claimed.add(subject.id);
                MiniVisualBinding binding = bySubject.get(subject.id);
                String displayName = binding != null ? binding.displayName() : subject.name;
                Position from = new Position(subject.x, subject.y);
                if (raw.occluded()) {
                    ambiguousCount++;
                    deltas.add(new PlannedBoardDelta(
                            "d-" + (deltaCounter++), "OCCLUDED", subject.id,
                            binding != null ? binding.miniId() : null, displayName,
                            from, to, List.of(), 0, 0, raw.confidence(), false,
                            "Mini occluded; re-capture before committing", "REVIEW_REQUIRED",
                            binding != null ? binding.characterId() : null,
                            binding != null ? binding.encounterEntryId() : null,
                            binding != null ? binding.stealthNpcId() : null,
                            binding != null ? binding.worldSimEntityId() : null,
                            binding != null ? binding.worldSimulationId() : null));
                    continue;
                }
                if (from.equals(to)) continue;

                moveCount++;
                Set<SquareMovementGeometry.Cell> occNoSelf = new HashSet<>(allOccupied);
                occNoSelf.remove(new SquareMovementGeometry.Cell(from.x(), from.y()));

                Optional<List<Position>> pathOpt = shortestPath5Ft(
                        state.width, state.height, from, to, traversable, occNoSelf);
                int distFeet;
                int diags = 0;
                boolean legal;
                String ruleIssue = null;
                List<Position> path = pathOpt.orElse(List.of());
                if (pathOpt.isPresent()) {
                    List<SquareMovementGeometry.Cell> cellsPath = path.stream()
                            .map(p -> new SquareMovementGeometry.Cell(p.x(), p.y())).toList();
                    SquareMovementGeometry.Result eval = SquareMovementGeometry.evaluate(
                            state.width, state.height, cellsPath, traversable, occNoSelf, 0, 1_000);
                    distFeet = eval.distanceInFeet();
                    diags = eval.diagonalSteps();
                    legal = true;
                    if ("COMBAT".equals(mode) && subject.speedFeet != null && distFeet > subject.speedFeet) {
                        legal = false;
                        ruleIssue = displayName + " moved " + distFeet + " ft, exceeding speed allowance of "
                                + subject.speedFeet + " ft";
                    }
                } else {
                    distFeet = openDistanceFeet(from, to);
                    legal = false;
                    ruleIssue = "No legal unobstructed 5-ft square path to destination";
                }
                if (!legal) illegalCount++;
                else if (raw.confidence() < 0.80) ambiguousCount++;

                deltas.add(new PlannedBoardDelta(
                        "d-" + (deltaCounter++), "MOVE", subject.id,
                        binding != null ? binding.miniId() : null, displayName,
                        from, to, path, distFeet, diags, raw.confidence(), legal, ruleIssue,
                        legal ? ("COMBAT".equals(mode) ? "COMBAT_PC_MOVE" : "TACTICAL_BOARD_MOVE") : "REVIEW_REQUIRED",
                        binding != null ? binding.characterId() : null,
                        binding != null ? binding.encounterEntryId() : null,
                        binding != null ? binding.stealthNpcId() : null,
                        binding != null ? binding.worldSimEntityId() : null,
                        binding != null ? binding.worldSimulationId() : null));
            }
        }

        boolean autoEligible = !deltas.isEmpty() && illegalCount == 0 && ambiguousCount == 0 && unmatched.isEmpty();
        String proposalId = "mbsync-" + UUID.randomUUID().toString().substring(0, 12);
        BoardSyncProposal proposal = new BoardSyncProposal(
                PROPOSAL_SCHEMA, proposalId, Math.abs((long) boardId.hashCode()), 1L,
                "rev-" + state.revision, mode, null, null, null, 5,
                replayFrameId, utterance, deltas, unmatched,
                moveCount, illegalCount, ambiguousCount, autoEligible,
                String.format("Mobile %s | %d move(s), %d illegal, %d ambiguous", mode, moveCount, illegalCount, ambiguousCount));
        state.proposals.put(proposalId, proposal);
        save(boardId, state);
        return proposal;
    }

    synchronized BoardSyncCommitResult commit(JsonNode params, WorldObservationSink worldSink) throws IOException {
        String boardId = requiredBoardId(params);
        String proposalId = requiredText(params, "proposalId");
        MobileBoardState state = load(boardId);
        BoardSyncProposal proposal = state.proposals.get(proposalId);
        if (proposal == null) {
            throw new IllegalArgumentException("Unknown proposalId: " + proposalId);
        }
        Set<String> approved = null;
        if (params.has("approvedDeltaIds") && params.get("approvedDeltaIds").isArray()) {
            approved = new HashSet<>();
            for (JsonNode id : params.get("approvedDeltaIds")) approved.add(id.asText());
        }
        boolean syncWorld = !params.has("syncWorldSim") || params.get("syncWorldSim").asBoolean(true);
        String worldId = textOr(params, "worldId", state.worldId);
        String beforeRev = "rev-" + state.revision;

        List<AppliedDeltaOutcome> applied = new ArrayList<>();
        List<AppliedDeltaOutcome> rejected = new ArrayList<>();
        int worldSimCommitted = 0;

        for (PlannedBoardDelta d : proposal.deltas()) {
            if (approved != null && !approved.contains(d.deltaId())) continue;
            if (!"MOVE".equals(d.kind()) || !d.legal()) {
                rejected.add(new AppliedDeltaOutcome(d.deltaId(), d.subjectId(), d.displayName(),
                        d.executionTarget(), false, null, d.distanceFeet(),
                        d.ruleIssue() != null ? d.ruleIssue() : "Move requires review"));
                continue;
            }
            MobileSubject subject = state.subjects.get(d.subjectId());
            if (subject == null) {
                rejected.add(new AppliedDeltaOutcome(d.deltaId(), d.subjectId(), d.displayName(),
                        d.executionTarget(), false, null, d.distanceFeet(), "Subject no longer exists"));
                continue;
            }
            subject.x = d.to().x();
            subject.y = d.to().y();
            state.revision++;
            String cmdId = "mvision-" + proposalId + "-" + d.deltaId();
            applied.add(new AppliedDeltaOutcome(d.deltaId(), d.subjectId(), d.displayName(),
                    d.executionTarget(), true, cmdId, d.distanceFeet(),
                    "Moved " + d.distanceFeet() + " ft -> (" + d.to().x() + "," + d.to().y() + ")"));

            if (syncWorld && worldSink != null && worldId != null && !worldId.isBlank()
                    && d.worldSimEntityId() != null && !d.worldSimEntityId().isBlank()) {
                if (worldSink.recordMove(worldId, d.worldSimEntityId(), d.displayName(), d.subjectId(),
                        d.to(), d.distanceFeet(), d.confidence(), proposal.playerUtterance())) {
                    worldSimCommitted++;
                }
            }
        }

        String afterRev = "rev-" + state.revision;
        String summary = String.format("Committed %d move(s), rejected %d, %d world-sim observation(s)",
                applied.size(), rejected.size(), worldSimCommitted);
        state.sessionLog.add(new SessionLogEntry(
                state.nextSequence++, Instant.now().toString(), proposalId, proposal.resolvedMode(),
                beforeRev, afterRev, proposal.replayFrameId(), proposal.playerUtterance(),
                null, applied.size(), rejected.size(), worldSimCommitted, summary));
        save(boardId, state);

        return new BoardSyncCommitResult(
                COMMIT_SCHEMA, proposalId, Math.abs((long) boardId.hashCode()), 1L,
                proposal.resolvedMode(), beforeRev, afterRev, proposal.replayFrameId(),
                applied, rejected, List.of(), null, worldSimCommitted, summary);
    }

    synchronized Map<String, Object> sessionLog(JsonNode params) throws IOException {
        MobileBoardState state = load(requiredBoardId(params));
        int limit = Math.max(1, Math.min(200, intOr(params, "limit", 50)));
        int from = Math.max(0, state.sessionLog.size() - limit);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("schemaVersion", SESSION_LOG_SCHEMA);
        out.put("boardId", state.boardId);
        out.put("entries", new ArrayList<>(state.sessionLog.subList(from, state.sessionLog.size())));
        return out;
    }

    private static Map<String, Object> boardOverview(MobileBoardState s) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("boardId", s.boardId);
        out.put("name", s.name);
        out.put("width", s.width);
        out.put("height", s.height);
        out.put("feetPerCell", s.feetPerCell);
        out.put("revision", "rev-" + s.revision);
        out.put("worldId", s.worldId);
        out.put("calibrated", s.calibration != null);
        out.put("subjects", new ArrayList<>(s.subjects.values()));
        out.put("miniCount", s.minis.size());
        return out;
    }

    private MobileBoardState load(String boardId) throws IOException {
        Path file = boardFile(boardId);
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException("Board not found: " + boardId);
        }
        return mapper.readValue(file.toFile(), MobileBoardState.class);
    }

    private void save(String boardId, MobileBoardState state) throws IOException {
        Path file = boardFile(boardId);
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        mapper.writeValue(tmp.toFile(), state);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private Path boardFile(String boardId) {
        return boardsDir.resolve(sanitizeId(boardId) + ".json");
    }

    private static MobileSubject matchSubject(
            ObservedOccupant raw, Position pos, Collection<MobileSubject> subjects,
            Map<String, MiniVisualBinding> bySubject, Map<String, MiniVisualBinding> byMini, Set<String> claimed) {
        if (raw.matchedSubjectId() != null) {
            for (MobileSubject s : subjects) if (s.id.equals(raw.matchedSubjectId()) && !claimed.contains(s.id)) return s;
        }
        if (raw.matchedMiniId() != null) {
            MiniVisualBinding b = byMini.get(raw.matchedMiniId());
            if (b != null && !claimed.contains(b.subjectId())) {
                for (MobileSubject s : subjects) if (s.id.equals(b.subjectId())) return s;
            }
        }
        if (raw.baseTag() != null && !raw.baseTag().isBlank()) {
            for (MobileSubject s : subjects) {
                if (claimed.contains(s.id)) continue;
                MiniVisualBinding b = bySubject.get(s.id);
                if (b != null && b.baseTag() != null && b.baseTag().equalsIgnoreCase(raw.baseTag().trim())) return s;
            }
        }
        MobileSubject best = null;
        double bestScore = -1.0;
        for (MobileSubject s : subjects) {
            if (claimed.contains(s.id)) continue;
            MiniVisualBinding b = bySubject.get(s.id);
            double score = 0.0;
            if (raw.label() != null && (raw.label().equalsIgnoreCase(s.name) || raw.label().equalsIgnoreCase(s.id))) {
                score += 10.0;
            }
            if (b != null && raw.baseColor() != null && b.baseColor() != null
                    && raw.baseColor().equalsIgnoreCase(b.baseColor())) {
                score += 4.0;
            }
            int dist = openDistanceFeet(new Position(s.x, s.y), pos);
            score += Math.max(0.0, 3.0 - dist / 30.0);
            if (score > bestScore && score >= 2.0) {
                bestScore = score;
                best = s;
            }
        }
        return best;
    }

    private static Optional<List<Position>> shortestPath5Ft(
            int width, int height, Position from, Position to,
            Set<SquareMovementGeometry.Cell> traversable, Set<SquareMovementGeometry.Cell> occupied) {
        SquareMovementGeometry.Cell start = new SquareMovementGeometry.Cell(from.x(), from.y());
        SquareMovementGeometry.Cell goal = new SquareMovementGeometry.Cell(to.x(), to.y());
        if (!traversable.contains(start) || !traversable.contains(goal) || occupied.contains(goal)) {
            return Optional.empty();
        }
        record Key(int x, int y, int parity) {}
        record Node(int x, int y, int parity, int cost) {}
        Map<Key, Integer> dist = new HashMap<>();
        Map<Key, Key> parent = new HashMap<>();
        PriorityQueue<Node> pq = new PriorityQueue<>(Comparator.comparingInt(Node::cost));
        Key sk = new Key(start.x(), start.y(), 0);
        dist.put(sk, 0);
        pq.add(new Node(start.x(), start.y(), 0, 0));
        int[][] dirs = {{1,0},{-1,0},{0,1},{0,-1},{1,1},{1,-1},{-1,1},{-1,-1}};
        Key goalKey = null;
        while (!pq.isEmpty()) {
            Node cur = pq.poll();
            Key ck = new Key(cur.x, cur.y, cur.parity);
            if (cur.cost > dist.getOrDefault(ck, Integer.MAX_VALUE)) continue;
            if (cur.x == goal.x() && cur.y == goal.y()) { goalKey = ck; break; }
            for (int[] d : dirs) {
                int nx = cur.x + d[0], ny = cur.y + d[1];
                if (nx < 0 || nx >= width || ny < 0 || ny >= height) continue;
                SquareMovementGeometry.Cell nc = new SquareMovementGeometry.Cell(nx, ny);
                if (!traversable.contains(nc) || occupied.contains(nc)) continue;
                boolean diag = d[0] != 0 && d[1] != 0;
                if (diag) {
                    var c1 = new SquareMovementGeometry.Cell(cur.x, ny);
                    var c2 = new SquareMovementGeometry.Cell(nx, cur.y);
                    if (!traversable.contains(c1) || occupied.contains(c1)
                            || !traversable.contains(c2) || occupied.contains(c2)) continue;
                }
                int step = diag ? (cur.parity == 0 ? 5 : 10) : 5;
                int np = diag ? 1 - cur.parity : cur.parity;
                int ncost = cur.cost + step;
                if (ncost > 1_000) continue;
                Key nk = new Key(nx, ny, np);
                if (ncost < dist.getOrDefault(nk, Integer.MAX_VALUE)) {
                    dist.put(nk, ncost);
                    parent.put(nk, ck);
                    pq.add(new Node(nx, ny, np, ncost));
                }
            }
        }
        if (goalKey == null) return Optional.empty();
        LinkedList<Position> path = new LinkedList<>();
        Key k = goalKey;
        while (k != null) {
            path.addFirst(new Position(k.x, k.y));
            k = parent.get(k);
        }
        return Optional.of(List.copyOf(path));
    }

    private static Set<SquareMovementGeometry.Cell> buildTraversable(MobileBoardState state) {
        Set<SquareMovementGeometry.Cell> out = new HashSet<>();
        String[] rows = state.cells.split("\\n", -1);
        for (int y = 0; y < state.height && y < rows.length; y++) {
            for (int x = 0; x < state.width && x < rows[y].length(); x++) {
                if (rows[y].charAt(x) != '#') out.add(new SquareMovementGeometry.Cell(x, y));
            }
        }
        return out;
    }

    private static int openDistanceFeet(Position a, Position b) {
        int dx = Math.abs(a.x() - b.x()), dy = Math.abs(a.y() - b.y());
        int diag = Math.min(dx, dy);
        return (Math.max(dx, dy) - diag + diag + diag / 2) * 5;
    }

    private static List<PixelPoint> gridCorners(int w, int h) {
        return List.of(new PixelPoint(0, 0), new PixelPoint(w, 0), new PixelPoint(w, h), new PixelPoint(0, h));
    }

    private static List<PixelPoint> parseCorners(JsonNode node) {
        if (node == null || !node.isArray() || node.size() != 4) {
            throw new IllegalArgumentException("corners must be a 4-element array of {x, y}");
        }
        List<PixelPoint> out = new ArrayList<>(4);
        for (JsonNode c : node) out.add(new PixelPoint(c.get("x").asDouble(), c.get("y").asDouble()));
        return out;
    }

    private static double[] applyHomography(double[] h, double x, double y) {
        double w = h[6] * x + h[7] * y + h[8];
        return new double[]{(h[0] * x + h[1] * y + h[2]) / w, (h[3] * x + h[4] * y + h[5]) / w};
    }

    private static double[] solveHomography(List<PixelPoint> src, List<PixelPoint> dst) {
        double[][] a = new double[8][9];
        for (int i = 0; i < 4; i++) {
            double x = src.get(i).x(), y = src.get(i).y(), u = dst.get(i).x(), v = dst.get(i).y();
            int r1 = i * 2, r2 = r1 + 1;
            a[r1][0] = x; a[r1][1] = y; a[r1][2] = 1; a[r1][6] = -u * x; a[r1][7] = -u * y; a[r1][8] = u;
            a[r2][3] = x; a[r2][4] = y; a[r2][5] = 1; a[r2][6] = -v * x; a[r2][7] = -v * y; a[r2][8] = v;
        }
        for (int col = 0; col < 8; col++) {
            int pivot = col;
            for (int r = col + 1; r < 8; r++) if (Math.abs(a[r][col]) > Math.abs(a[pivot][col])) pivot = r;
            if (Math.abs(a[pivot][col]) < 1e-10) throw new IllegalArgumentException("Degenerate calibration corners");
            double[] tmp = a[col]; a[col] = a[pivot]; a[pivot] = tmp;
            double diag = a[col][col];
            for (int c = col; c <= 8; c++) a[col][c] /= diag;
            for (int r = 0; r < 8; r++) {
                if (r == col) continue;
                double f = a[r][col];
                for (int c = col; c <= 8; c++) a[r][c] -= f * a[col][c];
            }
        }
        return new double[]{a[0][8], a[1][8], a[2][8], a[3][8], a[4][8], a[5][8], a[6][8], a[7][8], 1.0};
    }

    private static String defaultOpenCells(int w, int h) {
        String row = ".".repeat(w);
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < h; y++) {
            if (y > 0) sb.append('\n');
            sb.append(row);
        }
        return sb.toString();
    }

    private static String requiredBoardId(JsonNode params) { return sanitizeId(requiredText(params, "boardId")); }
    private static String sanitizeId(String raw) { return raw.replaceAll("[^A-Za-z0-9._-]", "_"); }
    private static String requiredText(JsonNode n, String key) {
        if (n == null || !n.hasNonNull(key) || n.get(key).asText().isBlank()) {
            throw new IllegalArgumentException(key + " is required");
        }
        return n.get(key).asText().trim();
    }
    private static String textOr(JsonNode n, String key, String def) {
        return (n != null && n.hasNonNull(key) && !n.get(key).asText().isBlank()) ? n.get(key).asText().trim() : def;
    }
    private static int intOr(JsonNode n, String key, int def) {
        return (n != null && n.hasNonNull(key)) ? n.get(key).asInt(def) : def;
    }
    private static String sha256(String s) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(h.length * 2);
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
