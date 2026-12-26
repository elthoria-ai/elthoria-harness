package ai.elthoria.mobile.model

import ai.elthoria.mobile.BuildConfig
import ai.elthoria.mobile.prefs.AppPreferences
import ai.elthoria.mobile.prefs.InferenceRouteMode

/**
 * Unified inference router mirroring Kompile's `InferenceRouter`:
 * - On the small `remote` APK (`BuildConfig.REMOTE_ONLY == true`), always routes to [RemoteChatClient].
 * - On hardware-optimized local APKs (`vulkan`, `tensorG3`, `hexagon`, `tensorG5`), defaults to
 *   on-device [LocalModelSession] and allows switching to [RemoteChatClient] when desired.
 */
class ElthoriaInferenceRouter(
    private val prefs: AppPreferences,
    val localSession: LocalModelSession,
    val remoteClient: RemoteChatClient,
) : LocalChatModel {

    val activeRoute: InferenceRouteMode
        get() = if (BuildConfig.REMOTE_ONLY) InferenceRouteMode.REMOTE_SERVER else prefs.routeMode

    private fun delegate(): LocalChatModel = when (activeRoute) {
        InferenceRouteMode.LOCAL_SDX -> localSession
        InferenceRouteMode.REMOTE_SERVER -> remoteClient
    }

    override val isModelLoaded: Boolean
        get() = delegate().isModelLoaded

    override val loadedModelLabel: String?
        get() = delegate().loadedModelLabel

    fun requestCancel() {
        if (activeRoute == InferenceRouteMode.LOCAL_SDX) {
            localSession.requestCancel()
        }
    }

    override suspend fun renderChatPrompt(messagesJson: String, addGenerationPrompt: Boolean): String =
        delegate().renderChatPrompt(messagesJson, addGenerationPrompt)

    override suspend fun tokenCount(text: String): Int = delegate().tokenCount(text)

    override suspend fun generateStreaming(
        prompt: String,
        maxTokens: Int,
        temperature: Double,
        onChunk: (String) -> Unit,
        shouldCancel: () -> Boolean,
    ): LocalGenerationResult = delegate().generateStreaming(
        prompt = prompt,
        maxTokens = maxTokens,
        temperature = temperature,
        onChunk = onChunk,
        shouldCancel = shouldCancel,
    )

    override suspend fun parseChatResult(requestJson: String, rawText: String): String =
        delegate().parseChatResult(requestJson, rawText)
}
