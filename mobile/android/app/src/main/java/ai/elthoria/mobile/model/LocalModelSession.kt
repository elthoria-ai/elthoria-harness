package ai.elthoria.mobile.model

import android.content.Context
import android.system.Os
import ai.elthoria.mobile.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.Closeable
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Abstraction for on-device chat/tool-calling models so [ai.elthoria.mobile.harness.ElthoriaLocalGmEngine]
 * can be unit-tested on the host JVM without native libraries.
 */
interface LocalChatModel {
    val isModelLoaded: Boolean
    val loadedModelLabel: String?

    suspend fun renderChatPrompt(messagesJson: String, addGenerationPrompt: Boolean = true): String

    suspend fun tokenCount(text: String): Int

    suspend fun generateStreaming(
        prompt: String,
        maxTokens: Int = 512,
        temperature: Double = 0.7,
        onChunk: (String) -> Unit = {},
        shouldCancel: () -> Boolean = { false },
    ): LocalGenerationResult

    suspend fun parseChatResult(requestJson: String, rawText: String): String
}

data class LocalGenerationResult(
    val text: String,
    val cancelled: Boolean = false,
    val tokensPerSecond: Double? = null,
    val rawMetricsJson: String? = null,
)

data class ModelLoadSummary(
    val bundlePath: String,
    val targetProfile: String,
    val acceleratorProvider: String,
    val kvPrefixCacheDir: String,
    val deviceCompilationCacheDir: String,
    val resolvedJson: String,
)

/**
 * Port of Kompile's {@code kompile-chat-local} Android local model execution stack to Elthoria.
 *
 * <p>Manages:
 * <ul>
 *   <li>Single-isolate thread affinity via [SdxOwnerThreadLifecycle]</li>
 *   <li>Process environment configuration ({@code SDX_NATIVE_LIB_DIR}, app-private {@code TMPDIR},
 *       {@code ND4J_SDX_LIVE_PHASE_FILE}) before GraalVM isolate initialization</li>
 *   <li>Canonical {@code .sdz} bundle resolution + on-device {@code .gguf} preparation</li>
 *   <li>Persistent device compilation cache + 512 MB disk KV prefix cache</li>
 *   <li>Tokenizer-owned structured chat prompt rendering, streaming decode with cancel, and
 *       structured tool-call parsing</li>
 *   <li>On-device VLM extraction (5-ft tabletop board photos) and Whisper audio transcription</li>
 * </ul>
 */
class LocalModelSession(
    context: Context,
    private val targetProfile: String = BuildConfig.SDX_TARGET_PROFILE,
    private val acceleratorProvider: String = BuildConfig.ACCELERATOR_PROVIDER,
    private val deviceOnly: Boolean = BuildConfig.DEVICE_ONLY,
) : LocalChatModel, Closeable {

    private val appContext = context.applicationContext
    private val owner = SdxOwnerThreadLifecycle("elthoria-sdx-owner")
    private val cancelRequested = AtomicBoolean(false)

    val cacheRoot: File = File(appContext.filesDir, "sdx-cache").apply { mkdirs() }
    val compilationCacheDir: File = File(cacheRoot, "device-compile").apply { mkdirs() }
    val kvPrefixCacheDir: File = File(cacheRoot, "kv-prefix-cache").apply { mkdirs() }
    val bundleResolveDir: File = File(cacheRoot, "resolved-bundles").apply { mkdirs() }
    val tempDir: File = File(appContext.cacheDir, "sdx-tmp").apply { mkdirs() }
    val livePhaseFile: File = File(appContext.cacheDir, "sdx-live-phase.txt")

    @Volatile
    private var runtimeHandle: Long = 0L

    @Volatile
    private var modelHandle: Long = 0L

    @Volatile
    override var loadedModelLabel: String? = null
        private set

    override val isModelLoaded: Boolean
        get() = runtimeHandle != 0L && modelHandle != 0L

    val isNativeRuntimeAvailable: Boolean
        get() = SdxAndroidLlmAbi.isAvailable()

    fun currentLivePhase(): SdxLivePhaseSnapshot? = SdxLivePhaseMonitor.readFile(livePhaseFile)

    fun requestCancel() {
        cancelRequested.set(true)
    }

    fun clearCancel() {
        cancelRequested.set(false)
    }

    private fun configureNativeEnvironment() {
        val nativeDir = appContext.applicationInfo.nativeLibraryDir
        runCatching { Os.setenv("SDX_NATIVE_LIB_DIR", nativeDir, true) }
        runCatching { Os.setenv("TMPDIR", tempDir.absolutePath, true) }
        runCatching { Os.setenv("ND4J_SDX_LIVE_PHASE_FILE", livePhaseFile.absolutePath, true) }
        if (deviceOnly) {
            runCatching { Os.setenv("SDX_DEVICE_ONLY", "true", true) }
        }
    }

    private fun ensureRuntimeOnOwner(): Long {
        if (runtimeHandle == 0L) {
            configureNativeEnvironment()
            runtimeHandle = SdxAndroidLlmAbi.createRuntime()
        }
        return runtimeHandle
    }

    /**
     * Prepare a local {@code .gguf} file into a target-profile {@code .sdz} bundle on device.
     */
    suspend fun prepareGguf(
        sourceGgufPath: String,
        tokenizerPath: String? = null,
        maxSeqLen: Int = 4096,
    ): String = withContext(Dispatchers.IO) {
        owner.submit {
            val rt = ensureRuntimeOnOwner()
            val options = JSONObject()
                .put("targetProfile", targetProfile)
                .put("acceleratorProvider", acceleratorProvider)
                .put("maxSequenceLength", maxSeqLen)
                .put("deviceCompilationCacheDirectory", compilationCacheDir.absolutePath)
                .put("deviceOnly", deviceOnly)
                .toString()
            SdxAndroidLlmAbi.prepareGguf(
                runtime = rt,
                sourceGguf = sourceGgufPath,
                tokenizerPath = tokenizerPath,
                targetProfile = targetProfile,
                cacheDirectory = bundleResolveDir.absolutePath,
                optionsJson = options,
            )
        }
    }

    /**
     * Resolve and load a compiled {@code .sdz} model bundle (or prepare a {@code .gguf} first if passed).
     */
    suspend fun loadModel(
        modelFilePath: String,
        tokenizerPath: String? = null,
        maxSeqLen: Int = 4096,
    ): ModelLoadSummary = withContext(Dispatchers.IO) {
        owner.submit {
            val rt = ensureRuntimeOnOwner()
            if (modelHandle != 0L) {
                SdxAndroidLlmAbi.unloadModel(rt, modelHandle)
                modelHandle = 0L
                loadedModelLabel = null
            }

            val sourceFile = File(modelFilePath)
            require(sourceFile.exists()) { "Model file does not exist: $modelFilePath" }

            val resolvedJson: String
            val bundlePath: String
            if (sourceFile.name.endsWith(".gguf", ignoreCase = true)) {
                val prepOptions = JSONObject()
                    .put("targetProfile", targetProfile)
                    .put("acceleratorProvider", acceleratorProvider)
                    .put("maxSequenceLength", maxSeqLen)
                    .put("deviceCompilationCacheDirectory", compilationCacheDir.absolutePath)
                    .put("deviceOnly", deviceOnly)
                    .toString()
                resolvedJson = SdxAndroidLlmAbi.prepareGguf(
                    runtime = rt,
                    sourceGguf = sourceFile.absolutePath,
                    tokenizerPath = tokenizerPath,
                    targetProfile = targetProfile,
                    cacheDirectory = bundleResolveDir.absolutePath,
                    optionsJson = prepOptions,
                )
                bundlePath = extractBundlePath(resolvedJson) ?: sourceFile.absolutePath
            } else {
                resolvedJson = SdxAndroidLlmAbi.resolveModelBundle(
                    runtime = rt,
                    sourceSdz = sourceFile.absolutePath,
                    targetProfile = targetProfile,
                    cacheDirectory = bundleResolveDir.absolutePath,
                )
                bundlePath = extractBundlePath(resolvedJson) ?: sourceFile.absolutePath
            }

            val fingerprint = computeFingerprint(sourceFile, targetProfile)
            val loadOptions = JSONObject()
                .put("targetProfile", targetProfile)
                .put("acceleratorProvider", acceleratorProvider)
                .put("deviceOnly", deviceOnly)
                .put("maxSequenceLength", maxSeqLen)
                .put("deviceCompilationCacheDirectory", compilationCacheDir.absolutePath)
                .put("prefixCacheDiskEnabled", true)
                .put("prefixCacheDiskDir", kvPrefixCacheDir.absolutePath)
                .put("prefixCacheDiskMaxBytes", KV_PREFIX_CACHE_MAX_BYTES)
                .put("prefixCacheDiskMinTokens", KV_PREFIX_CACHE_MIN_TOKENS)
                .put("prefixCacheModelFingerprint", fingerprint)
                .toString()

            modelHandle = SdxAndroidLlmAbi.loadCompiledModel(
                runtime = rt,
                bundlePath = bundlePath,
                tokenizerPath = tokenizerPath,
                targetProfile = targetProfile,
                optionsJson = loadOptions,
            )
            loadedModelLabel = "${sourceFile.name} [$acceleratorProvider]"

            ModelLoadSummary(
                bundlePath = bundlePath,
                targetProfile = targetProfile,
                acceleratorProvider = acceleratorProvider,
                kvPrefixCacheDir = kvPrefixCacheDir.absolutePath,
                deviceCompilationCacheDir = compilationCacheDir.absolutePath,
                resolvedJson = resolvedJson,
            )
        }
    }

    suspend fun unloadModel() = withContext(Dispatchers.IO) {
        owner.submit {
            if (runtimeHandle != 0L && modelHandle != 0L) {
                SdxAndroidLlmAbi.unloadModel(runtimeHandle, modelHandle)
                modelHandle = 0L
                loadedModelLabel = null
            }
        }
    }

    override suspend fun renderChatPrompt(
        messagesJson: String,
        addGenerationPrompt: Boolean,
    ): String = withContext(Dispatchers.IO) {
        owner.submit {
            val rt = requireRuntime()
            val model = requireModel()
            SdxAndroidLlmAbi.renderChatPrompt(rt, model, messagesJson, addGenerationPrompt)
        }
    }

    override suspend fun tokenCount(text: String): Int = withContext(Dispatchers.IO) {
        owner.submit {
            val rt = requireRuntime()
            val model = requireModel()
            SdxAndroidLlmAbi.tokenCount(rt, model, text, addSpecialTokens = false)
        }
    }

    override suspend fun generateStreaming(
        prompt: String,
        maxTokens: Int,
        temperature: Double,
        onChunk: (String) -> Unit,
        shouldCancel: () -> Boolean,
    ): LocalGenerationResult = withContext(Dispatchers.IO) {
        clearCancel()
        owner.submit {
            val rt = requireRuntime()
            val model = requireModel()
            val options = JSONObject()
                .put("maxNewTokens", maxTokens)
                .put("temperature", temperature)
                .put("topP", 0.9)
                .put("repeatPenalty", 1.05)
                .toString()
            val out = SdxAndroidLlmAbi.generateStreaming(
                runtime = rt,
                model = model,
                prompt = prompt,
                optionsJson = options,
                onChunk = onChunk,
                shouldCancel = { cancelRequested.get() || shouldCancel() },
            )
            val tokPerSec = parseTokensPerSecond(out.metricsJson)
            LocalGenerationResult(
                text = out.text,
                cancelled = out.cancelled,
                tokensPerSecond = tokPerSec,
                rawMetricsJson = out.metricsJson,
            )
        }
    }

    override suspend fun parseChatResult(requestJson: String, rawText: String): String =
        withContext(Dispatchers.IO) {
            owner.submit {
                val rt = requireRuntime()
                val model = requireModel()
                SdxAndroidLlmAbi.parseChatResult(rt, model, requestJson, rawText)
            }
        }

    /**
     * Run on-device VLM extraction (e.g. reading a 5-ft tabletop board camera frame).
     */
    suspend fun vlmExtract(
        vlmModelPath: String,
        tokenizerPath: String?,
        imagePath: String,
        prompt: String,
        maxTokens: Int = 512,
    ): String = withContext(Dispatchers.IO) {
        owner.submit {
            val rt = ensureRuntimeOnOwner()
            val options = JSONObject()
                .put("prompt", prompt)
                .put("maxNewTokens", maxTokens)
                .put("targetProfile", targetProfile)
                .toString()
            SdxAndroidLlmAbi.vlmExtract(rt, vlmModelPath, tokenizerPath, imagePath, options)
        }
    }

    /**
     * Run on-device Whisper audio transcription for hands-free tabletop GM voice commands.
     */
    suspend fun audioTranscribe(
        whisperModelPath: String,
        audioPath: String,
        language: String = "en",
    ): String = withContext(Dispatchers.IO) {
        owner.submit {
            val rt = ensureRuntimeOnOwner()
            val options = JSONObject()
                .put("language", language)
                .put("targetProfile", targetProfile)
                .toString()
            SdxAndroidLlmAbi.audioTranscribe(rt, whisperModelPath, audioPath, options)
        }
    }

    /**
     * Discover locally available {@code .sdz} and {@code .gguf} models inside the app models folder.
     */
    fun discoverLocalModels(): List<File> {
        val modelsDir = File(appContext.filesDir, "models").apply { mkdirs() }
        val externalModels = appContext.getExternalFilesDir("models")
        val roots = listOfNotNull(modelsDir, externalModels)
        return roots.flatMap { dir ->
            dir.listFiles().orEmpty()
                .filter { it.isFile && (it.name.endsWith(".sdz", true) || it.name.endsWith(".gguf", true)) }
        }.sortedBy { it.name.lowercase() }
    }

    override fun close() {
        owner.closeWith {
            if (runtimeHandle != 0L) {
                if (modelHandle != 0L) {
                    SdxAndroidLlmAbi.unloadModel(runtimeHandle, modelHandle)
                    modelHandle = 0L
                }
                SdxAndroidLlmAbi.destroyRuntime(runtimeHandle)
                runtimeHandle = 0L
            }
            loadedModelLabel = null
        }
    }

    private fun requireRuntime(): Long {
        val rt = runtimeHandle
        check(rt != 0L) { "SDX runtime is not initialized" }
        return rt
    }

    private fun requireModel(): Long {
        val m = modelHandle
        check(m != 0L) { "No local model is loaded yet" }
        return m
    }

    companion object {
        const val KV_PREFIX_CACHE_MAX_BYTES: Long = 512L * 1024L * 1024L
        const val KV_PREFIX_CACHE_MIN_TOKENS: Int = 64

        internal fun extractBundlePath(json: String): String? = runCatching {
            val obj = JSONObject(json)
            listOf("bundlePath", "resolvedBundlePath", "compiledBundlePath", "outputPath", "path")
                .firstNotNullOfOrNull { key -> obj.optString(key).takeIf { it.isNotBlank() } }
        }.getOrNull()

        internal fun parseTokensPerSecond(metricsJson: String?): Double? {
            if (metricsJson.isNullOrBlank()) return null
            return runCatching {
                val obj = JSONObject(metricsJson)
                when {
                    obj.has("decodeTokensPerSecond") -> obj.getDouble("decodeTokensPerSecond")
                    obj.has("tokensPerSecond") -> obj.getDouble("tokensPerSecond")
                    else -> null
                }
            }.getOrNull()
        }

        internal fun computeFingerprint(file: File, targetProfile: String): String {
            val raw = "${file.name}:${file.length()}:${file.lastModified()}:$targetProfile"
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
            return digest.take(12).joinToString("") { "%02x".format(it) }
        }
    }
}
