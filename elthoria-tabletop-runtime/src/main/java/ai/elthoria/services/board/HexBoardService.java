package ai.elthoria.services.board;

import ai.elthoria.contracts.board.HexBoardCommand;
import ai.elthoria.contracts.board.HexBoardResult;
import ai.elthoria.contracts.board.HexBoardSnapshot;
import ai.elthoria.models.HexCampaignMapEntity;
import ai.elthoria.models.Game;
import ai.elthoria.repositories.HexCampaignMapRepository;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Authoritative local GM-host adapter, NOT a remotely authenticated multiplayer API.
 * Campaign ownership is an isolation check, not proof of caller identity. Both transports must
 * remain inside the trusted host boundary. No caller audience can enable private projection.
 * Only explicit terrain edits are supported; no movement, turns, combat, or tactical validation.
 * Clients poll revisioned snapshots. No pre-commit notifications are emitted.
 */
@Service
public class HexBoardService {
    private static final int MAX_MAP_CHARS = 2_000_000;
    private static final int MAX_AXIS = 512;
    private static final int MAX_TILES = 65_536;
    private static final int MAX_RECEIPTS = 64;
    private static final Pattern COORDINATE = Pattern.compile("(0|[1-9][0-9]{0,2}),(0|[1-9][0-9]{0,2})");
    private static final Map<String, String> TERRAIN_NAMES = Map.ofEntries(
            Map.entry("P", "plains"), Map.entry("F", "forest"), Map.entry("M", "mountain"),
            Map.entry("H", "hills"), Map.entry("D", "desert"), Map.entry("S", "swamp"),
            Map.entry("W", "water"), Map.entry("R", "river"), Map.entry("T", "tundra"),
            Map.entry("J", "jungle"), Map.entry("C", "city"), Map.entry("V", "village"),
            Map.entry("r", "ruins"), Map.entry("d", "dungeon"), Map.entry("X", "special"), Map.entry(".", "road"));
    private static final Pattern COMMAND_ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]{0,127}");
    private final HexCampaignMapRepository maps;
    private final ObjectMapper json;
    private final TransactionTemplate reads;
    private final TransactionTemplate writes;

    public HexBoardService(HexCampaignMapRepository maps, ObjectMapper json, PlatformTransactionManager manager) {
        this.maps = maps;
        this.json = json.copy().enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
        this.reads = new TransactionTemplate(manager);
        this.reads.setReadOnly(true);
        this.writes = new TransactionTemplate(manager);
    }

    public HexBoardSnapshot get(long mapId, Long campaignId) {
        validateOwnerIds(mapId, campaignId);
        return reads.execute(status -> {
            HexCampaignMapEntity map = owned(maps.findById(mapId).orElse(null), campaignId);
            return snapshot(map, parse(map));
        });
    }

    /**
     * Receipts survive process restart and are scoped to a map. Exact retained retries return the
     * CURRENT snapshot without another write (including after later edits). The last 64 hashes
     * are retained; evicted requests fail the revision check, never reapply. This is not event history.
     */
    public HexBoardResult apply(long mapId, HexBoardCommand command) {
        validate(command, mapId);
        try {
            return writes.execute(status -> {
                HexCampaignMapEntity map = owned(maps.findByIdForBoardUpdate(mapId).orElse(null), command.campaignId());
                Board board = parse(map);
                Map<String, String> receipts = receipts(map);
                String hash = digest(encode(command));
                String previous = receipts.get(command.commandId());
                if (previous != null) {
                    if (!previous.equals(hash)) throw conflict("command_id_reused", "Command id was used with a different request");
                    return result(command, snapshot(map, board));
                }
                if (!revision(map).equals(command.expectedRevision())) {
                    throw conflict("stale_revision", "Reload the board before editing");
                }
                int[] xy = coordinate(command.coordinate());
                if (xy[0] >= board.width || xy[1] >= board.height) throw invalid("Unknown coordinate");
                // The grid and a location's type both feed legacy loaders; keep them consistent.
                String code = terrainCode(command.terrain());
                ((ArrayNode) board.grid.get(xy[1])).set(xy[0], json.getNodeFactory().textNode(code));
                ObjectNode location = board.locations.get(command.coordinate());
                if (location != null) location.put("type", terrainName(code));
                String encoded = encode(board.root);
                if (encoded.length() > MAX_MAP_CHARS) throw invalid("Edited map exceeds size limit");
                map.setMapData(encoded);
                receipts.put(command.commandId(), hash);
                while (receipts.size() > MAX_RECEIPTS) receipts.remove(receipts.keySet().iterator().next());
                map.setBoardCommandReceipts(encode(receipts));
                maps.saveAndFlush(map); // version must be incremented before producing the detached revision
                return result(command, snapshot(map, board));
            });
        } catch (ConcurrencyFailureException e) {
            throw conflict("concurrent_write", "Board changed concurrently; reload before editing");
        }
    }

    /** Metadata for legacy authoring; omitted fields retain the existing values. */
    public record LegacyMapMetadata(String title, String campaign, Integer width, Integer height, Game game) { }

    /**
     * Whole-document authoring uses the SAME row lock as board commands. Reloading an entity and
     * relying on @Version alone would otherwise accept a stale caller document with a fresh version.
     * Deliberately does not parse/project a board: historical documents need not have board topology.
     */
    public HexCampaignMapEntity replaceLegacyMap(Long mapId, Object expectedRevision,
                                                Map<String, Object> mapData, LegacyMapMetadata metadata) {
        if (mapId != null) {
            if (mapId <= 0) throw invalid("Positive map id is required");
            if (expectedRevision == null || expectedRevision instanceof String text && text.isBlank()) {
                throw conflict("revision_required", "A loaded board revision is required; reload the map before saving");
            }
            if (!(expectedRevision instanceof String text) || text.length() > 200) {
                throw invalid("Invalid board revision");
            }
            if (mapData.containsKey("boardRevision") && !Objects.equals(expectedRevision, mapData.get("boardRevision"))) {
                throw conflict("conflicting_revision", "boardRevision and expected_revision must match exactly");
            }
        }
        Map<String, Object> persistedData = new LinkedHashMap<>(mapData);
        persistedData.remove("boardRevision"); // transport concurrency token, never part of persisted mapData
        String raw = encode(persistedData);
        try {
            return writes.execute(status -> {
                HexCampaignMapEntity map;
                if (mapId == null) {
                    map = new HexCampaignMapEntity();
                    map.setTitle("Untitled Map");
                    map.setGame(metadata.game());
                } else {
                    map = maps.findByIdForBoardUpdate(mapId).orElseThrow(() ->
                            new HexBoardException(404, "map_not_found", "Hex campaign map not found"));
                    if (!revision(map).equals(expectedRevision)) {
                        throw conflict("stale_revision", "Reload the map before saving");
                    }
                    // Replacement is not an ownership-transfer API. Omitted game retains the relation.
                    if (metadata.game() != null && (map.getGame() == null
                            || !Objects.equals(map.getGame().getId(), metadata.game().getId()))) {
                        throw new HexBoardException(404, "board_not_found", "Map not found in campaign");
                    }
                }
                if (metadata.title() != null) map.setTitle(metadata.title());
                if (metadata.campaign() != null) map.setCampaign(metadata.campaign());
                if (metadata.width() != null) map.setWidth(metadata.width());
                if (metadata.height() != null) map.setHeight(metadata.height());
                map.setMapData(raw);
                // Keep durable command receipts outside caller data, including on ordinary saves.
                return maps.saveAndFlush(map);
            });
        } catch (ConcurrencyFailureException e) {
            throw conflict("concurrent_write", "Map changed concurrently; reload before saving");
        }
    }

    private HexBoardResult result(HexBoardCommand command, HexBoardSnapshot snapshot) {
        return new HexBoardResult(HexBoardResult.SCHEMA_VERSION, command.commandId(), snapshot);
    }

    private void validate(HexBoardCommand c, long mapId) {
        if (c == null) throw invalid("Command is required");
        validateOwnerIds(mapId, c.campaignId());
        if (!HexBoardCommand.SCHEMA_VERSION.equals(c.schemaVersion())) throw invalid("Unsupported command schema");
        if (c.expectedRevision() == null || c.expectedRevision().isBlank() || c.expectedRevision().length() > 200) {
            throw invalid("expectedRevision is required");
        }
        if (c.commandId() == null || !COMMAND_ID.matcher(c.commandId()).matches()) throw invalid("Invalid commandId");
        if (!"set_terrain".equals(c.type())) throw invalid("Unsupported command type");
        coordinate(c.coordinate());
        if (c.terrain() == null || (!TERRAIN_NAMES.containsKey(c.terrain()) && !TERRAIN_NAMES.containsValue(c.terrain()))) {
            throw invalid("Terrain edit must use a supported legacy code or canonical terrain name");
        }
    }

    private void validateOwnerIds(long mapId, Long campaignId) {
        if (mapId <= 0 || campaignId == null || campaignId <= 0) throw invalid("Positive mapId and campaignId are required");
    }

    private HexCampaignMapEntity owned(HexCampaignMapEntity map, Long campaignId) {
        if (map == null || map.getGame() == null || !Objects.equals(map.getGame().getId(), campaignId)) {
            throw new HexBoardException(404, "board_not_found", "Board not found in campaign");
        }
        return map;
    }

    private Board parse(HexCampaignMapEntity map) {
        if (map.getMapData() == null || map.getMapData().length() > MAX_MAP_CHARS) throw invalid("Invalid map size");
        try {
            JsonNode node = json.readTree(map.getMapData());
            if (!(node instanceof ObjectNode root)) throw invalid("Map must be an object");
            JsonNode definition = root.path("mapDefinition");
            String topology = switch (definition.path("coordinateSystem").asText("")) {
                case "odd-r", "offset-odd-r" -> "odd-r";
                case "odd-q", "offset-odd-q" -> "odd-q";
                default -> throw invalid("Unsupported coordinate system");
            };
            int width = dimension(definition.get("width"));
            int height = dimension(definition.get("height"));
            if ((long) width * height > MAX_TILES) throw invalid("Too many tiles");
            if (!(root.get("hexGrid") instanceof ArrayNode grid) || grid.size() != height) {
                throw invalid("hexGrid height does not match mapDefinition");
            }
            for (JsonNode row : grid) {
                if (!row.isArray() || row.size() != width) throw invalid("hexGrid must be rectangular and match width");
                for (JsonNode cell : row) if (!cell.isTextual() || cell.textValue().length() > 64 || cell.textValue().isBlank()) {
                    throw invalid("Invalid terrain cell");
                }
            }
            Map<String, ObjectNode> locations = new LinkedHashMap<>();
            JsonNode rawLocations = root.get("locations");
            if (rawLocations != null && !rawLocations.isNull()) {
                if (!rawLocations.isArray() || rawLocations.size() > MAX_TILES) throw invalid("Invalid locations");
                for (JsonNode loc : rawLocations) {
                    if (!(loc instanceof ObjectNode object) || !loc.path("coordinate").isTextual()) throw invalid("Invalid location coordinate");
                    String key = loc.get("coordinate").textValue();
                    int[] xy = coordinate(key);
                    if (xy[0] >= width || xy[1] >= height || locations.putIfAbsent(key, object) != null) {
                        throw invalid("Out-of-bounds or duplicate location coordinate");
                    }
                }
            }
            return new Board(root, grid, width, height, topology, locations);
        } catch (HexBoardException e) {
            throw e;
        } catch (Exception e) {
            throw invalid("Malformed persisted hex map");
        }
    }

    private int dimension(JsonNode value) {
        if (value == null || !value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() < 1 || value.intValue() > MAX_AXIS) {
            throw invalid("Map dimensions must be integers from 1 to 512");
        }
        return value.intValue();
    }

    private int[] coordinate(String coordinate) {
        if (coordinate == null || !COORDINATE.matcher(coordinate).matches()) throw invalid("Coordinate must be canonical x,y");
        String[] parts = coordinate.split(",");
        return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
    }

    private HexBoardSnapshot snapshot(HexCampaignMapEntity map, Board board) {
        List<HexBoardSnapshot.Tile> tiles = new ArrayList<>(board.width * board.height);
        for (int y = 0; y < board.height; y++) {
            for (int x = 0; x < board.width; x++) {
                String coordinate = x + "," + y;
                ObjectNode location = board.locations.get(coordinate);
                String name = null;
                if (location != null && location.path("playerVisible").isBoolean() && location.path("playerVisible").booleanValue()) {
                    JsonNode value = location.get("name");
                    if (value != null && value.isTextual() && value.textValue().length() <= 256) name = value.textValue();
                }
                String terrain = board.grid.get(y).get(x).textValue();
                // Only the public terrain token is used; private location types/notes are not projected.
                tiles.add(new HexBoardSnapshot.Tile(coordinate, x, y, terrainName(terrain), name));
            }
        }
        return new HexBoardSnapshot(HexBoardSnapshot.SCHEMA_VERSION, map.getId(), map.getGame().getId(),
                revision(map), map.getTitle(), board.topology, tiles);
    }

    private static String terrainName(String value) {
        if (TERRAIN_NAMES.containsValue(value)) return value;
        return TERRAIN_NAMES.getOrDefault(value, "unknown");
    }

    private static String terrainCode(String value) {
        // Preserve legacy single-character codes; normalize the renderer's standard terrain names.
        return TERRAIN_NAMES.entrySet().stream().filter(entry -> entry.getValue().equals(value))
                .map(Map.Entry::getKey).findFirst().orElse(value);
    }

    /** Opaque token for a loaded raw document; no strict board projection or game is required. */
    public String revision(HexCampaignMapEntity map) {
        // Raw map writes (even outside this service) invalidate clients, without projecting private fields.
        Object gameId = map.getGame() == null ? "" : map.getGame().getId();
        return map.getBoardVersion() + "-" + digest(encode(List.of(map.getId(), gameId,
                Objects.toString(map.getTitle(), ""), Objects.toString(map.getMapData(), ""))));
    }

    private Map<String, String> receipts(HexCampaignMapEntity map) {
        Map<String, String> result = new LinkedHashMap<>();
        String raw = map.getBoardCommandReceipts();
        if (raw == null || raw.isBlank()) return result;
        if (raw.length() > 32_768) throw invalid("Invalid command receipts");
        try {
            JsonNode node = json.readTree(raw);
            if (!node.isObject() || node.size() > MAX_RECEIPTS) throw invalid("Invalid command receipts");
            node.fields().forEachRemaining(entry -> {
                if (!COMMAND_ID.matcher(entry.getKey()).matches() || !entry.getValue().isTextual()
                        || !entry.getValue().textValue().matches("[0-9a-f]{64}")) throw invalid("Invalid command receipts");
                result.put(entry.getKey(), entry.getValue().textValue());
            });
            return result;
        } catch (HexBoardException e) { throw e;
        } catch (Exception e) { throw invalid("Invalid command receipts"); }
    }

    private String encode(Object value) {
        try { return json.writeValueAsString(value); }
        catch (Exception e) { throw invalid("Cannot encode board data"); }
    }

    private static String digest(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    private static HexBoardException invalid(String message) { return new HexBoardException(400, "invalid_board", message); }
    private static HexBoardException conflict(String code, String message) { return new HexBoardException(409, code, message); }
    private record Board(ObjectNode root, ArrayNode grid, int width, int height, String topology,
                         Map<String, ObjectNode> locations) { }
}
