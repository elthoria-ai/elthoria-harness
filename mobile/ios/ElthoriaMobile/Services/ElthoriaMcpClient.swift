import Foundation

public struct McpRemoteTool: Sendable {
    public let name: String
    public let description: String
    public let inputSchemaJson: String

    public init(name: String, description: String, inputSchemaJson: String = #"{"type":"object","properties":{}}"#) {
        self.name = name
        self.description = description
        self.inputSchemaJson = inputSchemaJson
    }

    public func toSummaryDict() -> [String: Any] {
        var dict: [String: Any] = [
            "name": name,
            "source": "remote_mcp",
            "description": description
        ]
        if let data = inputSchemaJson.data(using: .utf8),
           let schema = try? JSONSerialization.jsonObject(with: data) as? [String: Any] {
            dict["parameters"] = schema
        } else {
            dict["parameters"] = ["type": "object", "properties": [String: Any]()]
        }
        return dict
    }
}

public struct McpSyncStatus: Sendable {
    public let connected: Bool
    public let endpoint: String
    public let toolCount: Int
    public let sessionId: String?
    public let errorMessage: String?

    public init(connected: Bool, endpoint: String, toolCount: Int, sessionId: String? = nil, errorMessage: String? = nil) {
        self.connected = connected
        self.endpoint = endpoint
        self.toolCount = toolCount
        self.sessionId = sessionId
        self.errorMessage = errorMessage
    }
}

public struct McpHttpResponse: Sendable {
    public let statusCode: Int
    public let headers: [String: String]
    public let body: String

    public init(statusCode: Int, headers: [String: String], body: String) {
        self.statusCode = statusCode
        self.headers = headers
        self.body = body
    }
}

public protocol McpHttpTransportProtocol: Sendable {
    func post(url: String, headers: [String: String], body: String) async throws -> McpHttpResponse
}

public struct URLSessionMcpHttpTransport: McpHttpTransportProtocol {
    public init() {}

    public func post(url: String, headers: [String: String], body: String) async throws -> McpHttpResponse {
        guard let parsedUrl = URL(string: url) else {
            throw NSError(domain: "ElthoriaMcp", code: 1, userInfo: [NSLocalizedDescriptionKey: "Invalid MCP URL: \(url)"])
        }
        var request = URLRequest(url: parsedUrl)
        request.httpMethod = "POST"
        request.timeoutInterval = 60
        request.httpBody = Data(body.utf8)
        for (key, value) in headers {
            request.setValue(value, forHTTPHeaderField: key)
        }
        let (data, response) = try await URLSession.shared.data(for: request)
        guard let http = response as? HTTPURLResponse else {
            throw NSError(domain: "ElthoriaMcp", code: 2, userInfo: [NSLocalizedDescriptionKey: "Non-HTTP response from \(url)"])
        }
        var headerMap: [String: String] = [:]
        for (k, v) in http.allHeaderFields {
            headerMap[String(describing: k)] = String(describing: v)
        }
        let text = String(data: data, encoding: .utf8) ?? ""
        return McpHttpResponse(statusCode: http.statusCode, headers: headerMap, body: text)
    }
}

/// Streamable HTTP MCP client (`POST /mcp/sse`, protocol `2025-03-26`) exposing all 365+
/// remote Elthoria MCP tools to iOS GM turns alongside the embedded AOT harness.
public final class ElthoriaMcpClient: @unchecked Sendable {
    public static let protocolVersion = "2025-03-26"

    private let serverUrlProvider: @Sendable () -> String
    private let apiKeyProvider: @Sendable () -> String
    private let transport: McpHttpTransportProtocol
    private let lock = NSLock()

    private var requestCounter = 1
    private var sessionId: String?
    private var activeEndpoint: String = ""
    private var cachedToolsList: [McpRemoteTool] = []
    private var lastStatus: McpSyncStatus?

    public init(
        serverUrlProvider: @escaping @Sendable () -> String,
        apiKeyProvider: @escaping @Sendable () -> String = { "" },
        transport: McpHttpTransportProtocol = URLSessionMcpHttpTransport()
    ) {
        self.serverUrlProvider = serverUrlProvider
        self.apiKeyProvider = apiKeyProvider
        self.transport = transport
    }

    public var isConfigured: Bool {
        !serverUrlProvider().trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    public func cachedTools() -> [McpRemoteTool] {
        lock.lock()
        defer { lock.unlock() }
        return cachedToolsList
    }

    public func lastSyncStatus() -> McpSyncStatus? {
        lock.lock()
        defer { lock.unlock() }
        return lastStatus
    }

    public func resetSession() {
        lock.lock()
        sessionId = nil
        activeEndpoint = ""
        lock.unlock()
    }

    public func syncTools() async -> McpSyncStatus {
        let rawUrl = serverUrlProvider().trimmingCharacters(in: .whitespacesAndNewlines)
        if rawUrl.isEmpty {
            let status = McpSyncStatus(
                connected: false,
                endpoint: "",
                toolCount: 0,
                errorMessage: "Configure an Elthoria MCP Server URL first."
            )
            setLastStatus(status)
            return status
        }

        let endpoint = Self.normalizeMcpEndpoint(rawUrl)
        do {
            let sid = try await ensureSession(endpoint: endpoint, forceReinit: true)
            var discovered: [McpRemoteTool] = []
            var cursor: String? = nil
            var pages = 0
            repeat {
                var params: [String: Any] = [:]
                if let c = cursor, !c.isEmpty {
                    params["cursor"] = c
                }
                let rpc = try await sendJsonRpc(endpoint: endpoint, sessionId: sid, method: "tools/list", params: params)
                if let err = rpc["error"] as? [String: Any] {
                    let msg = (err["message"] as? String) ?? "MCP tools/list failed"
                    throw NSError(domain: "ElthoriaMcp", code: 3, userInfo: [NSLocalizedDescriptionKey: msg])
                }
                let result = (rpc["result"] as? [String: Any]) ?? [:]
                let toolsArr = (result["tools"] as? [[String: Any]]) ?? []
                for item in toolsArr {
                    guard let name = (item["name"] as? String)?.trimmingCharacters(in: .whitespaces), !name.isEmpty else { continue }
                    let desc = (item["description"] as? String) ?? ""
                    let schemaObj = (item["inputSchema"] as? [String: Any])
                        ?? (item["parameters"] as? [String: Any])
                        ?? ["type": "object", "properties": [String: Any]()]
                    let schemaJson = Self.encodeJson(schemaObj)
                    discovered.append(McpRemoteTool(name: name, description: desc, inputSchemaJson: schemaJson))
                }
                if let next = result["nextCursor"] as? String, !next.isEmpty {
                    cursor = next
                } else {
                    cursor = nil
                }
                pages += 1
            } while cursor != nil && pages < 50

            storeCachedTools(discovered)

            let status = McpSyncStatus(connected: true, endpoint: endpoint, toolCount: discovered.count, sessionId: sid)
            setLastStatus(status)
            return status
        } catch {
            let status = McpSyncStatus(
                connected: false,
                endpoint: endpoint,
                toolCount: cachedTools().count,
                sessionId: currentSessionId(),
                errorMessage: error.localizedDescription
            )
            setLastStatus(status)
            return status
        }
    }

    public func searchTools(query: String, limit: Int = 20) -> [McpRemoteTool] {
        let clamped = max(1, min(limit, 100))
        let all = cachedTools()
        if all.isEmpty { return [] }
        let q = query.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        if q.isEmpty { return Array(all.prefix(clamped)) }

        let separators = CharacterSet(charactersIn: " \t\n._:/-")
        let tokens = q.components(separatedBy: separators).filter { !$0.isEmpty }

        let scored: [(Int, McpRemoteTool)] = all.compactMap { tool in
            let nameLower = tool.name.lowercased()
            let descLower = tool.description.lowercased()
            var score = 0
            if nameLower == q {
                score += 100
            } else if nameLower.hasPrefix(q) {
                score += 60
            } else if nameLower.contains(q) {
                score += 40
            }
            if descLower.contains(q) { score += 15 }
            for tok in tokens {
                if nameLower.contains(tok) { score += 12 }
                if descLower.contains(tok) { score += 5 }
            }
            return score > 0 ? (score, tool) : nil
        }

        return scored
            .sorted { lhs, rhs in
                if lhs.0 != rhs.0 { return lhs.0 > rhs.0 }
                return lhs.1.name < rhs.1.name
            }
            .prefix(clamped)
            .map { $0.1 }
    }

    public func callTool(name: String, argumentsJson: String = "{}") async -> String {
        let rawUrl = serverUrlProvider().trimmingCharacters(in: .whitespacesAndNewlines)
        if rawUrl.isEmpty {
            return Self.encodeJson([
                "ok": false,
                "source": "remote_mcp",
                "tool": name,
                "error": "Remote Elthoria MCP server URL is not configured."
            ])
        }

        let endpoint = Self.normalizeMcpEndpoint(rawUrl)
        let argsObj: [String: Any]
        if let data = argumentsJson.data(using: .utf8),
           let parsed = try? JSONSerialization.jsonObject(with: data) as? [String: Any] {
            argsObj = parsed
        } else {
            argsObj = [:]
        }

        do {
            var sid = try await ensureSession(endpoint: endpoint, forceReinit: false)
            let rpc: [String: Any]
            do {
                rpc = try await sendJsonRpc(
                    endpoint: endpoint,
                    sessionId: sid,
                    method: "tools/call",
                    params: ["name": name, "arguments": argsObj]
                )
            } catch {
                sid = try await ensureSession(endpoint: endpoint, forceReinit: true)
                rpc = try await sendJsonRpc(
                    endpoint: endpoint,
                    sessionId: sid,
                    method: "tools/call",
                    params: ["name": name, "arguments": argsObj]
                )
            }

            if let rpcErr = rpc["error"] as? [String: Any] {
                return Self.encodeJson([
                    "ok": false,
                    "source": "remote_mcp",
                    "tool": name,
                    "error": (rpcErr["message"] as? String) ?? "MCP JSON-RPC error",
                    "code": (rpcErr["code"] as? Int) ?? -32000
                ])
            }

            let result = (rpc["result"] as? [String: Any]) ?? [:]
            let isError = (result["isError"] as? Bool) ?? false
            let unwrapped = Self.unwrapMcpContent(result)
            return Self.encodeJson([
                "ok": !isError,
                "source": "remote_mcp",
                "tool": name,
                "result": unwrapped
            ])
        } catch {
            return Self.encodeJson([
                "ok": false,
                "source": "remote_mcp",
                "tool": name,
                "error": error.localizedDescription
            ])
        }
    }

    private func ensureSession(endpoint: String, forceReinit: Bool) async throws -> String? {
        if !forceReinit, let existing = readCachedSession(for: endpoint) {
            return existing
        }

        let initBody = Self.encodeJson([
            "jsonrpc": "2.0",
            "id": nextRequestId(),
            "method": "initialize",
            "params": [
                "protocolVersion": Self.protocolVersion,
                "capabilities": [String: Any](),
                "clientInfo": [
                    "name": "elthoria-mobile-ios",
                    "version": "0.1.10"
                ]
            ]
        ])
        let response = try await transport.post(url: endpoint, headers: buildHeaders(sessionId: nil), body: initBody)
        guard (200...299).contains(response.statusCode) else {
            throw NSError(
                domain: "ElthoriaMcp",
                code: response.statusCode,
                userInfo: [NSLocalizedDescriptionKey: "MCP initialize HTTP \(response.statusCode) at \(endpoint)"]
            )
        }

        let newSid = response.headers.first { $0.key.lowercased() == "mcp-session-id" }?.value
            .trimmingCharacters(in: .whitespacesAndNewlines)
        let initRpc = try Self.parseJsonRpcPayload(response.body)
        if let err = initRpc["error"] as? [String: Any] {
            let msg = (err["message"] as? String) ?? "MCP initialize error"
            throw NSError(domain: "ElthoriaMcp", code: 4, userInfo: [NSLocalizedDescriptionKey: msg])
        }

        let notifBody = Self.encodeJson([
            "jsonrpc": "2.0",
            "method": "notifications/initialized"
        ])
        _ = try? await transport.post(url: endpoint, headers: buildHeaders(sessionId: newSid), body: notifBody)

        storeSession((newSid?.isEmpty == false) ? newSid : nil, endpoint: endpoint)
        return newSid
    }

    private func sendJsonRpc(endpoint: String, sessionId: String?, method: String, params: [String: Any]) async throws -> [String: Any] {
        let body = Self.encodeJson([
            "jsonrpc": "2.0",
            "id": nextRequestId(),
            "method": method,
            "params": params
        ])
        let response = try await transport.post(url: endpoint, headers: buildHeaders(sessionId: sessionId), body: body)
        guard (200...299).contains(response.statusCode) else {
            throw NSError(
                domain: "ElthoriaMcp",
                code: response.statusCode,
                userInfo: [NSLocalizedDescriptionKey: "MCP \(method) HTTP \(response.statusCode) at \(endpoint)"]
            )
        }
        return try Self.parseJsonRpcPayload(response.body)
    }

    private func buildHeaders(sessionId: String?) -> [String: String] {
        var headers: [String: String] = [
            "Content-Type": "application/json",
            "Accept": "application/json, text/event-stream"
        ]
        if let sid = sessionId, !sid.isEmpty {
            headers["Mcp-Session-Id"] = sid
        }
        let apiKey = apiKeyProvider().trimmingCharacters(in: .whitespacesAndNewlines)
        if !apiKey.isEmpty {
            headers["Authorization"] = "Bearer \(apiKey)"
        }
        return headers
    }

    private func nextRequestId() -> Int {
        lock.lock()
        defer { lock.unlock() }
        let current = requestCounter
        requestCounter += 1
        return current
    }

    private func currentSessionId() -> String? {
        lock.lock()
        defer { lock.unlock() }
        return sessionId
    }

    private func setLastStatus(_ status: McpSyncStatus) {
        lock.lock()
        lastStatus = status
        lock.unlock()
    }

    private func readCachedSession(for endpoint: String) -> String? {
        lock.lock()
        defer { lock.unlock() }
        if let sid = sessionId, !sid.isEmpty, activeEndpoint == endpoint {
            return sid
        }
        return nil
    }

    private func storeSession(_ sid: String?, endpoint: String) {
        lock.lock()
        sessionId = sid
        activeEndpoint = endpoint
        lock.unlock()
    }

    private func storeCachedTools(_ tools: [McpRemoteTool]) {
        lock.lock()
        cachedToolsList = tools
        lock.unlock()
    }

    public static func normalizeMcpEndpoint(_ rawUrl: String) -> String {
        var trimmed = rawUrl.trimmingCharacters(in: .whitespacesAndNewlines)
        while trimmed.hasSuffix("/") {
            trimmed.removeLast()
        }
        if trimmed.hasSuffix("/mcp/sse") || trimmed.hasSuffix("/mcp") {
            return trimmed
        }
        return "\(trimmed)/mcp/sse"
    }

    public static func parseJsonRpcPayload(_ rawBody: String) throws -> [String: Any] {
        let trimmed = rawBody.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty { return [:] }
        if trimmed.hasPrefix("{"),
           let data = trimmed.data(using: .utf8),
           let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any] {
            return obj
        }

        var lastObj: [String: Any]?
        var dataLines: [String] = []
        func flush() {
            let joined = dataLines.joined(separator: "\n").trimmingCharacters(in: .whitespacesAndNewlines)
            dataLines.removeAll(keepingCapacity: true)
            if joined.hasPrefix("{"),
               let data = joined.data(using: .utf8),
               let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any] {
                if obj["result"] != nil || obj["error"] != nil || obj["jsonrpc"] != nil {
                    lastObj = obj
                }
            }
        }

        for rawLine in trimmed.split(separator: "\n", omittingEmptySubsequences: false) {
            let line = rawLine.hasSuffix("\r") ? String(rawLine.dropLast()) : String(rawLine)
            if line.isEmpty {
                flush()
            } else if line.hasPrefix("data:") {
                let after = line.dropFirst("data:".count)
                let content = after.hasPrefix(" ") ? String(after.dropFirst()) : String(after)
                dataLines.append(content)
            }
        }
        flush()

        if let found = lastObj {
            return found
        }
        throw NSError(
            domain: "ElthoriaMcp",
            code: 5,
            userInfo: [NSLocalizedDescriptionKey: "Unparseable MCP Streamable HTTP response: \(String(trimmed.prefix(200)))"]
        )
    }

    private static func unwrapMcpContent(_ result: [String: Any]) -> Any {
        if let content = result["content"] as? [[String: Any]], !content.isEmpty {
            let texts = content.compactMap { $0["text"] as? String }.filter { !$0.isEmpty }
            if texts.count == 1, let single = texts.first?.trimmingCharacters(in: .whitespacesAndNewlines) {
                if (single.hasPrefix("{") || single.hasPrefix("[")),
                   let data = single.data(using: .utf8),
                   let parsed = try? JSONSerialization.jsonObject(with: data) {
                    return parsed
                }
                return single
            }
            if !texts.isEmpty {
                return texts.joined(separator: "\n")
            }
        }
        return result
    }

    static func encodeJson(_ object: Any) -> String {
        guard JSONSerialization.isValidJSONObject(object),
              let data = try? JSONSerialization.data(withJSONObject: object),
              let str = String(data: data, encoding: .utf8) else {
            return "{}"
        }
        return str
    }
}
