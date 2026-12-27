package ai.elthoria.mobile.harness

import org.json.JSONArray
import org.json.JSONObject

/**
 * Hybrid tool dispatcher combining:
 * <ol>
 *   <li>All 32 embedded offline AOT Elthoria tools ({@code libelthoria_harness_android.so}), and</li>
 *   <li>All 365+ remote Elthoria MCP server tools via [ElthoriaMcpClient] (Streamable HTTP).</li>
 * </ol>
 *
 * <p>To keep tool prompts fast and reliable for 1.5B–4B local mobile models, [toolCatalogJson]
 * exposes a compact pinned core set plus {@code mcp_tool_search} and {@code mcp_tool_call}
 * meta-tools that dynamically discover and execute every embedded and remote Elthoria tool.
 */
class ElthoriaHybridToolDispatcher(
    private val embedded: ElthoriaToolDispatcher,
    val remoteMcp: ElthoriaMcpClient,
) : ElthoriaToolDispatcher {

    override val isAvailable: Boolean
        get() = embedded.isAvailable || remoteMcp.isConfigured

    override fun toolCatalogJson(): JSONArray = ElthoriaHarnessRuntime.defaultToolCatalog()

    fun summaryLabel(): String {
        val embeddedPart = if (embedded.isAvailable) "32 embedded AOT" else "embedded AOT off"
        val remoteCount = remoteMcp.cachedTools().size
        val remotePart = when {
            remoteCount > 0 -> "$remoteCount remote MCP synced"
            remoteMcp.isConfigured -> "remote MCP configured (tap Sync)"
            else -> "remote MCP unconfigured"
        }
        return "$embeddedPart • $remotePart"
    }

    override suspend fun call(method: String, paramsJson: String): String {
        val canonical = method.trim()
        val payload = paramsJson.ifBlank { "{}" }
        return when (canonical) {
            "mcp_tool_search", "tools.search" -> handleUnifiedSearch(payload)
            "mcp_tool_call", "tools.call" -> handleUnifiedMetaCall(payload)
            "tools.list" -> handleUnifiedList(payload)
            else -> dispatchConcreteTool(canonical, payload)
        }
    }

    private suspend fun handleUnifiedList(paramsJson: String): String {
        val merged = JSONArray()
        val seen = linkedSetOf<String>()
        var embeddedCount = 0

        if (embedded.isAvailable) {
            val raw = runCatching { JSONObject(embedded.call("tools.list", paramsJson)) }.getOrNull()
            val arr = raw?.optJSONObject("result")?.optJSONArray("tools")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val name = item.optString("name")
                    if (name.isNotBlank() && seen.add(name)) {
                        merged.put(JSONObject(item.toString()).put("source", "embedded_aot"))
                        embeddedCount += 1
                    }
                }
            }
        }

        if (remoteMcp.isConfigured && remoteMcp.cachedTools().isEmpty()) {
            remoteMcp.syncTools()
        }
        var remoteCount = 0
        for (tool in remoteMcp.cachedTools()) {
            if (seen.add(tool.name)) {
                merged.put(tool.toSummaryJson())
                remoteCount += 1
            }
        }

        return JSONObject()
            .put("ok", true)
            .put("method", "tools.list")
            .put(
                "result",
                JSONObject()
                    .put("count", merged.length())
                    .put("embeddedCount", embeddedCount)
                    .put("remoteCount", remoteCount)
                    .put("tools", merged),
            )
            .toString()
    }

    private suspend fun handleUnifiedSearch(paramsJson: String): String {
        val args = runCatching { JSONObject(paramsJson) }.getOrElse { JSONObject() }
        val query = args.optString("query", "").trim()
        val limit = args.optInt("limit", 15).coerceIn(1, 50)

        val results = JSONArray()
        val seenNames = linkedSetOf<String>()
        var embeddedMatches = 0
        var remoteMatches = 0

        if (embedded.isAvailable) {
            val embeddedResp = runCatching { JSONObject(embedded.call("tools.search", paramsJson)) }.getOrNull()
            val embeddedArr = embeddedResp?.optJSONObject("result")?.optJSONArray("tools")
            if (embeddedArr != null) {
                for (i in 0 until embeddedArr.length()) {
                    if (results.length() >= limit) break
                    val item = embeddedArr.optJSONObject(i) ?: continue
                    val name = item.optString("name")
                    if (name.isNotBlank() && seenNames.add(name)) {
                        results.put(JSONObject(item.toString()).put("source", "embedded_aot"))
                        embeddedMatches += 1
                    }
                }
            }
        }

        if (remoteMcp.isConfigured && remoteMcp.cachedTools().isEmpty()) {
            remoteMcp.syncTools()
        }
        val remoteHits = remoteMcp.searchTools(query, limit)
        for (hit in remoteHits) {
            if (results.length() >= limit) break
            if (seenNames.add(hit.name)) {
                results.put(hit.toSummaryJson())
                remoteMatches += 1
            }
        }

        return JSONObject()
            .put("ok", true)
            .put("method", "mcp_tool_search")
            .put(
                "result",
                JSONObject()
                    .put("query", query)
                    .put("count", results.length())
                    .put("embeddedMatched", embeddedMatches)
                    .put("remoteMatched", remoteMatches)
                    .put("remoteTotalSynced", remoteMcp.cachedTools().size)
                    .put("tools", results),
            )
            .toString()
    }

    private suspend fun handleUnifiedMetaCall(paramsJson: String): String {
        val args = runCatching { JSONObject(paramsJson) }.getOrElse { JSONObject() }
        val targetName = args.optString("name")
            .ifBlank { args.optString("tool") }
            .ifBlank { args.optString("method") }
            .trim()
        if (targetName.isEmpty()) {
            return JSONObject()
                .put("ok", false)
                .put("method", "mcp_tool_call")
                .put("error", "Missing required 'name' parameter")
                .toString()
        }
        if (targetName == "mcp_tool_call" || targetName == "tools.call") {
            return JSONObject()
                .put("ok", false)
                .put("method", "mcp_tool_call")
                .put("error", "Recursive mcp_tool_call is not allowed")
                .toString()
        }
        val rawTargetArgs = args.opt("arguments") ?: args.opt("params")
        val targetArgsJson = when (rawTargetArgs) {
            is JSONObject -> rawTargetArgs.toString()
            is String -> rawTargetArgs.ifBlank { "{}" }
            else -> "{}"
        }
        return dispatchConcreteTool(targetName, targetArgsJson)
    }

    private suspend fun dispatchConcreteTool(method: String, paramsJson: String): String {
        val preferEmbedded = embedded.isAvailable && (isEmbeddedAotMethod(method) || !remoteMcp.isConfigured)
        if (preferEmbedded) {
            val response = embedded.call(method, paramsJson)
            if (!isUnknownMethodResponse(response) || !remoteMcp.isConfigured) {
                return response
            }
            // Embedded AOT did not recognize the method; fall through to remote MCP server.
            return remoteMcp.callTool(method, paramsJson)
        }

        if (remoteMcp.isConfigured) {
            return remoteMcp.callTool(method, paramsJson)
        }

        return JSONObject()
            .put("ok", false)
            .put("method", method)
            .put(
                "error",
                "Tool '$method' is not available locally and no Remote Elthoria MCP Server URL is configured in Settings.",
            )
            .toString()
    }

    private fun isUnknownMethodResponse(responseJson: String): Boolean {
        val obj = runCatching { JSONObject(responseJson) }.getOrNull() ?: return false
        if (obj.optBoolean("ok", true)) return false
        val err = obj.optString("error", "")
        return err.contains("Unknown method", ignoreCase = true)
    }

    companion object {
        private val EMBEDDED_AOT_METHODS: Set<String> = setOf(
            "harness.info",
            "tools.list",
            "tools.search",
            "tools.call",
            "world.create",
            "world.list",
            "world.overview",
            "world.delete",
            "world.advance",
            "world.lore.preview",
            "world.health",
            "world.discover_relations",
            "world.entity.add",
            "world.entity.update",
            "world.entity.remove",
            "world.entity.admission",
            "world.entity.impact",
            "graph.query",
            "bot.observe",
            "bot.evaluate_action",
            "bot.delta",
            "combat.recommend",
            "oracle.fate_check",
            "dice.roll",
            "board.create",
            "board.get",
            "board.state",
            "board.calibrate",
            "board.mini.register",
            "board.register_mini",
            "board.mini.list",
            "board.observe",
            "board.commit",
            "board.session_log",
        )

        fun isEmbeddedAotMethod(name: String): Boolean = EMBEDDED_AOT_METHODS.contains(name.trim())
    }
}
