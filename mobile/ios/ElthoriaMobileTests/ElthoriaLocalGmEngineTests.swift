import XCTest
@testable import ElthoriaMobile

final class ElthoriaLocalGmEngineTests: XCTestCase {

    private final class FakeChatModel: LocalChatModelProtocol {
        var isModelLoaded: Bool = true
        var loadedModelLabel: String? = "fake-metal"
        var queue: [(String, String)]

        init(_ queue: [(String, String)]) { self.queue = queue }

        func renderChatPrompt(messagesJson: String, addGenerationPrompt: Bool) async throws -> String {
            "PROMPT"
        }

        func generateStreaming(
            prompt: String,
            maxTokens: Int,
            temperature: Double,
            onChunk: @escaping @Sendable (String) -> Void,
            shouldCancel: @escaping @Sendable () -> Bool
        ) async throws -> LocalGenerationOutput {
            let raw = queue[0].0
            onChunk(raw)
            return LocalGenerationOutput(text: raw, cancelled: false, tokensPerSecond: 31.2)
        }

        func parseChatResult(requestJson: String, rawText: String) async throws -> String {
            queue.removeFirst().1
        }
    }

    private final class FakeHarness: ElthoriaToolDispatcherProtocol {
        var isAvailable: Bool = true
        var calls: [(String, String)] = []

        func toolCatalog() -> [[String: Any]] { ElthoriaHarnessRuntime.defaultToolCatalog() }

        func call(method: String, paramsJson: String) async -> String {
            calls.append((method, paramsJson))
            return #"{"ok":true,"answer":"YES"}"#
        }
    }

    func testMultiRoundToolCallExecution() async throws {
        let toolJson = #"{"content":"","tool_calls":[{"id":"c1","function":{"name":"oracle.fate_check","arguments":"{\"question\":\"Is the bridge intact?\"}"}}]}"#
        let finalJson = #"{"content":"The stone bridge holds under the storm.","tool_calls":[]}"#
        let model = FakeChatModel([("call", toolJson), ("The stone bridge holds under the storm.", finalJson)])
        let harness = FakeHarness()
        let engine = ElthoriaLocalGmEngine(model: model, harness: harness)

        let result = try await engine.runTurn(userMessage: "Is the bridge intact?")
        XCTAssertEqual(result.rounds, 2)
        XCTAssertEqual(result.toolCalls.count, 1)
        XCTAssertEqual(harness.calls.first?.0, "oracle.fate_check")
        XCTAssertEqual(result.assistantText, "The stone bridge holds under the storm.")
    }

    func testLivePhaseParsing() {
        let phase = SdxLivePhase.parse("METAL_COMPILE|Compiling MPSGraph|190")
        XCTAssertEqual(phase?.badge, "METAL COMPILE")
        XCTAssertEqual(phase?.elapsedMs, 190)
    }

    private struct FakeMcpTransport: McpHttpTransportProtocol {
        func post(url: String, headers: [String: String], body: String) async throws -> McpHttpResponse {
            let data = Data(body.utf8)
            let obj = (try? JSONSerialization.jsonObject(with: data) as? [String: Any]) ?? [:]
            let method = (obj["method"] as? String) ?? ""
            switch method {
            case "initialize":
                return McpHttpResponse(
                    statusCode: 200,
                    headers: ["Mcp-Session-Id": "ios-sess-7"],
                    body: "event: message\ndata: {\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{\"protocolVersion\":\"2025-03-26\"}}\n\n"
                )
            case "notifications/initialized":
                return McpHttpResponse(statusCode: 202, headers: [:], body: "")
            case "tools/list":
                return McpHttpResponse(
                    statusCode: 200,
                    headers: [:],
                    body: "event: message\ndata: {\"jsonrpc\":\"2.0\",\"id\":2,\"result\":{\"tools\":[{\"name\":\"spell_lookup\",\"description\":\"Look up 5e SRD spells\"}]}}\n\n"
                )
            case "tools/call":
                return McpHttpResponse(
                    statusCode: 200,
                    headers: [:],
                    body: "event: message\ndata: {\"jsonrpc\":\"2.0\",\"id\":3,\"result\":{\"content\":[{\"type\":\"text\",\"text\":\"{\\\"spell\\\":\\\"Shield\\\",\\\"level\\\":1}\"}]}}\n\n"
                )
            default:
                return McpHttpResponse(statusCode: 400, headers: [:], body: "{}")
            }
        }
    }

    func testHybridDispatcherUnifiesEmbeddedAndRemoteMcpTools() async throws {
        let embedded = FakeHarness()
        let remote = ElthoriaMcpClient(
            serverUrlProvider: { "http://mcp.local:8080" },
            transport: FakeMcpTransport()
        )
        let hybrid = ElthoriaHybridToolDispatcher(embedded: embedded, remoteMcp: remote)

        let status = await remote.syncTools()
        XCTAssertTrue(status.connected)
        XCTAssertEqual(status.toolCount, 1)
        XCTAssertEqual(status.sessionId, "ios-sess-7")

        let searchRaw = await hybrid.call(method: "mcp_tool_search", paramsJson: #"{"query":"spell","limit":10}"#)
        XCTAssertTrue(searchRaw.contains("spell_lookup"))

        let remoteCallRaw = await hybrid.call(
            method: "mcp_tool_call",
            paramsJson: #"{"name":"spell_lookup","arguments":{"name":"Shield"}}"#
        )
        XCTAssertTrue(remoteCallRaw.contains("remote_mcp"))
        XCTAssertTrue(remoteCallRaw.contains("Shield"))

        let localCallRaw = await hybrid.call(
            method: "mcp_tool_call",
            paramsJson: #"{"name":"dice.roll","arguments":{"notation":"1d20+5"}}"#
        )
        XCTAssertTrue(localCallRaw.contains("YES"))
        XCTAssertEqual(embedded.calls.last?.0, "dice.roll")
    }
}
