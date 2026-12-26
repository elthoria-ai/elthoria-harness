package ai.elthoria.mobile.model

import java.nio.charset.StandardCharsets

/**
 * High-level Kotlin wrapper over [SdxAndroidLlmNative] handling UTF-8 marshalling,
 * native buffer ownership ([SdxAndroidLlmNative.nativeFree]), and error propagation.
 */
object SdxAndroidLlmAbi {

    fun isAvailable(): Boolean = SdxAndroidLlmNative.isLoaded()

    fun createRuntime(): Long {
        SdxAndroidLlmNative.ensureLoaded()
        val rt = SdxAndroidLlmNative.nativeCreateRuntime()
        check(rt != 0L) { "sdxLlmCreateRuntime returned null runtime handle" }
        val abi = SdxAndroidLlmNative.nativeAbiVersion(rt)
        check(abi == SdxAndroidLlmNative.SDX_LLM_ABI_VERSION) {
            SdxAndroidLlmNative.nativeDestroyRuntime(rt)
            "Unsupported SDX C ABI version $abi (expected ${SdxAndroidLlmNative.SDX_LLM_ABI_VERSION})"
        }
        return rt
    }

    fun destroyRuntime(runtime: Long) {
        if (runtime != 0L && SdxAndroidLlmNative.isLoaded()) {
            SdxAndroidLlmNative.nativeDestroyRuntime(runtime)
        }
    }

    fun prepareGguf(
        runtime: Long,
        sourceGguf: String,
        tokenizerPath: String?,
        targetProfile: String,
        cacheDirectory: String,
        optionsJson: String,
    ): String {
        val out = LongArray(1)
        val status = SdxAndroidLlmNative.nativePrepareGguf(
            runtime,
            SdxAndroidLlmNative.utf8(sourceGguf),
            SdxAndroidLlmNative.utf8(tokenizerPath),
            SdxAndroidLlmNative.utf8(targetProfile),
            SdxAndroidLlmNative.utf8(cacheDirectory),
            SdxAndroidLlmNative.utf8(optionsJson),
            out,
        )
        return consumeStringResult(runtime, status, out[0], "sdxLlmPrepareGguf")
    }

    fun resolveModelBundle(
        runtime: Long,
        sourceSdz: String,
        targetProfile: String,
        cacheDirectory: String,
    ): String {
        val out = LongArray(1)
        val status = SdxAndroidLlmNative.nativeResolveModelBundle(
            runtime,
            SdxAndroidLlmNative.utf8(sourceSdz),
            SdxAndroidLlmNative.utf8(targetProfile),
            SdxAndroidLlmNative.utf8(cacheDirectory),
            out,
        )
        return consumeStringResult(runtime, status, out[0], "sdxLlmResolveModelBundle")
    }

    fun loadCompiledModel(
        runtime: Long,
        bundlePath: String,
        tokenizerPath: String?,
        targetProfile: String,
        optionsJson: String,
    ): Long {
        val model = SdxAndroidLlmNative.nativeLoadCompiledModel(
            runtime,
            SdxAndroidLlmNative.utf8(bundlePath),
            SdxAndroidLlmNative.utf8(tokenizerPath),
            SdxAndroidLlmNative.utf8(targetProfile),
            SdxAndroidLlmNative.utf8(optionsJson),
        )
        check(model != 0L) {
            "sdxLlmLoadCompiledModel failed: ${lastError(runtime)}"
        }
        return model
    }

    fun unloadModel(runtime: Long, model: Long) {
        if (runtime != 0L && model != 0L && SdxAndroidLlmNative.isLoaded()) {
            SdxAndroidLlmNative.nativeUnloadModel(runtime, model)
        }
    }

    fun renderChatPrompt(
        runtime: Long,
        model: Long,
        messagesJson: String,
        addGenerationPrompt: Boolean = true,
    ): String {
        val out = LongArray(1)
        val status = SdxAndroidLlmNative.nativeRenderChatPrompt(
            runtime,
            model,
            SdxAndroidLlmNative.utf8(messagesJson),
            if (addGenerationPrompt) 1 else 0,
            out,
        )
        return consumeStringResult(runtime, status, out[0], "sdxLlmRenderChatPrompt")
    }

    fun tokenCount(
        runtime: Long,
        model: Long,
        text: String,
        addSpecialTokens: Boolean = false,
    ): Int {
        val out = IntArray(1)
        val status = SdxAndroidLlmNative.nativeTokenCount(
            runtime,
            model,
            SdxAndroidLlmNative.utf8(text),
            if (addSpecialTokens) 1 else 0,
            out,
        )
        check(status == SdxAndroidLlmNative.SDX_LLM_STATUS_OK) {
            "sdxLlmTokenize failed ($status): ${lastError(runtime)}"
        }
        return out[0]
    }

    fun generateStreaming(
        runtime: Long,
        model: Long,
        prompt: String,
        optionsJson: String,
        onChunk: (String) -> Unit,
        shouldCancel: () -> Boolean,
    ): GenerationOutput {
        val out = LongArray(1)
        val chunkBridge = SdxAndroidLlmNative.ChunkCallback { bytes ->
            if (bytes != null && bytes.isNotEmpty()) {
                onChunk(String(bytes, StandardCharsets.UTF_8))
            }
        }
        val cancelBridge = SdxAndroidLlmNative.CancelCallback {
            if (shouldCancel()) 1 else 0
        }
        val status = SdxAndroidLlmNative.nativeGenerateStreaming(
            runtime,
            model,
            SdxAndroidLlmNative.utf8(prompt),
            SdxAndroidLlmNative.utf8(optionsJson),
            chunkBridge,
            cancelBridge,
            out,
        )
        val text = readAndFree(runtime, out[0]) ?: ""
        if (status == SdxAndroidLlmNative.SDX_LLM_STATUS_CANCELLED) {
            return GenerationOutput(text = text, cancelled = true, metricsJson = lastResultJsonOrNull(runtime, model))
        }
        check(status == SdxAndroidLlmNative.SDX_LLM_STATUS_OK) {
            "sdxLlmGenerateStreaming failed ($status): ${lastError(runtime)}"
        }
        return GenerationOutput(text = text, cancelled = false, metricsJson = lastResultJsonOrNull(runtime, model))
    }

    fun parseChatResult(
        runtime: Long,
        model: Long,
        requestJson: String,
        rawText: String,
    ): String {
        val out = LongArray(1)
        val status = SdxAndroidLlmNative.nativeParseChatResult(
            runtime,
            model,
            SdxAndroidLlmNative.utf8(requestJson),
            SdxAndroidLlmNative.utf8(rawText),
            out,
        )
        return consumeStringResult(runtime, status, out[0], "sdxLlmParseChatResult")
    }

    fun lastResultJsonOrNull(runtime: Long, model: Long): String? {
        val out = LongArray(1)
        val status = SdxAndroidLlmNative.nativeLastResultJson(runtime, model, out)
        val text = readAndFree(runtime, out[0])
        return if (status == SdxAndroidLlmNative.SDX_LLM_STATUS_OK) text else null
    }

    fun vlmExtract(
        runtime: Long,
        modelPath: String,
        tokenizerPath: String?,
        inputPath: String,
        optionsJson: String,
    ): String {
        val out = LongArray(1)
        val status = SdxAndroidLlmNative.nativeVlmExtract(
            runtime,
            SdxAndroidLlmNative.utf8(modelPath),
            SdxAndroidLlmNative.utf8(tokenizerPath),
            SdxAndroidLlmNative.utf8(inputPath),
            SdxAndroidLlmNative.utf8(optionsJson),
            out,
        )
        return consumeStringResult(runtime, status, out[0], "sdxVlmExtract")
    }

    fun audioTranscribe(
        runtime: Long,
        modelPath: String,
        audioPath: String,
        optionsJson: String,
    ): String {
        val out = LongArray(1)
        val status = SdxAndroidLlmNative.nativeAudioTranscribe(
            runtime,
            SdxAndroidLlmNative.utf8(modelPath),
            SdxAndroidLlmNative.utf8(audioPath),
            SdxAndroidLlmNative.utf8(optionsJson),
            out,
        )
        return consumeStringResult(runtime, status, out[0], "sdxAudioTranscribe")
    }

    fun lastError(runtime: Long): String {
        val buffer = ByteArray(4096)
        val written = SdxAndroidLlmNative.nativeGetLastError(runtime, buffer, buffer.size)
        if (written <= 0) return "unknown SDX native error"
        val len = written.coerceAtMost(buffer.size)
        return String(buffer, 0, len, StandardCharsets.UTF_8).trimEnd('\u0000')
    }

    private fun consumeStringResult(
        runtime: Long,
        status: Int,
        pointer: Long,
        opName: String,
    ): String {
        val text = readAndFree(runtime, pointer)
        check(status == SdxAndroidLlmNative.SDX_LLM_STATUS_OK) {
            "$opName failed ($status): ${lastError(runtime)}"
        }
        return text ?: ""
    }

    private fun readAndFree(runtime: Long, pointer: Long): String? {
        if (pointer == 0L) return null
        return try {
            SdxAndroidLlmNative.fromUtf8(SdxAndroidLlmNative.nativeReadUtf8(pointer))
        } finally {
            SdxAndroidLlmNative.nativeFree(runtime, pointer)
        }
    }

    data class GenerationOutput(
        val text: String,
        val cancelled: Boolean,
        val metricsJson: String?,
    )
}
