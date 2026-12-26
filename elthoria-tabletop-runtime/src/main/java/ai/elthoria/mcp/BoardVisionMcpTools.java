package ai.elthoria.mcp;

import ai.elthoria.contracts.board.BoardCalibrationProfile;
import ai.elthoria.contracts.board.BoardCalibrationProfile.PixelPoint;
import ai.elthoria.contracts.board.BoardVisionContracts.*;
import ai.elthoria.contracts.board.MiniVisualBinding;
import ai.elthoria.services.board.vision.BoardSyncReconciliationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.*;

/**
 * MCP tools enabling Kompile Computer Use + VLM physical/VTT board parsing (5 ft = 1 square),
 * miniature identity binding, combat/roleplay state reconciliation, and session replay logging.
 */
@Component
public class BoardVisionMcpTools {

    private final BoardSyncReconciliationService service;
    private final ObjectMapper json;

    public BoardVisionMcpTools(BoardSyncReconciliationService service, ObjectMapper json) {
        this.service = service;
        this.json = json;
    }

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        List<McpServerFeatures.SyncToolSpecification> specs = new ArrayList<>();

        Tool calibrate = new Tool("calibrate_physical_board",
                "Save a 4-corner perspective homography mapping a physical camera/phone or VTT capture onto an activated 5-ft square Elthoria tactical board (TL, TR, BR, BL clockwise pixel corners).",
                """
                {"type":"object","properties":{
                  "saved_grid_id":{"type":"integer","minimum":1},
                  "campaign_id":{"type":"integer","minimum":1},
                  "source_kind":{"type":"string","enum":["DESKTOP_WINDOW","VTT_BROWSER","CAMERA_OVERHEAD","MOBILE_PHONE"]},
                  "width":{"type":"integer","minimum":1,"maximum":512},
                  "height":{"type":"integer","minimum":1,"maximum":512},
                  "feet_per_cell":{"type":"integer","const":5},
                  "corners":{"type":"array","minItems":4,"maxItems":4,"items":{"type":"object","properties":{"x":{"type":"number"},"y":{"type":"number"}},"required":["x","y"]}},
                  "aruco_corner_ids":{"type":"array","items":{"type":"integer"}}
                },"required":["saved_grid_id","campaign_id","width","height","corners"]}
                """);
        specs.add(new McpServerFeatures.SyncToolSpecification(calibrate, (ex, args) -> invoke(() -> {
            long gridId = reqLong(args, "saved_grid_id");
            long campaignId = reqLong(args, "campaign_id");
            String sourceKind = optStr(args, "source_kind", "DESKTOP_WINDOW");
            int width = reqInt(args, "width");
            int height = reqInt(args, "height");
            int feet = optInt(args, "feet_per_cell", 5);
            List<PixelPoint> corners = parseCorners(args.get("corners"));
            List<Integer> aruco = parseIntList(args.get("aruco_corner_ids"));
            return service.calibrateBoard(new BoardCalibrationProfile(
                    BoardCalibrationProfile.SCHEMA_VERSION, gridId, campaignId, sourceKind,
                    width, height, feet, corners, aruco, null));
        })));

        Tool registerMini = new Tool("register_board_mini",
                "Bind a physical miniature or VTT token visual profile (color, base tag, visual cue, reference photo) to an Elthoria board subjectId and optional character/encounter/stealth/world-sim IDs.",
                """
                {"type":"object","properties":{
                  "saved_grid_id":{"type":"integer","minimum":1},
                  "campaign_id":{"type":"integer","minimum":1},
                  "mini_id":{"type":"string"},
                  "subject_id":{"type":"string"},
                  "display_name":{"type":"string"},
                  "character_id":{"type":"integer"},
                  "encounter_entry_id":{"type":"integer"},
                  "stealth_npc_id":{"type":"string"},
                  "world_sim_entity_id":{"type":"string"},
                  "world_simulation_id":{"type":"integer"},
                  "size_class":{"type":"string","enum":["TINY","SMALL","MEDIUM","LARGE","HUGE"]},
                  "base_color":{"type":"string"},
                  "base_tag":{"type":"string"},
                  "visual_cue":{"type":"string"},
                  "reference_image_path":{"type":"string"}
                },"required":["saved_grid_id","campaign_id","subject_id"]}
                """);
        specs.add(new McpServerFeatures.SyncToolSpecification(registerMini, (ex, args) -> invoke(() -> {
            long gridId = reqLong(args, "saved_grid_id");
            long campaignId = reqLong(args, "campaign_id");
            MiniVisualBinding binding = new MiniVisualBinding(
                    MiniVisualBinding.SCHEMA_VERSION,
                    optStr(args, "mini_id", null),
                    reqStr(args, "subject_id"),
                    optStr(args, "display_name", null),
                    optLong(args, "character_id"),
                    optLong(args, "encounter_entry_id"),
                    optStr(args, "stealth_npc_id", null),
                    optStr(args, "world_sim_entity_id", null),
                    optLong(args, "world_simulation_id"),
                    optStr(args, "size_class", "MEDIUM"),
                    optStr(args, "base_color", null),
                    optStr(args, "base_tag", null),
                    optStr(args, "visual_cue", null),
                    optStr(args, "reference_image_path", null));
            return service.registerMini(campaignId, gridId, binding);
        })));

        Tool listMinis = new Tool("list_board_minis",
                "List registered miniature/token visual bindings and calibration profile for a persisted tactical board.",
                """
                {"type":"object","properties":{
                  "saved_grid_id":{"type":"integer","minimum":1},
                  "campaign_id":{"type":"integer","minimum":1}
                },"required":["saved_grid_id","campaign_id"]}
                """);
        specs.add(new McpServerFeatures.SyncToolSpecification(listMinis, (ex, args) -> invoke(() -> {
            long gridId = reqLong(args, "saved_grid_id");
            long campaignId = reqLong(args, "campaign_id");
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("calibration", service.getCalibration(campaignId, gridId));
            out.put("minis", service.listMinis(campaignId, gridId));
            return out;
        })));

        Tool prepFrame = new Tool("prepare_board_vision_frame",
                "Warp a raw screenshot/camera image using saved 4-corner calibration into a top-down 5-ft square PNG overlaid with crisp (x,y) cell labels, highlight changed cells vs previous frame, detect hand occlusion, and optionally crop around a focus cell for VLM mini disambiguation.",
                """
                {"type":"object","properties":{
                  "saved_grid_id":{"type":"integer","minimum":1},
                  "campaign_id":{"type":"integer","minimum":1},
                  "source_image_path":{"type":"string"},
                  "focus_cell_x":{"type":"integer"},
                  "focus_cell_y":{"type":"integer"},
                  "cell_px":{"type":"integer","minimum":24,"maximum":128}
                },"required":["saved_grid_id","campaign_id","source_image_path"]}
                """);
        specs.add(new McpServerFeatures.SyncToolSpecification(prepFrame, (ex, args) -> invoke(() -> {
            try {
                return service.prepareFrame(
                        reqLong(args, "campaign_id"),
                        reqLong(args, "saved_grid_id"),
                        Path.of(reqStr(args, "source_image_path")),
                        optIntObj(args, "focus_cell_x"),
                        optIntObj(args, "focus_cell_y"),
                        optInt(args, "cell_px", 64));
            } catch (Exception e) {
                throw new IllegalArgumentException(e.getMessage(), e);
            }
        })));

        Tool ingest = new Tool("ingest_board_observation",
                "Reconcile VLM-parsed miniature positions (in 5-ft cell coordinates or source pixels) and optional player voice/text utterance against canonical board state. Computes shortest legal 5-ft paths (5/10/5 diagonals, walls, difficult terrain) and stages a reviewable BoardSyncProposal without mutating game state.",
                """
                {"type":"object","properties":{
                  "saved_grid_id":{"type":"integer","minimum":1},
                  "campaign_id":{"type":"integer","minimum":1},
                  "mode":{"type":"string","enum":["AUTO","COMBAT","ROLEPLAY"]},
                  "tracker_id":{"type":"integer"},
                  "simulation_id":{"type":"integer"},
                  "replay_frame_id":{"type":"string"},
                  "source_image_path":{"type":"string"},
                  "player_utterance":{"type":"string"},
                  "occupants":{"type":"array","items":{"type":"object","properties":{
                    "cell_x":{"type":"integer"},"cell_y":{"type":"integer"},
                    "pixel_x":{"type":"number"},"pixel_y":{"type":"number"},
                    "matched_mini_id":{"type":"string"},"matched_subject_id":{"type":"string"},
                    "label":{"type":"string"},"base_color":{"type":"string"},"base_tag":{"type":"string"},
                    "visual_description":{"type":"string"},"confidence":{"type":"number"},"occluded":{"type":"boolean"}
                  }}}
                },"required":["saved_grid_id","campaign_id","occupants"]}
                """);
        specs.add(new McpServerFeatures.SyncToolSpecification(ingest, (ex, args) -> invoke(() -> {
            List<ObservedOccupant> occupants = parseOccupants(args.get("occupants"));
            BoardObservationRequest req = new BoardObservationRequest(
                    reqLong(args, "saved_grid_id"),
                    reqLong(args, "campaign_id"),
                    optStr(args, "mode", "AUTO"),
                    optLong(args, "tracker_id"),
                    optLong(args, "simulation_id"),
                    optStr(args, "replay_frame_id", null),
                    optStr(args, "source_image_path", null),
                    optStr(args, "player_utterance", null),
                    occupants);
            return service.ingestObservation(req);
        })));

        Tool commit = new Tool("commit_board_sync",
                "Commit approved/legal deltas from a staged BoardSyncProposal through Elthoria's authoritative CombatCommandService (combat) or TacticalBoardService (roleplay), evaluate 5-ft stealth LOS alerts, append a session journal beat, sync bound world-sim entities, and record a synchronized replay log entry.",
                """
                {"type":"object","properties":{
                  "saved_grid_id":{"type":"integer","minimum":1},
                  "campaign_id":{"type":"integer","minimum":1},
                  "proposal_id":{"type":"string"},
                  "approved_delta_ids":{"type":"array","items":{"type":"string"}},
                  "record_journal":{"type":"boolean"},
                  "act_id":{"type":"integer"},
                  "sync_world_sim":{"type":"boolean"},
                  "gm_notes":{"type":"string"}
                },"required":["saved_grid_id","campaign_id","proposal_id"]}
                """);
        specs.add(new McpServerFeatures.SyncToolSpecification(commit, (ex, args) -> invoke(() -> {
            BoardSyncCommitRequest req = new BoardSyncCommitRequest(
                    reqLong(args, "saved_grid_id"),
                    reqLong(args, "campaign_id"),
                    reqStr(args, "proposal_id"),
                    parseStrList(args.get("approved_delta_ids")),
                    optBool(args, "record_journal", true),
                    optLong(args, "act_id"),
                    optBool(args, "sync_world_sim", true),
                    optStr(args, "gm_notes", null));
            return service.commitSync(req);
        })));

        Tool log = new Tool("get_board_session_log",
                "Retrieve the chronological tabletop vision session recording log linking Kompile replay frame IDs, board revisions, player utterances, journal entries, and world-sim deltas.",
                """
                {"type":"object","properties":{
                  "saved_grid_id":{"type":"integer","minimum":1},
                  "campaign_id":{"type":"integer","minimum":1},
                  "limit":{"type":"integer","minimum":1,"maximum":200}
                },"required":["saved_grid_id","campaign_id"]}
                """);
        specs.add(new McpServerFeatures.SyncToolSpecification(log, (ex, args) -> invoke(() -> Map.of(
                "schemaVersion", ai.elthoria.contracts.board.BoardVisionContracts.SESSION_LOG_SCHEMA,
                "savedGridId", reqLong(args, "saved_grid_id"),
                "campaignId", reqLong(args, "campaign_id"),
                "entries", service.getSessionLog(reqLong(args, "campaign_id"), reqLong(args, "saved_grid_id"),
                        optInt(args, "limit", 50))))));

        return specs;
    }

    private CallToolResult invoke(java.util.function.Supplier<Object> op) {
        try {
            return McpToolRegistry.successResult(op.get(), json);
        } catch (Exception e) {
            return McpToolRegistry.errorResult(e.getMessage() != null ? e.getMessage() : "Board vision operation failed");
        }
    }

    private static List<PixelPoint> parseCorners(Object raw) {
        if (!(raw instanceof List<?> list)) throw new IllegalArgumentException("corners must be a 4-element array");
        List<PixelPoint> out = new ArrayList<>();
        for (Object o : list) {
            if (!(o instanceof Map<?, ?> m)) throw new IllegalArgumentException("corner must be {x, y}");
            out.add(new PixelPoint(toDouble(m.get("x")), toDouble(m.get("y"))));
        }
        return out;
    }

    private static List<ObservedOccupant> parseOccupants(Object raw) {
        if (!(raw instanceof List<?> list)) return List.of();
        List<ObservedOccupant> out = new ArrayList<>();
        for (Object o : list) {
            if (!(o instanceof Map<?, ?> m)) continue;
            out.add(new ObservedOccupant(
                    optIntMap(m, "cell_x", "cellX"),
                    optIntMap(m, "cell_y", "cellY"),
                    optDoubleMap(m, "pixel_x", "pixelX"),
                    optDoubleMap(m, "pixel_y", "pixelY"),
                    optStrMap(m, "matched_mini_id", "matchedMiniId"),
                    optStrMap(m, "matched_subject_id", "matchedSubjectId"),
                    optStrMap(m, "label", "label"),
                    optStrMap(m, "base_color", "baseColor"),
                    optStrMap(m, "base_tag", "baseTag"),
                    optStrMap(m, "visual_description", "visualDescription"),
                    m.get("confidence") instanceof Number n ? n.doubleValue() : 0.9,
                    Boolean.TRUE.equals(m.get("occluded"))));
        }
        return out;
    }

    private static List<Integer> parseIntList(Object raw) {
        if (!(raw instanceof List<?> list)) return null;
        List<Integer> out = new ArrayList<>();
        for (Object o : list) if (o instanceof Number n) out.add(n.intValue());
        return out;
    }

    private static List<String> parseStrList(Object raw) {
        if (!(raw instanceof List<?> list)) return null;
        List<String> out = new ArrayList<>();
        for (Object o : list) if (o != null) out.add(o.toString());
        return out;
    }

    private static long reqLong(Map<String, Object> args, String key) {
        Object v = args == null ? null : args.get(key);
        if (v instanceof Number n) return n.longValue();
        throw new IllegalArgumentException(key + " is required");
    }

    private static Long optLong(Map<String, Object> args, String key) {
        Object v = args == null ? null : args.get(key);
        return v instanceof Number n ? n.longValue() : null;
    }

    private static int reqInt(Map<String, Object> args, String key) {
        Object v = args == null ? null : args.get(key);
        if (v instanceof Number n) return n.intValue();
        throw new IllegalArgumentException(key + " is required");
    }

    private static int optInt(Map<String, Object> args, String key, int def) {
        Object v = args == null ? null : args.get(key);
        return v instanceof Number n ? n.intValue() : def;
    }

    private static Integer optIntObj(Map<String, Object> args, String key) {
        Object v = args == null ? null : args.get(key);
        return v instanceof Number n ? n.intValue() : null;
    }

    private static String reqStr(Map<String, Object> args, String key) {
        String s = optStr(args, key, null);
        if (s == null || s.isBlank()) throw new IllegalArgumentException(key + " is required");
        return s;
    }

    private static String optStr(Map<String, Object> args, String key, String def) {
        Object v = args == null ? null : args.get(key);
        return v == null ? def : v.toString();
    }

    private static boolean optBool(Map<String, Object> args, String key, boolean def) {
        Object v = args == null ? null : args.get(key);
        return v instanceof Boolean b ? b : def;
    }

    private static double toDouble(Object v) {
        if (v instanceof Number n) return n.doubleValue();
        throw new IllegalArgumentException("Expected numeric coordinate");
    }

    private static Integer optIntMap(Map<?, ?> m, String k1, String k2) {
        Object v = m.containsKey(k1) ? m.get(k1) : m.get(k2);
        return v instanceof Number n ? n.intValue() : null;
    }

    private static Double optDoubleMap(Map<?, ?> m, String k1, String k2) {
        Object v = m.containsKey(k1) ? m.get(k1) : m.get(k2);
        return v instanceof Number n ? n.doubleValue() : null;
    }

    private static String optStrMap(Map<?, ?> m, String k1, String k2) {
        Object v = m.containsKey(k1) ? m.get(k1) : m.get(k2);
        return v == null ? null : v.toString();
    }
}
