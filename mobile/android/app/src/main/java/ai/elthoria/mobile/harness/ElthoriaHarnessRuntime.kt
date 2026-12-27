package ai.elthoria.mobile.harness

import android.content.Context
import ai.elthoria.mobile.model.SdxOwnerThreadLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.Closeable
import java.io.File

/**
 * Tool dispatcher interface consumed by [ElthoriaLocalGmEngine] so all 26 embedded Elthoria
 * mobile RPCs (world sim, Kompile graph reasoning, bot hooks, combat, oracle, and 5-ft board
 * vision) can be invoked both on-device and in JVM unit tests.
 */
interface ElthoriaToolDispatcher {
    val isAvailable: Boolean

    fun toolCatalogJson(): JSONArray

    suspend fun call(method: String, paramsJson: String = "{}"): String
}

/**
 * Thread-affine single-isolate owner of {@code libelthoria_harness_android.so}.
 *
 * <p>Because {@code libelthoria_harness_android.so} is built with {@code -H:-SpawnIsolates},
 * all {@code emh_*} calls execute on one dedicated OS thread via [SdxOwnerThreadLifecycle].
 */
class ElthoriaHarnessRuntime(
    context: Context,
) : ElthoriaToolDispatcher, Closeable {

    private val dataDir = File(context.applicationContext.filesDir, "elthoria-data").apply { mkdirs() }
    private val owner = SdxOwnerThreadLifecycle("elthoria-harness-owner")

    @Volatile
    private var isolateThread: Long = 0L

    @Volatile
    private var initialized: Boolean = false

    override val isAvailable: Boolean
        get() = ElthoriaHarnessNative.isLoaded()

    fun loadErrorMessage(): String? = ElthoriaHarnessNative.loadError()?.message

    private fun ensureInitializedOnOwner(): Long {
        ElthoriaHarnessNative.ensureLoaded()
        if (isolateThread == 0L) {
            val thread = ElthoriaHarnessNative.createIsolate()
            check(thread != 0L) { "emh_create_isolate returned null thread handle" }
            val rc = ElthoriaHarnessNative.init(thread, dataDir.absolutePath)
            if (rc != 0) {
                val err = ElthoriaHarnessNative.lastError(thread)
                ElthoriaHarnessNative.tearDownIsolate(thread)
                error("emh_init failed ($rc): $err")
            }
            isolateThread = thread
            initialized = true
        }
        return isolateThread
    }

    suspend fun abiVersion(): Int = withContext(Dispatchers.IO) {
        owner.submit {
            val thread = ensureInitializedOnOwner()
            ElthoriaHarnessNative.abiVersion(thread)
        }
    }

    override suspend fun call(method: String, paramsJson: String): String = withContext(Dispatchers.IO) {
        if (!isAvailable) {
            return@withContext JSONObject()
                .put("ok", false)
                .put("method", method)
                .put("error", "Elthoria AOT harness native library not loaded: ${loadErrorMessage() ?: "missing .so"}")
                .toString()
        }
        owner.submit {
            val thread = ensureInitializedOnOwner()
            ElthoriaHarnessNative.callJson(thread, method, paramsJson.ifBlank { "{}" })
        }
    }

    override fun toolCatalogJson(): JSONArray = defaultToolCatalog()

    override fun close() {
        owner.closeWith {
            if (isolateThread != 0L && ElthoriaHarnessNative.isLoaded()) {
                if (initialized) {
                    runCatching { ElthoriaHarnessNative.shutdown(isolateThread) }
                    initialized = false
                }
                runCatching { ElthoriaHarnessNative.tearDownIsolate(isolateThread) }
                isolateThread = 0L
            }
        }
    }

    companion object {
        fun defaultToolCatalog(): JSONArray {
            val tools = JSONArray()
            fun addTool(name: String, description: String, props: Map<String, Pair<String, String>>, required: List<String> = emptyList()) {
                val properties = JSONObject()
                props.forEach { (k, v) ->
                    properties.put(k, JSONObject().put("type", v.first).put("description", v.second))
                }
                val params = JSONObject()
                    .put("type", "object")
                    .put("properties", properties)
                if (required.isNotEmpty()) {
                    params.put("required", JSONArray(required))
                }
                tools.put(
                    JSONObject()
                        .put("type", "function")
                        .put(
                            "function",
                            JSONObject()
                                .put("name", name)
                                .put("description", description)
                                .put("parameters", params),
                        ),
                )
            }

            addTool(
                "mcp_tool_search",
                "Search all 48 embedded offline AOT tools and all 365+ remote Elthoria MCP RPG tools (characters, spells, monsters, quests, encounters, inventory, hex maps, tactical grids, world sim, board vision) by keyword or category.",
                mapOf(
                    "query" to ("string" to "Keyword or category, e.g. 'spell', 'character', 'quest', 'hex_map', 'board'"),
                    "limit" to ("integer" to "Max tools to return (default 15)"),
                ),
            )
            addTool(
                "mcp_tool_call",
                "Invoke any Elthoria tool discovered via mcp_tool_search by its exact canonical name and JSON arguments.",
                mapOf(
                    "name" to ("string" to "Exact canonical tool name returned by mcp_tool_search"),
                    "arguments" to ("object" to "JSON object of tool arguments"),
                ),
                required = listOf("name"),
            )
            addTool(
                "world.create",
                "Create a new persistent Elthoria campaign world with seed, factions, settlements, and Kompile knowledge graph.",
                mapOf(
                    "worldId" to ("string" to "Optional world identifier"),
                    "name" to ("string" to "Campaign world name"),
                    "seed" to ("integer" to "Deterministic world generation seed"),
                ),
            )
            addTool(
                "world.advance",
                "Advance the living world simulation by a number of days and return emergent world events.",
                mapOf(
                    "worldId" to ("string" to "World identifier"),
                    "days" to ("integer" to "Days to simulate"),
                ),
                required = listOf("worldId"),
            )
            addTool(
                "world.health",
                "Inspect OWL-RL + world-building knowledge graph health, tension, and entity counts.",
                mapOf("worldId" to ("string" to "World identifier")),
                required = listOf("worldId"),
            )
            addTool(
                "graph.query",
                "Query Elthoria's live Kompile GraphQueryEngine across entities, factions, quests, and locations.",
                mapOf(
                    "worldId" to ("string" to "World identifier"),
                    "query" to ("string" to "Graph query text or relation pattern"),
                ),
                required = listOf("worldId", "query"),
            )
            addTool(
                "bot.observe",
                "Observe current world state, local threats, and open hooks for an NPC or player bot.",
                mapOf(
                    "worldId" to ("string" to "World identifier"),
                    "actorId" to ("string" to "Character or NPC identifier"),
                ),
                required = listOf("worldId"),
            )
            addTool(
                "combat.recommend",
                "Recommend a tactical Pathfinder 1e combat action for the active combatant.",
                mapOf(
                    "combatant" to ("string" to "Active combatant name"),
                    "hp" to ("integer" to "Current HP"),
                    "maxHp" to ("integer" to "Max HP"),
                    "target" to ("string" to "Primary opponent name"),
                ),
            )
            addTool(
                "oracle.fate_check",
                "Consult the solo/co-op RPG fate oracle with likelihood and chaos factor.",
                mapOf(
                    "question" to ("string" to "Yes/no GM oracle question"),
                    "likelihood" to ("string" to "Odds such as LIKELY, FIFTY_FIFTY, UNLIKELY"),
                    "chaosFactor" to ("integer" to "Chaos factor 1..9"),
                ),
                required = listOf("question"),
            )
            addTool(
                "dice.roll",
                "Roll tabletop RPG dice using standard notation (e.g. '1d20+5', '4d6kh3', '2d20kl1', '3d8').",
                mapOf(
                    "notation" to ("string" to "Dice notation such as 1d20+5 or 4d6kh3"),
                    "reason" to ("string" to "Optional roll reason or skill check label"),
                ),
                required = listOf("notation"),
            )
            addTool(
                "board.create",
                "Create a new persistent 5-ft square battlemap board.",
                mapOf(
                    "boardId" to ("string" to "Board identifier"),
                    "name" to ("string" to "Battlemap name"),
                    "cols" to ("integer" to "Grid columns (each 5 ft)"),
                    "rows" to ("integer" to "Grid rows (each 5 ft)"),
                    "feetPerSquare" to ("number" to "Scale in feet per square (default 5.0)"),
                ),
                required = listOf("boardId"),
            )
            addTool(
                "board.calibrate",
                "Calibrate a physical tabletop or VTT battlemap on a 5-ft = 1 square grid using 4 board corners.",
                mapOf(
                    "boardId" to ("string" to "Board identifier"),
                    "cols" to ("integer" to "Grid columns (each 5 ft)"),
                    "rows" to ("integer" to "Grid rows (each 5 ft)"),
                    "feetPerSquare" to ("number" to "Scale in feet per square (default 5.0)"),
                ),
                required = listOf("boardId", "cols", "rows"),
            )
            addTool(
                "board.mini.register",
                "Register a physical miniature or token's visual appearance and character link on a board.",
                mapOf(
                    "boardId" to ("string" to "Board identifier"),
                    "miniId" to ("string" to "Miniature ID"),
                    "name" to ("string" to "Character or monster name"),
                    "appearance" to ("string" to "Visual description for VLM recognition"),
                ),
                required = listOf("boardId", "miniId", "name"),
            )
            addTool(
                "board.observe",
                "Submit observed 5-ft grid token positions (from on-device VLM or manual tap) and compute movement deltas.",
                mapOf(
                    "boardId" to ("string" to "Board identifier"),
                    "observations" to ("array" to "List of {miniId, col, row, confidence}"),
                ),
                required = listOf("boardId", "observations"),
            )
            addTool(
                "board.get",
                "Read current 5-ft square board state, mini placements, and recent movement deltas.",
                mapOf("boardId" to ("string" to "Board identifier")),
                required = listOf("boardId"),
            )
            addTool(
                "board.generate",
                "Procedurally generate a playable 5-ft tactical battlemap (dungeon, cave, tavern, wilderness, ruins).",
                mapOf(
                    "boardId" to ("string" to "Optional board ID"),
                    "biome" to ("string" to "dungeon, cave, tavern, wilderness, ruins"),
                    "width" to ("integer" to "Grid width in 5-ft squares"),
                    "height" to ("integer" to "Grid height in 5-ft squares"),
                ),
            )
            addTool(
                "board.move_token",
                "Move a token on a 5-ft tactical battlemap with Pathfinder 5/10/5 distance validation.",
                mapOf(
                    "boardId" to ("string" to "Board ID"),
                    "subjectId" to ("string" to "Token subject ID"),
                    "x" to ("integer" to "Target column"),
                    "y" to ("integer" to "Target row"),
                ),
                required = listOf("boardId", "subjectId", "x", "y"),
            )
            addTool(
                "board.toggle_fog",
                "Toggle Fog of War shroud on a tactical battlemap.",
                mapOf(
                    "boardId" to ("string" to "Board ID"),
                    "enabled" to ("boolean" to "Enable or disable Fog of War"),
                ),
                required = listOf("boardId"),
            )
            addTool(
                "hex_map.generate",
                "Generate a procedural Pathfinder 1e Hex World Atlas with biomes, settlements, POIs, and factions.",
                mapOf(
                    "mapId" to ("string" to "Map ID"),
                    "title" to ("string" to "World title"),
                    "width" to ("integer" to "Hex columns"),
                    "height" to ("integer" to "Hex rows"),
                ),
            )
            addTool(
                "hex_map.get",
                "Load a persisted Hex World Atlas.",
                mapOf("mapId" to ("string" to "Optional Map ID")),
            )
            addTool(
                "hex_map.update_hex",
                "Update terrain, name, explored flag, or linked tactical board on a hex.",
                mapOf(
                    "mapId" to ("string" to "Map ID"),
                    "q" to ("integer" to "Hex column"),
                    "r" to ("integer" to "Hex row"),
                ),
                required = listOf("mapId", "q", "r"),
            )
            addTool(
                "hero.upsert",
                "Create or update the active Pathfinder 1e hero vitality sheet.",
                mapOf(
                    "name" to ("string" to "Hero name"),
                    "ancestry" to ("string" to "Ancestry"),
                    "className" to ("string" to "Class"),
                    "level" to ("integer" to "Level"),
                    "maxHp" to ("integer" to "Max HP"),
                    "currentHp" to ("integer" to "Current HP"),
                    "ac" to ("integer" to "Armor Class"),
                ),
            )
            addTool(
                "hero.hp",
                "Adjust active hero HP by delta or explicit currentHp.",
                mapOf("delta" to ("integer" to "HP change (negative for damage, positive for healing)")),
            )
            addTool(
                "combat.start",
                "Start an active Pathfinder 1e combat encounter with initiative order.",
                mapOf("encounterName" to ("string" to "Encounter title")),
            )
            addTool(
                "combat.next_turn",
                "Advance combat tracker to the next turn.",
                emptyMap(),
            )
            addTool(
                "combat.end",
                "End the active combat encounter.",
                emptyMap(),
            )
            addTool(
                "play.dashboard",
                "Read unified kompile.dashboard.v1 play state.",
                mapOf("worldId" to ("string" to "Optional active worldId")),
            )
            return tools
        }
    }
}
