package ai.elthoria.mobile;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.*;

/**
 * Pure-Java, GraalVM-AOT-safe offline play workspace bridge for {@code elthoria-mobile-aot}:
 * <ul>
 *   <li>Procedural Hex World Atlas generation, persistence, and per-hex editing ({@code hex_map.*})</li>
 *   <li>Pathfinder 1e Hero character vitality sheet ({@code hero.*})</li>
 *   <li>Live Combat / Initiative Tracker ({@code combat.start}, {@code combat.next_turn}, {@code combat.end}, {@code combat.status})</li>
 *   <li>Unified {@code kompile.dashboard.v1} projection ({@code play.dashboard}) matching the web harness HUD</li>
 * </ul>
 */
final class MobilePlayWorkspaceBridge {

    public static final class HexTile {
        public int q;
        public int r;
        public String terrain;
        public String name;
        public String description;
        public String poiType;
        public String region;
        public String faction;
        public boolean explored;
        public String linkedBoardId;
    }

    public static final class HexMapState {
        public String mapId;
        public String title;
        public String campaign;
        public String worldId;
        public int width;
        public int height;
        public int hexScaleMiles = 6;
        public long seed;
        public List<String> regions = new ArrayList<>();
        public List<String> factions = new ArrayList<>();
        public List<HexTile> tiles = new ArrayList<>();
        public String updatedAt;
    }

    public static final class HeroState {
        public String heroId = "hero-1";
        public String name = "Aric Vance";
        public String ancestry = "Human";
        public String className = "Fighter";
        public int level = 3;
        public int currentHp = 28;
        public int maxHp = 28;
        public int ac = 17;
        public int initiativeBonus = 2;
        public int speedFeet = 30;
        public List<String> conditions = new ArrayList<>();
        public String updatedAt;
    }

    public static final class CombatantEntry {
        public String id;
        public String name;
        public int initiative;
        public int currentHp;
        public int maxHp;
        public int ac;
        public boolean player;
        public List<String> conditions = new ArrayList<>();
    }

    public static final class CombatState {
        public boolean active;
        public String encounterName = "Skirmish";
        public int round = 1;
        public int currentTurnIndex = 0;
        public List<CombatantEntry> combatants = new ArrayList<>();
        public String updatedAt;
    }

    private static final String[] REGION_NAMES = {
            "Sunspire Marches", "Mistwood Vale", "Ironcrest Highlands",
            "Ashen Wastes", "Sable Coast", "Silverfen Reach"
    };
    private static final String[] FACTION_NAMES = {
            "Order of the Dawn", "Iron Guild", "Verdant Circle",
            "Cinder Syndicate", "Crown Wardens"
    };
    private static final String[] SETTLEMENT_PREFIXES = {
            "Oak", "Raven", "Iron", "Amber", "Frost", "High", "Stone", "Briar", "Gold", "Storm"
    };
    private static final String[] SETTLEMENT_SUFFIXES = {
            "hold", "watch", "haven", "ford", "keep", "spire", "stead", "bridge", "crossing", "hollow"
    };
    private static final String[] POI_TYPES = {
            "SETTLEMENT", "RUINS", "DUNGEON", "WATCHTOWER", "SHRINE", "CAMP"
    };

    private final Path hexMapsDir;
    private final Path heroFile;
    private final Path combatFile;
    private final ObjectMapper mapper;

    private String lastActiveMapId;

    MobilePlayWorkspaceBridge(Path dataDir, ObjectMapper mapper) throws IOException {
        this.hexMapsDir = dataDir.resolve("hex-maps");
        this.heroFile = dataDir.resolve("active-hero.json");
        this.combatFile = dataDir.resolve("active-combat.json");
        this.mapper = mapper;
        Files.createDirectories(this.hexMapsDir);
    }

    // ────────────────────────── Hex World Atlas ──────────────────────────

    synchronized HexMapState generateHexMap(JsonNode params) throws IOException {
        String mapId = sanitizeId(textOr(params, "mapId", "world-atlas-" + System.currentTimeMillis()));
        String title = textOr(params, "title", textOr(params, "name", "Realm of Elthoria"));
        String campaign = textOr(params, "campaign", "Pathfinder 1e Campaign");
        String worldId = textOr(params, "worldId", null);
        int width = Math.max(5, Math.min(36, intOr(params, "width", 14)));
        int height = Math.max(5, Math.min(28, intOr(params, "height", 10)));
        int scale = Math.max(1, Math.min(100, intOr(params, "hexScaleMiles", 6)));
        long seed = params.hasNonNull("seed") ? params.get("seed").asLong() : System.currentTimeMillis();

        Random rng = new Random(seed);
        HexMapState map = new HexMapState();
        map.mapId = mapId;
        map.title = title;
        map.campaign = campaign;
        map.worldId = worldId;
        map.width = width;
        map.height = height;
        map.hexScaleMiles = scale;
        map.seed = seed;
        map.updatedAt = Instant.now().toString();

        int regionCount = Math.min(REGION_NAMES.length, Math.max(3, (width * height) / 36));
        for (int i = 0; i < regionCount; i++) {
            map.regions.add(REGION_NAMES[i]);
        }
        int factionCount = Math.min(FACTION_NAMES.length, Math.max(3, regionCount));
        for (int i = 0; i < factionCount; i++) {
            map.factions.add(FACTION_NAMES[i]);
        }

        // Smooth value-noise elevation & moisture fields for realistic biome clusters
        double[][] elev = smoothNoiseGrid(width, height, rng);
        double[][] moist = smoothNoiseGrid(width, height, rng);

        int centerQ = width / 2;
        int centerR = height / 2;
        int settlementCount = 0;
        int poiCount = 0;

        for (int r = 0; r < height; r++) {
            for (int q = 0; q < width; q++) {
                HexTile tile = new HexTile();
                tile.q = q;
                tile.r = r;

                // Island falloff near map edges so oceans frame the realm
                double nx = (q - centerQ) / Math.max(1.0, width * 0.52);
                double ny = (r - centerR) / Math.max(1.0, height * 0.52);
                double edgeDist = Math.sqrt(nx * nx + ny * ny);
                double e = elev[r][q] - Math.max(0.0, edgeDist - 0.68) * 0.85;
                double m = moist[r][q];

                tile.terrain = classifyBiome(e, m, r, height);
                int regionIdx = Math.min(regionCount - 1,
                        Math.max(0, (int) (((q / (double) width) + (r / (double) height)) * 0.5 * regionCount)));
                tile.region = map.regions.get(regionIdx);
                tile.faction = map.factions.get(regionIdx % factionCount);

                boolean isLand = !"OCEAN".equals(tile.terrain) && !"COAST".equals(tile.terrain);
                int distFromCenter = Math.abs(q - centerQ) + Math.abs(r - centerR);
                tile.explored = distFromCenter <= 2;

                if (q == centerQ && r == centerR) {
                    tile.terrain = "PLAINS";
                    tile.poiType = "SETTLEMENT";
                    tile.name = "Oakhaven Crossing";
                    tile.description = "Starting frontier town and guildhall along the old king's road.";
                    tile.explored = true;
                    settlementCount++;
                } else if (isLand && rng.nextDouble() < 0.14) {
                    String poi = pickPoi(tile.terrain, rng);
                    tile.poiType = poi;
                    if ("SETTLEMENT".equals(poi)) {
                        tile.name = SETTLEMENT_PREFIXES[rng.nextInt(SETTLEMENT_PREFIXES.length)]
                                + SETTLEMENT_SUFFIXES[rng.nextInt(SETTLEMENT_SUFFIXES.length)];
                        tile.description = "A fortified " + tile.terrain.toLowerCase(Locale.ROOT)
                                + " settlement aligned with the " + tile.faction + ".";
                        settlementCount++;
                    } else {
                        tile.name = describePoiName(poi, tile.terrain, rng);
                        tile.description = "Rumored " + poi.toLowerCase(Locale.ROOT)
                                + " nestled within the " + tile.region + ".";
                        poiCount++;
                    }
                }
                map.tiles.add(tile);
            }
        }

        // Ensure at least a couple of landmarks exist on small maps
        if (settlementCount + poiCount < 3 && map.tiles.size() > 5) {
            HexTile landmark = map.tiles.get(map.tiles.size() / 3);
            landmark.poiType = "DUNGEON";
            landmark.name = "Sunken Barrow";
            landmark.description = "Ancient stone vault echoing with distant drums.";
        }

        saveHexMap(mapId, map);
        this.lastActiveMapId = mapId;
        return map;
    }

    synchronized HexMapState getHexMap(JsonNode params) throws IOException {
        String mapId = textOr(params, "mapId", lastActiveMapId);
        if (mapId == null || mapId.isBlank()) {
            List<Map<String, Object>> all = listHexMaps();
            if (all.isEmpty()) {
                throw new IllegalArgumentException("No hex maps exist yet; call hex_map.generate first");
            }
            mapId = String.valueOf(all.get(0).get("mapId"));
        }
        HexMapState state = loadHexMap(mapId);
        this.lastActiveMapId = state.mapId;
        return state;
    }

    synchronized List<Map<String, Object>> listHexMaps() throws IOException {
        List<Map<String, Object>> out = new ArrayList<>();
        try (var stream = Files.list(hexMapsDir)) {
            List<Path> files = stream.filter(p -> p.getFileName().toString().endsWith(".json")).toList();
            for (Path file : files) {
                try {
                    HexMapState s = mapper.readValue(file.toFile(), HexMapState.class);
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("mapId", s.mapId);
                    item.put("title", s.title);
                    item.put("campaign", s.campaign);
                    item.put("width", s.width);
                    item.put("height", s.height);
                    item.put("updatedAt", s.updatedAt);
                    out.add(item);
                } catch (Exception ignored) {
                }
            }
        }
        out.sort(Comparator.comparing((Map<String, Object> m) -> String.valueOf(m.getOrDefault("updatedAt", "")))
                .reversed());
        return out;
    }

    synchronized HexTile updateHex(JsonNode params) throws IOException {
        String mapId = textOr(params, "mapId", lastActiveMapId);
        if (mapId == null || mapId.isBlank()) {
            throw new IllegalArgumentException("Missing required mapId");
        }
        int q = intOr(params, "q", -1);
        int r = intOr(params, "r", -1);
        HexMapState map = loadHexMap(mapId);
        HexTile target = null;
        for (HexTile t : map.tiles) {
            if (t.q == q && t.r == r) {
                target = t;
                break;
            }
        }
        if (target == null) {
            throw new IllegalArgumentException("Hex (" + q + "," + r + ") out of bounds for map " + mapId);
        }
        if (params.hasNonNull("terrain")) target.terrain = params.get("terrain").asText().trim().toUpperCase(Locale.ROOT);
        if (params.has("name")) target.name = params.get("name").isNull() ? null : params.get("name").asText();
        if (params.has("description")) target.description = params.get("description").isNull() ? null : params.get("description").asText();
        if (params.has("poiType")) target.poiType = params.get("poiType").isNull() ? null : params.get("poiType").asText().trim().toUpperCase(Locale.ROOT);
        if (params.hasNonNull("explored")) target.explored = params.get("explored").asBoolean();
        if (params.has("linkedBoardId")) target.linkedBoardId = params.get("linkedBoardId").isNull() ? null : params.get("linkedBoardId").asText();
        map.updatedAt = Instant.now().toString();
        saveHexMap(mapId, map);
        return target;
    }

    // ────────────────────────── Hero Vitality Sheet ──────────────────────────

    synchronized HeroState getHero() throws IOException {
        if (!Files.isRegularFile(heroFile)) {
            return null;
        }
        return mapper.readValue(heroFile.toFile(), HeroState.class);
    }

    synchronized HeroState upsertHero(JsonNode params) throws IOException {
        HeroState hero = getHero();
        if (hero == null) hero = new HeroState();
        if (params.hasNonNull("heroId")) hero.heroId = sanitizeId(params.get("heroId").asText());
        if (params.hasNonNull("name")) hero.name = params.get("name").asText().trim();
        if (params.hasNonNull("ancestry")) hero.ancestry = params.get("ancestry").asText().trim();
        if (params.hasNonNull("className")) hero.className = params.get("className").asText().trim();
        if (params.hasNonNull("level")) hero.level = Math.max(1, Math.min(20, params.get("level").asInt()));
        if (params.hasNonNull("maxHp")) hero.maxHp = Math.max(1, params.get("maxHp").asInt());
        if (params.hasNonNull("currentHp")) {
            hero.currentHp = Math.max(0, Math.min(hero.maxHp, params.get("currentHp").asInt()));
        } else if (hero.currentHp > hero.maxHp) {
            hero.currentHp = hero.maxHp;
        }
        if (params.hasNonNull("ac")) hero.ac = Math.max(1, params.get("ac").asInt());
        if (params.hasNonNull("initiativeBonus")) hero.initiativeBonus = params.get("initiativeBonus").asInt();
        if (params.hasNonNull("speedFeet")) hero.speedFeet = Math.max(5, params.get("speedFeet").asInt());
        if (params.has("conditions") && params.get("conditions").isArray()) {
            hero.conditions = new ArrayList<>();
            for (JsonNode c : params.get("conditions")) hero.conditions.add(c.asText());
        }
        hero.updatedAt = Instant.now().toString();
        atomicWrite(heroFile, hero);
        return hero;
    }

    synchronized HeroState adjustHeroHp(JsonNode params) throws IOException {
        HeroState hero = getHero();
        if (hero == null) {
            hero = new HeroState();
        }
        if (params.hasNonNull("delta")) {
            hero.currentHp = Math.max(0, Math.min(hero.maxHp, hero.currentHp + params.get("delta").asInt()));
        } else if (params.hasNonNull("currentHp")) {
            hero.currentHp = Math.max(0, Math.min(hero.maxHp, params.get("currentHp").asInt()));
        }
        hero.updatedAt = Instant.now().toString();
        atomicWrite(heroFile, hero);
        return hero;
    }

    // ────────────────────────── Combat / Initiative Tracker ──────────────────────────

    synchronized CombatState getCombat() throws IOException {
        if (!Files.isRegularFile(combatFile)) {
            CombatState idle = new CombatState();
            idle.active = false;
            return idle;
        }
        return mapper.readValue(combatFile.toFile(), CombatState.class);
    }

    synchronized CombatState startCombat(JsonNode params) throws IOException {
        CombatState combat = new CombatState();
        combat.active = true;
        combat.encounterName = textOr(params, "encounterName", textOr(params, "name", "Tabletop Encounter"));
        combat.round = 1;
        combat.currentTurnIndex = 0;
        combat.combatants = new ArrayList<>();

        if (params.has("combatants") && params.get("combatants").isArray() && !params.get("combatants").isEmpty()) {
            int idx = 1;
            for (JsonNode c : params.get("combatants")) {
                CombatantEntry e = new CombatantEntry();
                e.id = textOr(c, "id", "c-" + (idx++));
                e.name = textOr(c, "name", "Combatant " + idx);
                e.initiative = intOr(c, "initiative", 10);
                e.maxHp = Math.max(1, intOr(c, "maxHp", 15));
                e.currentHp = Math.max(0, Math.min(e.maxHp, intOr(c, "currentHp", e.maxHp)));
                e.ac = Math.max(1, intOr(c, "ac", 14));
                e.player = c.hasNonNull("player") && c.get("player").asBoolean();
                combat.combatants.add(e);
            }
        } else {
            HeroState hero = getHero();
            CombatantEntry pc = new CombatantEntry();
            pc.id = hero != null ? hero.heroId : "hero-1";
            pc.name = hero != null ? hero.name : "Aric Vance";
            pc.initiative = 16;
            pc.maxHp = hero != null ? hero.maxHp : 28;
            pc.currentHp = hero != null ? hero.currentHp : 28;
            pc.ac = hero != null ? hero.ac : 17;
            pc.player = true;
            combat.combatants.add(pc);

            CombatantEntry foe = new CombatantEntry();
            foe.id = "foe-1";
            foe.name = "Goblin Raider";
            foe.initiative = 12;
            foe.maxHp = 12;
            foe.currentHp = 12;
            foe.ac = 15;
            foe.player = false;
            combat.combatants.add(foe);
        }

        combat.combatants.sort(Comparator.comparingInt((CombatantEntry e) -> e.initiative).reversed());
        combat.updatedAt = Instant.now().toString();
        atomicWrite(combatFile, combat);
        return combat;
    }

    synchronized CombatState nextTurn() throws IOException {
        CombatState combat = getCombat();
        if (!combat.active || combat.combatants.isEmpty()) {
            throw new IllegalStateException("No active combat encounter");
        }
        combat.currentTurnIndex++;
        if (combat.currentTurnIndex >= combat.combatants.size()) {
            combat.currentTurnIndex = 0;
            combat.round++;
        }
        combat.updatedAt = Instant.now().toString();
        atomicWrite(combatFile, combat);
        return combat;
    }

    synchronized CombatState endCombat() throws IOException {
        CombatState combat = getCombat();
        combat.active = false;
        combat.updatedAt = Instant.now().toString();
        atomicWrite(combatFile, combat);
        return combat;
    }

    // ────────────────────────── Unified kompile.dashboard.v1 ──────────────────────────

    synchronized Map<String, Object> buildPlayDashboard(
            String activeWorldId,
            String worldName,
            Integer worldWeek,
            String activeBoardId,
            String activeBoardName) throws IOException {
        HeroState hero = getHero();
        CombatState combat = getCombat();
        HexMapState activeMap = null;
        if (lastActiveMapId != null) {
            try { activeMap = loadHexMap(lastActiveMapId); } catch (Exception ignored) {}
        }
        if (activeMap == null) {
            List<Map<String, Object>> maps = listHexMaps();
            if (!maps.isEmpty()) {
                try { activeMap = loadHexMap(String.valueOf(maps.get(0).get("mapId"))); } catch (Exception ignored) {}
            }
        }

        Map<String, Object> game = new LinkedHashMap<>();
        game.put("status", activeWorldId != null ? "ACTIVE" : "SETUP");
        game.put("name", worldName != null && !worldName.isBlank() ? worldName : (activeMap != null ? activeMap.campaign : "Elthoria Mobile"));
        game.put("system", "Pathfinder 1e");

        Map<String, Object> character = new LinkedHashMap<>();
        if (hero != null) {
            character.put("status", "ACTIVE");
            character.put("id", hero.heroId);
            character.put("name", hero.name);
            character.put("level", hero.level);
            character.put("ancestry", hero.ancestry + " " + hero.className);
            character.put("currentHp", hero.currentHp);
            character.put("maxHp", hero.maxHp);
            character.put("ac", hero.ac);
            character.put("speedFeet", hero.speedFeet);
        } else {
            character.put("status", "IDLE");
        }

        Map<String, Object> world = new LinkedHashMap<>();
        if (activeWorldId != null && !activeWorldId.isBlank()) {
            world.put("status", "ACTIVE");
            world.put("id", activeWorldId);
            world.put("name", worldName != null ? worldName : activeWorldId);
            world.put("week", worldWeek != null ? worldWeek : 1);
            world.put("season", seasonForWeek(worldWeek != null ? worldWeek : 1));
        } else {
            world.put("status", "IDLE");
        }

        Map<String, Object> scene = new LinkedHashMap<>();
        if (activeBoardName != null && !activeBoardName.isBlank()) {
            scene.put("status", "ACTIVE");
            scene.put("title", activeBoardName);
            scene.put("location", activeMap != null ? activeMap.title : "Tactical Board");
        } else if (activeMap != null) {
            scene.put("status", "ACTIVE");
            scene.put("title", activeMap.title);
            scene.put("location", activeMap.regions.isEmpty() ? "Frontier" : activeMap.regions.get(0));
        } else {
            scene.put("status", "IDLE");
        }

        Map<String, Object> combatMap = new LinkedHashMap<>();
        if (combat.active && !combat.combatants.isEmpty()) {
            int safeIdx = Math.max(0, Math.min(combat.combatants.size() - 1, combat.currentTurnIndex));
            CombatantEntry current = combat.combatants.get(safeIdx);
            combatMap.put("status", "ACTIVE");
            combatMap.put("name", combat.encounterName);
            combatMap.put("round", combat.round);
            combatMap.put("turn", safeIdx + 1);
            combatMap.put("combatants", combat.combatants.size());
            combatMap.put("currentActor", current.name);
            combatMap.put("entries", combat.combatants);
        } else {
            combatMap.put("status", "IDLE");
        }

        Map<String, Object> mapInfo = new LinkedHashMap<>();
        if (activeMap != null || activeBoardId != null) {
            mapInfo.put("status", "ACTIVE");
            if (activeMap != null) {
                mapInfo.put("mapId", activeMap.mapId);
                mapInfo.put("location", activeMap.title);
                mapInfo.put("hex", (activeMap.width / 2) + "," + (activeMap.height / 2));
            }
            if (activeBoardId != null) {
                mapInfo.put("tacticalGridId", activeBoardId);
            }
        } else {
            mapInfo.put("status", "IDLE");
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("schemaVersion", "kompile.dashboard.v1");
        out.put("status", (activeWorldId != null || activeMap != null || hero != null) ? "READY" : "SETUP");
        out.put("title", "Elthoria Play — " + game.get("name"));
        out.put("game", game);
        out.put("character", character);
        out.put("world", world);
        out.put("scene", scene);
        out.put("combat", combatMap);
        out.put("map", mapInfo);
        return out;
    }

    // ────────────────────────── Helpers ──────────────────────────

    private static double[][] smoothNoiseGrid(int width, int height, Random rng) {
        double[][] raw = new double[height][width];
        for (int r = 0; r < height; r++) {
            for (int q = 0; q < width; q++) {
                raw[r][q] = rng.nextDouble();
            }
        }
        double[][] out = new double[height][width];
        for (int pass = 0; pass < 2; pass++) {
            double[][] src = pass == 0 ? raw : out;
            double[][] dst = new double[height][width];
            for (int r = 0; r < height; r++) {
                for (int q = 0; q < width; q++) {
                    double sum = src[r][q] * 2.0;
                    double weight = 2.0;
                    for (int dr = -1; dr <= 1; dr++) {
                        for (int dq = -1; dq <= 1; dq++) {
                            int nr = r + dr, nq = q + dq;
                            if (nr >= 0 && nr < height && nq >= 0 && nq < width) {
                                sum += src[nr][nq];
                                weight += 1.0;
                            }
                        }
                    }
                    dst[r][q] = sum / weight;
                }
            }
            out = dst;
        }
        return out;
    }

    private static String classifyBiome(double elev, double moist, int r, int height) {
        if (elev < 0.24) return "OCEAN";
        if (elev < 0.32) return "COAST";
        if (elev > 0.72) return "MOUNTAIN";
        if (elev > 0.60) return "HILLS";
        if (r == 0 || r == height - 1) return moist > 0.45 ? "TUNDRA" : "HILLS";
        if (moist > 0.68) return elev < 0.45 ? "SWAMP" : "FOREST";
        if (moist > 0.48) return "FOREST";
        if (moist < 0.30) return "DESERT";
        return "PLAINS";
    }

    private static String pickPoi(String terrain, Random rng) {
        if ("MOUNTAIN".equals(terrain) || "HILLS".equals(terrain)) {
            return rng.nextBoolean() ? "DUNGEON" : "WATCHTOWER";
        }
        if ("SWAMP".equals(terrain) || "DESERT".equals(terrain)) {
            return rng.nextBoolean() ? "RUINS" : "SHRINE";
        }
        return POI_TYPES[rng.nextInt(POI_TYPES.length)];
    }

    private static String describePoiName(String poi, String terrain, Random rng) {
        String prefix = SETTLEMENT_PREFIXES[rng.nextInt(SETTLEMENT_PREFIXES.length)];
        return switch (poi) {
            case "DUNGEON" -> prefix + " Catacombs";
            case "RUINS" -> "Ruins of " + prefix + "fall";
            case "WATCHTOWER" -> prefix + " Watch";
            case "SHRINE" -> "Shrine of " + prefix + "light";
            default -> prefix + " Outpost";
        };
    }

    private static String seasonForWeek(int week) {
        int slot = Math.floorMod(week / 13, 4);
        return switch (slot) {
            case 0 -> "Spring";
            case 1 -> "Summer";
            case 2 -> "Autumn";
            default -> "Winter";
        };
    }

    private HexMapState loadHexMap(String mapId) throws IOException {
        Path file = hexMapFile(mapId);
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException("Hex map not found: " + mapId);
        }
        return mapper.readValue(file.toFile(), HexMapState.class);
    }

    private void saveHexMap(String mapId, HexMapState state) throws IOException {
        atomicWrite(hexMapFile(mapId), state);
    }

    private Path hexMapFile(String mapId) {
        return hexMapsDir.resolve(sanitizeId(mapId) + ".json");
    }

    private void atomicWrite(Path file, Object value) throws IOException {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        mapper.writeValue(tmp.toFile(), value);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private static String sanitizeId(String raw) {
        String s = raw == null ? "" : raw.trim().replaceAll("[^A-Za-z0-9._-]", "_");
        return s.isEmpty() ? "default" : s;
    }

    private static String textOr(JsonNode node, String field, String fallback) {
        return node != null && node.hasNonNull(field) && !node.get(field).asText().isBlank()
                ? node.get(field).asText().trim() : fallback;
    }

    private static int intOr(JsonNode node, String field, int fallback) {
        return node != null && node.hasNonNull(field) ? node.get(field).asInt(fallback) : fallback;
    }
}
