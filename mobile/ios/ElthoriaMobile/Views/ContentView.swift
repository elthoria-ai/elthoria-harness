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
    let remoteClient: RemoteChatClient
    let inferenceRouter: ElthoriaInferenceRouter
    let harnessRuntime = ElthoriaHarnessRuntime()
    lazy var mcpClient = ElthoriaMcpClient(serverUrlProvider: { @Sendable in
        UserDefaults.standard.string(forKey: "elthoria_mcp_server_url") ?? ""
    })
    lazy var toolDispatcher = ElthoriaHybridToolDispatcher(embedded: harnessRuntime, remoteMcp: mcpClient)
    lazy var gmEngine = ElthoriaLocalGmEngine(model: inferenceRouter, harness: toolDispatcher)

    @Published var darkTheme: Bool = true
    @Published var selectedTab: Int = 0
    @Published var routeMode: InferenceRouteMode {
        didSet {
            inferenceRouter.routeMode = routeMode
            UserDefaults.standard.set(routeMode.rawValue, forKey: "elthoria_route_mode")
            liveBadge = routeMode == .remoteServer ? "REMOTE" : (sdxService.isModelLoaded ? "READY" : "OFFLINE")
        }
    }
    @Published var remoteServerUrl: String {
        didSet {
            remoteClient.baseURL = remoteServerUrl
            UserDefaults.standard.set(remoteServerUrl, forKey: "elthoria_remote_url")
        }
    }
    @Published var remoteModelId: String {
        didSet {
            remoteClient.modelId = remoteModelId
            UserDefaults.standard.set(remoteModelId, forKey: "elthoria_remote_model")
        }
    }
    @Published var remoteApiKey: String {
        didSet {
            remoteClient.apiKey = remoteApiKey
            UserDefaults.standard.set(remoteApiKey, forKey: "elthoria_remote_api_key")
        }
    }
    @Published var modelStagingUrl: String {
        didSet {
            UserDefaults.standard.set(modelStagingUrl, forKey: "elthoria_staging_url")
        }
    }

    @Published var messages: [ChatBubbleItem] = []
    @Published var streamingText = ""
    @Published var isGenerating = false
    @Published var statusLine = "Ready • ios-arm64-metal"
    @Published var liveBadge = "OFFLINE"

    @Published var dashboard: VttDashboardModel = VttDashboardModel()
    @Published var activeHexMap: HexMapModel?
    @Published var activeBoard: TacticalBoardModel?

    @Published var worldId = "mobile-world-1"
    @Published var worldOutput = ""
    @Published var boardId = "tabletop-1"
    @Published var boardOutput = ""

    @Published var modelPath = ""
    @Published var localModels: [URL] = []
    @Published var hfRepoInput = "Qwen/Qwen2.5-1.5B-Instruct-GGUF"
    @Published var hfCandidates: [HfModelCandidate] = []
    @Published var isDownloadingModel = false
    @Published var modelNote = ""

    @Published var mcpServerUrl: String = UserDefaults.standard.string(forKey: "elthoria_mcp_server_url") ?? "" {
        didSet {
            UserDefaults.standard.set(mcpServerUrl.trimmingCharacters(in: .whitespacesAndNewlines), forKey: "elthoria_mcp_server_url")
            mcpClient.resetSession()
            mcpSyncStatus = toolDispatcher.summaryLabel()
        }
    }
    @Published var mcpSyncStatus = "48 embedded AOT • remote MCP unconfigured"
    @Published var isSyncingMcp = false

    init() {
        let savedUrl = UserDefaults.standard.string(forKey: "elthoria_remote_url") ?? ""
        let savedModel = UserDefaults.standard.string(forKey: "elthoria_remote_model") ?? "elthoria-gm"
        let savedKey = UserDefaults.standard.string(forKey: "elthoria_remote_api_key") ?? ""
        let savedRoute = InferenceRouteMode(rawValue: UserDefaults.standard.string(forKey: "elthoria_route_mode") ?? "") ?? .localSdx
        let savedStaging = UserDefaults.standard.string(forKey: "elthoria_staging_url") ?? "http://192.168.1.10:8090"
        let client = RemoteChatClient(baseURL: savedUrl, apiKey: savedKey, modelId: savedModel)
        self.remoteClient = client
        self.inferenceRouter = ElthoriaInferenceRouter(localService: sdxService, remoteClient: client, routeMode: savedRoute)
        self.routeMode = savedRoute
        self.remoteServerUrl = savedUrl
        self.remoteModelId = savedModel
        self.remoteApiKey = savedKey
        self.modelStagingUrl = savedStaging
        self.localModels = HuggingFaceModelDownloader.discoverLocalModels()
        self.liveBadge = savedRoute == .remoteServer ? "REMOTE" : "OFFLINE"
    }

    func refreshVttWorkspace() async {
        guard toolDispatcher.isAvailable else { return }
        let dashJson = await callRaw("play.dashboard", params: ["worldId": worldId])
        if let parsed = VttPlayParsers.parseDashboard(dashJson) {
            dashboard = parsed
        }
        if activeHexMap == nil {
            let mapJson = await callRaw("hex_map.get", params: [:])
            if let parsed = VttPlayParsers.parseHexMap(mapJson) {
                activeHexMap = parsed
            }
        }
        if activeBoard == nil {
            let boardJson = await callRaw("board.get", params: ["boardId": boardId])
            if let parsed = VttPlayParsers.parseTacticalBoard(boardJson) {
                activeBoard = parsed
            }
        }
    }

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

    func browseHuggingFace() async {
        modelNote = "Querying HuggingFace \(hfRepoInput)…"
        do {
            hfCandidates = try await HuggingFaceModelDownloader.listCandidates(repository: hfRepoInput)
            modelNote = "Found \(hfCandidates.count) GGUF/SDZ file(s)"
        } catch {
            modelNote = "HF lookup failed: \(error.localizedDescription)"
        }
    }

    func downloadHuggingFace(_ candidate: HfModelCandidate) async {
        guard !isDownloadingModel else { return }
        isDownloadingModel = true
        modelNote = "Downloading \(candidate.filename)…"
        do {
            let saved = try await HuggingFaceModelDownloader.download(candidate: candidate)
            localModels = HuggingFaceModelDownloader.discoverLocalModels()
            modelPath = saved.path
            modelNote = "Downloaded \(saved.lastPathComponent)"
        } catch {
            modelNote = "Download failed: \(error.localizedDescription)"
        }
        isDownloadingModel = false
    }

    func pullStagedModel() async {
        guard !isDownloadingModel,
              let url = ModelStagingHandoff.buildURL(baseURL: modelStagingUrl, targetProfile: "ios-arm64-metal", artifact: .model) else {
            modelNote = "Invalid Model Staging URL"
            return
        }
        isDownloadingModel = true
        modelNote = "Pulling staged .sdz from \(url.absoluteString)…"
        do {
            let (tmp, response) = try await URLSession.shared.download(from: url)
            guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode) else {
                let code = (response as? HTTPURLResponse)?.statusCode ?? -1
                throw NSError(domain: "ElthoriaStaging", code: code, userInfo: [NSLocalizedDescriptionKey: "Staging HTTP \(code)"])
            }
            let dest = HuggingFaceModelDownloader.modelsDirectory().appendingPathComponent("staged-ios-arm64-metal.sdz")
            if FileManager.default.fileExists(atPath: dest.path) { try? FileManager.default.removeItem(at: dest) }
            try FileManager.default.moveItem(at: tmp, to: dest)
            localModels = HuggingFaceModelDownloader.discoverLocalModels()
            modelPath = dest.path
            modelNote = "Pulled staged bundle: \(dest.lastPathComponent)"
        } catch {
            modelNote = "Staging pull failed: \(error.localizedDescription)"
        }
        isDownloadingModel = false
    }

    func loadModel() async {
        let path = modelPath.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !path.isEmpty else { return }
        statusLine = "Loading \(path)…"
        do {
            try await sdxService.loadModel(at: path)
            routeMode = .localSdx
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
        liveBadge = routeMode == .remoteServer ? "REMOTE" : "PREFILL"
        statusLine = "Running GM turn (\(routeMode.displayName))…"

        do {
            let result = try await gmEngine.runTurn(
                userMessage: trimmed,
                onStreamChunk: { chunk in
                    Task { @MainActor [weak self] in
                        self?.liveBadge = self?.routeMode == .remoteServer ? "REMOTE" : "DECODING"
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
            liveBadge = routeMode == .remoteServer ? "REMOTE" : "READY"
            statusLine = result.cancelled ? "Cancelled" : "Completed in \(result.rounds) round(s)"
            await refreshVttWorkspace()
        } catch {
            messages.append(ChatBubbleItem(role: "System", text: "Error: \(error.localizedDescription)", toolCalls: []))
            statusLine = "Error: \(error.localizedDescription)"
        }

        streamingText = ""
        isGenerating = false
    }

    func saveHero(name: String, ancestry: String, className: String, level: Int, maxHp: Int, currentHp: Int, ac: Int) async {
        _ = await callRaw("hero.upsert", params: [
            "name": name, "ancestry": ancestry, "className": className,
            "level": level, "maxHp": maxHp, "currentHp": currentHp, "ac": ac
        ])
        statusLine = "Saved hero \(name) (Lv \(level) \(ancestry) \(className), \(currentHp)/\(maxHp) HP, AC \(ac))"
        await refreshVttWorkspace()
    }

    func adjustHeroHp(delta: Int) async {
        if !dashboard.heroActive {
            await saveHero(name: "Aric Vance", ancestry: "Human", className: "Fighter", level: 3, maxHp: 28, currentHp: 28, ac: 17)
            return
        }
        if delta != 0 {
            _ = await callRaw("hero.hp", params: ["delta": delta])
        }
        await refreshVttWorkspace()
    }

    func toggleCombat() async {
        if dashboard.combatActive {
            _ = await callRaw("combat.end", params: [:])
            statusLine = "Combat ended — returned to exploration"
        } else {
            _ = await callRaw("combat.start", params: ["encounterName": activeBoard?.name ?? "Tabletop Encounter"])
            statusLine = "Initiative rolled — combat active"
        }
        await refreshVttWorkspace()
    }

    func nextCombatTurn() async {
        _ = await callRaw("combat.next_turn", params: [:])
        await refreshVttWorkspace()
    }

    func generateHexWorld() async {
        let mapId = "atlas-\(worldId.isEmpty ? "realm" : worldId)"
        let res = await callRaw("hex_map.generate", params: [
            "mapId": mapId,
            "title": "Realm of \(worldId.isEmpty ? "Elthoria" : worldId.capitalized)",
            "campaign": worldId.isEmpty ? "Pathfinder 1e" : worldId,
            "worldId": worldId,
            "width": 14,
            "height": 10
        ])
        if let parsed = VttPlayParsers.parseHexMap(res) {
            activeHexMap = parsed
            worldOutput = "Generated Hex World Atlas (\(parsed.tiles.count) hexes)"
            statusLine = worldOutput
        }
        await refreshVttWorkspace()
    }

    func updateHex(q: Int, r: Int, terrain: String?, explored: Bool?) async {
        guard let map = activeHexMap else { return }
        var params: [String: Any] = ["mapId": map.mapId, "q": q, "r": r]
        if let t = terrain { params["terrain"] = t }
        if let e = explored { params["explored"] = e }
        _ = await callRaw("hex_map.update_hex", params: params)
        let reloaded = await callRaw("hex_map.get", params: ["mapId": map.mapId])
        if let parsed = VttPlayParsers.parseHexMap(reloaded) {
            activeHexMap = parsed
        }
        statusLine = "Updated hex (\(q), \(r))"
    }

    func openBattlemapForHex(_ hex: HexTileModel) async {
        let targetId = hex.linkedBoardId ?? "hex-\(hex.q)-\(hex.r)"
        let biome: String
        switch hex.terrain.uppercased() {
        case "MOUNTAIN", "HILLS": biome = "cave"
        case "PLAINS", "FOREST", "SWAMP", "DESERT": biome = "wilderness"
        case "RUINS": biome = "ruins"
        default: biome = hex.poiType == "SETTLEMENT" ? "tavern" : "dungeon"
        }
        let existing = await callRaw("board.get", params: ["boardId": targetId])
        if let parsed = VttPlayParsers.parseTacticalBoard(existing) {
            activeBoard = parsed
        } else {
            let gen = await callRaw("board.generate", params: [
                "boardId": targetId,
                "name": hex.name ?? "\(biome.capitalized) at (\(hex.q),\(hex.r))",
                "biome": biome,
                "width": 16,
                "height": 12,
                "fogOfWarEnabled": true
            ])
            if let parsed = VttPlayParsers.parseTacticalBoard(gen) {
                activeBoard = parsed
            }
            if let map = activeHexMap {
                _ = await callRaw("hex_map.update_hex", params: [
                    "mapId": map.mapId, "q": hex.q, "r": hex.r, "linkedBoardId": targetId
                ])
            }
        }
        boardId = targetId
        selectedTab = 2
        statusLine = "Opened battlemap for \(hex.name ?? "hex (\(hex.q),\(hex.r))")"
        await refreshVttWorkspace()
    }

    func generateBoard(biome: String) async {
        let nextId = "\(biome)-\(Int(Date().timeIntervalSince1970) % 10000)"
        let res = await callRaw("board.generate", params: [
            "boardId": nextId,
            "biome": biome,
            "width": 16,
            "height": 12,
            "fogOfWarEnabled": false,
            "heroName": dashboard.heroName.isEmpty ? "Aric" : dashboard.heroName
        ])
        if let parsed = VttPlayParsers.parseTacticalBoard(res) {
            activeBoard = parsed
            boardId = nextId
            boardOutput = "Generated \(parsed.name) (\(parsed.width)×\(parsed.height), 5 ft/sq)"
            statusLine = boardOutput
        }
        await refreshVttWorkspace()
    }

    func moveToken(subjectId: String, x: Int, y: Int) async {
        guard let current = activeBoard else { return }
        let res = await callRaw("board.move_token", params: [
            "boardId": current.boardId, "subjectId": subjectId, "x": x, "y": y
        ])
        if let parsed = VttPlayParsers.parseTacticalBoard(res) {
            activeBoard = parsed
            let dist = (VttPlayParsers.unwrapData(res)?["distanceFeet"] as? Int) ?? 0
            boardOutput = "Moved \(subjectId) -> (\(x), \(y)) [\(dist) ft]"
            statusLine = boardOutput
        } else {
            boardOutput = "Move blocked: wall or occupied square"
        }
    }

    func toggleFog() async {
        guard let current = activeBoard else { return }
        let res = await callRaw("board.toggle_fog", params: [
            "boardId": current.boardId, "enabled": !current.fogOfWarEnabled
        ])
        if let parsed = VttPlayParsers.parseTacticalBoard(res) {
            activeBoard = parsed
            statusLine = parsed.fogOfWarEnabled ? "Fog of War enabled" : "Fog of War revealed"
        }
    }

    func calibrateCurrentBoard() async {
        guard let current = activeBoard else { return }
        let corners: [[String: Any]] = [
            ["x": 0, "y": 0], ["x": 1200, "y": 0], ["x": 1200, "y": 900], ["x": 0, "y": 900]
        ]
        _ = await callRaw("board.calibrate", params: [
            "boardId": current.boardId, "sourceKind": "MOBILE_PHONE", "feetPerCell": 5, "corners": corners
        ])
        let refreshed = await callRaw("board.get", params: ["boardId": current.boardId])
        if let parsed = VttPlayParsers.parseTacticalBoard(refreshed) {
            activeBoard = parsed
            boardOutput = "Calibrated 5-ft homography for \(parsed.name)"
            statusLine = boardOutput
        }
    }

    func saveBoardCapture(_ data: Data) -> String {
        let dir = (FileManager.default.urls(for: .cachesDirectory, in: .userDomainMask).first
                   ?? FileManager.default.temporaryDirectory).appendingPathComponent("board-captures", isDirectory: true)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        let filename = "board-\(Int(Date().timeIntervalSince1970)).jpg"
        let file = dir.appendingPathComponent(filename)
        try? data.write(to: file)
        statusLine = "Captured board photo (\(data.count / 1024) KB) — ready for GM reconciliation"
        return filename
    }

    func advanceWorldWeek() async {
        _ = await callRaw("world.create", params: ["worldId": worldId, "name": "Eldermere", "seed": 42])
        _ = await callRaw("world.advance", params: ["worldId": worldId, "weeks": 1])
        worldOutput = "Living world advanced +1 week"
        statusLine = worldOutput
        await refreshVttWorkspace()
    }

    func consultOracle() async {
        let res = await callRaw("oracle.fate_check", params: [
            "question": "Does fortune favor the party?", "likelihood": "FIFTY_FIFTY", "chaosFactor": 5
        ])
        let data = VttPlayParsers.unwrapData(res)
        let answer = (data?["answer"] as? String) ?? "?"
        let evt = (data?["randomEvent"] as? Bool) == true
        worldOutput = "Fate Oracle: \(answer)\(evt ? " (Random Event!)" : "")"
        statusLine = worldOutput
    }

    func invokeHarness(_ method: String, params: [String: Any], assignToBoard: Bool = false) async {
        let response = await callRaw(method, params: params)
        if assignToBoard {
            boardOutput = response
        } else {
            worldOutput = response
        }
        statusLine = "\(method) completed"
    }

    private func callRaw(_ method: String, params: [String: Any]) async -> String {
        let jsonData = (try? JSONSerialization.data(withJSONObject: params)) ?? Data("{}".utf8)
        let json = String(data: jsonData, encoding: .utf8) ?? "{}"
        return await toolDispatcher.call(method: method, paramsJson: json)
    }
}

struct ContentView: View {
    @ObservedObject var store: ElthoriaMobileStore
    @State private var chatInput = ""
    @State private var showHeroSheet = false

    var body: some View {
        VStack(spacing: 0) {
            if store.selectedTab <= 2 {
                VttHudRibbonView(
                    dashboard: store.dashboard,
                    darkTheme: store.darkTheme,
                    onAdjustHeroHp: { delta in Task { await store.adjustHeroHp(delta: delta) } },
                    onOpenHeroEditor: { showHeroSheet = true },
                    onToggleCombat: { Task { await store.toggleCombat() } },
                    onNextTurn: { Task { await store.nextCombatTurn() } }
                )
            }

            TabView(selection: $store.selectedTab) {
                gmChatTab
                    .tag(0)
                    .tabItem { Label("Chronicle", systemImage: "book.closed.fill") }

                hexAtlasTab
                    .tag(1)
                    .tabItem { Label("Atlas", systemImage: "globe.americas.fill") }

                battlemapTab
                    .tag(2)
                    .tabItem { Label("Battlemap", systemImage: "square.grid.3x3.fill") }

                localModelTab
                    .tag(3)
                    .tabItem { Label("Models & Settings", systemImage: "cpu") }
            }
            .tint(VttColors.accent(dark: store.darkTheme))
        }
        .preferredColorScheme(store.darkTheme ? .dark : .light)
        .sheet(isPresented: $showHeroSheet) {
            HeroSheetModalView(dashboard: store.dashboard) { name, ancestry, cls, lv, maxHp, curHp, ac in
                Task {
                    await store.saveHero(name: name, ancestry: ancestry, className: cls, level: lv, maxHp: maxHp, currentHp: curHp, ac: ac)
                }
            }
        }
        .task {
            await store.refreshVttWorkspace()
        }
    }

    private var gmChatTab: some View {
        NavigationStack {
            VStack(spacing: 8) {
                HStack {
                    Picker("Route", selection: $store.routeMode) {
                        ForEach(InferenceRouteMode.allCases) { mode in
                            Text(mode.displayName).tag(mode)
                        }
                    }
                    .pickerStyle(.segmented)
                    .frame(maxWidth: 250)

                    Spacer()
                    Text(store.liveBadge)
                        .font(.caption2.bold())
                        .padding(.horizontal, 8)
                        .padding(.vertical, 3)
                        .background(VttColors.accent(dark: store.darkTheme).opacity(0.2), in: Capsule())
                        .foregroundStyle(VttColors.accent(dark: store.darkTheme))
                }
                .padding(.horizontal)

                Text(store.statusLine)
                    .font(.caption2)
                    .foregroundStyle(.secondary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal)

                ScrollView {
                    LazyVStack(alignment: .leading, spacing: 10) {
                        ForEach(store.messages) { msg in
                            VStack(alignment: .leading, spacing: 4) {
                                Text(msg.role)
                                    .font(.caption.bold())
                                    .foregroundStyle(VttColors.accent(dark: store.darkTheme))
                                Text(msg.text).font(.body)
                                ForEach(msg.toolCalls, id: \.name) { tc in
                                    Text("Tool \(tc.name): \(tc.resultJson.prefix(160))")
                                        .font(.caption2.monospaced())
                                        .foregroundStyle(.secondary)
                                }
                            }
                            .padding(10)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(VttColors.surface(dark: store.darkTheme), in: RoundedRectangle(cornerRadius: 10))
                        }
                        if !store.streamingText.isEmpty {
                            Text(store.streamingText)
                                .padding(10)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .background(VttColors.surface(dark: store.darkTheme).opacity(0.7), in: RoundedRectangle(cornerRadius: 10))
                        }
                    }
                    .padding(.horizontal)
                }

                PolyhedralDiceTrayView(darkTheme: store.darkTheme) { rollMsg in
                    chatInput = chatInput.isEmpty ? rollMsg : "\(chatInput) \(rollMsg)"
                }
                .padding(.horizontal)

                HStack {
                    TextField("Speak to the Elthoria GM…", text: $chatInput)
                        .textFieldStyle(.roundedBorder)
                    if store.isGenerating {
                        Button("Stop") { store.sdxService.requestCancel() }
                            .buttonStyle(.borderedProminent)
                            .tint(.red)
                    } else {
                        Button("Send") {
                            let prompt = chatInput
                            chatInput = ""
                            Task { await store.sendPrompt(prompt) }
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(VttColors.accent(dark: store.darkTheme))
                        .disabled(chatInput.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                    }
                }
                .padding(.horizontal)
                .padding(.bottom, 8)
            }
            .navigationTitle("Elthoria Chronicle")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        store.darkTheme.toggle()
                    } label: {
                        Image(systemName: store.darkTheme ? "sun.max.fill" : "moon.fill")
                            .foregroundStyle(VttColors.accent(dark: store.darkTheme))
                    }
                }
            }
        }
    }

    private var hexAtlasTab: some View {
        NavigationStack {
            HexAtlasCanvasView(
                hexMap: store.activeHexMap,
                darkTheme: store.darkTheme,
                statusNote: store.worldOutput.isEmpty ? nil : store.worldOutput,
                onGenerateWorld: { Task { await store.generateHexWorld() } },
                onUpdateHex: { q, r, terrain, explored in
                    Task { await store.updateHex(q: q, r: r, terrain: terrain, explored: explored) }
                },
                onOpenBattlemapForHex: { hex in Task { await store.openBattlemapForHex(hex) } },
                onAskGmAboutHex: { hex in
                    chatInput = "We travel to \(hex.name ?? "hex (\(hex.q), \(hex.r))") (\(hex.terrain)). Describe what our party encounters."
                    store.selectedTab = 0
                },
                onAdvanceWeek: { Task { await store.advanceWorldWeek() } },
                onOracleCheck: { Task { await store.consultOracle() } }
            )
            .navigationTitle("Hex World Atlas")
            .navigationBarTitleDisplayMode(.inline)
        }
    }

    private var battlemapTab: some View {
        NavigationStack {
            TacticalBattlemapCanvasView(
                board: store.activeBoard,
                darkTheme: store.darkTheme,
                statusNote: store.boardOutput.isEmpty ? nil : store.boardOutput,
                onGenerateBoard: { biome in Task { await store.generateBoard(biome: biome) } },
                onMoveToken: { id, x, y in Task { await store.moveToken(subjectId: id, x: x, y: y) } },
                onToggleFog: { Task { await store.toggleFog() } },
                onCalibrateBoard: { Task { await store.calibrateCurrentBoard() } },
                onBoardPhotoSelected: { data in
                    let filename = store.saveBoardCapture(data)
                    let activeName = store.activeBoard?.name ?? store.boardId
                    chatInput = "I captured a live photo of the 5-ft tabletop board '\(activeName)' (\(filename)). Use board.observe and reconcile miniature positions."
                    store.selectedTab = 0
                },
                onDescribeActionToGm: { prompt in
                    chatInput = prompt
                    store.selectedTab = 0
                }
            )
            .navigationTitle("5-ft Battlemap")
            .navigationBarTitleDisplayMode(.inline)
        }
    }

    private var localModelTab: some View {
        NavigationStack {
            Form {
                Section("Inference Route") {
                    Picker("Mode", selection: $store.routeMode) {
                        ForEach(InferenceRouteMode.allCases) { mode in
                            Text(mode.displayName).tag(mode)
                        }
                    }
                    LabeledContent("SdxLlm.xcframework", value: store.sdxService.isNativeFrameworkLinked ? "LINKED" : "STAGE")
                    LabeledContent("ElthoriaHarness.xcframework", value: store.harnessRuntime.isAvailable ? "LINKED" : "STAGE")
                }

                Section("On-Device Models (GGUF / SDZ)") {
                    TextField("Path to .sdz or .gguf bundle", text: $store.modelPath)
                        .autocorrectionDisabled()
                    Button("Load Local Model") {
                        Task { await store.loadModel() }
                    }
                    .disabled(!store.sdxService.isNativeFrameworkLinked || store.modelPath.isEmpty)

                    ForEach(store.localModels, id: \.self) { url in
                        Button(url.lastPathComponent) {
                            store.modelPath = url.path
                        }
                        .font(.caption)
                    }
                }

                Section("HuggingFace GGUF Downloader") {
                    TextField("Repository (e.g. Qwen/Qwen2.5-1.5B-Instruct-GGUF)", text: $store.hfRepoInput)
                        .autocorrectionDisabled()
                    Button("Browse Repo") {
                        Task { await store.browseHuggingFace() }
                    }
                    .disabled(store.isDownloadingModel)
                    ForEach(store.hfCandidates.prefix(6)) { cand in
                        HStack {
                            Text(cand.filename).font(.caption).lineLimit(1)
                            Spacer()
                            Button("Download") {
                                Task { await store.downloadHuggingFace(cand) }
                            }
                            .font(.caption2)
                            .disabled(store.isDownloadingModel)
                        }
                    }
                    if !store.modelNote.isEmpty {
                        Text(store.modelNote).font(.caption2).foregroundStyle(.secondary)
                    }
                }

                Section("Kompile Model Staging (LAN)") {
                    TextField("Staging URL (e.g. http://192.168.1.10:8090)", text: $store.modelStagingUrl)
                        .autocorrectionDisabled()
                    Button("Pull Staged iOS Metal Bundle") {
                        Task { await store.pullStagedModel() }
                    }
                    .disabled(store.isDownloadingModel)
                }

                Section("Remote OpenAI-Compatible Server") {
                    TextField("Base URL (e.g. http://192.168.1.10:9181)", text: $store.remoteServerUrl)
                        .autocorrectionDisabled()
                    TextField("Model ID", text: $store.remoteModelId)
                        .autocorrectionDisabled()
                    SecureField("API Key (optional)", text: $store.remoteApiKey)
                }

                Section("Elthoria MCP Tool Server (365+ Tools)") {
                    TextField("Elthoria MCP URL (e.g. http://192.168.1.10:8080/mcp/sse)", text: $store.mcpServerUrl)
                        .autocorrectionDisabled()
                    Button(store.isSyncingMcp ? "Syncing…" : "Sync MCP Tools") {
                        Task { await store.syncMcpTools() }
                    }
                    .disabled(store.isSyncingMcp)
                    Text(store.mcpSyncStatus)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }

                Section("Tabletop Theme") {
                    Toggle("Obsidian & Gold Dark Theme", isOn: $store.darkTheme)
                }
            }
            .navigationTitle("Models & Settings")
            .navigationBarTitleDisplayMode(.inline)
        }
    }
}
