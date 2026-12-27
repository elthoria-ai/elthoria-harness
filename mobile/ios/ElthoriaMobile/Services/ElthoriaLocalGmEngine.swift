import Foundation

public struct GmToolCallRecord: Identifiable, Sendable {
    public let id: String
    public let name: String
    public let argumentsJson: String
    public let resultJson: String
}

public struct GmTurnResult: Sendable {
    public let assistantText: String
    public let toolCalls: [GmToolCallRecord]
    public let rounds: Int
    public let cancelled: Bool
    public let tokensPerSecond: Double?
}

/// Multi-round structured tool-calling GM engine ported from Kompile's `ChatEngine.swift`.
public final class ElthoriaLocalGmEngine {
    public static let defaultSystemPrompt =
        "You are the Elthoria AI Game Master running on iOS with Metal/CoreML-ANE and access to Elthoria's " +
        "embedded offline AOT engine plus optional remote Elthoria MCP server. " +
        "Use pinned tools (world.*, graph.query, bot.observe, combat.recommend, oracle.fate_check, dice.roll, board.*) " +
        "directly, and call mcp_tool_search + mcp_tool_call whenever you need any additional Elthoria RPG tool " +
        "(entities, spells, characters, quests, encounters, inventory, or full MCP server tools)."

    private let model: LocalChatModelProtocol
    private let harness: ElthoriaToolDispatcherProtocol
    private let maxToolRounds: Int
    private let systemPrompt: String
    private var conversation: [[String: Any]] = []

    public init(
        model: LocalChatModelProtocol,
        harness: ElthoriaToolDispatcherProtocol,
        maxToolRounds: Int = 6,
        systemPrompt: String = ElthoriaLocalGmEngine.defaultSystemPrompt
    ) {
        self.model = model
        self.harness = harness
        self.maxToolRounds = maxToolRounds
        self.systemPrompt = systemPrompt
        reset()
    }

    public func reset() {
        conversation = [["role": "system", "content": systemPrompt]]
    }

    public func runTurn(
        userMessage: String,
        maxTokensPerRound: Int = 512,
        temperature: Double = 0.7,
        onStreamChunk: @escaping @Sendable (String) -> Void = { _ in },
        onToolExecuted: @escaping (GmToolCallRecord) -> Void = { _ in },
        shouldCancel: @escaping @Sendable () -> Bool = { false }
    ) async throws -> GmTurnResult {
        guard model.isModelLoaded else {
            throw NSError(domain: "ElthoriaGm", code: 1, userInfo: [NSLocalizedDescriptionKey: "Load a local .sdz or .gguf model first."])
        }

        conversation.append(["role": "user", "content": userMessage])
        var allRecords: [GmToolCallRecord] = []
        let tools = harness.toolCatalog()
        var rounds = 0
        var protocolRetries = 0
        var lastTps: Double?

        while rounds < maxToolRounds {
            rounds += 1
            let requestObj: [String: Any] = ["messages": conversation, "tools": tools]
            let requestData = try JSONSerialization.data(withJSONObject: requestObj)
            let requestJson = String(data: requestData, encoding: .utf8) ?? "{}"

            let prompt = try await model.renderChatPrompt(messagesJson: requestJson, addGenerationPrompt: true)
            let gen = try await model.generateStreaming(
                prompt: prompt,
                maxTokens: maxTokensPerRound,
                temperature: temperature,
                onChunk: onStreamChunk,
                shouldCancel: shouldCancel
            )
            lastTps = gen.tokensPerSecond ?? lastTps

            if gen.cancelled {
                let partial = gen.text.trimmingCharacters(in: .whitespacesAndNewlines)
                if !partial.isEmpty {
                    conversation.append(["role": "assistant", "content": partial])
                }
                return GmTurnResult(assistantText: partial, toolCalls: allRecords, rounds: rounds, cancelled: true, tokensPerSecond: lastTps)
            }

            let parsedJson = try await model.parseChatResult(requestJson: requestJson, rawText: gen.text)
            let parsed = parseStructured(parsedJson: parsedJson, fallbackRaw: gen.text)

            if let err = parsed.protocolError, protocolRetries < 1 {
                protocolRetries += 1
                conversation.append(["role": "assistant", "content": gen.text])
                conversation.append([
                    "role": "user",
                    "content": "Tool call parse error (\(err)). Emit valid JSON matching the declared Elthoria tool schema or answer directly."
                ])
                continue
            }

            if parsed.toolCalls.isEmpty {
                let content = parsed.content.isEmpty ? gen.text.trimmingCharacters(in: .whitespacesAndNewlines) : parsed.content
                conversation.append(["role": "assistant", "content": content])
                return GmTurnResult(assistantText: content, toolCalls: allRecords, rounds: rounds, cancelled: false, tokensPerSecond: lastTps)
            }

            conversation.append([
                "role": "assistant",
                "content": parsed.content,
                "tool_calls": parsed.rawToolCalls
            ])

            for call in parsed.toolCalls {
                if shouldCancel() {
                    return GmTurnResult(assistantText: parsed.content, toolCalls: allRecords, rounds: rounds, cancelled: true, tokensPerSecond: lastTps)
                }
                let resultJson = await harness.call(method: call.name, paramsJson: call.argumentsJson)
                let record = GmToolCallRecord(id: call.id, name: call.name, argumentsJson: call.argumentsJson, resultJson: resultJson)
                allRecords.append(record)
                onToolExecuted(record)
                conversation.append([
                    "role": "tool",
                    "tool_call_id": call.id,
                    "name": call.name,
                    "content": resultJson
                ])
            }
        }

        let fallback = "Reached the maximum of \(maxToolRounds) local GM tool rounds."
        conversation.append(["role": "assistant", "content": fallback])
        return GmTurnResult(assistantText: fallback, toolCalls: allRecords, rounds: rounds, cancelled: false, tokensPerSecond: lastTps)
    }

    private struct ParsedCall {
        let id: String
        let name: String
        let argumentsJson: String
    }

    private struct ParsedOutput {
        let content: String
        let toolCalls: [ParsedCall]
        let rawToolCalls: [[String: Any]]
        let protocolError: String?
    }

    private func parseStructured(parsedJson: String, fallbackRaw: String) -> ParsedOutput {
        guard let data = parsedJson.data(using: .utf8),
              let obj = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] else {
            return ParsedOutput(content: fallbackRaw.trimmingCharacters(in: .whitespacesAndNewlines), toolCalls: [], rawToolCalls: [], protocolError: nil)
        }
        let error = (obj["protocolError"] as? String).flatMap { $0.isEmpty ? nil : $0 }
            ?? (obj["error"] as? String).flatMap { $0.isEmpty ? nil : $0 }
        let content = (obj["content"] as? String) ?? ""
        let rawCalls = (obj["tool_calls"] as? [[String: Any]]) ?? (obj["toolCalls"] as? [[String: Any]]) ?? []
        var calls: [ParsedCall] = []
        for (idx, item) in rawCalls.enumerated() {
            let fn = (item["function"] as? [String: Any]) ?? item
            guard let name = (fn["name"] as? String)?.trimmingCharacters(in: .whitespaces), !name.isEmpty else { continue }
            let id = (item["id"] as? String).flatMap { $0.isEmpty ? nil : $0 } ?? "call_\(idx + 1)"
            let argsJson: String
            if let s = fn["arguments"] as? String, !s.isEmpty {
                argsJson = s
            } else if let dict = fn["arguments"] as? [String: Any],
                      let d = try? JSONSerialization.data(withJSONObject: dict),
                      let s = String(data: d, encoding: .utf8) {
                argsJson = s
            } else {
                argsJson = "{}"
            }
            calls.append(ParsedCall(id: id, name: name, argumentsJson: argsJson))
        }
        return ParsedOutput(content: content, toolCalls: calls, rawToolCalls: rawCalls, protocolError: error)
    }
}
