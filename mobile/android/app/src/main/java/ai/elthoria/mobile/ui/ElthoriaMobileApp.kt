package ai.elthoria.mobile.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import java.io.FileOutputStream
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ai.elthoria.mobile.BuildConfig
import ai.elthoria.mobile.acquisition.HuggingFaceFileCandidate
import ai.elthoria.mobile.acquisition.HuggingFaceModelDownloader
import ai.elthoria.mobile.acquisition.ModelDownloadProgress
import ai.elthoria.mobile.diagnostics.NativeRuntimeDiagnostics
import ai.elthoria.mobile.harness.ElthoriaHybridToolDispatcher
import ai.elthoria.mobile.harness.ElthoriaLocalGmEngine
import ai.elthoria.mobile.harness.GmToolCallRecord
import ai.elthoria.mobile.model.ElthoriaInferenceRouter
import ai.elthoria.mobile.model.LocalModelEntry
import ai.elthoria.mobile.model.MemoryPreflightReport
import ai.elthoria.mobile.model.ModelPreparationMemoryPreflight
import ai.elthoria.mobile.model.OptimizedModelCacheRepository
import ai.elthoria.mobile.model.SdxLivePhaseSnapshot
import ai.elthoria.mobile.model.formatBytes
import ai.elthoria.mobile.prefs.AppPreferences
import ai.elthoria.mobile.prefs.InferenceRouteMode
import ai.elthoria.mobile.service.ElthoriaGenerationForegroundService
import ai.elthoria.mobile.staging.ModelStagingHandoff
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

private data class ChatBubble(
    val role: String,
    val text: String,
    val toolCalls: List<GmToolCallRecord> = emptyList(),
    val speedLabel: String? = null,
)

private val ElthoriaDarkColors = darkColorScheme(
    primary = Color(0xFFD4A359),
    secondary = Color(0xFF7CB7A8),
    background = Color(0xFF121318),
    surface = Color(0xFF1A1C24),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElthoriaMobileApp(
    prefs: AppPreferences,
    cacheRepo: OptimizedModelCacheRepository,
    router: ElthoriaInferenceRouter,
    toolDispatcher: ElthoriaHybridToolDispatcher,
) {
    var darkTheme by remember { mutableStateOf(true) }
    ElthoriaVttTheme(darkTheme = darkTheme) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val gmEngine = remember(router, toolDispatcher) {
            ElthoriaLocalGmEngine(model = router, harness = toolDispatcher)
        }

        var selectedTab by remember { mutableIntStateOf(0) }
        var routeMode by remember { mutableStateOf(router.activeRoute) }
        var livePhase by remember { mutableStateOf<SdxLivePhaseSnapshot?>(null) }
        var isGenerating by remember { mutableStateOf(false) }
        var loadedModelLabel by remember { mutableStateOf(router.loadedModelLabel) }
        var dashboardState by remember { mutableStateOf(VttDashboardModel()) }
        var activeHexMap by remember { mutableStateOf<HexMapModel?>(null) }
        var activeBoard by remember { mutableStateOf<TacticalBoardModel?>(null) }
        var showHeroSheet by remember { mutableStateOf(false) }
        var statusBanner by remember {
            mutableStateOf(
                if (BuildConfig.REMOTE_ONLY) {
                    "Remote-only build • Connect to Elthoria/Kompile server in Settings"
                } else {
                    "Ready • ${BuildConfig.ACCELERATOR_PROVIDER} (${BuildConfig.SDX_AAR_KIND})"
                },
            )
        }

        suspend fun refreshVttWorkspace() {
            if (!toolDispatcher.isAvailable) return
            val dashJson = runCatching { toolDispatcher.call("play.dashboard", JSONObject().put("worldId", prefs.activeWorldId).toString()) }.getOrNull()
            if (dashJson != null) {
                VttPlayParsers.parseDashboard(dashJson)?.let { dashboardState = it }
            }
            if (activeHexMap == null) {
                val mapJson = runCatching { toolDispatcher.call("hex_map.get", "{}") }.getOrNull()
                if (mapJson != null) VttPlayParsers.parseHexMap(mapJson)?.let { activeHexMap = it }
            }
            if (activeBoard == null) {
                val boardJson = runCatching { toolDispatcher.call("board.get", JSONObject().put("boardId", prefs.activeBoardId).toString()) }.getOrNull()
                if (boardJson != null) VttPlayParsers.parseTacticalBoard(boardJson)?.let { activeBoard = it }
            }
        }

        LaunchedEffect(toolDispatcher.isAvailable) {
            refreshVttWorkspace()
        }

        // Chat state
        val chatMessages = remember { mutableStateListOf<ChatBubble>() }
        var streamingDraft by remember { mutableStateOf("") }
        var chatInput by remember { mutableStateOf("") }

        // Models & HuggingFace state
        var discoveredModels by remember { mutableStateOf(cacheRepo.discoverModels()) }
        var hfRepoInput by remember { mutableStateOf("Qwen/Qwen2.5-1.5B-Instruct-GGUF") }
        var hfBaseTokenizerInput by remember { mutableStateOf("Qwen/Qwen2.5-1.5B-Instruct") }
        var hfCandidates by remember { mutableStateOf<List<HuggingFaceFileCandidate>>(emptyList()) }
        var downloadProgress by remember { mutableStateOf<ModelDownloadProgress?>(null) }
        var isDownloading by remember { mutableStateOf(false) }
        val cancelDownloadFlag = remember { AtomicBoolean(false) }
        var modelPathInput by remember { mutableStateOf(prefs.activeModelPath) }
        var preflightNote by remember { mutableStateOf<String?>(null) }

        // World & Graph tab state
        var worldId by remember { mutableStateOf(prefs.activeWorldId) }
        var graphQuery by remember { mutableStateOf("factions") }
        var oracleQuestion by remember { mutableStateOf("Are the dungeon gates guarded?") }
        var worldOutput by remember { mutableStateOf("Tap 'Create World' to initialize Elthoria's embedded AOT world & Kompile graph.") }

        // 5-ft Board tab state
        var boardId by remember { mutableStateOf(prefs.activeBoardId) }
        var boardOutput by remember { mutableStateOf("Calibrate a 5-ft square battlemap and track miniature movement offline.") }

        val snapBoardLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
            if (bitmap != null) {
                val outDir = File(context.cacheDir, "board-captures").apply { mkdirs() }
                val outFile = File(outDir, "board-${System.currentTimeMillis()}.jpg")
                runCatching {
                    FileOutputStream(outFile).use { stream ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                    }
                }
                val activeName = activeBoard?.name ?: boardId
                chatInput = "I captured a live photo of the physical 5-ft tabletop board '$activeName' (${bitmap.width}×${bitmap.height}px, saved at ${outFile.name}). Use board.observe and reconcile miniature positions."
                statusBanner = "Captured board photo (${bitmap.width}×${bitmap.height}) — ready for GM reconciliation"
                selectedTab = 0
            }
        }

        // Settings & Diagnostics state
        var remoteUrl by remember { mutableStateOf(prefs.remoteServerUrl) }
        var remoteModel by remember { mutableStateOf(prefs.remoteModelId) }
        var remoteApiKey by remember { mutableStateOf(prefs.remoteApiKey) }
        var mcpServerUrl by remember { mutableStateOf(prefs.mcpServerUrl) }
        var mcpSyncStatus by remember { mutableStateOf(toolDispatcher.summaryLabel()) }
        var isSyncingMcp by remember { mutableStateOf(false) }
        var stagingUrl by remember { mutableStateOf(prefs.modelStagingUrl) }
        var contextLenText by remember { mutableStateOf(prefs.contextLength.toString()) }
        var maxTokensText by remember { mutableStateOf(prefs.maxTokens.toString()) }
        var tempText by remember { mutableStateOf(prefs.temperature.toString()) }
        var remoteProbeResult by remember { mutableStateOf<String?>(null) }
        var healthSnapshot by remember { mutableStateOf(NativeRuntimeDiagnostics.inspect(context)) }
        var storageBreakdown by remember { mutableStateOf(cacheRepo.storageBreakdown()) }

        // Android SAF Document Picker for importing .sdz / .gguf / .ggml files
        val filePickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri: Uri? ->
            if (uri != null) {
                scope.launch {
                    statusBanner = "Importing model from device storage…"
                    runCatching { cacheRepo.importDocumentUri(uri) }
                        .onSuccess { entry ->
                            discoveredModels = cacheRepo.discoverModels()
                            storageBreakdown = cacheRepo.storageBreakdown()
                            modelPathInput = entry.file.absolutePath
                            statusBanner = "Imported ${entry.displayName} (${entry.sizeLabel})"
                            NativeRuntimeDiagnostics.log("IMPORT", "Imported ${entry.file.absolutePath}")
                        }
                        .onFailure { err ->
                            statusBanner = "Import failed: ${err.message}"
                            NativeRuntimeDiagnostics.log("IMPORT", "Failed: ${err.message}")
                        }
                }
            }
        }

        // Poll ND4J_SDX_LIVE_PHASE_FILE while generating or loading on local flavors
        LaunchedEffect(isGenerating, loadedModelLabel, routeMode) {
            while (!BuildConfig.REMOTE_ONLY) {
                livePhase = router.localSession.currentLivePhase()
                delay(if (isGenerating) 200L else 1200L)
            }
        }

        fun activateLocalModel(file: File, tokenizer: File?) {
            if (BuildConfig.REMOTE_ONLY) {
                statusBanner = "This is the lightweight Remote APK. Install a Vulkan/TensorG3/Hexagon/TensorG5 APK for local models."
                return
            }
            val preflight = ModelPreparationMemoryPreflight.inspect(context, file)
            preflightNote = preflight.message
            if (preflight.status == MemoryPreflightReport.Status.BLOCKED) {
                statusBanner = "Blocked by RAM preflight: ${preflight.message}"
                NativeRuntimeDiagnostics.log("PREFLIGHT", preflight.message)
                return
            }
            scope.launch {
                ElthoriaGenerationForegroundService.start(context, "Loading Local Model", file.name)
                statusBanner = "Preparing & loading ${file.name} on ${BuildConfig.ACCELERATOR_PROVIDER}…"
                NativeRuntimeDiagnostics.log("MODEL", "Loading ${file.absolutePath} (${BuildConfig.SDX_TARGET_PROFILE})")
                runCatching {
                    router.localSession.loadModel(
                        modelFilePath = file.absolutePath,
                        tokenizerPath = tokenizer?.absolutePath,
                        maxSeqLen = prefs.contextLength,
                    )
                }.onSuccess { summary ->
                    prefs.activeModelPath = file.absolutePath
                    prefs.routeMode = InferenceRouteMode.LOCAL_SDX
                    routeMode = InferenceRouteMode.LOCAL_SDX
                    loadedModelLabel = router.loadedModelLabel
                    storageBreakdown = cacheRepo.storageBreakdown()
                    statusBanner = "Loaded ${file.name} on ${summary.targetProfile}"
                    NativeRuntimeDiagnostics.log("MODEL", "Ready: ${summary.bundlePath}")
                }.onFailure { err ->
                    statusBanner = "Model load failed: ${err.message}"
                    NativeRuntimeDiagnostics.log("MODEL", "Load error: ${err.message}")
                }
                ElthoriaGenerationForegroundService.stop(context)
            }
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Elthoria Mobile", fontWeight = FontWeight.SemiBold)
                            Text(
                                text = loadedModelLabel ?: "${BuildConfig.ACCELERATOR_PROVIDER} • ${BuildConfig.SDX_TARGET_PROFILE}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    actions = {
                        val badge = when {
                            BuildConfig.REMOTE_ONLY || routeMode == InferenceRouteMode.REMOTE_SERVER -> "REMOTE"
                            livePhase != null -> livePhase!!.badge
                            router.localSession.isModelLoaded -> "LOCAL READY"
                            else -> BuildConfig.ACCELERATOR_PROVIDER.uppercase().take(10)
                        }
                        AssistChip(
                            onClick = { selectedTab = if (BuildConfig.REMOTE_ONLY) 4 else 1 },
                            label = { Text(badge, style = MaterialTheme.typography.labelSmall) },
                        )
                        IconButton(onClick = { darkTheme = !darkTheme }) {
                            Icon(
                                if (darkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = if (darkTheme) "Switch to parchment light theme" else "Switch to obsidian dark theme",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "Chronicle") },
                        label = { Text("Chronicle") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = {
                            discoveredModels = cacheRepo.discoverModels()
                            selectedTab = 1
                        },
                        icon = { Icon(Icons.Default.Memory, contentDescription = "Models") },
                        label = { Text("Models") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Public, contentDescription = "Hex Atlas") },
                        label = { Text("Atlas") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Default.GridOn, contentDescription = "Battlemap") },
                        label = { Text("Battlemap") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 4,
                        onClick = {
                            healthSnapshot = NativeRuntimeDiagnostics.inspect(context)
                            storageBreakdown = cacheRepo.storageBreakdown()
                            selectedTab = 4
                        },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                        label = { Text("Settings") },
                    )
                }
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                if (selectedTab in listOf(0, 2, 3)) {
                    VttHudRibbon(
                        dashboard = dashboardState,
                        onOpenHeroEditor = { showHeroSheet = true },
                        onAdjustHeroHp = { delta ->
                            scope.launch {
                                if (!dashboardState.heroActive) {
                                    toolDispatcher.call(
                                        "hero.upsert",
                                        JSONObject()
                                            .put("name", "Aric Vance")
                                            .put("ancestry", "Human")
                                            .put("className", "Fighter")
                                            .put("level", 3)
                                            .put("maxHp", 28)
                                            .put("currentHp", 28)
                                            .put("ac", 17)
                                            .toString(),
                                    )
                                    statusBanner = "Bound starter Pathfinder 1e hero Aric Vance"
                                } else if (delta != 0) {
                                    toolDispatcher.call("hero.hp", JSONObject().put("delta", delta).toString())
                                }
                                refreshVttWorkspace()
                            }
                        },
                        onToggleCombat = {
                            scope.launch {
                                if (dashboardState.combatActive) {
                                    toolDispatcher.call("combat.end", "{}")
                                    statusBanner = "Combat ended — returned to exploration"
                                } else {
                                    toolDispatcher.call("combat.start", JSONObject().put("encounterName", activeBoard?.name ?: "Tabletop Encounter").toString())
                                    statusBanner = "Initiative rolled — combat active"
                                }
                                refreshVttWorkspace()
                            }
                        },
                        onNextTurn = {
                            scope.launch {
                                toolDispatcher.call("combat.next_turn", "{}")
                                refreshVttWorkspace()
                            }
                        },
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = statusBanner,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )

                when (selectedTab) {
                    0 -> GmChatTab(
                        routeMode = routeMode,
                        canSwitchLocal = !BuildConfig.REMOTE_ONLY,
                        onSelectRoute = { next ->
                            prefs.routeMode = next
                            routeMode = next
                            loadedModelLabel = router.loadedModelLabel
                            statusBanner = "Switched route to ${next.name}"
                        },
                        messages = chatMessages,
                        streamingDraft = streamingDraft,
                        input = chatInput,
                        onInputChange = { chatInput = it },
                        isGenerating = isGenerating,
                        modelReady = router.isModelLoaded,
                        onResetChat = {
                            gmEngine.reset()
                            chatMessages.clear()
                            statusBanner = "Started fresh GM session"
                        },
                        onSend = {
                            val prompt = chatInput.trim()
                            if (prompt.isEmpty() || isGenerating) return@GmChatTab
                            chatInput = ""
                            chatMessages.add(ChatBubble(role = "Player", text = prompt))
                            isGenerating = true
                            streamingDraft = ""
                            statusBanner = "Running GM turn (${routeMode.name})…"
                            scope.launch {
                                ElthoriaGenerationForegroundService.start(context, "Elthoria GM", "Generating turn…")
                                runCatching {
                                    gmEngine.runTurn(
                                        userMessage = prompt,
                                        maxTokensPerRound = prefs.maxTokens,
                                        temperature = prefs.temperature.toDouble(),
                                        onStreamChunk = { chunk -> streamingDraft += chunk },
                                        onToolExecuted = { tool ->
                                            statusBanner = "Tool executed: ${tool.name}"
                                            NativeRuntimeDiagnostics.log("TOOL", "${tool.name} -> ${tool.resultJson.take(120)}")
                                        },
                                    )
                                }.onSuccess { result ->
                                    val speed = result.tokensPerSecond?.let { "%.1f tok/s".format(it) }
                                    chatMessages.add(
                                        ChatBubble(
                                            role = "Elthoria GM",
                                            text = result.assistantText,
                                            toolCalls = result.toolCalls,
                                            speedLabel = speed,
                                        ),
                                    )
                                    statusBanner = if (result.cancelled) {
                                        "Cancelled after ${result.rounds} round(s)"
                                    } else {
                                        "Completed in ${result.rounds} round(s)${speed?.let { " • $it" }.orEmpty()}"
                                    }
                                    refreshVttWorkspace()
                                }.onFailure { err ->
                                    chatMessages.add(ChatBubble(role = "System", text = "Error: ${err.message}"))
                                    statusBanner = "Turn error: ${err.message}"
                                    NativeRuntimeDiagnostics.log("CHAT", "Error: ${err.message}")
                                }
                                ElthoriaGenerationForegroundService.stop(context)
                                streamingDraft = ""
                                isGenerating = false
                            }
                        },
                        onCancel = {
                            router.requestCancel()
                            statusBanner = "Cancelling generation…"
                        },
                    )

                    1 -> ModelsAcquisitionTab(
                        context = context,
                        remoteOnly = BuildConfig.REMOTE_ONLY,
                        nativeSdxAvailable = router.localSession.isNativeRuntimeAvailable,
                        loadedModelLabel = router.localSession.loadedModelLabel,
                        preflightNote = preflightNote,
                        discoveredModels = discoveredModels,
                        hfRepoInput = hfRepoInput,
                        onHfRepoChange = { hfRepoInput = it },
                        hfBaseTokenizerInput = hfBaseTokenizerInput,
                        onHfBaseTokenizerChange = { hfBaseTokenizerInput = it },
                        hfCandidates = hfCandidates,
                        isDownloading = isDownloading,
                        downloadProgress = downloadProgress,
                        modelPathInput = modelPathInput,
                        onModelPathChange = { modelPathInput = it },
                        stagingUrl = stagingUrl,
                        onBrowseHfRepo = {
                            scope.launch {
                                statusBanner = "Querying HuggingFace API for $hfRepoInput…"
                                runCatching {
                                    HuggingFaceModelDownloader.listRepositoryGgufFiles(
                                        repository = hfRepoInput,
                                        hfToken = prefs.huggingFaceToken.takeIf { it.isNotBlank() },
                                    )
                                }.onSuccess { list ->
                                    hfCandidates = list
                                    statusBanner = "Found ${list.size} GGUF/SDZ file(s) in $hfRepoInput"
                                }.onFailure { err ->
                                    statusBanner = "HF lookup failed: ${err.message}"
                                }
                            }
                        },
                        onDownloadHfModel = { repo, filename, baseTokRepo ->
                            if (isDownloading) return@ModelsAcquisitionTab
                            cancelDownloadFlag.set(false)
                            isDownloading = true
                            scope.launch {
                                ElthoriaGenerationForegroundService.start(context, "Downloading Model", filename)
                                statusBanner = "Downloading $filename from $repo…"
                                runCatching {
                                    HuggingFaceModelDownloader.downloadModelWithTokenizer(
                                        repository = repo,
                                        filename = filename,
                                        baseTokenizerRepo = baseTokRepo,
                                        destinationDir = cacheRepo.modelsDir,
                                        hfToken = prefs.huggingFaceToken.takeIf { it.isNotBlank() },
                                        onProgress = { prog -> downloadProgress = prog },
                                        shouldCancel = { cancelDownloadFlag.get() },
                                    )
                                }.onSuccess { artifact ->
                                    discoveredModels = cacheRepo.discoverModels()
                                    storageBreakdown = cacheRepo.storageBreakdown()
                                    modelPathInput = artifact.modelFile.absolutePath
                                    statusBanner = "Downloaded ${artifact.modelFile.name} (${formatBytes(artifact.sizeBytes)})"
                                    NativeRuntimeDiagnostics.log("HF", "Downloaded ${artifact.modelFile.name} sha256=${artifact.sha256.take(12)}")
                                }.onFailure { err ->
                                    statusBanner = "Download failed: ${err.message}"
                                    NativeRuntimeDiagnostics.log("HF", "Failed: ${err.message}")
                                }
                                ElthoriaGenerationForegroundService.stop(context)
                                isDownloading = false
                                downloadProgress = null
                            }
                        },
                        onCancelDownload = {
                            cancelDownloadFlag.set(true)
                            statusBanner = "Cancelling download (partial file kept for resume)…"
                        },
                        onImportFromStorage = {
                            filePickerLauncher.launch(arrayOf("*/*"))
                        },
                        onOpenModelStaging = {
                            val problem = ModelStagingHandoff.baseUrlProblem(stagingUrl, allowBlank = false)
                            if (problem != null) {
                                statusBanner = problem
                            } else {
                                val uri = ModelStagingHandoff.build(stagingUrl, BuildConfig.SDX_TARGET_PROFILE)
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri.toASCIIString())))
                                    statusBanner = "Opened Kompile Model Staging for ${BuildConfig.SDX_TARGET_PROFILE}"
                                }.onFailure { err ->
                                    statusBanner = "Could not open browser: ${err.message}"
                                }
                            }
                        },
                        onLoadPath = { path ->
                            val f = File(path.trim())
                            val tok = File(f.parentFile, "tokenizer.json").takeIf { it.isFile }
                            activateLocalModel(f, tok)
                        },
                        onLoadEntry = { entry -> activateLocalModel(entry.file, entry.tokenizerFile) },
                        onDeleteEntry = { entry ->
                            cacheRepo.deleteModel(entry)
                            discoveredModels = cacheRepo.discoverModels()
                            storageBreakdown = cacheRepo.storageBreakdown()
                            statusBanner = "Deleted ${entry.displayName}"
                        },
                        onUnloadModel = {
                            scope.launch {
                                router.localSession.unloadModel()
                                loadedModelLabel = router.loadedModelLabel
                                statusBanner = "Unloaded local model"
                            }
                        },
                        onJumpToSettings = { selectedTab = 4 },
                    )

                    2 -> HexAtlasCanvasWorkspace(
                        hexMap = activeHexMap,
                        statusNote = worldOutput.takeIf { it.isNotBlank() && !it.startsWith("Tap 'Create World'") },
                        onGenerateWorld = {
                            scope.launch {
                                val mapId = "atlas-${worldId.ifBlank { "realm" }}"
                                val params = JSONObject()
                                    .put("mapId", mapId)
                                    .put("title", "Realm of ${worldId.ifBlank { "Elthoria" }.replaceFirstChar { it.uppercase() }}")
                                    .put("campaign", worldId.ifBlank { "Pathfinder 1e" })
                                    .put("worldId", worldId)
                                    .put("width", 14)
                                    .put("height", 10)
                                    .toString()
                                val res = toolDispatcher.call("hex_map.generate", params)
                                VttPlayParsers.parseHexMap(res)?.let { activeHexMap = it }
                                worldOutput = "Generated Hex World Atlas (${activeHexMap?.tiles?.size ?: 0} hexes)"
                                statusBanner = worldOutput
                                refreshVttWorkspace()
                            }
                        },
                        onUpdateHex = { q, r, terrain, explored ->
                            val map = activeHexMap ?: return@HexAtlasCanvasWorkspace
                            scope.launch {
                                val params = JSONObject()
                                    .put("mapId", map.mapId)
                                    .put("q", q)
                                    .put("r", r)
                                if (terrain != null) params.put("terrain", terrain)
                                if (explored != null) params.put("explored", explored)
                                toolDispatcher.call("hex_map.update_hex", params.toString())
                                val reloaded = toolDispatcher.call("hex_map.get", JSONObject().put("mapId", map.mapId).toString())
                                VttPlayParsers.parseHexMap(reloaded)?.let { activeHexMap = it }
                                statusBanner = "Updated hex ($q, $r)"
                            }
                        },
                        onOpenBattlemapForHex = { hex ->
                            scope.launch {
                                val targetBoardId = hex.linkedBoardId ?: "hex-${hex.q}-${hex.r}"
                                val biome = when (hex.terrain.uppercase()) {
                                    "MOUNTAIN", "HILLS" -> "cave"
                                    "PLAINS", "FOREST", "SWAMP", "DESERT" -> "wilderness"
                                    "RUINS" -> "ruins"
                                    else -> if (hex.poiType == "SETTLEMENT") "tavern" else "dungeon"
                                }
                                val loaded = runCatching {
                                    toolDispatcher.call("board.get", JSONObject().put("boardId", targetBoardId).toString())
                                }.getOrNull()?.let { VttPlayParsers.parseTacticalBoard(it) }
                                if (loaded != null) {
                                    activeBoard = loaded
                                } else {
                                    val genJson = toolDispatcher.call(
                                        "board.generate",
                                        JSONObject()
                                            .put("boardId", targetBoardId)
                                            .put("name", hex.name ?: "${biome.replaceFirstChar { it.uppercase() }} at (${hex.q},${hex.r})")
                                            .put("biome", biome)
                                            .put("width", 16)
                                            .put("height", 12)
                                            .put("fogOfWarEnabled", true)
                                            .toString(),
                                    )
                                    VttPlayParsers.parseTacticalBoard(genJson)?.let { activeBoard = it }
                                    activeHexMap?.let { map ->
                                        toolDispatcher.call(
                                            "hex_map.update_hex",
                                            JSONObject()
                                                .put("mapId", map.mapId)
                                                .put("q", hex.q)
                                                .put("r", hex.r)
                                                .put("linkedBoardId", targetBoardId)
                                                .toString(),
                                        )
                                    }
                                }
                                boardId = targetBoardId
                                prefs.activeBoardId = targetBoardId
                                selectedTab = 3
                                statusBanner = "Opened tactical battlemap for ${hex.name ?: "hex (${hex.q},${hex.r})"}"
                                refreshVttWorkspace()
                            }
                        },
                        onAskGmAboutHex = { hex ->
                            chatInput = "We travel to ${hex.name ?: "hex (${hex.q}, ${hex.r})"} (${hex.terrain}${hex.region?.let { ", $it" } ?: ""}). Describe what our party encounters."
                            selectedTab = 0
                        },
                        onAdvanceWeek = {
                            scope.launch {
                                runCatching {
                                    toolDispatcher.call("world.create", JSONObject().put("worldId", worldId).put("name", "Eldermere").put("seed", 42).toString())
                                }
                                val res = toolDispatcher.call("world.advance", JSONObject().put("worldId", worldId).put("weeks", 1).toString())
                                worldOutput = "World advanced +1 week: ${res.take(180)}"
                                statusBanner = "Advanced living world +1 week"
                                refreshVttWorkspace()
                            }
                        },
                        onOracleCheck = {
                            scope.launch {
                                val params = JSONObject()
                                    .put("question", oracleQuestion)
                                    .put("likelihood", "FIFTY_FIFTY")
                                    .put("chaosFactor", 5)
                                    .toString()
                                val res = toolDispatcher.call("oracle.fate_check", params)
                                val data = VttPlayParsers.unwrapData(res)
                                val answer = data?.optString("answer", "?") ?: "?"
                                val randomEvent = data?.optBoolean("randomEvent", false) == true
                                worldOutput = "Fate Oracle: $answer${if (randomEvent) " (Random Event!)" else ""}"
                                statusBanner = worldOutput
                            }
                        },
                    )

                    3 -> TacticalBattlemapCanvasWorkspace(
                        board = activeBoard,
                        statusNote = boardOutput.takeIf { it.isNotBlank() && !it.startsWith("Calibrate a 5-ft") },
                        onGenerateBoard = { biome ->
                            scope.launch {
                                val nextId = "$biome-${System.currentTimeMillis() % 10000}"
                                val res = toolDispatcher.call(
                                    "board.generate",
                                    JSONObject()
                                        .put("boardId", nextId)
                                        .put("biome", biome)
                                        .put("width", 16)
                                        .put("height", 12)
                                        .put("fogOfWarEnabled", false)
                                        .put("heroName", dashboardState.heroName.ifBlank { "Aric" })
                                        .toString(),
                                )
                                VttPlayParsers.parseTacticalBoard(res)?.let { activeBoard = it }
                                boardId = nextId
                                prefs.activeBoardId = nextId
                                boardOutput = "Generated ${activeBoard?.name ?: biome} (${activeBoard?.width ?: 16}×${activeBoard?.height ?: 12}, 5 ft/sq)"
                                statusBanner = boardOutput
                                refreshVttWorkspace()
                            }
                        },
                        onMoveToken = { subjectId, x, y ->
                            val current = activeBoard ?: return@TacticalBattlemapCanvasWorkspace
                            scope.launch {
                                val res = toolDispatcher.call(
                                    "board.move_token",
                                    JSONObject()
                                        .put("boardId", current.boardId)
                                        .put("subjectId", subjectId)
                                        .put("x", x)
                                        .put("y", y)
                                        .toString(),
                                )
                                val parsed = VttPlayParsers.parseTacticalBoard(res)
                                if (parsed != null) {
                                    activeBoard = parsed
                                    val dist = VttPlayParsers.unwrapData(res)?.optInt("distanceFeet", 0) ?: 0
                                    boardOutput = "Moved $subjectId -> ($x, $y) [$dist ft]"
                                    statusBanner = boardOutput
                                } else {
                                    boardOutput = "Move blocked: destination is a wall or occupied"
                                }
                            }
                        },
                        onToggleFog = {
                            val current = activeBoard ?: return@TacticalBattlemapCanvasWorkspace
                            scope.launch {
                                val res = toolDispatcher.call(
                                    "board.toggle_fog",
                                    JSONObject()
                                        .put("boardId", current.boardId)
                                        .put("enabled", !current.fogOfWarEnabled)
                                        .toString(),
                                )
                                VttPlayParsers.parseTacticalBoard(res)?.let { activeBoard = it }
                                statusBanner = if (activeBoard?.fogOfWarEnabled == true) "Fog of War enabled" else "Fog of War revealed"
                            }
                        },
                        onCalibrateBoard = {
                            val current = activeBoard ?: return@TacticalBattlemapCanvasWorkspace
                            scope.launch {
                                val corners = JSONArray()
                                    .put(JSONObject().put("x", 0).put("y", 0))
                                    .put(JSONObject().put("x", 1200).put("y", 0))
                                    .put(JSONObject().put("x", 1200).put("y", 900))
                                    .put(JSONObject().put("x", 0).put("y", 900))
                                toolDispatcher.call(
                                    "board.calibrate",
                                    JSONObject()
                                        .put("boardId", current.boardId)
                                        .put("sourceKind", "MOBILE_PHONE")
                                        .put("feetPerCell", 5)
                                        .put("corners", corners)
                                        .toString(),
                                )
                                val refreshed = toolDispatcher.call("board.get", JSONObject().put("boardId", current.boardId).toString())
                                VttPlayParsers.parseTacticalBoard(refreshed)?.let { activeBoard = it }
                                boardOutput = "Calibrated 5-ft homography for ${current.name}"
                                statusBanner = boardOutput
                            }
                        },
                        onSnapBoardPhoto = {
                            runCatching { snapBoardLauncher.launch(null) }.onFailure { err ->
                                statusBanner = "Camera unavailable: ${err.message}"
                            }
                        },
                        onDescribeActionToGm = { prompt ->
                            chatInput = prompt
                            selectedTab = 0
                        },
                    )

                    4 -> SettingsAndDiagnosticsTab(
                        remoteUrl = remoteUrl,
                        onRemoteUrlChange = {
                            remoteUrl = it
                            prefs.remoteServerUrl = it
                            loadedModelLabel = router.loadedModelLabel
                        },
                        remoteModel = remoteModel,
                        onRemoteModelChange = {
                            remoteModel = it
                            prefs.remoteModelId = it
                            loadedModelLabel = router.loadedModelLabel
                        },
                        remoteApiKey = remoteApiKey,
                        onRemoteApiKeyChange = {
                            remoteApiKey = it
                            prefs.remoteApiKey = it
                        },
                        mcpServerUrl = mcpServerUrl,
                        onMcpServerUrlChange = {
                            mcpServerUrl = it
                            prefs.mcpServerUrl = it
                            toolDispatcher.remoteMcp.resetSession()
                            mcpSyncStatus = toolDispatcher.summaryLabel()
                        },
                        mcpSyncStatus = mcpSyncStatus,
                        isSyncingMcp = isSyncingMcp,
                        onSyncMcpTools = {
                            scope.launch {
                                isSyncingMcp = true
                                mcpSyncStatus = "Syncing Elthoria MCP tools…"
                                val status = toolDispatcher.remoteMcp.syncTools()
                                mcpSyncStatus = if (status.connected) {
                                    "${toolDispatcher.summaryLabel()} (${status.endpoint})"
                                } else {
                                    "Sync failed: ${status.errorMessage ?: "unreachable"}"
                                }
                                statusBanner = if (status.connected) {
                                    "Synced ${status.toolCount} remote Elthoria MCP tools"
                                } else {
                                    "MCP sync failed"
                                }
                                isSyncingMcp = false
                            }
                        },
                        stagingUrl = stagingUrl,
                        onStagingUrlChange = {
                            stagingUrl = it
                            prefs.modelStagingUrl = it
                        },
                        contextLenText = contextLenText,
                        onContextLenChange = {
                            contextLenText = it
                            it.toIntOrNull()?.let { v -> prefs.contextLength = v }
                        },
                        maxTokensText = maxTokensText,
                        onMaxTokensChange = {
                            maxTokensText = it
                            it.toIntOrNull()?.let { v -> prefs.maxTokens = v }
                        },
                        tempText = tempText,
                        onTempChange = {
                            tempText = it
                            it.toFloatOrNull()?.let { v -> prefs.temperature = v }
                        },
                        remoteProbeResult = remoteProbeResult,
                        onProbeRemote = {
                            scope.launch {
                                remoteProbeResult = "Testing connection…"
                                remoteProbeResult = router.remoteClient.probeHealth()
                            }
                        },
                        health = healthSnapshot,
                        storage = storageBreakdown,
                        logs = NativeRuntimeDiagnostics.recentLogs(),
                        onRefreshDiagnostics = {
                            healthSnapshot = NativeRuntimeDiagnostics.inspect(context)
                            storageBreakdown = cacheRepo.storageBreakdown()
                        },
                        onClearKvCache = {
                            val freed = cacheRepo.clearKvPrefixCache()
                            storageBreakdown = cacheRepo.storageBreakdown()
                            statusBanner = "Cleared KV prefix cache (${formatBytes(freed)} freed)"
                        },
                        onClearCompileCache = {
                            val freed = cacheRepo.clearDeviceCompileCache()
                            storageBreakdown = cacheRepo.storageBreakdown()
                            statusBanner = "Cleared device compile cache (${formatBytes(freed)} freed)"
                        },
                    )
                }
                }
            }
        }

        if (showHeroSheet) {
            HeroSheetDialog(
                dashboard = dashboardState,
                onDismiss = { showHeroSheet = false },
                onSaveHero = { name, ancestry, className, level, maxHp, currentHp, ac ->
                    showHeroSheet = false
                    scope.launch {
                        toolDispatcher.call(
                            "hero.upsert",
                            JSONObject()
                                .put("name", name)
                                .put("ancestry", ancestry)
                                .put("className", className)
                                .put("level", level)
                                .put("maxHp", maxHp)
                                .put("currentHp", currentHp)
                                .put("ac", ac)
                                .toString(),
                        )
                        statusBanner = "Saved hero $name (Lv $level $ancestry $className, $currentHp/$maxHp HP, AC $ac)"
                        refreshVttWorkspace()
                    }
                },
            )
        }
    }
}

@Composable
private fun GmChatTab(
    routeMode: InferenceRouteMode,
    canSwitchLocal: Boolean,
    onSelectRoute: (InferenceRouteMode) -> Unit,
    messages: List<ChatBubble>,
    streamingDraft: String,
    input: String,
    onInputChange: (String) -> Unit,
    isGenerating: Boolean,
    modelReady: Boolean,
    onResetChat: () -> Unit,
    onSend: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (canSwitchLocal) {
                    FilterChip(
                        selected = routeMode == InferenceRouteMode.LOCAL_SDX,
                        onClick = { onSelectRoute(InferenceRouteMode.LOCAL_SDX) },
                        label = { Text("On-Device (${BuildConfig.ACCELERATOR_PROVIDER})") },
                    )
                }
                FilterChip(
                    selected = routeMode == InferenceRouteMode.REMOTE_SERVER,
                    onClick = { onSelectRoute(InferenceRouteMode.REMOTE_SERVER) },
                    leadingIcon = { Icon(Icons.Default.Cloud, contentDescription = null) },
                    label = { Text("Remote Server") },
                )
            }
            IconButton(onClick = onResetChat) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset Chat")
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Text(
                            text = when {
                                modelReady && routeMode == InferenceRouteMode.LOCAL_SDX ->
                                    "Local SDX model ready on ${BuildConfig.ACCELERATOR_PROVIDER}. Ask the Elthoria GM to start a scene, advance factions, consult the oracle, or reconcile a 5-ft battlemap move."
                                modelReady && routeMode == InferenceRouteMode.REMOTE_SERVER ->
                                    "Remote Elthoria/Kompile server configured. Send a message to start your GM session."
                                BuildConfig.REMOTE_ONLY ->
                                    "Remote-only Elthoria Mobile build. Configure your Elthoria/Kompile server URL in Settings to chat, or install a Vulkan/TensorG3/Hexagon/TensorG5 APK to run local models offline."
                                else ->
                                    "Open the Models tab to download a GGUF from HuggingFace, import an .sdz/.gguf from storage, or pull a compiled bundle from Kompile Model Staging."
                            },
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }
            items(messages) { msg ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(msg.role, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            if (msg.speedLabel != null) {
                                Text(msg.speedLabel, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(msg.text)
                        msg.toolCalls.forEach { tc ->
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.background,
                            ) {
                                Text(
                                    text = "Tool: ${tc.name}(${tc.argumentsJson})\n-> ${tc.resultJson.take(220)}",
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (streamingDraft.isNotEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Elthoria GM (streaming…)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.height(4.dp))
                            Text(streamingDraft)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        PolyhedralDiceTray(
            onSendRollToGm = { rollMsg ->
                onInputChange(if (input.isBlank()) rollMsg else "$input $rollMsg")
            },
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Speak to the Elthoria GM…") },
                singleLine = true,
            )
            if (isGenerating) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.Default.Stop, contentDescription = "Cancel", tint = MaterialTheme.colorScheme.error)
                }
            } else {
                IconButton(onClick = onSend, enabled = modelReady && input.isNotBlank()) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                }
            }
        }
    }
}

@Composable
private fun ModelsAcquisitionTab(
    context: Context,
    remoteOnly: Boolean,
    nativeSdxAvailable: Boolean,
    loadedModelLabel: String?,
    preflightNote: String?,
    discoveredModels: List<LocalModelEntry>,
    hfRepoInput: String,
    onHfRepoChange: (String) -> Unit,
    hfBaseTokenizerInput: String,
    onHfBaseTokenizerChange: (String) -> Unit,
    hfCandidates: List<HuggingFaceFileCandidate>,
    isDownloading: Boolean,
    downloadProgress: ModelDownloadProgress?,
    modelPathInput: String,
    onModelPathChange: (String) -> Unit,
    stagingUrl: String,
    onBrowseHfRepo: () -> Unit,
    onDownloadHfModel: (String, String, String?) -> Unit,
    onCancelDownload: () -> Unit,
    onImportFromStorage: () -> Unit,
    onOpenModelStaging: () -> Unit,
    onLoadPath: (String) -> Unit,
    onLoadEntry: (LocalModelEntry) -> Unit,
    onDeleteEntry: (LocalModelEntry) -> Unit,
    onUnloadModel: () -> Unit,
    onJumpToSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (remoteOnly) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Lightweight Remote-Only APK", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "This APK classifier (android-remote) omits local SDX/accelerator binaries to keep download size minimal. " +
                            "Connect to a remote Elthoria/Kompile server in Settings, or install one of the optimized local-model APKs " +
                            "(android-vulkan, android-tensorG3, android-hexagon, android-tensorG5).",
                    )
                    Button(onClick = onJumpToSettings) { Text("Configure Remote Server") }
                }
            }
            return
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("On-Device SDX Runtime", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Flavor: ${BuildConfig.ACCELERATOR_PROVIDER} (${BuildConfig.SDX_TARGET_PROFILE})")
                Text("Native SDX Engine: ${if (nativeSdxAvailable) "BUNDLED & LOADED" else "NOT LOADED (check Settings → Diagnostics)"}")
                Text("Active Model: ${loadedModelLabel ?: "None"}")
                preflightNote?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary) }
                if (loadedModelLabel != null) {
                    OutlinedButton(onClick = onUnloadModel) { Text("Unload Active Model") }
                }
            }
        }

        if (isDownloading && downloadProgress != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${downloadProgress.stage}: ${downloadProgress.filename}", fontWeight = FontWeight.SemiBold)
                    LinearProgressIndicator(progress = { downloadProgress.fraction }, modifier = Modifier.fillMaxWidth())
                    val speedMb = downloadProgress.bytesPerSecond / (1024.0 * 1024.0)
                    val totalStr = downloadProgress.totalBytes?.let { formatBytes(it) } ?: "?"
                    Text(
                        "${formatBytes(downloadProgress.downloadedBytes)} / $totalStr • %.1f MB/s".format(speedMb),
                        style = MaterialTheme.typography.labelSmall,
                    )
                    OutlinedButton(onClick = onCancelDownload) { Text("Cancel Download (Keep Resume State)") }
                }
            }
        }

        // Local & Cached Models
        Text("Local & Downloaded Models (${discoveredModels.size})", fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onImportFromStorage) {
                Icon(Icons.Default.FolderOpen, contentDescription = null)
                Spacer(Modifier.padding(2.dp))
                Text("Import .sdz/.gguf")
            }
            OutlinedButton(onClick = onOpenModelStaging, enabled = stagingUrl.isNotBlank()) {
                Text("Model Staging")
            }
        }
        discoveredModels.forEach { entry ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.displayName, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${entry.format} • ${entry.sizeLabel} • tokenizer=${if (entry.tokenizerFile != null) "yes" else "embedded"}",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    Button(onClick = { onLoadEntry(entry) }, enabled = nativeSdxAvailable) { Text("Load") }
                    IconButton(onClick = { onDeleteEntry(entry) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete")
                    }
                }
            }
        }

        HorizontalDivider()
        Text("Recommended Local GM Models (HuggingFace GGUF)", fontWeight = FontWeight.SemiBold)
        HuggingFaceModelDownloader.CURATED_GM_PRESETS.forEach { preset ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(preset.displayName, fontWeight = FontWeight.SemiBold)
                        Text("${preset.approxSizeLabel} • ${preset.recommendedRamGb}GB+ RAM • ${preset.notes}", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = { onDownloadHfModel(preset.repository, preset.filename, preset.baseTokenizerRepo) },
                        enabled = !isDownloading,
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Text("Get")
                    }
                }
            }
        }

        HorizontalDivider()
        Text("Custom HuggingFace Repository", fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = hfRepoInput,
            onValueChange = onHfRepoChange,
            label = { Text("HuggingFace GGUF repo (owner/name)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = hfBaseTokenizerInput,
            onValueChange = onHfBaseTokenizerChange,
            label = { Text("Base tokenizer repo (optional)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Button(onClick = onBrowseHfRepo, enabled = !isDownloading) { Text("List GGUF / SDZ Files") }
        hfCandidates.take(8).forEach { cand ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${cand.filename} (${cand.sizeBytes?.let { formatBytes(it) } ?: "?"})",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(
                    onClick = { onDownloadHfModel(cand.repository, cand.filename, hfBaseTokenizerInput.takeIf { it.isNotBlank() }) },
                    enabled = !isDownloading,
                ) { Text("Download") }
            }
        }

        HorizontalDivider()
        OutlinedTextField(
            value = modelPathInput,
            onValueChange = onModelPathChange,
            label = { Text("Direct .sdz or .gguf path on device") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedButton(
            onClick = { onLoadPath(modelPathInput) },
            enabled = nativeSdxAvailable && modelPathInput.isNotBlank(),
        ) { Text("Load Path Directly") }
    }
}

@Composable
private fun WorldGraphTab(
    worldId: String,
    onWorldIdChange: (String) -> Unit,
    graphQuery: String,
    onGraphQueryChange: (String) -> Unit,
    oracleQuestion: String,
    onOracleQuestionChange: (String) -> Unit,
    output: String,
    harnessAvailable: Boolean,
    onCreateWorld: () -> Unit,
    onAdvanceWorld: () -> Unit,
    onWorldHealth: () -> Unit,
    onGraphQuery: () -> Unit,
    onOracleCheck: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Embedded Elthoria AOT Harness: ${if (harnessAvailable) "LOADED" else "NOT BUNDLED (remote build)"}",
            style = MaterialTheme.typography.labelMedium,
        )
        OutlinedTextField(
            value = worldId,
            onValueChange = onWorldIdChange,
            label = { Text("World ID") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onCreateWorld) { Text("Create") }
            OutlinedButton(onClick = onAdvanceWorld) { Text("+3 Days") }
            OutlinedButton(onClick = onWorldHealth) { Text("Health") }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = graphQuery,
                onValueChange = onGraphQueryChange,
                label = { Text("Kompile Graph Query") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            Button(onClick = onGraphQuery) { Text("Query") }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = oracleQuestion,
                onValueChange = onOracleQuestionChange,
                label = { Text("Solo Fate Oracle Question") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            OutlinedButton(onClick = onOracleCheck) { Text("Oracle") }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                .padding(12.dp),
        ) {
            Text(output, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun BoardVisionTab(
    boardId: String,
    onBoardIdChange: (String) -> Unit,
    output: String,
    onCalibrate: () -> Unit,
    onRegisterSampleMini: () -> Unit,
    onObserveSampleMove: () -> Unit,
    onReadState: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = boardId,
            onValueChange = onBoardIdChange,
            label = { Text("5-ft Battlemap Board ID") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onCalibrate) { Text("Calibrate 12×12") }
            OutlinedButton(onClick = onRegisterSampleMini) { Text("Register Mini") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onObserveSampleMove) { Text("Observe Move") }
            OutlinedButton(onClick = onReadState) { Text("Board State") }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                .padding(12.dp),
        ) {
            Text(output, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SettingsAndDiagnosticsTab(
    remoteUrl: String,
    onRemoteUrlChange: (String) -> Unit,
    remoteModel: String,
    onRemoteModelChange: (String) -> Unit,
    remoteApiKey: String,
    onRemoteApiKeyChange: (String) -> Unit,
    mcpServerUrl: String,
    onMcpServerUrlChange: (String) -> Unit,
    mcpSyncStatus: String,
    isSyncingMcp: Boolean,
    onSyncMcpTools: () -> Unit,
    stagingUrl: String,
    onStagingUrlChange: (String) -> Unit,
    contextLenText: String,
    onContextLenChange: (String) -> Unit,
    maxTokensText: String,
    onMaxTokensChange: (String) -> Unit,
    tempText: String,
    onTempChange: (String) -> Unit,
    remoteProbeResult: String?,
    onProbeRemote: () -> Unit,
    health: ai.elthoria.mobile.diagnostics.RuntimeHealthSnapshot,
    storage: ai.elthoria.mobile.model.MobileStorageBreakdown,
    logs: List<String>,
    onRefreshDiagnostics: () -> Unit,
    onClearKvCache: () -> Unit,
    onClearCompileCache: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Remote Elthoria / Kompile Server", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(
            value = remoteUrl,
            onValueChange = onRemoteUrlChange,
            label = { Text("Server URL (e.g. http://192.168.1.10:9181)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = remoteModel,
                onValueChange = onRemoteModelChange,
                label = { Text("Remote Model ID") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            OutlinedTextField(
                value = remoteApiKey,
                onValueChange = onRemoteApiKeyChange,
                label = { Text("Bearer Token (optional)") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onProbeRemote) { Text("Test Connection") }
            remoteProbeResult?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
        }

        HorizontalDivider()
        Text("Elthoria MCP Tool Server (365+ Tools)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(
            value = mcpServerUrl,
            onValueChange = onMcpServerUrlChange,
            label = { Text("Elthoria MCP URL (e.g. http://192.168.1.10:8080/mcp/sse)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onSyncMcpTools, enabled = !isSyncingMcp) {
                Text(if (isSyncingMcp) "Syncing…" else "Sync MCP Tools")
            }
            Text(mcpSyncStatus, style = MaterialTheme.typography.labelSmall)
        }

        HorizontalDivider()
        Text("Local Generation & Model Staging", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(
            value = stagingUrl,
            onValueChange = onStagingUrlChange,
            label = { Text("Kompile Model Staging URL (e.g. http://workstation:8090)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = contextLenText, onValueChange = onContextLenChange, label = { Text("Context") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(value = maxTokensText, onValueChange = onMaxTokensChange, label = { Text("Max Tok") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(value = tempText, onValueChange = onTempChange, label = { Text("Temp") }, modifier = Modifier.weight(1f), singleLine = true)
        }

        HorizontalDivider()
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Native Runtime & Binary Health", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            OutlinedButton(onClick = onRefreshDiagnostics) { Text("Refresh") }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Classifier: ${health.flavor} (${health.targetProfile})", fontWeight = FontWeight.SemiBold)
                Text("Build ID: ${health.buildId} • AAR Kind: ${health.aarKind}")
                Text("SDX Runtime Loaded: ${health.sdxLoaded}${health.sdxLoadError?.let { " ($it)" }.orEmpty()}")
                Text("Elthoria Harness Loaded: ${health.harnessLoaded}${health.harnessLoadError?.let { " ($it)" }.orEmpty()}")
                Text("Bundled arm64-v8a libs (${health.allBundledSos.size}): ${health.allBundledSos.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                health.requiredChecks.forEach { chk ->
                    Text(
                        "${if (chk.present) "OK" else "MISSING"}  ${chk.libraryName} (${formatBytes(chk.sizeBytes)})",
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (chk.present) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        HorizontalDivider()
        Text("Storage & Caches (${formatBytes(storage.totalBytes)})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(
            "Models: ${formatBytes(storage.modelsBytes)} • Resolved SDZ: ${formatBytes(storage.resolvedBundlesBytes)} • " +
                "Compile Cache: ${formatBytes(storage.compileCacheBytes)} • KV Prefix: ${formatBytes(storage.kvPrefixCacheBytes)} • " +
                "Elthoria Data: ${formatBytes(storage.elthoriaDataBytes)}",
            style = MaterialTheme.typography.labelSmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onClearKvCache) { Text("Clear KV Cache") }
            OutlinedButton(onClick = onClearCompileCache) { Text("Clear Compile Cache") }
        }

        HorizontalDivider()
        Text("Execution Diagnostics Trace (${logs.size})", fontWeight = FontWeight.Bold)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                .padding(10.dp),
        ) {
            Text(
                text = logs.take(25).joinToString("\n").ifEmpty { "No trace events recorded yet." },
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
