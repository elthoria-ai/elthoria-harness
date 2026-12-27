package ai.elthoria.mobile.ui

import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class VttDashboardModel(
    val status: String = "SETUP",
    val campaignName: String = "Elthoria Mobile",
    val systemName: String = "Pathfinder 1e",
    val heroActive: Boolean = false,
    val heroName: String = "",
    val heroSubtitle: String = "",
    val heroCurrentHp: Int = 0,
    val heroMaxHp: Int = 0,
    val heroAc: Int = 10,
    val worldActive: Boolean = false,
    val worldName: String = "",
    val worldWeek: Int = 1,
    val worldSeason: String = "Spring",
    val sceneTitle: String = "Uncharted Frontier",
    val mapHex: String = "",
    val combatActive: Boolean = false,
    val combatName: String = "",
    val combatRound: Int = 1,
    val combatTurn: Int = 1,
    val combatantCount: Int = 0,
    val currentActor: String = "",
)

data class HexTileModel(
    val q: Int,
    val r: Int,
    val terrain: String,
    val name: String? = null,
    val description: String? = null,
    val poiType: String? = null,
    val region: String? = null,
    val faction: String? = null,
    val explored: Boolean = false,
    val linkedBoardId: String? = null,
)

data class HexMapModel(
    val mapId: String,
    val title: String,
    val campaign: String,
    val width: Int,
    val height: Int,
    val hexScaleMiles: Int = 6,
    val regions: List<String> = emptyList(),
    val factions: List<String> = emptyList(),
    val tiles: List<HexTileModel> = emptyList(),
)

data class TacticalTokenModel(
    val id: String,
    val kind: String,
    val name: String,
    val x: Int,
    val y: Int,
    val speedFeet: Int = 30,
    val colorHex: String? = null,
    val currentHp: Int? = null,
    val maxHp: Int? = null,
)

data class TacticalRoomModel(
    val id: String,
    val name: String,
    val description: String,
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
)

data class TacticalBoardModel(
    val boardId: String,
    val name: String,
    val biome: String = "dungeon",
    val width: Int,
    val height: Int,
    val feetPerCell: Int = 5,
    val cells: List<String> = emptyList(),
    val fogOfWarEnabled: Boolean = false,
    val revealedCells: Set<String> = emptySet(),
    val rooms: List<TacticalRoomModel> = emptyList(),
    val tokens: List<TacticalTokenModel> = emptyList(),
    val calibrated: Boolean = false,
)

data class MobileDiceRoll(
    val sides: Int,
    val raw: Int,
    val modifier: Int,
    val total: Int,
    val isCritSuccess: Boolean,
    val isCritFail: Boolean,
    val expression: String,
) {
    fun chatMessage(): String {
        val tag = when {
            isCritSuccess -> " [NATURAL 20!]"
            isCritFail -> " [NATURAL 1!]"
            else -> ""
        }
        return "I roll $expression = $total$tag."
    }
}

object VttPlayParsers {
    private val rng = SecureRandom()

    fun rollDie(sides: Int, modifier: Int = 0): MobileDiceRoll {
        val safeSides = max(2, sides)
        val raw = rng.nextInt(safeSides) + 1
        val total = raw + modifier
        val modStr = when {
            modifier > 0 -> "+$modifier"
            modifier < 0 -> "$modifier"
            else -> ""
        }
        return MobileDiceRoll(
            sides = safeSides,
            raw = raw,
            modifier = modifier,
            total = total,
            isCritSuccess = safeSides == 20 && raw == 20,
            isCritFail = safeSides == 20 && raw == 1,
            expression = "1d$safeSides$modStr ($raw$modStr)",
        )
    }

    /** Pathfinder 1e alternating 5/10/5 ft diagonal movement distance. */
    fun distance5105Feet(x1: Int, y1: Int, x2: Int, y2: Int): Int {
        val dx = abs(x2 - x1)
        val dy = abs(y2 - y1)
        val diag = min(dx, dy)
        val straight = max(dx, dy) - diag
        val diagFeet = (diag / 2) * 15 + (diag % 2) * 5
        return straight * 5 + diagFeet
    }

    fun unwrapData(envelopeJson: String): JSONObject? {
        return runCatching {
            val root = JSONObject(envelopeJson)
            if (root.has("ok") && !root.optBoolean("ok", true)) return null
            root.optJSONObject("data") ?: root.optJSONObject("result") ?: root
        }.getOrNull()
    }

    fun parseDashboard(json: String): VttDashboardModel? {
        val data = unwrapData(json) ?: return null
        val game = data.optJSONObject("game")
        val hero = data.optJSONObject("character")
        val world = data.optJSONObject("world")
        val scene = data.optJSONObject("scene")
        val combat = data.optJSONObject("combat")
        val map = data.optJSONObject("map")

        val heroActive = hero?.optString("status") == "ACTIVE" && hero.optString("name").isNotBlank()
        val level = hero?.optInt("level", 1) ?: 1
        val ancestry = hero?.optString("ancestry", "")?.trim().orEmpty()
        val heroSub = if (ancestry.isNotEmpty()) "Lv $level · $ancestry" else "Lv $level Hero"

        val sceneTitle = when {
            scene?.optString("status") == "ACTIVE" && scene.optString("title").isNotBlank() -> {
                val loc = scene.optString("location", "")
                if (loc.isNotBlank()) "${scene.optString("title")} — $loc" else scene.optString("title")
            }
            map?.optString("location")?.isNotBlank() == true -> map.optString("location")
            world?.optString("status") == "ACTIVE" -> world.optString("name", "Living World")
            else -> "Uncharted Frontier"
        }

        return VttDashboardModel(
            status = data.optString("status", "SETUP"),
            campaignName = game?.optString("name")?.ifBlank { "Elthoria Mobile" } ?: "Elthoria Mobile",
            systemName = game?.optString("system")?.ifBlank { "Pathfinder 1e" } ?: "Pathfinder 1e",
            heroActive = heroActive,
            heroName = hero?.optString("name", "").orEmpty(),
            heroSubtitle = heroSub,
            heroCurrentHp = hero?.optInt("currentHp", 0) ?: 0,
            heroMaxHp = hero?.optInt("maxHp", 0) ?: 0,
            heroAc = hero?.optInt("ac", 10) ?: 10,
            worldActive = world?.optString("status") == "ACTIVE",
            worldName = world?.optString("name", "").orEmpty(),
            worldWeek = world?.optInt("week", 1) ?: 1,
            worldSeason = world?.optString("season", "Spring")?.ifBlank { "Spring" } ?: "Spring",
            sceneTitle = sceneTitle,
            mapHex = map?.optString("hex", "").orEmpty(),
            combatActive = combat?.optString("status") == "ACTIVE",
            combatName = combat?.optString("name", "Combat").orEmpty(),
            combatRound = combat?.optInt("round", 1) ?: 1,
            combatTurn = combat?.optInt("turn", 1) ?: 1,
            combatantCount = combat?.optInt("combatants", 0) ?: 0,
            currentActor = combat?.optString("currentActor", "").orEmpty(),
        )
    }

    fun parseHexMap(json: String): HexMapModel? {
        val data = unwrapData(json) ?: return null
        val tilesArr = data.optJSONArray("tiles") ?: return null
        val tiles = ArrayList<HexTileModel>(tilesArr.length())
        for (i in 0 until tilesArr.length()) {
            val t = tilesArr.optJSONObject(i) ?: continue
            tiles.add(
                HexTileModel(
                    q = t.optInt("q", 0),
                    r = t.optInt("r", 0),
                    terrain = t.optString("terrain", "PLAINS").uppercase(),
                    name = t.optString("name", "").takeIf { it.isNotBlank() && it != "null" },
                    description = t.optString("description", "").takeIf { it.isNotBlank() && it != "null" },
                    poiType = t.optString("poiType", "").takeIf { it.isNotBlank() && it != "null" },
                    region = t.optString("region", "").takeIf { it.isNotBlank() && it != "null" },
                    faction = t.optString("faction", "").takeIf { it.isNotBlank() && it != "null" },
                    explored = t.optBoolean("explored", false),
                    linkedBoardId = t.optString("linkedBoardId", "").takeIf { it.isNotBlank() && it != "null" },
                ),
            )
        }
        return HexMapModel(
            mapId = data.optString("mapId", "world-atlas"),
            title = data.optString("title", "Realm of Elthoria"),
            campaign = data.optString("campaign", "Pathfinder 1e"),
            width = data.optInt("width", 14),
            height = data.optInt("height", 10),
            hexScaleMiles = data.optInt("hexScaleMiles", 6),
            regions = jsonStringList(data.optJSONArray("regions")),
            factions = jsonStringList(data.optJSONArray("factions")),
            tiles = tiles,
        )
    }

    fun parseTacticalBoard(json: String): TacticalBoardModel? {
        val data = unwrapData(json) ?: return null
        val width = data.optInt("width", 0)
        val height = data.optInt("height", 0)
        if (width <= 0 || height <= 0) return null

        val rawCells = data.optString("cells", "")
        val cellLines = if (rawCells.isNotBlank()) {
            rawCells.split('\n').filter { it.isNotEmpty() }
        } else {
            List(height) { ".".repeat(width) }
        }

        val revealed = LinkedHashSet<String>()
        val revArr = data.optJSONArray("revealedCells")
        if (revArr != null) {
            for (i in 0 until revArr.length()) {
                val item = revArr.optString(i, "")
                if (item.isNotBlank()) revealed.add(item)
            }
        }

        val rooms = mutableListOf<TacticalRoomModel>()
        val roomsArr = data.optJSONArray("rooms")
        if (roomsArr != null) {
            for (i in 0 until roomsArr.length()) {
                val r = roomsArr.optJSONObject(i) ?: continue
                rooms.add(
                    TacticalRoomModel(
                        id = r.optString("id", "RM${i + 1}"),
                        name = r.optString("name", "Room ${i + 1}"),
                        description = r.optString("description", ""),
                        x = r.optInt("x", 0),
                        y = r.optInt("y", 0),
                        width = r.optInt("width", 3),
                        height = r.optInt("height", 3),
                    ),
                )
            }
        }

        val tokens = mutableListOf<TacticalTokenModel>()
        val subArr = data.optJSONArray("subjects")
        if (subArr != null) {
            for (i in 0 until subArr.length()) {
                val s = subArr.optJSONObject(i) ?: continue
                tokens.add(
                    TacticalTokenModel(
                        id = s.optString("id", "tok-$i"),
                        kind = s.optString("kind", "CHARACTER"),
                        name = s.optString("name", s.optString("id", "Token")),
                        x = s.optInt("x", 0),
                        y = s.optInt("y", 0),
                        speedFeet = if (s.has("speedFeet") && !s.isNull("speedFeet")) s.optInt("speedFeet", 30) else 30,
                        colorHex = s.optString("color", "").takeIf { it.isNotBlank() && it != "null" },
                        currentHp = if (s.has("currentHp") && !s.isNull("currentHp")) s.optInt("currentHp") else null,
                        maxHp = if (s.has("maxHp") && !s.isNull("maxHp")) s.optInt("maxHp") else null,
                    ),
                )
            }
        }

        return TacticalBoardModel(
            boardId = data.optString("boardId", "board-1"),
            name = data.optString("name", "Battlemap"),
            biome = data.optString("biome", "dungeon"),
            width = width,
            height = height,
            feetPerCell = data.optInt("feetPerCell", 5),
            cells = cellLines,
            fogOfWarEnabled = data.optBoolean("fogOfWarEnabled", false),
            revealedCells = revealed,
            rooms = rooms,
            tokens = tokens,
            calibrated = data.optBoolean("calibrated", false),
        )
    }

    private fun jsonStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val out = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val s = arr.optString(i, "")
            if (s.isNotBlank()) out.add(s)
        }
        return out
    }
}
