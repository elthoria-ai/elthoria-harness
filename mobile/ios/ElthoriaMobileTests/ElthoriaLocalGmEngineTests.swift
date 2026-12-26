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
}
