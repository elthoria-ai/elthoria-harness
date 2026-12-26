package ai.elthoria.mobile.model

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

data class RemoteServerConfig(
    val baseUrl: String,
    val apiKey: String = "",
    val modelId: String = "elthoria-gm",
)

/**
 * Lightweight remote inference client backing the small `remote` APK flavor (and optional
 * remote mode on accelerator flavors). Speaks standard OpenAI-compatible `/v1/chat/completions`
 * (supported by Kompile Web/Local Runtime and external providers) including structured tool calls.
 */
class RemoteChatClient(
    private val configProvider: () -> RemoteServerConfig,
) : LocalChatModel {

    override val isModelLoaded: Boolean
        get() = configProvider().baseUrl.isNotBlank()

    override val loadedModelLabel: String?
        get() {
            val cfg = configProvider()
            return if (cfg.baseUrl.isBlank()) null else "Remote: ${cfg.modelId} @ ${cfg.baseUrl}"
        }

    override suspend fun renderChatPrompt(messagesJson: String, addGenerationPrompt: Boolean): String {
        // Remote client forwards the structured JSON payload verbatim to generateStreaming.
        return messagesJson
    }

    override suspend fun tokenCount(text: String): Int = (text.length / 4).coerceAtLeast(1)

    override suspend fun generateStreaming(
        prompt: String,
        maxTokens: Int,
        temperature: Double,
        onChunk: (String) -> Unit,
        shouldCancel: () -> Boolean,
    ): LocalGenerationResult = withContext(Dispatchers.IO) {
        val cfg = configProvider()
        require(cfg.baseUrl.isNotBlank()) { "Configure a Remote Elthoria / Kompile server URL in Settings first." }
        if (shouldCancel()) {
            return@withContext LocalGenerationResult(text = "", cancelled = true)
        }

        val payload = runCatching { JSONObject(prompt) }.getOrElse {
            JSONObject().put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
        }
        val requestBody = JSONObject()
            .put("model", cfg.modelId.ifBlank { "elthoria-gm" })
            .put("messages", payload.optJSONArray("messages") ?: JSONArray())
            .put("max_tokens", maxTokens)
            .put("temperature", temperature)
            .put("stream", false)
        payload.optJSONArray("tools")?.takeIf { it.length() > 0 }?.let {
            requestBody.put("tools", it)
        }

        val endpoint = normalizeChatEndpoint(cfg.baseUrl)
        val started = System.currentTimeMillis()
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 120_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            if (cfg.apiKey.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer ${cfg.apiKey.trim()}")
            }
        }
        try {
            OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { it.write(requestBody.toString()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            check(code in 200..299) { "Remote server HTTP $code from $endpoint: ${body.take(300)}" }

            val elapsedSec = ((System.currentTimeMillis() - started).coerceAtLeast(1L)) / 1000.0
            val responseJson = JSONObject(body)
            val message = responseJson.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
                ?: JSONObject()
            val content = message.optString("content", "")
            val toolCalls = message.optJSONArray("tool_calls") ?: JSONArray()
            if (content.isNotEmpty()) {
                onChunk(content)
            }
            val completionTokens = responseJson.optJSONObject("usage")?.optInt("completion_tokens", 0) ?: 0
            val tps = if (completionTokens > 0) completionTokens / elapsedSec else null

            // Encode structured output so parseChatResult can extract both content and tool_calls.
            val structured = JSONObject()
                .put("content", content)
                .put("tool_calls", toolCalls)
                .toString()
            LocalGenerationResult(
                text = structured,
                cancelled = false,
                tokensPerSecond = tps,
                rawMetricsJson = body,
            )
        } finally {
            conn.disconnect()
        }
    }

    override suspend fun parseChatResult(requestJson: String, rawText: String): String {
        // generateStreaming already returned the canonical {content, tool_calls} JSON envelope.
        return rawText
    }

    suspend fun probeHealth(): String = withContext(Dispatchers.IO) {
        val cfg = configProvider()
        require(cfg.baseUrl.isNotBlank()) { "Remote server URL is empty." }
        val base = cfg.baseUrl.trim().trimEnd('/')
        val probeUrls = listOf("$base/api/health", "$base/v1/models", base)
        var lastErr = "No response"
        for (target in probeUrls) {
            val res = runCatching {
                val conn = (URL(target).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    if (cfg.apiKey.isNotBlank()) {
                        setRequestProperty("Authorization", "Bearer ${cfg.apiKey.trim()}")
                    }
                }
                try {
                    val code = conn.responseCode
                    if (code in 200..299) "Connected ($code) via $target" else "HTTP $code from $target"
                } finally {
                    conn.disconnect()
                }
            }
            if (res.isSuccess && res.getOrNull()?.startsWith("Connected") == true) {
                return@withContext res.getOrThrow()
            }
            lastErr = res.getOrElse { it.message ?: "Connection failed" }
        }
        "Unreachable: $lastErr"
    }

    companion object {
        internal fun normalizeChatEndpoint(baseUrl: String): String {
            val trimmed = baseUrl.trim().trimEnd('/')
            return when {
                trimmed.endsWith("/chat/completions") -> trimmed
                trimmed.endsWith("/v1") -> "$trimmed/chat/completions"
                else -> "$trimmed/v1/chat/completions"
            }
        }
    }
}
