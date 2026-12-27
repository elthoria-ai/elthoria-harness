package ai.elthoria.mobile

import ai.elthoria.mobile.acquisition.HuggingFaceModelDownloader
import ai.elthoria.mobile.diagnostics.NativeRuntimeDiagnostics
import ai.elthoria.mobile.harness.ElthoriaHarnessRuntime
import ai.elthoria.mobile.harness.ElthoriaHybridToolDispatcher
import ai.elthoria.mobile.harness.ElthoriaLocalGmEngine
import ai.elthoria.mobile.harness.ElthoriaMcpClient
import ai.elthoria.mobile.harness.ElthoriaToolDispatcher
import ai.elthoria.mobile.harness.McpHttpResponse
import ai.elthoria.mobile.harness.McpHttpTransport
import ai.elthoria.mobile.model.LocalChatModel
import ai.elthoria.mobile.model.LocalGenerationResult
import ai.elthoria.mobile.model.MemoryPreflightReport
import ai.elthoria.mobile.model.ModelPreparationMemoryPreflight
import ai.elthoria.mobile.model.RemoteChatClient
import ai.elthoria.mobile.model.SdxLivePhaseMonitor
import ai.elthoria.mobile.model.SdxOwnerThreadLifecycle
import ai.elthoria.mobile.staging.ModelStagingHandoff
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ElthoriaLocalGmEngineTest {

    private class FakeLocalChatModel(
        private val responses: ArrayDeque<Pair<String, String>>,
    ) : LocalChatModel {
        override val isModelLoaded: Boolean = true
        override val loadedModelLabel: String = "fake-sdx-vulkan"
        val renderedRequests = mutableListOf<String>()

        override suspend fun renderChatPrompt(messagesJson: String, addGenerationPrompt: Boolean): String {
            renderedRequests.add(messagesJson)
            return "PROMPT:${renderedRequests.size}"
        }

        override suspend fun tokenCount(text: String): Int = text.length / 4

        override suspend fun generateStreaming(
            prompt: String,
            maxTokens: Int,
            temperature: Double,
            onChunk: (String) -> Unit,
            shouldCancel: () -> Boolean,
        ): LocalGenerationResult {
            val (raw, _) = responses.first()
            onChunk(raw)
            return LocalGenerationResult(text = raw, cancelled = false, tokensPerSecond = 24.5)
        }

        override suspend fun parseChatResult(requestJson: String, rawText: String): String {
            val (_, parsed) = responses.removeFirst()
            return parsed
        }
    }

    private class FakeHarnessDispatcher : ElthoriaToolDispatcher {
        override val isAvailable: Boolean = true
        val invoked = mutableListOf<Pair<String, String>>()

        override fun toolCatalogJson(): JSONArray = ElthoriaHarnessRuntime.defaultToolCatalog()

        override suspend fun call(method: String, paramsJson: String): String {
            invoked.add(method to paramsJson)
            return JSONObject()
                .put("ok", true)
                .put("method", method)
                .put("result", JSONObject().put("answer", "YES").put("worldId", "w1"))
                .toString()
        }
    }

    @Test
    fun executesMultiRoundToolCallsAgainstElthoriaHarness() = runTest {
        val toolCallParsed = JSONObject()
            .put("content", "")
            .put(
                "tool_calls",
                JSONArray().put(
                    JSONObject()
                        .put("id", "tc_1")
                        .put(
                            "function",
                            JSONObject()
                                .put("name", "oracle.fate_check")
                                .put("arguments", JSONObject().put("question", "Are the gates guarded?").toString()),
                        ),
                ),
            )
            .toString()
        val finalParsed = JSONObject()
            .put("content", "Two iron-helmed sentries block the northern arch.")
            .put("tool_calls", JSONArray())
            .toString()

        val model = FakeLocalChatModel(
            ArrayDeque(
                listOf(
                    "call_oracle" to toolCallParsed,
                    "Two iron-helmed sentries block the northern arch." to finalParsed,
                ),
            ),
        )
        val harness = FakeHarnessDispatcher()
        val engine = ElthoriaLocalGmEngine(model = model, harness = harness)

        val result = engine.runTurn("Are the northern gates guarded?")

        assertFalse(result.cancelled)
        assertEquals(2, result.rounds)
        assertEquals(1, result.toolCalls.size)
        assertEquals("oracle.fate_check", result.toolCalls[0].name)
        assertEquals("Two iron-helmed sentries block the northern arch.", result.assistantText)
        assertEquals(1, harness.invoked.size)
        assertEquals("oracle.fate_check", harness.invoked[0].first)
        assertEquals(24.5, result.tokensPerSecond ?: 0.0, 0.01)
    }

    @Test
    fun retriesOnceOnStructuredToolProtocolError() = runTest {
        val badParsed = JSONObject()
            .put("content", "")
            .put("protocolError", "Malformed JSON arguments")
            .toString()
        val goodParsed = JSONObject()
            .put("content", "The goblin retreats 15 feet (3 squares) across the hall.")
            .put("tool_calls", JSONArray())
            .toString()

        val model = FakeLocalChatModel(
            ArrayDeque(
                listOf(
                    "{bad" to badParsed,
                    "The goblin retreats 15 feet (3 squares) across the hall." to goodParsed,
                ),
            ),
        )
        val engine = ElthoriaLocalGmEngine(model = model, harness = FakeHarnessDispatcher())

        val result = engine.runTurn("Where does the goblin move?")

        assertEquals(2, result.rounds)
        assertTrue(result.assistantText.contains("15 feet"))
        assertEquals(2, model.renderedRequests.size)
    }

    @Test
    fun ownerThreadLifecyclePinsAllCallsToOneOsThread() {
        val lifecycle = SdxOwnerThreadLifecycle("test-sdx-owner")
        try {
            val id1 = lifecycle.submit { Thread.currentThread().id }
            val id2 = lifecycle.submit { Thread.currentThread().id }
            val nested = lifecycle.submit { lifecycle.submit { Thread.currentThread().id } }
            assertEquals(id1, id2)
            assertEquals(id1, nested)
        } finally {
            lifecycle.close()
        }
        assertTrue(lifecycle.isClosed())
    }

    @Test
    fun livePhaseMonitorParsesKompilePhaseBadges() {
        val compile = SdxLivePhaseMonitor.parseLine("DSP_COMPILE|Building HTP graph|420")
        assertNotNull(compile)
        assertEquals("DSP COMPILE", compile!!.badge)
        assertEquals(420L, compile.elapsedMs)

        val decode = SdxLivePhaseMonitor.parseLine("DECODING|tok/s=21.4|1250")
        assertNotNull(decode)
        assertEquals("DECODING", decode!!.badge)
    }

    @Test
    fun modelStagingHandoffValidatesAndBuildsTargetUri() {
        assertNull(ModelStagingHandoff.baseUrlProblem("http://workstation:8090", allowBlank = false))
        assertNotNull(ModelStagingHandoff.baseUrlProblem("ftp://bad/host", allowBlank = false))
        assertNotNull(ModelStagingHandoff.baseUrlProblem("http://host:8090/../escape", allowBlank = false))

        val uri = ModelStagingHandoff.build("http://workstation:8090", "android-arm64-nnapi-accelerator")
        assertEquals(
            "http://workstation:8090/download?target=android-arm64-nnapi-accelerator&artifact=model",
            uri.toASCIIString(),
        )
    }

    @Test
    fun memoryPreflightEvaluatesDeviceEnvelope() {
        val ok = ModelPreparationMemoryPreflight.evaluate(
            totalRamBytes = 8L * 1024 * 1024 * 1024,
            availableRamBytes = 4L * 1024 * 1024 * 1024,
            lowMemory = false,
            modelBytes = 1_100L * 1024 * 1024,
        )
        assertEquals(MemoryPreflightReport.Status.OK, ok.status)

        val blocked = ModelPreparationMemoryPreflight.evaluate(
            totalRamBytes = 4L * 1024 * 1024 * 1024,
            availableRamBytes = 1L * 1024 * 1024 * 1024,
            lowMemory = false,
            modelBytes = 3_500L * 1024 * 1024,
        )
        assertEquals(MemoryPreflightReport.Status.BLOCKED, blocked.status)
    }

    @Test
    fun remoteEndpointNormalizationAndHfUrlResolution() {
        assertEquals(
            "http://192.168.1.5:9181/v1/chat/completions",
            RemoteChatClient.normalizeChatEndpoint("http://192.168.1.5:9181"),
        )
        assertEquals(
            "https://api.example.com/v1/chat/completions",
            RemoteChatClient.normalizeChatEndpoint("https://api.example.com/v1"),
        )
        assertEquals(
            "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf?download=true",
            HuggingFaceModelDownloader.resolveDirectUrl("Qwen/Qwen2.5-1.5B-Instruct-GGUF", "qwen2.5-1.5b-instruct-q4_k_m.gguf"),
        )
    }

    @Test
    fun flavorLibraryContractsDistinguishRemoteFromOptimizedVariants() {
        assertTrue(NativeRuntimeDiagnostics.expectedLibrariesForFlavor("remote").isEmpty())
        assertTrue(NativeRuntimeDiagnostics.expectedLibrariesForFlavor("vulkan-gpu").contains("libnd4jvulkan.so"))
        assertTrue(NativeRuntimeDiagnostics.expectedLibrariesForFlavor("google-tensor-g3-nnapi").contains("libnd4jnnapi.so"))
        assertTrue(NativeRuntimeDiagnostics.expectedLibrariesForFlavor("hexagon-htp").contains("libnd4jhexagon.so"))
        assertTrue(NativeRuntimeDiagnostics.expectedLibrariesForFlavor("google-tensor-g5").contains("liblitert-lm.so"))
    }

    @Test
    fun mcpClientPerformsStreamableHttpHandshakeSyncAndToolCall() = runTest {
        val seenHeaders = mutableListOf<Map<String, String>>()
        val transport = McpHttpTransport { url, headers, body ->
            assertEquals("http://mcp.local:8080/mcp/sse", url)
            seenHeaders.add(headers)
            val rpc = JSONObject(body)
            when (rpc.optString("method")) {
                "initialize" -> McpHttpResponse(
                    statusCode = 200,
                    headers = mapOf("Mcp-Session-Id" to "sess-42"),
                    body = "event: message\ndata: {\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{\"protocolVersion\":\"2025-03-26\"}}\n\n",
                )
                "notifications/initialized" -> McpHttpResponse(statusCode = 202, headers = emptyMap(), body = "")
                "tools/list" -> {
                    val cursor = rpc.optJSONObject("params")?.optString("cursor").orEmpty()
                    if (cursor.isEmpty()) {
                        McpHttpResponse(
                            statusCode = 200,
                            headers = emptyMap(),
                            body = "event: message\ndata: {\"jsonrpc\":\"2.0\",\"id\":2,\"result\":{\"tools\":[{\"name\":\"spell_lookup\",\"description\":\"Look up 5e SRD spells by name or level\",\"inputSchema\":{\"type\":\"object\"}}],\"nextCursor\":\"page2\"}}\n\n",
                        )
                    } else {
                        McpHttpResponse(
                            statusCode = 200,
                            headers = emptyMap(),
                            body = "{\"jsonrpc\":\"2.0\",\"id\":3,\"result\":{\"tools\":[{\"name\":\"character_create\",\"description\":\"Create a full 5e player character sheet\",\"inputSchema\":{\"type\":\"object\"}}]}}",
                        )
                    }
                }
                "tools/call" -> {
                    val name = rpc.getJSONObject("params").getString("name")
                    McpHttpResponse(
                        statusCode = 200,
                        headers = emptyMap(),
                        body = "event: message\ndata: {\"jsonrpc\":\"2.0\",\"id\":4,\"result\":{\"content\":[{\"type\":\"text\",\"text\":\"{\\\"spell\\\":\\\"Fireball\\\",\\\"level\\\":3,\\\"tool\\\":\\\"$name\\\"}\"}]}}\n\n",
                    )
                }
                else -> error("Unexpected MCP method: $body")
            }
        }

        val client = ElthoriaMcpClient(serverUrlProvider = { "http://mcp.local:8080" }, transport = transport)
        val status = client.syncTools()
        assertTrue(status.connected)
        assertEquals(2, status.toolCount)
        assertEquals("sess-42", status.sessionId)
        assertEquals(1, client.searchTools("spell").size)
        assertEquals("spell_lookup", client.searchTools("spell").first().name)

        val callResp = JSONObject(client.callTool("spell_lookup", """{"name":"Fireball"}"""))
        assertTrue(callResp.getBoolean("ok"))
        assertEquals("remote_mcp", callResp.getString("source"))
        assertEquals("Fireball", callResp.getJSONObject("result").getString("spell"))
        assertTrue(seenHeaders.any { it["Mcp-Session-Id"] == "sess-42" })
    }

    @Test
    fun hybridDispatcherUnifiesEmbeddedAotAndRemoteMcpTools() = runTest {
        val embedded = object : ElthoriaToolDispatcher {
            override val isAvailable: Boolean = true
            val calls = mutableListOf<String>()
            override fun toolCatalogJson(): JSONArray = ElthoriaHarnessRuntime.defaultToolCatalog()
            override suspend fun call(method: String, paramsJson: String): String {
                calls.add(method)
                if (method == "tools.search") {
                    return JSONObject()
                        .put("ok", true)
                        .put("method", "tools.search")
                        .put(
                            "result",
                            JSONObject().put(
                                "tools",
                                JSONArray().put(
                                    JSONObject().put("name", "dice.roll").put("description", "Roll RPG dice"),
                                ),
                            ),
                        )
                        .toString()
                }
                return JSONObject().put("ok", true).put("source", "embedded_aot").put("method", method).toString()
            }
        }
        val remote = ElthoriaMcpClient(
            serverUrlProvider = { "http://mcp.local:8080/mcp/sse" },
            transport = McpHttpTransport { _, _, body ->
                val rpc = JSONObject(body)
                when (rpc.optString("method")) {
                    "initialize" -> McpHttpResponse(200, mapOf("Mcp-Session-Id" to "s1"), """{"jsonrpc":"2.0","id":1,"result":{}}""")
                    "notifications/initialized" -> McpHttpResponse(202, emptyMap(), "")
                    "tools/list" -> McpHttpResponse(
                        200,
                        emptyMap(),
                        """{"jsonrpc":"2.0","id":2,"result":{"tools":[{"name":"quest_generate","description":"Generate a dynamic tabletop quest"}]}}""",
                    )
                    "tools/call" -> McpHttpResponse(
                        200,
                        emptyMap(),
                        """{"jsonrpc":"2.0","id":3,"result":{"content":[{"type":"text","text":"{\"quest\":\"The Sunken Spire\"}"}]}}""",
                    )
                    else -> error("Unexpected $body")
                }
            },
        )

        val hybrid = ElthoriaHybridToolDispatcher(embedded = embedded, remoteMcp = remote)
        val catalogNames = (0 until hybrid.toolCatalogJson().length()).map {
            hybrid.toolCatalogJson().getJSONObject(it).getJSONObject("function").getString("name")
        }
        assertTrue(catalogNames.contains("mcp_tool_search"))
        assertTrue(catalogNames.contains("mcp_tool_call"))
        assertTrue(catalogNames.contains("dice.roll"))
        assertTrue(catalogNames.contains("board.mini.register"))
        assertTrue(catalogNames.contains("board.get"))

        // Unified search returns both embedded AOT and synced remote MCP tools
        val searchJson = JSONObject(hybrid.call("mcp_tool_search", """{"query":"","limit":20}"""))
        assertTrue(searchJson.getBoolean("ok"))
        val tools = searchJson.getJSONObject("result").getJSONArray("tools")
        val foundNames = (0 until tools.length()).map { tools.getJSONObject(it).getString("name") }
        assertTrue(foundNames.contains("dice.roll"))
        assertTrue(foundNames.contains("quest_generate"))

        // Embedded tool routes locally
        val localResp = JSONObject(hybrid.call("mcp_tool_call", """{"name":"dice.roll","arguments":{"notation":"1d20+5"}}"""))
        assertEquals("embedded_aot", localResp.getString("source"))
        assertTrue(embedded.calls.contains("dice.roll"))

        // Remote-only tool routes to remote MCP server
        val remoteResp = JSONObject(hybrid.call("mcp_tool_call", """{"name":"quest_generate","arguments":{"theme":"ruins"}}"""))
        assertTrue(remoteResp.getBoolean("ok"))
        assertEquals("remote_mcp", remoteResp.getString("source"))
        assertEquals("The Sunken Spire", remoteResp.getJSONObject("result").getString("quest"))
    }
}
