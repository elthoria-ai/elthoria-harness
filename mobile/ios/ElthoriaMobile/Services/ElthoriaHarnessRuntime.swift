import Foundation
#if canImport(ElthoriaHarness)
import ElthoriaHarness
#endif

public protocol ElthoriaToolDispatcherProtocol: AnyObject {
    var isAvailable: Bool { get }
    func toolCatalog() -> [[String: Any]]
    func call(method: String, paramsJson: String) async -> String
}

/// Thread-affine single-isolate owner of `ElthoriaHarness.xcframework` (`emh_*` C ABI).
/// Ported from Kompile's `KompileHarnessRuntime.swift` single-isolate architecture.
public final class ElthoriaHarnessRuntime: ElthoriaToolDispatcherProtocol, @unchecked Sendable {
    private let executor = SdxAffineExecutor(name: "ai.elthoria.harness.owner")
    private let dataDir: URL

    #if canImport(ElthoriaHarness)
    private var isolateThread: OpaquePointer?
    private var initialized = false
    #endif

    public var isAvailable: Bool {
        #if canImport(ElthoriaHarness)
        return true
        #else
        return false
        #endif
    }

    public init() {
        let base = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? FileManager.default.temporaryDirectory
        self.dataDir = base.appendingPathComponent("elthoria-data", isDirectory: true)
        try? FileManager.default.createDirectory(at: dataDir, withIntermediateDirectories: true)
    }

    public func call(method: String, paramsJson: String = "{}") async -> String {
        do {
            return try executor.sync {
                #if canImport(ElthoriaHarness)
                if self.isolateThread == nil {
                    guard let thread = emh_create_isolate() else {
                        return #"{"ok":false,"error":"emh_create_isolate returned null"}"#
                    }
                    let rc = self.dataDir.path.withCString { emh_init(thread, $0) }
                    if rc != 0 {
                        let err = emh_last_error(thread).map { ptr -> String in
                            defer { emh_free(thread, ptr) }
                            return String(cString: ptr)
                        } ?? "emh_init failed"
                        _ = emh_tear_down_isolate(thread)
                        return "{\"ok\":false,\"error\":\"\(err)\"}"
                    }
                    self.isolateThread = thread
                    self.initialized = true
                }
                guard let thread = self.isolateThread else {
                    return #"{"ok":false,"error":"Elthoria isolate unavailable"}"#
                }
                let payload = paramsJson.isEmpty ? "{}" : paramsJson
                let rawPtr = method.withCString { mPtr in
                    payload.withCString { pPtr in
                        emh_call(thread, mPtr, pPtr)
                    }
                }
                guard let ptr = rawPtr else {
                    return #"{"ok":false,"error":"emh_call returned null"}"#
                }
                defer { emh_free(thread, ptr) }
                return String(cString: ptr)
                #else
                return "{\"ok\":false,\"method\":\"\(method)\",\"error\":\"ElthoriaHarness.xcframework not staged under mobile/ios/Frameworks/\"}"
                #endif
            }
        } catch {
            return "{\"ok\":false,\"method\":\"\(method)\",\"error\":\"\(error.localizedDescription)\"}"
        }
    }

    public func toolCatalog() -> [[String: Any]] {
        Self.defaultToolCatalog()
    }

    public static func defaultToolCatalog() -> [[String: Any]] {
        func tool(_ name: String, _ desc: String, _ props: [String: [String: String]], required: [String] = []) -> [String: Any] {
            var parameters: [String: Any] = ["type": "object", "properties": props]
            if !required.isEmpty { parameters["required"] = required }
            return ["type": "function", "function": ["name": name, "description": desc, "parameters": parameters]]
        }

        return [
            tool("mcp_tool_search", "Search all 32 embedded offline AOT tools and all 365+ remote Elthoria MCP RPG tools (characters, spells, monsters, quests, encounters, inventory, world sim, board vision).", [
                "query": ["type": "string", "description": "Keyword or category, e.g. 'spell', 'character', 'quest', 'entity', 'board'"],
                "limit": ["type": "integer", "description": "Max tools to return (default 15)"]
            ]),
            tool("mcp_tool_call", "Invoke any Elthoria tool discovered via mcp_tool_search by exact canonical name and JSON arguments.", [
                "name": ["type": "string", "description": "Exact canonical tool name"],
                "arguments": ["type": "object", "description": "JSON object of tool arguments"]
            ], required: ["name"]),
            tool("world.create", "Create a persistent Elthoria campaign world and Kompile knowledge graph.", [
                "worldId": ["type": "string", "description": "World identifier"],
                "name": ["type": "string", "description": "Campaign world name"],
                "seed": ["type": "integer", "description": "Deterministic generation seed"]
            ]),
            tool("world.advance", "Advance world simulation by days and return emergent events.", [
                "worldId": ["type": "string", "description": "World identifier"],
                "days": ["type": "integer", "description": "Days to advance"]
            ], required: ["worldId"]),
            tool("world.health", "Inspect OWL-RL + world-building graph diagnostics and tension.", [
                "worldId": ["type": "string", "description": "World identifier"]
            ], required: ["worldId"]),
            tool("graph.query", "Query Elthoria's live Kompile GraphQueryEngine.", [
                "worldId": ["type": "string", "description": "World identifier"],
                "query": ["type": "string", "description": "Graph query text"]
            ], required: ["worldId", "query"]),
            tool("bot.observe", "Observe live world state and hooks for an NPC or player bot.", [
                "worldId": ["type": "string", "description": "World identifier"],
                "actorId": ["type": "string", "description": "Actor identifier"]
            ], required: ["worldId"]),
            tool("combat.recommend", "Recommend a tactical 5e combat action.", [
                "combatant": ["type": "string", "description": "Combatant name"],
                "hp": ["type": "integer", "description": "Current HP"],
                "maxHp": ["type": "integer", "description": "Max HP"]
            ]),
            tool("oracle.fate_check", "Consult the solo/co-op RPG fate oracle.", [
                "question": ["type": "string", "description": "Yes/no GM oracle question"],
                "likelihood": ["type": "string", "description": "LIKELY, FIFTY_FIFTY, UNLIKELY"],
                "chaosFactor": ["type": "integer", "description": "Chaos factor 1..9"]
            ], required: ["question"]),
            tool("dice.roll", "Roll tabletop RPG dice using standard notation (e.g. '1d20+5', '4d6kh3', '2d20kl1').", [
                "notation": ["type": "string", "description": "Dice notation such as 1d20+5"],
                "reason": ["type": "string", "description": "Optional skill check or roll reason"]
            ], required: ["notation"]),
            tool("board.create", "Create a new persistent 5-ft square battlemap board.", [
                "boardId": ["type": "string", "description": "Board ID"],
                "name": ["type": "string", "description": "Battlemap name"],
                "cols": ["type": "integer", "description": "Grid columns"],
                "rows": ["type": "integer", "description": "Grid rows"],
                "feetPerSquare": ["type": "number", "description": "Feet per square (default 5.0)"]
            ], required: ["boardId"]),
            tool("board.calibrate", "Calibrate a 5-ft = 1 square tabletop or VTT grid.", [
                "boardId": ["type": "string", "description": "Board ID"],
                "cols": ["type": "integer", "description": "Grid columns"],
                "rows": ["type": "integer", "description": "Grid rows"],
                "feetPerSquare": ["type": "number", "description": "Feet per square (default 5.0)"]
            ], required: ["boardId", "cols", "rows"]),
            tool("board.mini.register", "Register a physical miniature or token on a 5-ft battlemap.", [
                "boardId": ["type": "string", "description": "Board ID"],
                "miniId": ["type": "string", "description": "Miniature ID"],
                "name": ["type": "string", "description": "Character or monster name"],
                "appearance": ["type": "string", "description": "Visual appearance description"]
            ], required: ["boardId", "miniId", "name"]),
            tool("board.observe", "Submit observed 5-ft square miniature positions and compute movement deltas.", [
                "boardId": ["type": "string", "description": "Board ID"]
            ], required: ["boardId"]),
            tool("board.get", "Inspect current 5-ft square battlemap placements and movement deltas.", [
                "boardId": ["type": "string", "description": "Board ID"]
            ], required: ["boardId"])
        ]
    }

    deinit {
        #if canImport(ElthoriaHarness)
        try? executor.sync {
            if let thread = self.isolateThread {
                if self.initialized { _ = emh_shutdown(thread) }
                _ = emh_tear_down_isolate(thread)
                self.isolateThread = nil
            }
        }
        #endif
        executor.stop()
    }
}
