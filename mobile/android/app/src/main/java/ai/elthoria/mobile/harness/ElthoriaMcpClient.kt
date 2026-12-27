package ai.elthoria.mobile.harness

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicInteger

data class McpRemoteTool(
    val name: String,
    val description: String,
    val inputSchemaJson: String = """{"type":"object","properties":{}}""",
) {
    fun toSummaryJson(): JSONObject = JSONObject()
        .put("name", name)
        .put("source", "remote_mcp")
        .put("description", description)
        .put("parameters", runCatching { JSONObject(inputSchemaJson) }.getOrElse { JSONObject().put("type", "object") })
}

data class McpSyncStatus(
    val connected: Boolean,
    val endpoint: String,
    val toolCount: Int,
    val sessionId: String? = null,
    val errorMessage: String? = null,
)

data class McpHttpResponse(
    val statusCode: Int,
    val headers: Map<String, String>,
    val body: String,
)

/**
 * Pluggable HTTP transport for [ElthoriaMcpClient] so Streamable HTTP / SSE parsing and
 * JSON-RPC session handling can be unit-tested offline on the JVM.
 */
fun interface McpHttpTransport {
    fun post(url: String, headers: Map<String, String>, body: String): McpHttpResponse
}

/**
 * Streamable HTTP MCP client (`POST /mcp/sse`, protocol `2025-03-26`) that connects Elthoria
 * Mobile (both `remote` and local-accelerator flavors) to a full Elthoria MCP server, exposing
 * all 365+ remote RPG tools via `tools/list` and `tools/call`.
 */
class ElthoriaMcpClient(
    private val serverUrlProvider: () -> String,
    private val apiKeyProvider: () -> String = { "" },
    private val transport: McpHttpTransport = DefaultHttpUrlConnectionTransport(),
) {

    private val requestId = AtomicInteger(1)
    private val lock = Any()

    @Volatile
    private var sessionId: String? = null

    @Volatile
    private var activeEndpoint: String = ""

    @Volatile
    private var cachedToolsList: List<McpRemoteTool> = emptyList()

    @Volatile
    private var lastStatus: McpSyncStatus? = null

    val isConfigured: Boolean
        get() = serverUrlProvider().isNotBlank()

    fun cachedTools(): List<McpRemoteTool> = cachedToolsList

    fun lastSyncStatus(): McpSyncStatus? = lastStatus

    fun resetSession() {
        synchronized(lock) {
            sessionId = null
            activeEndpoint = ""
        }
    }

    /**
     * Performs MCP `initialize` -> `notifications/initialized` -> paginated `tools/list`
     * against the configured Elthoria MCP server and caches all discovered tool definitions.
     */
    suspend fun syncTools(): McpSyncStatus = withContext(Dispatchers.IO) {
        val rawUrl = serverUrlProvider().trim()
        if (rawUrl.isBlank()) {
            val status = McpSyncStatus(
                connected = false,
                endpoint = "",
                toolCount = 0,
                errorMessage = "Configure an Elthoria MCP Server URL in Settings first.",
            )
            lastStatus = status
            return@withContext status
        }

        val endpoint = normalizeMcpEndpoint(rawUrl)
        return@withContext runCatching {
            val sid = ensureSessionLocked(endpoint, forceReinit = true)
            val discovered = mutableListOf<McpRemoteTool>()
            var cursor: String? = null
            var pages = 0
            do {
                val params = JSONObject()
                if (!cursor.isNullOrBlank()) {
                    params.put("cursor", cursor)
                }
                val rpc = sendJsonRpc(endpoint, sid, "tools/list", params)
                val error = rpc.optJSONObject("error")
                if (error != null) {
                    error("MCP tools/list error (${error.optInt("code")}): ${error.optString("message")}")
                }
                val result = rpc.optJSONObject("result") ?: JSONObject()
                val toolsArr = result.optJSONArray("tools") ?: JSONArray()
                for (i in 0 until toolsArr.length()) {
                    val item = toolsArr.optJSONObject(i) ?: continue
                    val name = item.optString("name").trim()
                    if (name.isEmpty()) continue
                    val desc = item.optString("description", "")
                    val schema = item.optJSONObject("inputSchema")
                        ?: item.optJSONObject("parameters")
                        ?: JSONObject().put("type", "object").put("properties", JSONObject())
                    discovered.add(McpRemoteTool(name = name, description = desc, inputSchemaJson = schema.toString()))
                }
                cursor = result.optString("nextCursor").takeIf { it.isNotBlank() }
                pages += 1
            } while (cursor != null && pages < 50)

            cachedToolsList = discovered
            McpSyncStatus(
                connected = true,
                endpoint = endpoint,
                toolCount = discovered.size,
                sessionId = sid,
            )
        }.getOrElse { err ->
            McpSyncStatus(
                connected = false,
                endpoint = endpoint,
                toolCount = cachedToolsList.size,
                sessionId = sessionId,
                errorMessage = err.message ?: "MCP sync failed",
            )
        }.also { lastStatus = it }
    }

    /**
     * Searches the cached remote MCP tool catalog by case-insensitive keyword / token match.
     */
    fun searchTools(query: String, limit: Int = 20): List<McpRemoteTool> {
        val clamped = limit.coerceIn(1, 100)
        val all = cachedToolsList
        if (all.isEmpty()) return emptyList()
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all.take(clamped)

        val tokens = q.split(Regex("[\\s._:/-]+")).filter { it.isNotBlank() }
        return all.mapNotNull { tool ->
            val nameLower = tool.name.lowercase()
            val descLower = tool.description.lowercase()
            var score = 0
            if (nameLower == q) score += 100
            else if (nameLower.startsWith(q)) score += 60
            else if (nameLower.contains(q)) score += 40
            if (descLower.contains(q)) score += 15
            for (tok in tokens) {
                if (nameLower.contains(tok)) score += 12
                if (descLower.contains(tok)) score += 5
            }
            if (score > 0) score to tool else null
        }.sortedWith(compareByDescending<Pair<Int, McpRemoteTool>> { it.first }.thenBy { it.second.name })
            .take(clamped)
            .map { it.second }
    }

    /**
     * Executes a remote Elthoria MCP tool via JSON-RPC `tools/call`, automatically initializing
     * (or re-initializing on expired session) the Streamable HTTP MCP session.
     */
    suspend fun callTool(name: String, argumentsJson: String = "{}"): String = withContext(Dispatchers.IO) {
        val rawUrl = serverUrlProvider().trim()
        if (rawUrl.isBlank()) {
            return@withContext JSONObject()
                .put("ok", false)
                .put("source", "remote_mcp")
                .put("tool", name)
                .put("error", "Remote Elthoria MCP server URL is not configured.")
                .toString()
        }

        val endpoint = normalizeMcpEndpoint(rawUrl)
        val argsObj = runCatching {
            val trimmed = argumentsJson.trim()
            if (trimmed.isEmpty()) JSONObject() else JSONObject(trimmed)
        }.getOrElse { JSONObject() }

        return@withContext runCatching {
            var sid = ensureSessionLocked(endpoint, forceReinit = false)
            var rpc = runCatching {
                sendJsonRpc(
                    endpoint = endpoint,
                    sessionId = sid,
                    method = "tools/call",
                    params = JSONObject().put("name", name).put("arguments", argsObj),
                )
            }.getOrElse { firstErr ->
                // Retry once with a fresh MCP session in case the server restarted or expired Mcp-Session-Id.
                sid = ensureSessionLocked(endpoint, forceReinit = true)
                sendJsonRpc(
                    endpoint = endpoint,
                    sessionId = sid,
                    method = "tools/call",
                    params = JSONObject().put("name", name).put("arguments", argsObj),
                )
            }

            val rpcErr = rpc.optJSONObject("error")
            if (rpcErr != null) {
                return@runCatching JSONObject()
                    .put("ok", false)
                    .put("source", "remote_mcp")
                    .put("tool", name)
                    .put("error", rpcErr.optString("message", "MCP JSON-RPC error"))
                    .put("code", rpcErr.optInt("code", -32000))
                    .toString()
            }

            val result = rpc.optJSONObject("result") ?: JSONObject()
            val isError = result.optBoolean("isError", false)
            val unwrapped = unwrapMcpContent(result)
            JSONObject()
                .put("ok", !isError)
                .put("source", "remote_mcp")
                .put("tool", name)
                .put("result", unwrapped)
                .toString()
        }.getOrElse { err ->
            JSONObject()
                .put("ok", false)
                .put("source", "remote_mcp")
                .put("tool", name)
                .put("error", err.message ?: "Remote MCP call failed")
                .toString()
        }
    }

    private fun ensureSessionLocked(endpoint: String, forceReinit: Boolean): String {
        synchronized(lock) {
            val existing = sessionId
            if (!forceReinit && !existing.isNullOrBlank() && activeEndpoint == endpoint) {
                return existing
            }
            val initParams = JSONObject()
                .put("protocolVersion", PROTOCOL_VERSION)
                .put("capabilities", JSONObject())
                .put(
                    "clientInfo",
                    JSONObject()
                        .put("name", "elthoria-mobile-android")
                        .put("version", "0.1.10"),
                )
            val initBody = JSONObject()
                .put("jsonrpc", "2.0")
                .put("id", requestId.getAndIncrement())
                .put("method", "initialize")
                .put("params", initParams)
                .toString()

            val response = transport.post(endpoint, buildHeaders(null), initBody)
            check(response.statusCode in 200..299) {
                "MCP initialize failed (HTTP ${response.statusCode}) at $endpoint: ${response.body.take(300)}"
            }
            val newSessionId = response.headers.entries
                .firstOrNull { it.key.equals("Mcp-Session-Id", ignoreCase = true) }
                ?.value
                ?.trim()
                .orEmpty()

            // Verify JSON-RPC envelope parsed cleanly even if server doesn't return a session header.
            val initRpc = parseJsonRpcPayload(response.body)
            initRpc.optJSONObject("error")?.let { err ->
                error("MCP initialize error (${err.optInt("code")}): ${err.optString("message")}")
            }

            // Send MCP notifications/initialized handshake (Streamable HTTP returns 202 Accepted).
            val notifBody = JSONObject()
                .put("jsonrpc", "2.0")
                .put("method", "notifications/initialized")
                .toString()
            runCatching { transport.post(endpoint, buildHeaders(newSessionId.ifBlank { null }), notifBody) }

            sessionId = newSessionId.ifBlank { null }
            activeEndpoint = endpoint
            return newSessionId
        }
    }

    private fun sendJsonRpc(endpoint: String, sessionId: String?, method: String, params: JSONObject): JSONObject {
        val body = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", requestId.getAndIncrement())
            .put("method", method)
            .put("params", params)
            .toString()
        val response = transport.post(endpoint, buildHeaders(sessionId?.takeIf { it.isNotBlank() }), body)
        check(response.statusCode in 200..299) {
            "MCP $method failed (HTTP ${response.statusCode}) at $endpoint: ${response.body.take(300)}"
        }
        return parseJsonRpcPayload(response.body)
    }

    private fun buildHeaders(sessionId: String?): Map<String, String> {
        val headers = linkedMapOf(
            "Content-Type" to "application/json",
            "Accept" to "application/json, text/event-stream",
        )
        if (!sessionId.isNullOrBlank()) {
            headers["Mcp-Session-Id"] = sessionId
        }
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isNotEmpty()) {
            headers["Authorization"] = "Bearer $apiKey"
        }
        return headers
    }

    private class DefaultHttpUrlConnectionTransport : McpHttpTransport {
        override fun post(url: String, headers: Map<String, String>, body: String): McpHttpResponse {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 60_000
                doOutput = true
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            return try {
                OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { it.write(body) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val responseBody = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
                val responseHeaders = linkedMapOf<String, String>()
                conn.headerFields.forEach { (k, values) ->
                    if (!k.isNullOrBlank() && !values.isNullOrEmpty()) {
                        responseHeaders[k] = values.first()
                    }
                }
                McpHttpResponse(statusCode = code, headers = responseHeaders, body = responseBody)
            } finally {
                conn.disconnect()
            }
        }
    }

    companion object {
        const val PROTOCOL_VERSION = "2025-03-26"

        fun normalizeMcpEndpoint(rawUrl: String): String {
            val trimmed = rawUrl.trim().trimEnd('/')
            return when {
                trimmed.endsWith("/mcp/sse") -> trimmed
                trimmed.endsWith("/mcp") -> trimmed
                else -> "$trimmed/mcp/sse"
            }
        }

        /**
         * Parses either a direct JSON-RPC response body or a Streamable HTTP SSE stream
         * (`event: message\ndata: {...}\n\n`), returning the last JSON-RPC object with `result` or `error`.
         */
        fun parseJsonRpcPayload(rawBody: String): JSONObject {
            val trimmed = rawBody.trim()
            if (trimmed.isEmpty()) return JSONObject()
            if (trimmed.startsWith("{")) {
                return JSONObject(trimmed)
            }
            var lastJson: JSONObject? = null
            val dataLines = StringBuilder()
            fun flushEvent() {
                val payload = dataLines.toString().trim()
                dataLines.setLength(0)
                if (payload.startsWith("{")) {
                    runCatching { JSONObject(payload) }.getOrNull()?.let { obj ->
                        if (obj.has("result") || obj.has("error") || obj.has("jsonrpc")) {
                            lastJson = obj
                        }
                    }
                }
            }
            for (rawLine in trimmed.lineSequence()) {
                val line = rawLine.trimEnd('\r')
                if (line.isEmpty()) {
                    flushEvent()
                } else if (line.startsWith("data:")) {
                    if (dataLines.isNotEmpty()) dataLines.append('\n')
                    dataLines.append(line.removePrefix("data:").trimStart())
                }
            }
            flushEvent()
            return lastJson ?: error("Unparseable MCP Streamable HTTP response: ${trimmed.take(240)}")
        }

        private fun unwrapMcpContent(result: JSONObject): Any {
            val content = result.optJSONArray("content")
            if (content != null && content.length() > 0) {
                val texts = mutableListOf<String>()
                for (i in 0 until content.length()) {
                    val item = content.optJSONObject(i) ?: continue
                    val text = item.optString("text")
                    if (text.isNotEmpty()) texts.add(text)
                }
                if (texts.size == 1) {
                    val single = texts.first().trim()
                    if (single.startsWith("{")) {
                        runCatching { JSONObject(single) }.getOrNull()?.let { return it }
                    }
                    if (single.startsWith("[")) {
                        runCatching { JSONArray(single) }.getOrNull()?.let { return it }
                    }
                    return single
                }
                if (texts.isNotEmpty()) {
                    return texts.joinToString("\n")
                }
            }
            return result
        }
    }
}
