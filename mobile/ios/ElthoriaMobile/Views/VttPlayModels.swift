import SwiftUI
import Foundation

enum VttColors {
    static let obsidianBg = Color(red: 0.043, green: 0.055, blue: 0.082)
    static let obsidianSurface = Color(red: 0.075, green: 0.094, blue: 0.141)
    static let obsidianElevated = Color(red: 0.102, green: 0.125, blue: 0.188)
    static let obsidianMat = Color(red: 0.051, green: 0.067, blue: 0.098)
    static let gold = Color(red: 0.878, green: 0.722, blue: 0.380)
    static let bronze = Color(red: 0.549, green: 0.384, blue: 0.094)
    static let vellumBg = Color(red: 0.922, green: 0.890, blue: 0.827)
    static let vellumSurface = Color(red: 0.980, green: 0.965, blue: 0.933)
    static let crimsonCombat = Color(red: 0.937, green: 0.267, blue: 0.267)
    static let emeraldHealthy = Color(red: 0.133, green: 0.773, blue: 0.369)
    static let amberBloodied = Color(red: 0.961, green: 0.620, blue: 0.043)

    static func accent(dark: Bool) -> Color { dark ? gold : bronze }
    static func surface(dark: Bool) -> Color { dark ? obsidianSurface : vellumSurface }
    static func background(dark: Bool) -> Color { dark ? obsidianBg : vellumBg }
}

struct VttDashboardModel: Equatable {
    var status: String = "SETUP"
    var campaignName: String = "Elthoria Mobile"
    var systemName: String = "Pathfinder 1e"
    var heroActive: Bool = false
    var heroName: String = ""
    var heroSubtitle: String = ""
    var heroCurrentHp: Int = 0
    var heroMaxHp: Int = 0
    var heroAc: Int = 10
    var worldActive: Bool = false
    var worldName: String = ""
    var worldWeek: Int = 1
    var worldSeason: String = "Spring"
    var sceneTitle: String = "Uncharted Frontier"
    var mapHex: String = ""
    var combatActive: Bool = false
    var combatName: String = ""
    var combatRound: Int = 1
    var combatTurn: Int = 1
    var combatantCount: Int = 0
    var currentActor: String = ""
}

struct HexTileModel: Identifiable, Equatable {
    var id: String { "\(q),\(r)" }
    let q: Int
    let r: Int
    let terrain: String
    let name: String?
    let description: String?
    let poiType: String?
    let region: String?
    let faction: String?
    let explored: Bool
    let linkedBoardId: String?
}

struct HexMapModel: Equatable {
    let mapId: String
    let title: String
    let campaign: String
    let width: Int
    let height: Int
    let hexScaleMiles: Int
    let regions: [String]
    let factions: [String]
    let tiles: [HexTileModel]
}

struct TacticalTokenModel: Identifiable, Equatable {
    let id: String
    let kind: String
    let name: String
    let x: Int
    let y: Int
    let speedFeet: Int
    let colorHex: String?
    let currentHp: Int?
    let maxHp: Int?
}

struct TacticalRoomModel: Identifiable, Equatable {
    let id: String
    let name: String
    let description: String
    let x: Int
    let y: Int
    let width: Int
    let height: Int
}

struct TacticalBoardModel: Equatable {
    let boardId: String
    let name: String
    let biome: String
    let width: Int
    let height: Int
    let feetPerCell: Int
    let cells: [String]
    let fogOfWarEnabled: Bool
    let revealedCells: Set<String>
    let rooms: [TacticalRoomModel]
    let tokens: [TacticalTokenModel]
    let calibrated: Bool
}

struct MobileDiceRoll: Equatable {
    let sides: Int
    let raw: Int
    let modifier: Int
    let total: Int
    let isCritSuccess: Bool
    let isCritFail: Bool
    let expression: String

    var chatMessage: String {
        let tag = isCritSuccess ? " [NATURAL 20!]" : (isCritFail ? " [NATURAL 1!]" : "")
        return "I roll \(expression) = \(total)\(tag)."
    }
}

enum VttPlayParsers {
    static func rollDie(sides: Int, modifier: Int = 0) -> MobileDiceRoll {
        let safeSides = max(2, sides)
        let raw = Int.random(in: 1...safeSides)
        let total = raw + modifier
        let modStr = modifier > 0 ? "+\(modifier)" : (modifier < 0 ? "\(modifier)" : "")
        return MobileDiceRoll(
            sides: safeSides,
            raw: raw,
            modifier: modifier,
            total: total,
            isCritSuccess: safeSides == 20 && raw == 20,
            isCritFail: safeSides == 20 && raw == 1,
            expression: "1d\(safeSides)\(modStr) (\(raw)\(modStr))"
        )
    }

    /// Pathfinder 1e alternating 5/10/5 ft diagonal movement distance.
    static func distance5105Feet(x1: Int, y1: Int, x2: Int, y2: Int) -> Int {
        let dx = abs(x2 - x1)
        let dy = abs(y2 - y1)
        let diag = min(dx, dy)
        let straight = max(dx, dy) - diag
        let diagFeet = (diag / 2) * 15 + (diag % 2) * 5
        return straight * 5 + diagFeet
    }

    static func unwrapData(_ json: String) -> [String: Any]? {
        guard let data = json.data(using: .utf8),
              let root = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] else {
            return nil
        }
        if let ok = root["ok"] as? Bool, !ok { return nil }
        if let inner = root["data"] as? [String: Any] { return inner }
        if let inner = root["result"] as? [String: Any] { return inner }
        return root
    }

    static func parseDashboard(_ json: String) -> VttDashboardModel? {
        guard let data = unwrapData(json) else { return nil }
        let game = data["game"] as? [String: Any]
        let hero = data["character"] as? [String: Any]
        let world = data["world"] as? [String: Any]
        let scene = data["scene"] as? [String: Any]
        let combat = data["combat"] as? [String: Any]
        let map = data["map"] as? [String: Any]

        let heroName = (hero?["name"] as? String) ?? ""
        let heroActive = (hero?["status"] as? String) == "ACTIVE" && !heroName.isEmpty
        let level = (hero?["level"] as? Int) ?? 1
        let ancestry = ((hero?["ancestry"] as? String) ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
        let heroSub = ancestry.isEmpty ? "Lv \(level) Hero" : "Lv \(level) · \(ancestry)"

        let sceneTitle: String
        if (scene?["status"] as? String) == "ACTIVE", let t = scene?["title"] as? String, !t.isEmpty {
            let loc = (scene?["location"] as? String) ?? ""
            sceneTitle = loc.isEmpty ? t : "\(t) — \(loc)"
        } else if let loc = map?["location"] as? String, !loc.isEmpty {
            sceneTitle = loc
        } else if (world?["status"] as? String) == "ACTIVE", let wn = world?["name"] as? String, !wn.isEmpty {
            sceneTitle = wn
        } else {
            sceneTitle = "Uncharted Frontier"
        }

        return VttDashboardModel(
            status: (data["status"] as? String) ?? "SETUP",
            campaignName: nonEmpty(game?["name"] as? String, fallback: "Elthoria Mobile"),
            systemName: nonEmpty(game?["system"] as? String, fallback: "Pathfinder 1e"),
            heroActive: heroActive,
            heroName: heroName,
            heroSubtitle: heroSub,
            heroCurrentHp: (hero?["currentHp"] as? Int) ?? 0,
            heroMaxHp: (hero?["maxHp"] as? Int) ?? 0,
            heroAc: (hero?["ac"] as? Int) ?? 10,
            worldActive: (world?["status"] as? String) == "ACTIVE",
            worldName: (world?["name"] as? String) ?? "",
            worldWeek: (world?["week"] as? Int) ?? 1,
            worldSeason: nonEmpty(world?["season"] as? String, fallback: "Spring"),
            sceneTitle: sceneTitle,
            mapHex: (map?["hex"] as? String) ?? "",
            combatActive: (combat?["status"] as? String) == "ACTIVE",
            combatName: (combat?["name"] as? String) ?? "Combat",
            combatRound: (combat?["round"] as? Int) ?? 1,
            combatTurn: (combat?["turn"] as? Int) ?? 1,
            combatantCount: (combat?["combatants"] as? Int) ?? 0,
            currentActor: (combat?["currentActor"] as? String) ?? ""
        )
    }

    static func parseHexMap(_ json: String) -> HexMapModel? {
        guard let data = unwrapData(json),
              let tilesArr = data["tiles"] as? [[String: Any]] else { return nil }
        let tiles = tilesArr.map { t in
            HexTileModel(
                q: (t["q"] as? Int) ?? 0,
                r: (t["r"] as? Int) ?? 0,
                terrain: ((t["terrain"] as? String) ?? "PLAINS").uppercased(),
                name: nonEmptyOpt(t["name"] as? String),
                description: nonEmptyOpt(t["description"] as? String),
                poiType: nonEmptyOpt(t["poiType"] as? String),
                region: nonEmptyOpt(t["region"] as? String),
                faction: nonEmptyOpt(t["faction"] as? String),
                explored: (t["explored"] as? Bool) ?? false,
                linkedBoardId: nonEmptyOpt(t["linkedBoardId"] as? String)
            )
        }
        return HexMapModel(
            mapId: nonEmpty(data["mapId"] as? String, fallback: "world-atlas"),
            title: nonEmpty(data["title"] as? String, fallback: "Realm of Elthoria"),
            campaign: nonEmpty(data["campaign"] as? String, fallback: "Pathfinder 1e"),
            width: (data["width"] as? Int) ?? 14,
            height: (data["height"] as? Int) ?? 10,
            hexScaleMiles: (data["hexScaleMiles"] as? Int) ?? 6,
            regions: (data["regions"] as? [String]) ?? [],
            factions: (data["factions"] as? [String]) ?? [],
            tiles: tiles
        )
    }

    static func parseTacticalBoard(_ json: String) -> TacticalBoardModel? {
        guard let data = unwrapData(json),
              let width = data["width"] as? Int,
              let height = data["height"] as? Int,
              width > 0, height > 0 else { return nil }

        let rawCells = (data["cells"] as? String) ?? ""
        let cells = rawCells.isEmpty
            ? Array(repeating: String(repeating: ".", count: width), count: height)
            : rawCells.split(separator: "\n").map(String.init)

        let revealed = Set((data["revealedCells"] as? [String]) ?? [])
        let rooms = ((data["rooms"] as? [[String: Any]]) ?? []).enumerated().map { idx, r in
            TacticalRoomModel(
                id: nonEmpty(r["id"] as? String, fallback: "RM\(idx + 1)"),
                name: nonEmpty(r["name"] as? String, fallback: "Room \(idx + 1)"),
                description: (r["description"] as? String) ?? "",
                x: (r["x"] as? Int) ?? 0,
                y: (r["y"] as? Int) ?? 0,
                width: (r["width"] as? Int) ?? 3,
                height: (r["height"] as? Int) ?? 3
            )
        }
        let tokens = ((data["subjects"] as? [[String: Any]]) ?? []).enumerated().map { idx, s in
            TacticalTokenModel(
                id: nonEmpty(s["id"] as? String, fallback: "tok-\(idx)"),
                kind: nonEmpty(s["kind"] as? String, fallback: "CHARACTER"),
                name: nonEmpty(s["name"] as? String, fallback: "Token"),
                x: (s["x"] as? Int) ?? 0,
                y: (s["y"] as? Int) ?? 0,
                speedFeet: (s["speedFeet"] as? Int) ?? 30,
                colorHex: nonEmptyOpt(s["color"] as? String),
                currentHp: s["currentHp"] as? Int,
                maxHp: s["maxHp"] as? Int
            )
        }
        return TacticalBoardModel(
            boardId: nonEmpty(data["boardId"] as? String, fallback: "board-1"),
            name: nonEmpty(data["name"] as? String, fallback: "Battlemap"),
            biome: nonEmpty(data["biome"] as? String, fallback: "dungeon"),
            width: width,
            height: height,
            feetPerCell: (data["feetPerCell"] as? Int) ?? 5,
            cells: cells,
            fogOfWarEnabled: (data["fogOfWarEnabled"] as? Bool) ?? false,
            revealedCells: revealed,
            rooms: rooms,
            tokens: tokens,
            calibrated: (data["calibrated"] as? Bool) ?? false
        )
    }

    private static func nonEmpty(_ s: String?, fallback: String) -> String {
        guard let v = s?.trimmingCharacters(in: .whitespacesAndNewlines), !v.isEmpty else { return fallback }
        return v
    }

    private static func nonEmptyOpt(_ s: String?) -> String? {
        guard let v = s?.trimmingCharacters(in: .whitespacesAndNewlines), !v.isEmpty, v != "null" else { return nil }
        return v
    }
}
