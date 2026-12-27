package ai.elthoria.mobile.harness

import ai.elthoria.mobile.model.LocalChatModel
import org.json.JSONArray
import org.json.JSONObject

data class GmToolCallRecord(
    val id: String,
    val name: String,
    val argumentsJson: String,
    val resultJson: String,
)

data class GmTurnResult(
    val assistantText: String,
    val toolCalls: List<GmToolCallRecord>,
    val rounds: Int,
    val cancelled: Boolean,
    val tokensPerSecond: Double? = null,
)

/**
 * Multi-round local GM agent loop ported from Kompile's {@code ChatEngine.swift} and adapted
 * to Elthoria's embedded AOT harness tools.
 *
 * <p>Flow per round:
 * <ol>
 *   <li>Build tokenizer-owned chat prompt via {@code sdxLlmRenderChatPrompt} with Elthoria tool schemas.</li>
 *   <li>Stream tokens via {@code sdxLlmGenerateStreaming} with cooperative cancellation.</li>
 *   <li>Parse structured tool calls via {@code sdxLlmParseChatResult}.</li>
 *   <li>If a protocol/JSON error occurs, automatically feed back one repair nudge and retry.</li>
 *   <li>Execute each requested Elthoria RPC ({@code world.*}, {@code graph.query}, {@code bot.*},
 *       {@code combat.recommend}, {@code oracle.fate_check}, {@code board.*}) through
 *       [ElthoriaToolDispatcher] and continue until a final narrative reply is produced.</li>
 * </ol>
 */
class ElthoriaLocalGmEngine(
    private val model: LocalChatModel,
    private val harness: ElthoriaToolDispatcher,
    private val maxToolRounds: Int = 6,
    private val systemPrompt: String = DEFAULT_GM_SYSTEM_PROMPT,
) {

    private val conversation = mutableListOf<JSONObject>()

    init {
        reset()
    }

    fun reset() {
        conversation.clear()
        conversation.add(
            JSONObject()
                .put("role", "system")
                .put("content", systemPrompt),
        )
    }

    fun messageCount(): Int = conversation.size

    suspend fun runTurn(
        userMessage: String,
        maxTokensPerRound: Int = 512,
        temperature: Double = 0.7,
        onStreamChunk: (String) -> Unit = {},
        onToolExecuted: (GmToolCallRecord) -> Unit = {},
        shouldCancel: () -> Boolean = { false },
    ): GmTurnResult {
        require(model.isModelLoaded) { "Load a local .sdz or .gguf model before starting a GM turn." }

        conversation.add(
            JSONObject()
                .put("role", "user")
                .put("content", userMessage),
        )

        val allToolRecords = mutableListOf<GmToolCallRecord>()
        val tools = harness.toolCatalogJson()
        var rounds = 0
        var protocolRetries = 0
        var lastTokensPerSecond: Double? = null

        while (rounds < maxToolRounds) {
            rounds += 1
            val requestPayload = JSONObject()
                .put("messages", JSONArray(conversation))
                .put("tools", tools)
                .toString()

            val renderedPrompt = model.renderChatPrompt(requestPayload, addGenerationPrompt = true)
            val generation = model.generateStreaming(
                prompt = renderedPrompt,
                maxTokens = maxTokensPerRound,
                temperature = temperature,
                onChunk = onStreamChunk,
                shouldCancel = shouldCancel,
            )
            lastTokensPerSecond = generation.tokensPerSecond ?: lastTokensPerSecond

            if (generation.cancelled) {
                val partial = generation.text.trim()
                if (partial.isNotEmpty()) {
                    conversation.add(JSONObject().put("role", "assistant").put("content", partial))
                }
                return GmTurnResult(
                    assistantText = partial,
                    toolCalls = allToolRecords,
                    rounds = rounds,
                    cancelled = true,
                    tokensPerSecond = lastTokensPerSecond,
                )
            }

            val parsed = parseStructured(model.parseChatResult(requestPayload, generation.text), generation.text)
            if (parsed.protocolError != null && protocolRetries < MAX_PROTOCOL_RETRIES) {
                protocolRetries += 1
                conversation.add(JSONObject().put("role", "assistant").put("content", generation.text))
                conversation.add(
                    JSONObject()
                        .put("role", "user")
                        .put(
                            "content",
                            "Your last tool call could not be parsed (${parsed.protocolError}). " +
                                "Emit valid JSON arguments matching the declared Elthoria tool schema or reply directly.",
                        ),
                )
                continue
            }

            if (parsed.toolCalls.isEmpty()) {
                val finalContent = parsed.content.ifBlank { generation.text.trim() }
                conversation.add(JSONObject().put("role", "assistant").put("content", finalContent))
                return GmTurnResult(
                    assistantText = finalContent,
                    toolCalls = allToolRecords,
                    rounds = rounds,
                    cancelled = false,
                    tokensPerSecond = lastTokensPerSecond,
                )
            }

            val assistantMsg = JSONObject()
                .put("role", "assistant")
                .put("content", parsed.content)
                .put("tool_calls", parsed.rawToolCallsJson)
            conversation.add(assistantMsg)

            for (call in parsed.toolCalls) {
                if (shouldCancel()) {
                    return GmTurnResult(
                        assistantText = parsed.content,
                        toolCalls = allToolRecords,
                        rounds = rounds,
                        cancelled = true,
                        tokensPerSecond = lastTokensPerSecond,
                    )
                }
                val resultJson = harness.call(call.name, call.argumentsJson)
                val record = GmToolCallRecord(
                    id = call.id,
                    name = call.name,
                    argumentsJson = call.argumentsJson,
                    resultJson = resultJson,
                )
                allToolRecords.add(record)
                onToolExecuted(record)
                conversation.add(
                    JSONObject()
                        .put("role", "tool")
                        .put("tool_call_id", call.id)
                        .put("name", call.name)
                        .put("content", resultJson),
                )
            }
        }

        val fallback = "Reached the maximum of $maxToolRounds local GM tool rounds."
        conversation.add(JSONObject().put("role", "assistant").put("content", fallback))
        return GmTurnResult(
            assistantText = fallback,
            toolCalls = allToolRecords,
            rounds = rounds,
            cancelled = false,
            tokensPerSecond = lastTokensPerSecond,
        )
    }

    private data class ParsedToolCall(
        val id: String,
        val name: String,
        val argumentsJson: String,
    )

    private data class ParsedChatOutput(
        val content: String,
        val toolCalls: List<ParsedToolCall>,
        val rawToolCallsJson: JSONArray,
        val protocolError: String?,
    )

    private fun parseStructured(parsedJson: String, fallbackRaw: String): ParsedChatOutput {
        return runCatching {
            val obj = JSONObject(parsedJson)
            val error = obj.optString("protocolError")
                .ifBlank { obj.optString("error") }
                .takeIf { it.isNotBlank() }
            val content = obj.optString("content", "")
            val rawCalls = obj.optJSONArray("tool_calls") ?: obj.optJSONArray("toolCalls") ?: JSONArray()
            val calls = mutableListOf<ParsedToolCall>()
            for (i in 0 until rawCalls.length()) {
                val item = rawCalls.optJSONObject(i) ?: continue
                val fn = item.optJSONObject("function") ?: item
                val name = fn.optString("name").trim()
                if (name.isEmpty()) continue
                val id = item.optString("id").ifBlank { "call_${i + 1}" }
                val rawArgs = fn.opt("arguments")
                val argsJson = when (rawArgs) {
                    is JSONObject -> rawArgs.toString()
                    is String -> rawArgs.ifBlank { "{}" }
                    else -> "{}"
                }
                calls.add(ParsedToolCall(id = id, name = name, argumentsJson = argsJson))
            }
            ParsedChatOutput(
                content = content,
                toolCalls = calls,
                rawToolCallsJson = rawCalls,
                protocolError = error,
            )
        }.getOrElse {
            ParsedChatOutput(
                content = fallbackRaw.trim(),
                toolCalls = emptyList(),
                rawToolCallsJson = JSONArray(),
                protocolError = null,
            )
        }
    }

    companion object {
        private const val MAX_PROTOCOL_RETRIES = 1

        const val DEFAULT_GM_SYSTEM_PROMPT =
            "You are the Elthoria AI Game Master running on mobile hardware with access to Elthoria's " +
                "embedded offline AOT engine and optional remote Elthoria MCP server. " +
                "Use pinned tools (world.*, graph.query, bot.observe, combat.recommend, oracle.fate_check, " +
                "dice.roll, board.*) directly, and use mcp_tool_search + mcp_tool_call whenever you need " +
                "any additional Elthoria RPG tool (entities, spells, characters, quests, encounters, inventory, " +
                "or full MCP server tools). Ground every ruling and 5-ft tactical square move in live tool state. " +
                "Keep responses vivid and concise."
    }
}
