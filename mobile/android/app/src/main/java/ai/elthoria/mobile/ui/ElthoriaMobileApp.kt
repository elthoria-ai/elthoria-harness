package ai.elthoria.mobile.ui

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ai.elthoria.mobile.BuildConfig
import ai.elthoria.mobile.harness.ElthoriaHarnessRuntime
import ai.elthoria.mobile.harness.ElthoriaLocalGmEngine
import ai.elthoria.mobile.harness.GmToolCallRecord
import ai.elthoria.mobile.model.LocalModelSession
import ai.elthoria.mobile.model.SdxLivePhaseSnapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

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
    modelSession: LocalModelSession,
    harnessRuntime: ElthoriaHarnessRuntime,
) {
    MaterialTheme(colorScheme = ElthoriaDarkColors) {
        val scope = rememberCoroutineScope()
        val gmEngine = remember(modelSession, harnessRuntime) {
            ElthoriaLocalGmEngine(model = modelSession, harness = harnessRuntime)
        }

        var selectedTab by remember { mutableIntStateOf(0) }
        var livePhase by remember { mutableStateOf<SdxLivePhaseSnapshot?>(null) }
        var isGenerating by remember { mutableStateOf(false) }
        var loadedModelLabel by remember { mutableStateOf(modelSession.loadedModelLabel) }
        var statusBanner by remember { mutableStateOf("Ready • ${BuildConfig.ACCELERATOR_PROVIDER}") }

        val chatMessages = remember { mutableStateListOf<ChatBubble>() }
        var streamingDraft by remember { mutableStateOf("") }
        var chatInput by remember { mutableStateOf("") }

        // World & Graph tab state
        var worldId by remember { mutableStateOf("mobile-world-1") }
        var graphQuery by remember { mutableStateOf("factions") }
        var worldOutput by remember { mutableStateOf("Tap 'Create World' to initialize Elthoria's embedded AOT world & Kompile graph.") }

        // 5-ft Board tab state
        var boardId by remember { mutableStateOf("tabletop-1") }
        var boardOutput by remember { mutableStateOf("Calibrate a 5-ft square battlemap and track miniature movement offline.") }

        // Local Model tab state
        var modelPathInput by remember { mutableStateOf("") }
        var discoveredModels by remember { mutableStateOf(modelSession.discoverLocalModels()) }

        // Poll ND4J_SDX_LIVE_PHASE_FILE while generating or loading
        LaunchedEffect(isGenerating, loadedModelLabel) {
            while (true) {
                livePhase = modelSession.currentLivePhase()
                delay(if (isGenerating) 200L else 1200L)
            }
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Elthoria Mobile", fontWeight = FontWeight.SemiBold)
                            Text(
                                text = loadedModelLabel ?: "No local model loaded • ${BuildConfig.SDX_TARGET_PROFILE}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    actions = {
                        val badge = livePhase?.badge ?: if (modelSession.isModelLoaded) "READY" else "OFFLINE"
                        AssistChip(
                            onClick = { selectedTab = 3 },
                            label = { Text(badge, style = MaterialTheme.typography.labelSmall) },
                        )
                    },
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "GM Chat") },
                        label = { Text("GM Chat") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Public, contentDescription = "World") },
                        label = { Text("World & Graph") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.GridOn, contentDescription = "5-ft Board") },
                        label = { Text("5-ft Board") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = {
                            discoveredModels = modelSession.discoverLocalModels()
                            selectedTab = 3
                        },
                        icon = { Icon(Icons.Default.Memory, contentDescription = "Local Model") },
                        label = { Text("Local Model") },
                    )
                }
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = statusBanner,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(bottom = 8.dp),
                )

                when (selectedTab) {
                    0 -> GmChatTab(
                        messages = chatMessages,
                        streamingDraft = streamingDraft,
                        input = chatInput,
                        onInputChange = { chatInput = it },
                        isGenerating = isGenerating,
                        modelLoaded = modelSession.isModelLoaded,
                        onSend = {
                            val prompt = chatInput.trim()
                            if (prompt.isEmpty() || isGenerating) return@GmChatTab
                            chatInput = ""
                            chatMessages.add(ChatBubble(role = "Player", text = prompt))
                            isGenerating = true
                            streamingDraft = ""
                            statusBanner = "Running local GM turn…"
                            scope.launch {
                                runCatching {
                                    gmEngine.runTurn(
                                        userMessage = prompt,
                                        onStreamChunk = { chunk -> streamingDraft += chunk },
                                        onToolExecuted = { tool ->
                                            statusBanner = "Tool executed: ${tool.name}"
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
                                }.onFailure { err ->
                                    chatMessages.add(ChatBubble(role = "System", text = "Error: ${err.message}"))
                                    statusBanner = "Turn error: ${err.message}"
                                }
                                streamingDraft = ""
                                isGenerating = false
                            }
                        },
                        onCancel = {
                            modelSession.requestCancel()
                            statusBanner = "Cancelling generation…"
                        },
                    )

                    1 -> WorldGraphTab(
                        worldId = worldId,
                        onWorldIdChange = { worldId = it },
                        graphQuery = graphQuery,
                        onGraphQueryChange = { graphQuery = it },
                        output = worldOutput,
                        harnessAvailable = harnessRuntime.isAvailable,
                        onCreateWorld = {
                            scope.launch {
                                val params = JSONObject().put("worldId", worldId).put("name", "Eldermere").put("seed", 42).toString()
                                worldOutput = harnessRuntime.call("world.create", params)
                                statusBanner = "world.create invoked"
                            }
                        },
                        onAdvanceWorld = {
                            scope.launch {
                                val params = JSONObject().put("worldId", worldId).put("days", 3).toString()
                                worldOutput = harnessRuntime.call("world.advance", params)
                                statusBanner = "world.advance (+3 days)"
                            }
                        },
                        onWorldHealth = {
                            scope.launch {
                                val params = JSONObject().put("worldId", worldId).toString()
                                worldOutput = harnessRuntime.call("world.health", params)
                                statusBanner = "world.health inspected"
                            }
                        },
                        onGraphQuery = {
                            scope.launch {
                                val params = JSONObject().put("worldId", worldId).put("query", graphQuery).toString()
                                worldOutput = harnessRuntime.call("graph.query", params)
                                statusBanner = "graph.query executed"
                            }
                        },
                    )

                    2 -> BoardVisionTab(
                        boardId = boardId,
                        onBoardIdChange = { boardId = it },
                        output = boardOutput,
                        onCalibrate = {
                            scope.launch {
                                val params = JSONObject()
                                    .put("boardId", boardId)
                                    .put("cols", 12)
                                    .put("rows", 12)
                                    .put("feetPerSquare", 5.0)
                                    .toString()
                                boardOutput = harnessRuntime.call("board.calibrate", params)
                                statusBanner = "Calibrated 12×12 5-ft square grid"
                            }
                        },
                        onRegisterSampleMini = {
                            scope.launch {
                                val params = JSONObject()
                                    .put("boardId", boardId)
                                    .put("miniId", "hero-lyra")
                                    .put("name", "Lyra Dawnblade")
                                    .put("appearance", "Silver cloak paladin miniature on dark base")
                                    .toString()
                                boardOutput = harnessRuntime.call("board.register_mini", params)
                                statusBanner = "Registered mini hero-lyra"
                            }
                        },
                        onObserveSampleMove = {
                            scope.launch {
                                val obs = JSONArray().put(
                                    JSONObject()
                                        .put("miniId", "hero-lyra")
                                        .put("col", 4)
                                        .put("row", 6)
                                        .put("confidence", 0.94),
                                )
                                val params = JSONObject()
                                    .put("boardId", boardId)
                                    .put("observations", obs)
                                    .toString()
                                boardOutput = harnessRuntime.call("board.observe", params)
                                statusBanner = "Observed 5-ft grid placement"
                            }
                        },
                        onReadState = {
                            scope.launch {
                                val params = JSONObject().put("boardId", boardId).toString()
                                boardOutput = harnessRuntime.call("board.state", params)
                                statusBanner = "Loaded board.state"
                            }
                        },
                    )

                    3 -> LocalModelTab(
                        nativeSdxAvailable = modelSession.isNativeRuntimeAvailable,
                        nativeHarnessAvailable = harnessRuntime.isAvailable,
                        loadedModelLabel = loadedModelLabel,
                        modelPathInput = modelPathInput,
                        onModelPathChange = { modelPathInput = it },
                        discoveredPaths = discoveredModels.map { it.absolutePath },
                        onLoadModel = { path ->
                            scope.launch {
                                statusBanner = "Loading $path…"
                                runCatching { modelSession.loadModel(path) }
                                    .onSuccess { summary ->
                                        loadedModelLabel = modelSession.loadedModelLabel
                                        statusBanner = "Loaded ${summary.targetProfile} (KV cache: ${summary.kvPrefixCacheDir})"
                                    }
                                    .onFailure { err ->
                                        statusBanner = "Load failed: ${err.message}"
                                    }
                            }
                        },
                        onUnloadModel = {
                            scope.launch {
                                modelSession.unloadModel()
                                loadedModelLabel = null
                                statusBanner = "Unloaded local model"
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun GmChatTab(
    messages: List<ChatBubble>,
    streamingDraft: String,
    input: String,
    onInputChange: (String) -> Unit,
    isGenerating: Boolean,
    modelLoaded: Boolean,
    onSend: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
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
                            text = if (modelLoaded) {
                                "Local model loaded. Ask the Elthoria GM to start a scene, advance world factions, consult the oracle, or reconcile a 5-ft tabletop move."
                            } else {
                                "Open the Local Model tab to load an on-device .sdz or .gguf model. You can still test the embedded Elthoria AOT harness directly in World & Graph and 5-ft Board tabs."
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

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Speak to the local Elthoria GM…") },
                singleLine = true,
            )
            if (isGenerating) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.Default.Stop, contentDescription = "Cancel", tint = MaterialTheme.colorScheme.error)
                }
            } else {
                IconButton(onClick = onSend, enabled = modelLoaded && input.isNotBlank()) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                }
            }
        }
    }
}

@Composable
private fun WorldGraphTab(
    worldId: String,
    onWorldIdChange: (String) -> Unit,
    graphQuery: String,
    onGraphQueryChange: (String) -> Unit,
    output: String,
    harnessAvailable: Boolean,
    onCreateWorld: () -> Unit,
    onAdvanceWorld: () -> Unit,
    onWorldHealth: () -> Unit,
    onGraphQuery: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Embedded AOT Harness: ${if (harnessAvailable) "LOADED" else "NOT STAGED"}",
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
            Button(onClick = onCreateWorld) { Text("Create World") }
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
private fun LocalModelTab(
    nativeSdxAvailable: Boolean,
    nativeHarnessAvailable: Boolean,
    loadedModelLabel: String?,
    modelPathInput: String,
    onModelPathChange: (String) -> Unit,
    discoveredPaths: List<String>,
    onLoadModel: (String) -> Unit,
    onUnloadModel: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Kompile SDX Local Model Runtime", fontWeight = FontWeight.Bold)
                Text("Accelerator: ${BuildConfig.ACCELERATOR_PROVIDER} (${BuildConfig.SDX_TARGET_PROFILE})")
                Text("SDX Native Runtime (libsdx_llm.so): ${if (nativeSdxAvailable) "AVAILABLE" else "STAGE AAR / .so"}")
                Text("Elthoria AOT Harness (emh_*): ${if (nativeHarnessAvailable) "AVAILABLE" else "STAGE .so"}")
                Text("Loaded Model: ${loadedModelLabel ?: "None"}")
            }
        }
        OutlinedTextField(
            value = modelPathInput,
            onValueChange = onModelPathChange,
            label = { Text("Path to .sdz bundle or .gguf model") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onLoadModel(modelPathInput.trim()) },
                enabled = nativeSdxAvailable && modelPathInput.isNotBlank(),
            ) {
                Text("Load Model")
            }
            OutlinedButton(onClick = onUnloadModel, enabled = loadedModelLabel != null) {
                Text("Unload")
            }
        }
        Text("Discovered Models (${discoveredPaths.size}):", fontWeight = FontWeight.SemiBold)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(discoveredPaths) { path ->
                OutlinedButton(
                    onClick = { onLoadModel(path) },
                    enabled = nativeSdxAvailable,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(path.substringAfterLast('/'))
                }
            }
        }
    }
}
