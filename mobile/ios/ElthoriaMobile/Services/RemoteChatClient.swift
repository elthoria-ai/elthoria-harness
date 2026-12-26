import Foundation

/// Lightweight remote OpenAI-compatible chat client for Elthoria iOS (supports remote
/// Elthoria/Kompile servers with structured tool calls, mirroring Android's `RemoteChatClient`).
public final class RemoteChatClient: LocalChatModelProtocol, @unchecked Sendable {
    public var baseURL: String
    public var apiKey: String
    public var modelId: String

    public init(baseURL: String = "", apiKey: String = "", modelId: String = "elthoria-gm") {
        self.baseURL = baseURL
        self.apiKey = apiKey
        self.modelId = modelId
    }

    public var isModelLoaded: Bool {
        !baseURL.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    public var loadedModelLabel: String? {
        isModelLoaded ? "Remote: \(modelId) @ \(baseURL)" : nil
    }

    public func renderChatPrompt(messagesJson: String, addGenerationPrompt: Bool) async throws -> String {
        messagesJson
    }

    public func generateStreaming(
        prompt: String,
        maxTokens: Int,
        temperature: Double,
        onChunk: @escaping @Sendable (String) -> Void,
        shouldCancel: @escaping @Sendable () -> Bool
    ) async throws -> LocalGenerationOutput {
        if shouldCancel() {
            return LocalGenerationOutput(text: "", cancelled: true, tokensPerSecond: nil)
        }
        let endpoint = Self.normalizeChatEndpoint(baseURL)
        guard let url = URL(string: endpoint) else {
            throw NSError(domain: "ElthoriaRemote", code: 1, userInfo: [NSLocalizedDescriptionKey: "Invalid remote server URL: \(baseURL)"])
        }
        let parsed = (try? JSONSerialization.jsonObject(with: Data(prompt.utf8))) as? [String: Any] ?? [:]
        var body: [String: Any] = [
            "model": modelId.isEmpty ? "elthoria-gm" : modelId,
            "messages": parsed["messages"] ?? [["role": "user", "content": prompt]],
            "max_tokens": maxTokens,
            "temperature": temperature,
            "stream": false
        ]
        if let tools = parsed["tools"] as? [[String: Any]], !tools.isEmpty {
            body["tools"] = tools
        }
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        if !apiKey.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            request.setValue("Bearer \(apiKey.trimmingCharacters(in: .whitespacesAndNewlines))", forHTTPHeaderField: "Authorization")
        }
        request.httpBody = try JSONSerialization.data(withJSONObject: body)

        let (data, response) = try await URLSession.shared.data(for: request)
        guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode) else {
            let status = (response as? HTTPURLResponse)?.statusCode ?? -1
            let text = String(data: data, encoding: .utf8) ?? ""
            throw NSError(domain: "ElthoriaRemote", code: status, userInfo: [NSLocalizedDescriptionKey: "Remote HTTP \(status): \(text.prefix(200))"])
        }
        let obj = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] ?? [:]
        let choice = (obj["choices"] as? [[String: Any]])?.first
        let msg = (choice?["message"] as? [String: Any]) ?? [:]
        let content = (msg["content"] as? String) ?? ""
        let toolCalls = (msg["tool_calls"] as? [[String: Any]]) ?? []
        if !content.isEmpty { onChunk(content) }
        let envelope: [String: Any] = ["content": content, "tool_calls": toolCalls]
        let outData = try JSONSerialization.data(withJSONObject: envelope)
        let outJson = String(data: outData, encoding: .utf8) ?? "{}"
        return LocalGenerationOutput(text: outJson, cancelled: false, tokensPerSecond: nil)
    }

    public func parseChatResult(requestJson: String, rawText: String) async throws -> String {
        rawText
    }

    public static func normalizeChatEndpoint(_ base: String) -> String {
        let trimmed = base.trimmingCharacters(in: .whitespacesAndNewlines).trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        if trimmed.hasSuffix("/chat/completions") { return trimmed }
        if trimmed.hasSuffix("/v1") { return "\(trimmed)/chat/completions" }
        return "\(trimmed)/v1/chat/completions"
    }
}
