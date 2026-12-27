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
        public String color;
        public Integer currentHp;
        public Integer maxHp;
    }

    public static final class MobileRoom {
        public String id;
        public String name;
        public String description;
        public int x;
        public int y;
        public int width;
        public int height;
    }

    public static final class MobileBoardState {
        public String boardId;
        public String name;
        public String biome = "dungeon";
        public int width;
        public int height;
        public int feetPerCell = 5;
        public String cells;
        public boolean fogOfWarEnabled = false;
        public Set<String> revealedCells = new LinkedHashSet<>();
        public List<MobileRoom> rooms = new ArrayList<>();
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
    private String lastActiveBoardId;
    private String lastActiveBoardName;

    MobileBoardVisionBridge(Path dataDir, ObjectMapper mapper) throws IOException {
        this.boardsDir = dataDir.resolve("boards");
        this.mapper = mapper;
        Files.createDirectories(this.boardsDir);
    }

    synchronized String lastActiveBoardId() { return lastActiveBoardId; }
    synchronized String lastActiveBoardName() { return lastActiveBoardName; }

    synchronized Map<String, Object> generateBoard(JsonNode params) throws IOException {
        String biome = textOr(params, "biome", textOr(params, "type", "dungeon")).toLowerCase(Locale.ROOT);
        String boardId = sanitizeId(textOr(params, "boardId", biome + "-" + System.currentTimeMillis()));
        int width = Math.max(8, Math.min(32, intOr(params, "width", 16)));
        int height = Math.max(8, Math.min(28, intOr(params, "height", 12)));
        long seed = params.hasNonNull("seed") ? params.get("seed").asLong() : System.currentTimeMillis();
        boolean fog = params.hasNonNull("fogOfWarEnabled") && params.get("fogOfWarEnabled").asBoolean();
        String worldId = textOr(params, "worldId", null);

        Random rng = new Random(seed);
        char[][] grid = new char[height][width];
        for (int y = 0; y < height; y++) {
            Arrays.fill(grid[y], "wilderness".equals(biome) ? '.' : '#');
        }

        List<MobileRoom> rooms = new ArrayList<>();
        if ("wilderness".equals(biome)) {
            // Scatter trees (#), stream (~), boulders, camp clearing
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if (rng.nextDouble() < 0.14) grid[y][x] = '#';
                }
            }
            int riverX = Math.max(2, Math.min(width - 3, width / 2 + rng.nextInt(3) - 1));
            for (int y = 0; y < height; y++) {
                grid[y][riverX] = '~';
                if (y == height / 2) grid[y][riverX] = 'D'; // Wooden bridge crossing
                riverX = Math.max(1, Math.min(width - 2, riverX + rng.nextInt(3) - 1));
            }
            MobileRoom clearing = new MobileRoom();
            clearing.id = "RM1";
            clearing.name = "Forest Clearing";
            clearing.description = "A mossy glade beside a swift stream crossed by a timber bridge.";
            clearing.x = 1; clearing.y = 1; clearing.width = width - 2; clearing.height = height - 2;
            rooms.add(clearing);
        } else if ("tavern".equals(biome)) {
            for (int y = 1; y < height - 1; y++) {
                for (int x = 1; x < width - 1; x++) grid[y][x] = '.';
            }
            int splitX = Math.max(4, (width * 2) / 3);
            for (int y = 1; y < height - 1; y++) grid[y][splitX] = '#';
            grid[height / 2][splitX] = 'D';
            grid[height - 1][Math.max(2, splitX / 2)] = 'D';
            // Bar counter & hearth pillars
            for (int x = 2; x < Math.min(splitX - 1, 7); x++) grid[2][x] = '#';
            grid[2][Math.min(splitX - 1, 7)] = 'L';
            MobileRoom hall = new MobileRoom();
            hall.id = "RM1"; hall.name = "Common Room";
            hall.description = "Warm hearth, oak tables, and a long ale counter.";
            hall.x = 1; hall.y = 1; hall.width = splitX - 1; hall.height = height - 2;
            rooms.add(hall);
            MobileRoom back = new MobileRoom();
            back.id = "RM2"; back.name = "Cellar & Backroom";
            back.description = "Stacked casks and a narrow stair descending below.";
            back.x = splitX + 1; back.y = 1; back.width = width - splitX - 2; back.height = height - 2;
            rooms.add(back);
            if (width - 2 > splitX) grid[2][width - 2] = 'S';
        } else {
            // Multi-room Dungeon / Cave / Ruins generator with carved corridors, doors, traps, loot, stairs
            int targetRooms = Math.max(3, Math.min(6, (width * height) / 34));
            String[] roomNames = "cave".equals(biome)
                    ? new String[]{"Entrance Grotto", "Echoing Cavern", "Underground Pool", "Fungal Hollow", "Stalactite Vault", "Wyrm Lair"}
                    : "ruins".equals(biome)
                    ? new String[]{"Broken Gatehouse", "Sunken Courtyard", "Shattered Nave", "Collapsed Cloister", "Reliquary", "Overgrown Crypt"}
                    : new String[]{"Entry Antechamber", "Guard Barracks", "Ritual Hall", "Armory Vault", "Prison Cells", "Sanctum"};
            for (int attempt = 0; attempt < 40 && rooms.size() < targetRooms; attempt++) {
                int rw = 3 + rng.nextInt(Math.max(2, Math.min(5, width / 3)));
                int rh = 3 + rng.nextInt(Math.max(2, Math.min(4, height / 3)));
                int rx = 1 + rng.nextInt(Math.max(1, width - rw - 2));
                int ry = 1 + rng.nextInt(Math.max(1, height - rh - 2));
                boolean overlaps = false;
                for (MobileRoom existing : rooms) {
                    if (rx <= existing.x + existing.width && rx + rw >= existing.x - 1
                            && ry <= existing.y + existing.height && ry + rh >= existing.y - 1) {
                        overlaps = true; break;
                    }
                }
                if (overlaps) continue;
                for (int y = ry; y < ry + rh; y++) {
                    for (int x = rx; x < rx + rw; x++) grid[y][x] = '.';
                }
                MobileRoom room = new MobileRoom();
                room.id = "RM" + (rooms.size() + 1);
                room.name = roomNames[rooms.size() % roomNames.length];
                room.description = "A " + (rw * 5) + "×" + (rh * 5) + " ft " + biome + " chamber.";
                room.x = rx; room.y = ry; room.width = rw; room.height = rh;
                if (!rooms.isEmpty()) {
                    MobileRoom prev = rooms.get(rooms.size() - 1);
                    int x1 = prev.x + prev.width / 2, y1 = prev.y + prev.height / 2;
                    int x2 = rx + rw / 2, y2 = ry + rh / 2;
                    int cx = x1;
                    while (cx != x2) {
                        if (grid[y1][cx] == '#') grid[y1][cx] = '.';
                        cx += cx < x2 ? 1 : -1;
                    }
                    int cy = y1;
                    while (cy != y2) {
                        if (grid[cy][x2] == '#') grid[cy][x2] = '.';
                        cy += cy < y2 ? 1 : -1;
                    }
                    if (!"cave".equals(biome) && grid[ry][x2] == '.') {
                        grid[ry][x2] = 'D';
                    }
                }
                rooms.add(room);
            }
            if (rooms.isEmpty()) {
                for (int y = 2; y < height - 2; y++) {
                    for (int x = 2; x < width - 2; x++) grid[y][x] = '.';
                }
                MobileRoom fallback = new MobileRoom();
                fallback.id = "RM1"; fallback.name = "Main Chamber";
                fallback.description = "Carved stone chamber.";
                fallback.x = 2; fallback.y = 2; fallback.width = width - 4; fallback.height = height - 4;
                rooms.add(fallback);
            }
            // Place stairs, loot, trap/water features inside rooms
            MobileRoom last = rooms.get(rooms.size() - 1);
            grid[last.y + last.height / 2][last.x + last.width / 2] = 'S';
            if (rooms.size() >= 2) {
                MobileRoom mid = rooms.get(rooms.size() / 2);
                grid[mid.y + 1][mid.x + 1] = "cave".equals(biome) ? '~' : 'T';
                grid[last.y][last.x] = 'L';
            }
        }

        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < height; y++) {
            if (y > 0) sb.append('\n');
            sb.append(grid[y]);
        }

        MobileBoardState state = new MobileBoardState();
        state.boardId = boardId;
        String prettyBiome = biome.substring(0, 1).toUpperCase(Locale.ROOT) + biome.substring(1);
        state.name = textOr(params, "name", prettyBiome + " Battlemap");
        state.biome = biome;
        state.width = width;
        state.height = height;
        state.feetPerCell = 5;
        state.cells = sb.toString();
        state.fogOfWarEnabled = fog;
        state.rooms = rooms;
        state.worldId = worldId;

        // Place starter Hero token in first room and enemy tokens in later rooms
        MobileRoom startRoom = rooms.get(0);
        int heroX = Math.max(1, Math.min(width - 2, startRoom.x + 1));
        int heroY = Math.max(1, Math.min(height - 2, startRoom.y + 1));
        MobileSubject hero = new MobileSubject();
        hero.id = "pc-hero";
        hero.kind = "CHARACTER";
        hero.name = textOr(params, "heroName", "Aric");
        hero.x = heroX;
        hero.y = heroY;
        hero.speedFeet = 30;
        hero.color = "#3b82f6";
        hero.currentHp = 28;
        hero.maxHp = 28;
        state.subjects.put(hero.id, hero);
        revealAround(state, heroX, heroY, 3);

        MobileRoom foeRoom = rooms.get(rooms.size() - 1);
        int foeX = Math.max(1, Math.min(width - 2, foeRoom.x + foeRoom.width - 1));
        int foeY = Math.max(1, Math.min(height - 2, foeRoom.y + foeRoom.height - 1));
        if (foeX == heroX && foeY == heroY) {
            foeX = Math.max(1, Math.min(width - 2, width - 2));
            foeY = Math.max(1, Math.min(height - 2, height - 2));
        }
        MobileSubject foe = new MobileSubject();
        foe.id = "npc-foe-1";
        foe.kind = "MONSTER";
        foe.name = "cave".equals(biome) ? "Cave Stalker" : "tavern".equals(biome) ? "Cutthroat" : "Goblin Guard";
        foe.x = foeX;
        foe.y = foeY;
        foe.speedFeet = 30;
        foe.color = "#ef4444";
        foe.currentHp = 12;
        foe.maxHp = 12;
        state.subjects.put(foe.id, foe);

        save(boardId, state);
        this.lastActiveBoardId = boardId;
        this.lastActiveBoardName = state.name;
        return boardOverview(state);
    }

    synchronized List<Map<String, Object>> listBoards() throws IOException {
        List<Map<String, Object>> out = new ArrayList<>();
        try (var stream = Files.list(boardsDir)) {
            List<Path> files = stream.filter(p -> p.getFileName().toString().endsWith(".json")).toList();
            for (Path f : files) {
                try {
                    MobileBoardState s = mapper.readValue(f.toFile(), MobileBoardState.class);
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("boardId", s.boardId);
                    item.put("name", s.name);
                    item.put("biome", s.biome);
                    item.put("width", s.width);
                    item.put("height", s.height);
                    item.put("tokenCount", s.subjects.size());
                    out.add(item);
                } catch (Exception ignored) {
                }
            }
        }
        return out;
    }

    synchronized Map<String, Object> moveToken(JsonNode params) throws IOException {
        String boardId = requiredBoardId(params);
        String subjectId = requiredText(params, "subjectId");
        int toX = intOr(params, "x", -1);
        int toY = intOr(params, "y", -1);
        MobileBoardState state = load(boardId);
        if (toX < 0 || toX >= state.width || toY < 0 || toY >= state.height) {
            throw new IllegalArgumentException("Target (" + toX + "," + toY + ") out of bounds");
        }
        MobileSubject subject = state.subjects.get(subjectId);
        if (subject == null) {
            throw new IllegalArgumentException("Unknown token subjectId: " + subjectId);
        }
        Position from = new Position(subject.x, subject.y);
        Position to = new Position(toX, toY);
        Set<SquareMovementGeometry.Cell> traversable = buildTraversable(state);
        Set<SquareMovementGeometry.Cell> occupied = new HashSet<>();
        for (MobileSubject other : state.subjects.values()) {
            if (!other.id.equals(subjectId)) occupied.add(new SquareMovementGeometry.Cell(other.x, other.y));
        }
        Optional<List<Position>> pathOpt = shortestPath5Ft(state.width, state.height, from, to, traversable, occupied);
        int distFeet;
        boolean legal;
        List<Position> path = pathOpt.orElse(List.of());
        if (pathOpt.isPresent()) {
            List<SquareMovementGeometry.Cell> cellsPath = path.stream()
                    .map(p -> new SquareMovementGeometry.Cell(p.x(), p.y())).toList();
            distFeet = SquareMovementGeometry.evaluate(
                    state.width, state.height, cellsPath, traversable, occupied, 0, 1_000).distanceInFeet();
            legal = subject.speedFeet == null || distFeet <= subject.speedFeet;
        } else {
            distFeet = openDistanceFeet(from, to);
            legal = false;
        }
        boolean allowBlocked = params.hasNonNull("force") && params.get("force").asBoolean();
        if (!pathOpt.isPresent() && !allowBlocked) {
            throw new IllegalArgumentException("Target cell is blocked or occupied");
        }
        subject.x = toX;
        subject.y = toY;
        state.revision++;
        if ("CHARACTER".equalsIgnoreCase(subject.kind)) {
            revealAround(state, toX, toY, 3);
        }
        save(boardId, state);
        this.lastActiveBoardId = boardId;
        this.lastActiveBoardName = state.name;
        Map<String, Object> res = boardOverview(state);
        res.put("movedSubjectId", subjectId);
        res.put("distanceFeet", distFeet);
        res.put("withinSpeed", legal);
        res.put("path", path);
        return res;
    }

    synchronized Map<String, Object> toggleFog(JsonNode params) throws IOException {
        String boardId = requiredBoardId(params);
        MobileBoardState state = load(boardId);
        if (params.hasNonNull("enabled")) {
            state.fogOfWarEnabled = params.get("enabled").asBoolean();
        } else {
            state.fogOfWarEnabled = !state.fogOfWarEnabled;
        }
        if (params.hasNonNull("revealX") && params.hasNonNull("revealY")) {
            int radius = Math.max(1, Math.min(8, intOr(params, "radius", 3)));
            revealAround(state, params.get("revealX").asInt(), params.get("revealY").asInt(), radius);
        }
        state.revision++;
        save(boardId, state);
        return boardOverview(state);
    }

    private static void revealAround(MobileBoardState state, int cx, int cy, int radius) {
        if (state.revealedCells == null) state.revealedCells = new LinkedHashSet<>();
        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                int nx = cx + dx, ny = cy + dy;
                if (nx >= 0 && nx < state.width && ny >= 0 && ny < state.height && dx * dx + dy * dy <= radius * radius + 1) {
                    state.revealedCells.add(nx + "," + ny);
                }
            }
        }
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
        out.put("biome", s.biome);
        out.put("width", s.width);
        out.put("height", s.height);
        out.put("feetPerCell", s.feetPerCell);
        out.put("cells", s.cells);
        out.put("fogOfWarEnabled", s.fogOfWarEnabled);
        out.put("revealedCells", s.revealedCells != null ? new ArrayList<>(s.revealedCells) : List.of());
        out.put("rooms", s.rooms != null ? s.rooms : List.of());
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
