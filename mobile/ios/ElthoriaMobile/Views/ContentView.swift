import SwiftUI

struct ChatBubbleItem: Identifiable {
    let id = UUID()
    let role: String
    let text: String
    let toolCalls: [GmToolCallRecord]
}

@MainActor
final class ElthoriaMobileStore: ObservableObject {
    let sdxService = SdxLlmService(targetProfile: "ios-arm64-metal")
    let harnessRuntime = ElthoriaHarnessRuntime()
    lazy var mcpClient = ElthoriaMcpClient(serverUrlProvider: { @Sendable in
        UserDefaults.standard.string(forKey: "elthoria_mcp_server_url") ?? ""
    })
    lazy var toolDispatcher = ElthoriaHybridToolDispatcher(embedded: harnessRuntime, remoteMcp: mcpClient)
    lazy var gmEngine = ElthoriaLocalGmEngine(model: sdxService, harness: toolDispatcher)

    @Published var messages: [ChatBubbleItem] = []
    @Published var streamingText = ""
    @Published var isGenerating = false
    @Published var statusLine = "Ready • ios-arm64-metal"
    @Published var liveBadge = "OFFLINE"

    @Published var worldId = "mobile-world-1"
    @Published var graphQuery = "factions"
    @Published var worldOutput = "Tap Create World to initialize Elthoria's embedded AOT world & Kompile graph."

    @Published var boardId = "tabletop-1"
    @Published var boardOutput = "Calibrate a 5-ft square battlemap and observe miniature positions."

    @Published var modelPath = ""
    @Published var mcpServerUrl: String = UserDefaults.standard.string(forKey: "elthoria_mcp_server_url") ?? "" {
        didSet {
            UserDefaults.standard.set(mcpServerUrl.trimmingCharacters(in: .whitespacesAndNewlines), forKey: "elthoria_mcp_server_url")
            mcpClient.resetSession()
            mcpSyncStatus = toolDispatcher.summaryLabel()
        }
    }
    @Published var mcpSyncStatus = "32 embedded AOT • remote MCP unconfigured"
    @Published var isSyncingMcp = false

    func syncMcpTools() async {
        isSyncingMcp = true
        mcpSyncStatus = "Syncing Elthoria MCP tools…"
        let status = await mcpClient.syncTools()
        if status.connected {
            mcpSyncStatus = "\(toolDispatcher.summaryLabel()) (\(status.endpoint))"
            statusLine = "Synced \(status.toolCount) remote Elthoria MCP tools"
        } else {
            mcpSyncStatus = "Sync failed: \(status.errorMessage ?? "unreachable")"
            statusLine = "MCP sync failed"
        }
        isSyncingMcp = false
    }

    func loadModel() async {
        let path = modelPath.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !path.isEmpty else { return }
        statusLine = "Loading \(path)…"
        do {
            try await sdxService.loadModel(at: path)
            liveBadge = "READY"
            statusLine = "Loaded \(sdxService.loadedModelLabel ?? path)"
        } catch {
            statusLine = "Load failed: \(error.localizedDescription)"
        }
    }

    func sendPrompt(_ prompt: String) async {
        let trimmed = prompt.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty, !isGenerating else { return }
        messages.append(ChatBubbleItem(role: "Player", text: trimmed, toolCalls: []))
        isGenerating = true
        streamingText = ""
        liveBadge = "PREFILL"
        statusLine = "Running local GM turn…"

        do {
            let result = try await gmEngine.runTurn(
                userMessage: trimmed,
                onStreamChunk: { chunk in
                    Task { @MainActor [weak self] in
                        self?.liveBadge = "DECODING"
                        self?.streamingText += chunk
                    }
                },
                onToolExecuted: { record in
                    Task { @MainActor [weak self] in
                        self?.liveBadge = "TOOL"
                        self?.statusLine = "Executed \(record.name)"
                    }
                }
            )
            messages.append(ChatBubbleItem(role: "Elthoria GM", text: result.assistantText, toolCalls: result.toolCalls))
            liveBadge = "READY"
            statusLine = result.cancelled ? "Cancelled" : "Completed in \(result.rounds) round(s)"
        } catch {
            messages.append(ChatBubbleItem(role: "System", text: "Error: \(error.localizedDescription)", toolCalls: []))
            statusLine = "Error: \(error.localizedDescription)"
        }

        streamingText = ""
        isGenerating = false
    }

    func invokeHarness(_ method: String, params: [String: Any], assignToBoard: Bool = false) async {
        let jsonData = (try? JSONSerialization.data(withJSONObject: params)) ?? Data("{}".utf8)
        let json = String(data: jsonData, encoding: .utf8) ?? "{}"
        let response = await toolDispatcher.call(method: method, paramsJson: json)
        if assignToBoard {
            boardOutput = response
        } else {
            worldOutput = response
        }
        statusLine = "\(method) completed"
    }
}

struct ContentView: View {
    @ObservedObject var store: ElthoriaMobileStore
    @State private var chatInput = ""

    var body: some View {
        TabView {
            gmChatTab
                .tabItem { Label("GM Chat", systemImage: "sparkles") }

            worldGraphTab
                .tabItem { Label("World & Graph", systemImage: "globe") }

            boardTab
                .tabItem { Label("5-ft Board", systemImage: "grid") }

            localModelTab
                .tabItem { Label("Local Model", systemImage: "cpu") }
        }
    }

    private var gmChatTab: some View {
        NavigationStack {
            VStack(spacing: 8) {
                HStack {
                    Text(store.statusLine).font(.caption).foregroundStyle(.secondary)
                    Spacer()
                    Text(store.liveBadge)
                        .font(.caption2.bold())
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(Color.accentColor.opacity(0.2), in: Capsule())
                }
                .padding(.horizontal)

                ScrollView {
                    LazyVStack(alignment: .leading, spacing: 10) {
                        ForEach(store.messages) { msg in
                            VStack(alignment: .leading, spacing: 4) {
                                Text(msg.role).font(.headline)
                                Text(msg.text)
                                ForEach(msg.toolCalls) { tc in
                                    Text("Tool: \(tc.name)(\(tc.argumentsJson)) -> \(String(tc.resultJson.prefix(200)))")
                                        .font(.caption.monospaced())
                                        .padding(6)
                                        .background(Color.black.opacity(0.3), in: RoundedRectangle(cornerRadius: 6))
                                }
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(10)
                            .background(Color.white.opacity(0.06), in: RoundedRectangle(cornerRadius: 10))
                        }
                        if !store.streamingText.isEmpty {
                            Text(store.streamingText)
                                .padding(10)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .background(Color.teal.opacity(0.12), in: RoundedRectangle(cornerRadius: 10))
                        }
                    }
                    .padding(.horizontal)
                }

                HStack {
                    TextField("Speak to the local Elthoria GM…", text: $chatInput)
                        .textFieldStyle(.roundedBorder)
                    if store.isGenerating {
                        Button("Stop") { store.sdxService.requestCancel() }
                            .buttonStyle(.borderedProminent)
                            .tint(.red)
                    } else {
                        Button("Send") {
                            let p = chatInput
                            chatInput = ""
                            Task { await store.sendPrompt(p) }
                        }
                        .buttonStyle(.borderedProminent)
                        .disabled(!store.sdxService.isModelLoaded || chatInput.isEmpty)
                    }
                }
                .padding()
            }
            .navigationTitle("Elthoria Mobile")
        }
    }

    private var worldGraphTab: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 10) {
                TextField("World ID", text: $store.worldId).textFieldStyle(.roundedBorder)
                HStack {
                    Button("Create World") {
                        Task { await store.invokeHarness("world.create", params: ["worldId": store.worldId, "name": "Eldermere", "seed": 42]) }
                    }.buttonStyle(.borderedProminent)
                    Button("+3 Days") {
                        Task { await store.invokeHarness("world.advance", params: ["worldId": store.worldId, "days": 3]) }
                    }.buttonStyle(.bordered)
                    Button("Health") {
                        Task { await store.invokeHarness("world.health", params: ["worldId": store.worldId]) }
                    }.buttonStyle(.bordered)
                }
                HStack {
                    TextField("Kompile Graph Query", text: $store.graphQuery).textFieldStyle(.roundedBorder)
                    Button("Query") {
                        Task { await store.invokeHarness("graph.query", params: ["worldId": store.worldId, "query": store.graphQuery]) }
                    }.buttonStyle(.borderedProminent)
                }
                ScrollView {
                    Text(store.worldOutput).font(.caption.monospaced()).frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(10)
                .background(Color.white.opacity(0.06), in: RoundedRectangle(cornerRadius: 8))
            }
            .padding()
            .navigationTitle("World & Graph")
        }
    }

    private var boardTab: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 10) {
                TextField("Board ID", text: $store.boardId).textFieldStyle(.roundedBorder)
                HStack {
                    Button("Calibrate 12×12") {
                        Task { await store.invokeHarness("board.calibrate", params: ["boardId": store.boardId, "cols": 12, "rows": 12, "feetPerSquare": 5.0], assignToBoard: true) }
                    }.buttonStyle(.borderedProminent)
                    Button("Board State") {
                        Task { await store.invokeHarness("board.get", params: ["boardId": store.boardId], assignToBoard: true) }
                    }.buttonStyle(.bordered)
                }
                ScrollView {
                    Text(store.boardOutput).font(.caption.monospaced()).frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(10)
                .background(Color.white.opacity(0.06), in: RoundedRectangle(cornerRadius: 8))
            }
            .padding()
            .navigationTitle("5-ft Battlemap")
        }
    }

    private var localModelTab: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 12) {
                Text("Kompile SDX iOS Metal/CoreML-ANE Runtime").font(.headline)
                Text("SdxLlm.xcframework: \(store.sdxService.isNativeFrameworkLinked ? "LINKED" : "STAGE IN mobile/ios/Frameworks/")")
                Text("ElthoriaHarness.xcframework: \(store.harnessRuntime.isAvailable ? "LINKED" : "STAGE IN mobile/ios/Frameworks/")")
                TextField("Path to .sdz bundle", text: $store.modelPath).textFieldStyle(.roundedBorder)
                Button("Load Local Model") {
                    Task { await store.loadModel() }
                }
                .buttonStyle(.borderedProminent)
                .disabled(!store.sdxService.isNativeFrameworkLinked || store.modelPath.isEmpty)

                Divider()
                Text("Elthoria MCP Tool Server (365+ Tools)").font(.headline)
                TextField("Elthoria MCP URL (e.g. http://192.168.1.10:8080/mcp/sse)", text: $store.mcpServerUrl)
                    .textFieldStyle(.roundedBorder)
                    .autocorrectionDisabled()
                HStack {
                    Button(store.isSyncingMcp ? "Syncing…" : "Sync MCP Tools") {
                        Task { await store.syncMcpTools() }
                    }
                    .buttonStyle(.borderedProminent)
                    .disabled(store.isSyncingMcp)
                    Text(store.mcpSyncStatus)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                Spacer()
            }
            .padding()
            .navigationTitle("Local Model")
        }
    }
}
