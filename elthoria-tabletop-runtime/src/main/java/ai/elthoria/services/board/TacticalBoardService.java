package ai.elthoria.services.board;

import ai.elthoria.contracts.board.TacticalBoardCommand;
import ai.elthoria.contracts.board.TacticalBoardResult;
import ai.elthoria.contracts.board.TacticalBoardSnapshot;
import ai.elthoria.contracts.board.BoardPerceptionProfile;
import ai.elthoria.contracts.board.BoardMovementProfile;
import ai.elthoria.rules.SquareMovementGeometry;
import javax.persistence.LockModeType;
import ai.elthoria.gameplay.stealth.SquarePerceptionGeometry;
import ai.elthoria.gameplay.stealth.SquarePerceptionGeometry.Cell;
import ai.elthoria.contracts.board.TacticalBoardSnapshot.*;
import ai.elthoria.models.Game;
import ai.elthoria.models.SavedGrid;
import ai.elthoria.repositories.SavedGridRepository;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.fasterxml.jackson.databind.cfg.CoercionInputShape;
import com.fasterxml.jackson.databind.type.LogicalType;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Trusted-local GM board editing, not combat movement, pathfinding, LOS or authorization.
 * SavedGrid.gridData is the sole canonical board. Never publishes uncommitted state to drafts.
 */
@Service
public class TacticalBoardService {
    private static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final Pattern KEY = Pattern.compile("\\(?(-?[0-9]+),\\s*(-?[0-9]+)\\)?");
    private final SavedGridRepository grids;
    private final ObjectMapper json;
    private final TransactionTemplate reads;
    private final TransactionTemplate writes;
    @PersistenceContext private EntityManager entityManager;

    public TacticalBoardService(SavedGridRepository grids, ObjectMapper json, PlatformTransactionManager manager) {
        this.grids = grids;
        this.json = json.copy().enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
        this.json.setConfig(this.json.getDeserializationConfig().without(MapperFeature.ALLOW_COERCION_OF_SCALARS)
                .without(DeserializationFeature.ACCEPT_FLOAT_AS_INT).with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES));
        this.json.coercionConfigFor(LogicalType.Textual).setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.Float, CoercionAction.Fail).setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail);
        reads = new TransactionTemplate(manager); reads.setReadOnly(true);
        writes = new TransactionTemplate(manager);
    }

    public TacticalBoardSnapshot get(long savedGridId, Long campaignId) {
        ids(savedGridId, campaignId);
        return reads.execute(tx -> {
            SavedGrid row = owned(grids.findById(savedGridId).orElse(null), campaignId, false);
            if (!row.isTacticalManaged()) throw conflict("activation_required", "Activate the saved grid before reading its tactical board");
            return snapshot(row, parse(row));
        });
    }

    public TacticalBoardResult apply(long savedGridId, TacticalBoardCommand command) {
        validate(savedGridId, command);
        try {
            return writes.execute(tx -> {
                SavedGrid row = owned(grids.findByIdForBoardUpdate(savedGridId).orElse(null), command.campaignId(), true);
                ObjectNode raw = parse(row);
                LinkedHashMap<String, String> receipts = receipts(row);
                String hash = digest(encode(command));
                if (receipts.containsKey(command.commandId())) {
                    if (!receipts.get(command.commandId()).equals(hash))
                        throw conflict("command_id_reused", "Command id was used with a different request");
                    return result(command, snapshot(row, raw)); // retained retry returns CURRENT state, no write
                }
                if (!row.getBoardRevision().equals(command.expectedRevision()))
                    throw conflict("stale_revision", "Reload the saved grid before editing");
                int width = dimension(raw.get("width")), height = dimension(raw.get("height"));
                if ((long) width * height > 65_536) throw invalid("Grid area exceeds the board limit");
                List<Actor> actors = actors(raw, width, height);
                if ("activate".equals(command.type())) {
                    Layout layout = normalize(command.layout());
                    String base = command.baseCells();
                    if (base == null && raw.hasNonNull("baseCells")) base = text(raw.get("baseCells"), "baseCells");
                    if (base == null) {
                        if (hasOverlays(raw)) throw conflict("base_cells_required", "Legacy overlays obscure terrain; supply explicit baseCells");
                        base = text(raw.get("cells"), "cells");
                    }
                    base = cells(base, width, height);
                    // Validate every source section before adopting it; raw mechanics remain untouched.
                    validateLayers(raw);
                    Game owner = entityManager.find(Game.class, command.campaignId());
                    if (owner == null) throw missing();
                    raw.put("cells", base); raw.put("baseCells", base); raw.put("gridType", layout.gridType());
                    ObjectNode config = raw.hasNonNull("gridConfig") ? (ObjectNode) raw.get("gridConfig") : json.createObjectNode();
                    config.put("gridType", layout.gridType());
                    if ("square".equals(layout.gridType())) config.remove("hexOrientation");
                    else config.put("hexOrientation", "hex-flat".equals(layout.gridType()) ? "flat" : "pointy");
                    if (layout.offsetType() == null) config.remove("offsetType"); else config.put("offsetType", layout.offsetType());
                    raw.set("gridConfig", config);
                    row.setGame(owner); row.setTacticalManaged(true);
                    row.setWidth(width); row.setHeight(height);
                    raw.remove(List.of("perceptionProfile", "perceptionTerrainDigest", "movementProfile", "movementTerrainDigest"));
                } else if ("configure-movement".equals(command.type())) {
                    if (!row.isTacticalManaged()) throw conflict("activation_required", "Activate the saved grid before configuring movement");
                    Board board = board(row, raw);
                    validateMovementProfile(command.movementProfile(), board, actors);
                    raw.set("movementProfile", json.valueToTree(command.movementProfile()));
                    raw.put("movementTerrainDigest", terrainDigest(raw));
                } else if ("configure-perception".equals(command.type())) {
                    if (!row.isTacticalManaged()) throw conflict("activation_required", "Activate the saved grid before configuring perception");
                    Board board = board(row, raw);
                    validateProfile(command.perceptionProfile(), board, actors);
                    raw.set("perceptionProfile", json.valueToTree(command.perceptionProfile()));
                    raw.put("perceptionTerrainDigest", terrainDigest(raw));
                } else {
                    if (!row.isTacticalManaged()) throw conflict("activation_required", "Activate the saved grid before moving entities");
                    Board board = board(row, raw);
                    Position from = position(command.from(), width, height), to = position(command.to(), width, height);
                    Actor actor = actors.stream().filter(a -> a.id.equals(command.subjectId())).findFirst()
                            .orElseThrow(() -> invalid("Unknown entity id"));
                    if (!actor.position.equals(from)) throw conflict("subject_changed", "Entity is not at the expected position");
                    if (board.cells.split("\\n", -1)[to.y()].charAt(to.x()) == '#') throw invalid("Destination is a wall");
                    if (actors.stream().anyMatch(a -> !a.id.equals(actor.id) && a.position.equals(to)))
                        throw conflict("occupied", "Destination is occupied by another entity");
                    ObjectNode dictionary = (ObjectNode) raw.get("entities");
                    dictionary.remove(actor.key);
                    ObjectNode actorPosition = (ObjectNode) actor.data.get("position");
                    actorPosition.put("x", to.x()); actorPosition.put("y", to.y());
                    String newKey = actor.key.startsWith("(") ? "(" + to.x() + "," + to.y() + ")" : to.x() + "," + to.y();
                    dictionary.set(newKey, actor.data);
                }
                String serialized = encode(raw);
                size(serialized);
                row.setGridData(serialized);
                receipts.put(command.commandId(), hash);
                while (receipts.size() > 64) receipts.remove(receipts.keySet().iterator().next());
                row.setBoardCommandReceipts(encode(receipts));
                grids.saveAndFlush(row);
                return result(command, snapshot(row, raw));
            });
        } catch (ConcurrencyFailureException | javax.persistence.OptimisticLockException e) {
            throw conflict("stale_revision", "Reload the saved grid before editing");
        }
    }

    /** Revision-bound evidence from the canonical board; caller retains the transaction through its roll. */
    public SightEvidence perception(long savedGridId, Long campaignId, String expectedRevision,
                                     long characterId, String stealthNpcId) {
        ids(savedGridId, campaignId);
        if (expectedRevision == null || expectedRevision.isBlank() || expectedRevision.length() > 200) {
            throw invalid("A board revision is required for perception");
        }
        return writes.execute(tx -> {
            SavedGrid row = owned(grids.findByIdForBoardUpdate(savedGridId).orElse(null), campaignId, false);
            if (!row.isTacticalManaged()) throw conflict("activation_required", "Activate the saved board first");
            requireRevision(row, expectedRevision);
            ObjectNode raw = parse(row);
            Board board = board(row, raw);
            List<Actor> actors = actors(raw, board.width, board.height);
            BoardPerceptionProfile profile = profile(raw, board, actors);
            if (profile == null) throw conflict("perception_configuration_required",
                    "Configure physical scale, actor bindings and opaque cells for the current terrain first");
            String observerId = profile.bindings().stream().filter(b -> Objects.equals(b.characterId(), characterId))
                    .map(BoardPerceptionProfile.Binding::subjectId).findFirst()
                    .orElseThrow(() -> invalid("Observer has no board binding"));
            String targetId = profile.bindings().stream().filter(b -> Objects.equals(b.stealthNpcId(), stealthNpcId))
                    .map(BoardPerceptionProfile.Binding::subjectId).findFirst()
                    .orElseThrow(() -> invalid("Stealth NPC has no board binding"));
            Actor observer = actors.stream().filter(a -> a.id.equals(observerId)).findFirst().orElseThrow();
            Actor target = actors.stream().filter(a -> a.id.equals(targetId)).findFirst().orElseThrow();
            Set<Cell> opaque = new HashSet<>();
            profile.opaqueCells().forEach(p -> opaque.add(new Cell(p.x(), p.y())));
            String[] terrain = board.cells.split("\\n");
            for (int y = 0; y < board.height; y++) for (int x = 0; x < board.width; x++) {
                if (terrain[y].charAt(x) == '#') opaque.add(new Cell(x, y));
            }
            var sight = SquarePerceptionGeometry.evaluate(board.width, board.height,
                    new Cell(observer.position.x(), observer.position.y()), new Cell(target.position.x(), target.position.y()),
                    profile.feetPerCell(), opaque);
            return new SightEvidence(savedGridId, row.getBoardRevision(), profile.sightModel(), observerId,
                    targetId, sight.distanceInFeet(), sight.blocked(), sight.blockers());
        });
    }

    public record SightEvidence(long savedGridId, String revision, String sightModel, String observerSubjectId,
                                 String targetSubjectId, int distanceInFeet, boolean blocked, List<Cell> blockers) {}

    /** Joins the caller's combat transaction. No editor receipt/eviction can replace the durable combat receipt. */
    public MovementEvidence moveForCombat(long savedGridId, Long campaignId, String expectedRevision,
            String subjectId, Long characterId, Long encounterEntryId, List<Position> path,
            int allowanceFeet, int priorDiagonalParity) {
        ids(savedGridId, campaignId);
        return writes.execute(tx -> {
            // A locking query can compare a preloaded entity's old version before refresh is reached.
            SavedGrid row = grids.findById(savedGridId).orElseThrow(TacticalBoardService::missing);
            entityManager.refresh(row, LockModeType.PESSIMISTIC_WRITE);
            owned(row, campaignId, false);
            if (!row.isTacticalManaged()) throw conflict("activation_required", "Activate the saved grid before combat movement");
            if (!row.getBoardRevision().equals(expectedRevision)) throw conflict("stale_revision", "The board changed; reload before moving");
            ObjectNode raw = parse(row); Board board = board(row, raw);
            List<Actor> actors = actors(raw, board.width, board.height);
            BoardMovementProfile profile = movementProfile(raw, board, actors);
            if (profile == null) throw conflict("movement_configuration_required", "Configure ordinary terrain and explicit combat bindings first");
            var binding = profile.bindings().stream().filter(b -> Objects.equals(b.subjectId(), subjectId)
                    && Objects.equals(b.characterId(), characterId) && Objects.equals(b.encounterEntryId(), encounterEntryId))
                    .findFirst().orElseThrow(() -> invalid("Board subject is not explicitly bound to this combatant identity"));
            Actor actor = actors.stream().filter(a -> a.id.equals(binding.subjectId())).findFirst().orElseThrow();
            if (path == null || path.size() < 2 || path.size() > 201 || !actor.position.equals(path.get(0)))
                throw conflict("subject_changed", "Supply a bounded path starting at the current subject position");
            Set<SquareMovementGeometry.Cell> traversable = new HashSet<>(), occupied = new HashSet<>(), difficult = new HashSet<>();
            profile.traversableCells().forEach(p -> traversable.add(movementCell(p)));
            if (profile.difficultCells() != null) profile.difficultCells().forEach(p -> difficult.add(movementCell(p)));
            actors.stream().filter(a -> !a.id.equals(actor.id)).forEach(a -> occupied.add(movementCell(a.position)));
            SquareMovementGeometry.Result evaluated;
            try {
                evaluated = SquareMovementGeometry.evaluate(board.width, board.height,
                        path.stream().map(TacticalBoardService::movementCell).toList(), traversable, occupied, difficult,
                        priorDiagonalParity, allowanceFeet);
            } catch (IllegalArgumentException error) { throw invalid(error.getMessage()); }
            Position to = path.get(path.size() - 1);
            ObjectNode dictionary = (ObjectNode) raw.get("entities"); dictionary.remove(actor.key);
            ObjectNode actorPosition = (ObjectNode) actor.data.get("position");
            actorPosition.put("x", to.x()); actorPosition.put("y", to.y());
            String key = actor.key.startsWith("(") ? "(" + to.x() + "," + to.y() + ")" : to.x() + "," + to.y();
            dictionary.set(key, actor.data);
            String serialized = encode(raw); size(serialized); row.setGridData(serialized); grids.saveAndFlush(row);
            return new MovementEvidence(savedGridId, expectedRevision, row.getBoardRevision(), subjectId,
                    List.copyOf(path), evaluated.distanceInFeet(), evaluated.diagonalSteps(), priorDiagonalParity, allowanceFeet);
        });
    }

    public record MovementEvidence(long savedGridId, String beforeBoardRevision, String boardRevision,
            String subjectId, List<Position> path, int distanceInFeet, int diagonalSteps,
            int priorDiagonalParity, int allowanceFeet) {}

    private static SquareMovementGeometry.Cell movementCell(Position position) {
        if (position == null || position.x() == null || position.y() == null) throw invalid("Path positions require integer coordinates");
        return new SquareMovementGeometry.Cell(position.x(), position.y());
    }

    private void validateMovementProfile(BoardMovementProfile profile, Board board, List<Actor> actors) {
        if (profile == null || (!BoardMovementProfile.MOVEMENT_MODEL.equals(profile.movementModel())
                && !BoardMovementProfile.TERRAIN_MOVEMENT_MODEL.equals(profile.movementModel()))
                || !"square".equals(board.layout.gridType()) || profile.feetPerCell() != 5
                || profile.bindings() == null || profile.bindings().isEmpty() || profile.bindings().size() > actors.size()
                || profile.traversableCells() == null || profile.traversableCells().isEmpty()
                || profile.traversableCells().size() > board.width * board.height)
            throw invalid("Explicit single-cell ordinary ground model, five-foot scale, bindings and traversable cells required");
        Set<String> subjects = new HashSet<>(), identities = new HashSet<>();
        Set<String> present = new HashSet<>(); actors.forEach(a -> present.add(a.id));
        for (var binding : profile.bindings()) {
            if (binding == null || !present.contains(binding.subjectId()) || !subjects.add(binding.subjectId())
                    || (binding.characterId() == null) == (binding.encounterEntryId() == null))
                throw invalid("Each movement binding requires one present subject and one explicit combatant identity");
            Long identity = binding.characterId() == null ? binding.encounterEntryId() : binding.characterId();
            if (identity < 1 || identity > 9_007_199_254_740_991L || !identities.add(
                    (binding.characterId() == null ? "instance:" : "pc:") + identity))
                throw invalid("Movement binding identity must be unique and a positive safe integer");
        }
        Set<Position> cells = new HashSet<>(); String[] terrain = board.cells.split("\\n");
        for (Position p : profile.traversableCells()) {
            position(p, board.width, board.height);
            if (!cells.add(p) || terrain[p.y()].charAt(p.x()) == '#') throw invalid("Traversable cells cannot repeat or include canonical walls");
        }
        if (BoardMovementProfile.MOVEMENT_MODEL.equals(profile.movementModel())) {
            if (profile.difficultCells() != null) throw invalid("Movement v1 cannot declare difficult terrain; use v2");
        } else {
            if (profile.difficultCells() == null || profile.difficultCells().size() > cells.size()) {
                throw invalid("Movement v2 requires an explicit bounded difficultCells array");
            }
            Set<Position> difficult = new HashSet<>();
            for (Position p : profile.difficultCells()) {
                position(p, board.width, board.height);
                if (!cells.contains(p) || !difficult.add(p)) {
                    throw invalid("Difficult cells must be unique traversable cells");
                }
            }
        }
    }

    private BoardMovementProfile movementProfile(ObjectNode raw, Board board, List<Actor> actors) {
        if (!raw.hasNonNull("movementProfile") || !raw.hasNonNull("movementTerrainDigest")
                || !terrainDigest(raw).equals(raw.path("movementTerrainDigest").asText())) return null;
        try {
            BoardMovementProfile profile = json.treeToValue(raw.get("movementProfile"), BoardMovementProfile.class);
            validateMovementProfile(profile, board, actors); return profile;
        } catch (TacticalBoardException error) { throw error; }
        catch (Exception error) { throw invalid("Invalid stored movement profile"); }
    }

    private void validateProfile(BoardPerceptionProfile profile, Board board, List<Actor> actors) {
        if (profile == null || !BoardPerceptionProfile.SIGHT_MODEL.equals(profile.sightModel())
                || !"square".equals(board.layout.gridType()) || profile.feetPerCell() < 1 || profile.feetPerCell() > 100
                || profile.bindings() == null || profile.bindings().isEmpty() || profile.bindings().size() > actors.size()
                || profile.opaqueCells() == null || profile.opaqueCells().size() > board.width * board.height) {
            throw invalid("Explicit square-point sight model, scale, bindings and opaque cells are required");
        }
        Set<String> subjectIds = new HashSet<>(), identities = new HashSet<>();
        Set<String> present = new HashSet<>(); actors.forEach(a -> present.add(a.id));
        for (BoardPerceptionProfile.Binding binding : profile.bindings()) {
            if (binding == null || !present.contains(binding.subjectId()) || !subjectIds.add(binding.subjectId())
                    || (binding.characterId() == null) == (binding.stealthNpcId() == null)) throw invalid("Invalid or duplicate board actor binding");
            if (binding.characterId() != null && (binding.characterId() < 1 || binding.characterId() > 9_007_199_254_740_991L))
                throw invalid("Character binding requires a positive safe integer");
            if (binding.stealthNpcId() != null && (binding.stealthNpcId().isBlank() || binding.stealthNpcId().length() > 256))
                throw invalid("Stealth NPC binding requires a bounded id");
            if (!identities.add(binding.characterId() != null ? "pc:" + binding.characterId() : "stealth:" + binding.stealthNpcId()))
                throw invalid("An actor may have only one board subject");
        }
        Set<Position> seen = new HashSet<>();
        for (Position opaque : profile.opaqueCells()) {
            position(opaque, board.width, board.height);
            if (!seen.add(opaque)) throw invalid("Duplicate opaque cell");
        }
    }

    private BoardPerceptionProfile profile(ObjectNode raw, Board board, List<Actor> actors) {
        if (!raw.hasNonNull("perceptionProfile") || !raw.hasNonNull("perceptionTerrainDigest")
                || !terrainDigest(raw).equals(raw.path("perceptionTerrainDigest").asText())) return null;
        try {
            BoardPerceptionProfile profile = json.treeToValue(raw.get("perceptionProfile"), BoardPerceptionProfile.class);
            validateProfile(profile, board, actors);
            return profile;
        } catch (TacticalBoardException error) { throw error; }
        catch (Exception error) { throw invalid("Invalid stored perception profile"); }
    }

    private String terrainDigest(ObjectNode raw) {
        ObjectNode terrain = raw.deepCopy();
        terrain.remove(List.of("entities", "perceptionProfile", "perceptionTerrainDigest", "movementProfile", "movementTerrainDigest"));
        return digest(encode(terrain));
    }

    /** Shared by ALL legacy managed writes while holding the same database row lock. */
    public static void requireRevision(SavedGrid row, String expectedRevision) {
        if (row.isTacticalManaged() && !row.getBoardRevision().equals(expectedRevision))
            throw conflict("stale_revision", "Reload the saved grid and supply its boardRevision before saving");
    }

    private TacticalBoardResult result(TacticalBoardCommand c, TacticalBoardSnapshot s) {
        return new TacticalBoardResult(TacticalBoardResult.SCHEMA_VERSION, c.commandId(), s);
    }
    private TacticalBoardSnapshot snapshot(SavedGrid row, ObjectNode raw) {
        Board board = board(row, raw);
        List<Subject> subjects = actors(raw, board.width, board.height).stream()
                .map(a -> new Subject("entity", a.id, a.name, a.position)).toList();
        return new TacticalBoardSnapshot(TacticalBoardSnapshot.SCHEMA_VERSION, row.getId(), row.getGame().getId(),
                row.getGridId(), row.getBoardRevision(), "GM", false, board.width, board.height, board.layout,
                board.cells, subjects, profile(raw, board, actors(raw, board.width, board.height)),
                movementProfile(raw, board, actors(raw, board.width, board.height)));
    }
    private record Board(int width, int height, Layout layout, String cells) {}
    private Board board(SavedGrid row, ObjectNode raw) {
        if (row.getGridId() == null || row.getGridId().isBlank() || row.getGridId().length() > 256) throw invalid("Saved grid has no bounded stable gridId");
        int w = dimension(raw.get("width")), h = dimension(raw.get("height"));
        if ((long) w * h > 65_536) throw invalid("Grid area exceeds the board limit");
        validateLayers(raw);
        JsonNode cfg = raw.get("gridConfig");
        if (cfg == null || !cfg.isObject()) throw invalid("Canonical layout is missing");
        String type = text(raw.get("gridType"), "gridType");
        if (cfg.has("gridType") && !type.equals(text(cfg.get("gridType"), "gridConfig.gridType")))
            throw invalid("Inconsistent canonical layout");
        Layout layout = normalize(new Layout(type, cfg.hasNonNull("offsetType") ? text(cfg.get("offsetType"), "offsetType") : null));
        String base = cells(text(raw.get("baseCells"), "baseCells"), w, h);
        if (!base.equals(cells(text(raw.get("cells"), "cells"), w, h))) throw invalid("Canonical terrain is inconsistent");
        return new Board(w, h, layout, base);
    }
    private ObjectNode parse(SavedGrid row) {
        size(row.getGridData());
        if (row.getGridId() == null || row.getGridId().isBlank() || row.getGridId().length() > 256) throw invalid("Saved grid has no bounded stable gridId");
        try {
            JsonNode raw = json.readTree(row.getGridData());
            if (!(raw instanceof ObjectNode object)) throw invalid("Canonical grid must be an object");
            return object;
        } catch (TacticalBoardException e) { throw e; }
        catch (Exception e) { throw invalid("Canonical grid is not valid JSON"); }
    }
    private List<Actor> actors(ObjectNode raw, int w, int h) {
        JsonNode entities = raw.get("entities");
        if (entities == null) return List.of();
        if (!entities.isObject()) throw invalid("Entities must be a Position-keyed dictionary");
        List<Actor> actors = new ArrayList<>(); Set<String> ids = new HashSet<>(); Set<Position> positions = new HashSet<>();
        entities.fields().forEachRemaining(entry -> {
            if (!(entry.getValue() instanceof ObjectNode entity)) throw invalid("Entity must be an object");
            String id = text(entity.get("id"), "entity.id");
            if (id.isBlank() || id.length() > 256 || !ids.add(id)) throw invalid("Entity ids must be nonblank, bounded and unique");
            JsonNode pos = entity.get("position");
            if (pos == null || !pos.isObject()) throw invalid("Entity position is required");
            Position position = position(new Position(integer(pos.get("x")), integer(pos.get("y"))), w, h);
            Matcher key = KEY.matcher(entry.getKey());
            if (!key.matches() || entry.getKey().startsWith("(") != entry.getKey().endsWith(")")) throw invalid("Invalid entity Position key");
            try {
                if (Integer.parseInt(key.group(1)) != position.x() || Integer.parseInt(key.group(2)) != position.y())
                    throw invalid("Entity key and position disagree");
            } catch (NumberFormatException e) { throw invalid("Invalid entity Position key"); }
            if (!positions.add(position)) throw invalid("Entity positions must be unique");
            JsonNode name = entity.get("name");
            String label = name == null || name.isNull() ? null : text(name, "entity.name");
            if (label != null && label.length() > 512) throw invalid("Entity name exceeds the projection limit");
            actors.add(new Actor(entry.getKey(), id, label, position, entity));
        });
        return actors;
    }
    private record Actor(String key, String id, String name, Position position, ObjectNode data) {}
    private void validateLayers(ObjectNode raw) {
        for (String key : List.of("traps", "puzzles", "loot", "objects", "obstacles", "passages", "rooms", "markers",
                "passagePositions", "roomPositions", "corridorPositions", "terrainMap", "terrainTypes", "gridConfig")) {
            if (raw.has(key) && !raw.get(key).isObject()) throw invalid("Unsupported grid section: " + key);
        }
    }
    private boolean hasOverlays(ObjectNode raw) {
        validateLayers(raw);
        for (String key : List.of("entities", "traps", "puzzles", "loot", "objects", "markers", "obstacles", "passages", "rooms",
                "entrance", "exit", "entrancePosition", "exitPosition", "passagePositions", "roomPositions")) {
            JsonNode layer = raw.get(key);
            if (layer != null && !layer.isNull() && (!layer.isContainerNode() || !layer.isEmpty())) return true;
        }
        return false;
    }
    public static Layout normalize(Layout layout) {
        if (layout == null || layout.gridType() == null) throw invalid("Explicit layout is required");
        String offset = layout.offsetType();
        return switch (layout.gridType()) {
            case "square" -> {
                if (offset != null) throw invalid("Square layout must not specify an offset");
                yield new Layout("square", null);
            }
            case "hex-pointy" -> {
                if (offset != null && !Set.of("odd-r", "even-r").contains(offset)) throw invalid("Pointy hex layout requires a row offset");
                yield new Layout("hex-pointy", offset == null ? "odd-r" : offset);
            }
            case "hex-flat" -> {
                if (offset != null && !Set.of("odd-q", "even-q").contains(offset)) throw invalid("Flat hex layout requires a column offset");
                yield new Layout("hex-flat", offset == null ? "odd-q" : offset);
            }
            default -> throw invalid("Unsupported board layout");
        };
    }
    private static String cells(String cells, int w, int h) {
        if (cells == null || cells.length() > 66_560 || cells.indexOf('\r') >= 0) throw invalid("Invalid base terrain");
        String[] rows = cells.split("\\n", -1);
        if (rows.length != h && !(rows.length == h + 1 && rows[h].isEmpty())) throw invalid("Terrain dimensions disagree");
        for (int y = 0; y < h; y++) {
            if (rows[y].length() != w) throw invalid("Terrain dimensions disagree");
            for (int x = 0; x < w; x++) if (Character.isISOControl(rows[y].charAt(x)) || Character.isSurrogate(rows[y].charAt(x)))
                throw invalid("Invalid terrain character");
        }
        return String.join("\n", Arrays.copyOf(rows, h)) + "\n";
    }
    private static int dimension(JsonNode n) { int v = integer(n); if (v < 1 || v > 512) throw invalid("Grid dimensions must be 1..512"); return v; }
    private static int integer(JsonNode n) { if (n == null || !n.isIntegralNumber() || !n.canConvertToInt()) throw invalid("Coordinates and dimensions must be integers"); return n.intValue(); }
    private static Position position(Position p, int w, int h) {
        if (p == null || p.x() == null || p.y() == null || p.x() < 0 || p.y() < 0 || p.x() >= w || p.y() >= h) throw invalid("Position is outside the board");
        return p;
    }
    private static String text(JsonNode n, String label) { if (n == null || !n.isTextual()) throw invalid("Expected string: " + label); return n.textValue(); }
    private static void size(String source) {
        if (source == null || source.length() > MAX_BYTES || source.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) throw invalid("Canonical grid exceeds 2MB or is missing");
    }
    private static void ids(long id, Long campaign) {
        if (id <= 0 || id > 9_007_199_254_740_991L || campaign == null || campaign <= 0 || campaign > 9_007_199_254_740_991L) throw invalid("Positive safe-integer board and campaign ids are required");
    }
    private static SavedGrid owned(SavedGrid row, long campaign, boolean adoption) {
        if (row == null || (row.getGame() == null ? !adoption : !Objects.equals(row.getGame().getId(), campaign))) throw missing();
        return row;
    }
    private static void validate(long id, TacticalBoardCommand c) {
        if (c == null) throw invalid("Command is required"); ids(id, c.campaignId());
        if (!TacticalBoardCommand.SCHEMA_VERSION.equals(c.schemaVersion()) || c.expectedRevision() == null || c.expectedRevision().isBlank()
                || c.expectedRevision().length() > 200 || c.commandId() == null || !c.commandId().matches("[A-Za-z0-9][A-Za-z0-9._:-]{0,127}")) throw invalid("Invalid command envelope");
        if (!"configure-perception".equals(c.type()) && c.perceptionProfile() != null) throw invalid("Perception profile requires configure-perception");
        if (!"configure-movement".equals(c.type()) && c.movementProfile() != null) throw invalid("Movement profile requires configure-movement");
        if ("activate".equals(c.type())) {
            normalize(c.layout());
            if (c.subjectId() != null || c.from() != null || c.to() != null) throw invalid("Activation cannot move a subject");
        } else if ("move".equals(c.type())) {
            if (c.layout() != null || c.baseCells() != null || c.subjectId() == null || c.subjectId().isBlank() || c.subjectId().length() > 256 || c.from() == null || c.to() == null) throw invalid("Invalid move command");
        } else if ("configure-movement".equals(c.type())) {
            if (c.movementProfile() == null || c.layout() != null || c.baseCells() != null
                    || c.subjectId() != null || c.from() != null || c.to() != null) throw invalid("Invalid movement configuration command");
        } else if ("configure-perception".equals(c.type())) {
            if (c.perceptionProfile() == null || c.layout() != null || c.baseCells() != null
                    || c.subjectId() != null || c.from() != null || c.to() != null) throw invalid("Invalid perception configuration command");
        } else throw invalid("Unsupported board command");
    }
    private LinkedHashMap<String, String> receipts(SavedGrid row) {
        LinkedHashMap<String, String> result = new LinkedHashMap<>();
        if (row.getBoardCommandReceipts() == null) return result;
        try {
            String source = row.getBoardCommandReceipts();
            if (source.length() > 32_768) throw invalid("Invalid command receipts");
            JsonNode node = json.readTree(source);
            if (!node.isObject() || node.size() > 64) throw invalid("Invalid command receipts");
            node.fields().forEachRemaining(e -> result.put(e.getKey(), text(e.getValue(), "receipt")));
            return result;
        } catch (TacticalBoardException e) { throw e; }
        catch (Exception e) { throw invalid("Invalid command receipts"); }
    }
    private String encode(Object value) { try { return json.writeValueAsString(value); } catch (Exception e) { throw invalid("Cannot encode board data"); } }
    private static String digest(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    public static TacticalBoardException invalid(String message) { return new TacticalBoardException(400, "invalid_board", message); }
    private static TacticalBoardException missing() { return new TacticalBoardException(404, "board_not_found", "Saved board or campaign not found"); }
    private static TacticalBoardException conflict(String code, String message) { return new TacticalBoardException(409, code, message); }
}
