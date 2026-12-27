import Foundation

/// Hybrid tool dispatcher unifying all 32 embedded offline AOT Elthoria tools and all 365+
/// remote Elthoria MCP server tools behind `mcp_tool_search`, `mcp_tool_call`, and pinned
/// canonical core tools so 1.5B-4B local models stay fast and accurate.
public final class ElthoriaHybridToolDispatcher: ElthoriaToolDispatcherProtocol, @unchecked Sendable {
    private static let embeddedAotMethods: Set<String> = [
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
        "board.session_log"
    ]

    public let embedded: ElthoriaToolDispatcherProtocol
    public let remoteMcp: ElthoriaMcpClient

    public init(embedded: ElthoriaToolDispatcherProtocol, remoteMcp: ElthoriaMcpClient) {
        self.embedded = embedded
        self.remoteMcp = remoteMcp
    }

    public var isAvailable: Bool {
        embedded.isAvailable || remoteMcp.isConfigured
    }

    public func toolCatalog() -> [[String: Any]] {
        ElthoriaHarnessRuntime.defaultToolCatalog()
    }

    public func summaryLabel() -> String {
        let embeddedPart = embedded.isAvailable ? "32 embedded AOT" : "embedded AOT off"
        let remoteCount = remoteMcp.cachedTools().count
        let remotePart: String
        if remoteCount > 0 {
            remotePart = "\(remoteCount) remote MCP synced"
        } else if remoteMcp.isConfigured {
            remotePart = "remote MCP configured (tap Sync)"
        } else {
            remotePart = "remote MCP unconfigured"
        }
        return "\(embeddedPart) • \(remotePart)"
    }

    public func call(method: String, paramsJson: String = "{}") async -> String {
        let canonical = method.trimmingCharacters(in: .whitespacesAndNewlines)
        let payload = paramsJson.isEmpty ? "{}" : paramsJson
        switch canonical {
        case "mcp_tool_search", "tools.search":
            return await handleUnifiedSearch(payload)
        case "mcp_tool_call", "tools.call":
            return await handleUnifiedMetaCall(payload)
        case "tools.list":
            return await handleUnifiedList(payload)
        default:
            return await dispatchConcreteTool(method: canonical, paramsJson: payload)
        }
    }

    private func handleUnifiedList(_ paramsJson: String) async -> String {
        var merged: [[String: Any]] = []
        var seen: Set<String> = []
        var embeddedCount = 0

        if embedded.isAvailable {
            let raw = await embedded.call(method: "tools.list", paramsJson: paramsJson)
            if let obj = parseObject(raw),
               let res = obj["result"] as? [String: Any],
               let tools = res["tools"] as? [[String: Any]] {
                for item in tools {
                    guard let name = item["name"] as? String, !name.isEmpty, seen.insert(name).inserted else { continue }
                    var copy = item
                    copy["source"] = "embedded_aot"
                    merged.append(copy)
                    embeddedCount += 1
                }
            }
        }

        if remoteMcp.isConfigured && remoteMcp.cachedTools().isEmpty {
            _ = await remoteMcp.syncTools()
        }
        var remoteCount = 0
        for tool in remoteMcp.cachedTools() {
            if seen.insert(tool.name).inserted {
                merged.append(tool.toSummaryDict())
                remoteCount += 1
            }
        }

        return ElthoriaMcpClient.encodeJson([
            "ok": true,
            "method": "tools.list",
            "result": [
                "count": merged.count,
                "embeddedCount": embeddedCount,
                "remoteCount": remoteCount,
                "tools": merged
            ]
        ])
    }

    private func handleUnifiedSearch(_ paramsJson: String) async -> String {
        let args = parseObject(paramsJson) ?? [:]
        let query = ((args["query"] as? String) ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
        let limit = max(1, min((args["limit"] as? Int) ?? 15, 50))

        var results: [[String: Any]] = []
        var seen: Set<String> = []
        var embeddedMatches = 0
        var remoteMatches = 0

        if embedded.isAvailable {
            let raw = await embedded.call(method: "tools.search", paramsJson: paramsJson)
            if let obj = parseObject(raw),
               let res = obj["result"] as? [String: Any],
               let tools = res["tools"] as? [[String: Any]] {
                for item in tools {
                    if results.count >= limit { break }
                    guard let name = item["name"] as? String, !name.isEmpty, seen.insert(name).inserted else { continue }
                    var copy = item
                    copy["source"] = "embedded_aot"
                    results.append(copy)
                    embeddedMatches += 1
                }
            }
        }

        if remoteMcp.isConfigured && remoteMcp.cachedTools().isEmpty {
            _ = await remoteMcp.syncTools()
        }
        for hit in remoteMcp.searchTools(query: query, limit: limit) {
            if results.count >= limit { break }
            if seen.insert(hit.name).inserted {
                results.append(hit.toSummaryDict())
                remoteMatches += 1
            }
        }

        return ElthoriaMcpClient.encodeJson([
            "ok": true,
            "method": "mcp_tool_search",
            "result": [
                "query": query,
                "count": results.count,
                "embeddedMatched": embeddedMatches,
                "remoteMatched": remoteMatches,
                "remoteTotalSynced": remoteMcp.cachedTools().count,
                "tools": results
            ]
        ])
    }

    private func handleUnifiedMetaCall(_ paramsJson: String) async -> String {
        let args = parseObject(paramsJson) ?? [:]
        let targetName = ((args["name"] as? String) ?? (args["tool"] as? String) ?? (args["method"] as? String) ?? "")
            .trimmingCharacters(in: .whitespacesAndNewlines)
        if targetName.isEmpty {
            return ElthoriaMcpClient.encodeJson([
                "ok": false,
                "method": "mcp_tool_call",
                "error": "Missing required 'name' parameter"
            ])
        }
        if targetName == "mcp_tool_call" || targetName == "tools.call" {
            return ElthoriaMcpClient.encodeJson([
                "ok": false,
                "method": "mcp_tool_call",
                "error": "Recursive mcp_tool_call is not allowed"
            ])
        }

        let rawTargetArgs = args["arguments"] ?? args["params"]
        let targetArgsJson: String
        if let dict = rawTargetArgs as? [String: Any] {
            targetArgsJson = ElthoriaMcpClient.encodeJson(dict)
        } else if let str = rawTargetArgs as? String, !str.isEmpty {
            targetArgsJson = str
        } else {
            targetArgsJson = "{}"
        }
        return await dispatchConcreteTool(method: targetName, paramsJson: targetArgsJson)
    }

    private func dispatchConcreteTool(method: String, paramsJson: String) async -> String {
        let preferEmbedded = embedded.isAvailable && (Self.embeddedAotMethods.contains(method) || !remoteMcp.isConfigured)
        if preferEmbedded {
            let response = await embedded.call(method: method, paramsJson: paramsJson)
            if !isUnknownMethodResponse(response) || !remoteMcp.isConfigured {
                return response
            }
            return await remoteMcp.callTool(name: method, argumentsJson: paramsJson)
        }

        if remoteMcp.isConfigured {
            return await remoteMcp.callTool(name: method, argumentsJson: paramsJson)
        }

        return ElthoriaMcpClient.encodeJson([
            "ok": false,
            "method": method,
            "error": "Tool '\(method)' is not available locally and no Remote Elthoria MCP Server URL is configured."
        ])
    }

    private func isUnknownMethodResponse(_ responseJson: String) -> Bool {
        guard let obj = parseObject(responseJson) else { return false }
        if (obj["ok"] as? Bool) == true { return false }
        let err = (obj["error"] as? String) ?? ""
        return err.localizedCaseInsensitiveContains("Unknown method")
    }

    private func parseObject(_ json: String) -> [String: Any]? {
        guard let data = json.data(using: .utf8) else { return nil }
        return (try? JSONSerialization.jsonObject(with: data)) as? [String: Any]
    }
}
