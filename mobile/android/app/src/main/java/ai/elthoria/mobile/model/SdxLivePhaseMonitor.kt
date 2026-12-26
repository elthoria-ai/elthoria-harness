package ai.elthoria.mobile.model

import java.io.File

/**
 * Reads Kompile's {@code ND4J_SDX_LIVE_PHASE_FILE} telemetry file emitted by {@code libsdx_llm.so}
 * so the mobile UI can display live model lifecycle stages (MODEL LOAD, DSP COMPILE, PLAN WARMUP,
 * PREFILL, DECODING, TOOL) without stalling the inference thread.
 */
data class SdxLivePhaseSnapshot(
    val badge: String,
    val detail: String,
    val rawPhase: String,
    val elapsedMs: Long,
)

object SdxLivePhaseMonitor {

    fun parseLine(raw: String?): SdxLivePhaseSnapshot? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null
        val parts = text.split('|', limit = 4)
        val rawPhase = parts.getOrNull(0)?.trim().orEmpty()
        if (rawPhase.isEmpty()) return null
        val detail = parts.getOrNull(1)?.trim().orEmpty()
        val elapsedMs = parts.getOrNull(2)?.trim()?.toLongOrNull() ?: 0L
        return SdxLivePhaseSnapshot(
            badge = badgeFor(rawPhase),
            detail = detail.ifEmpty { rawPhase },
            rawPhase = rawPhase,
            elapsedMs = elapsedMs,
        )
    }

    fun readFile(phaseFile: File): SdxLivePhaseSnapshot? {
        if (!phaseFile.isFile) return null
        return runCatching {
            val content = phaseFile.readText()
            val lastLine = content.lineSequence().map { it.trim() }.lastOrNull { it.isNotEmpty() }
            parseLine(lastLine)
        }.getOrNull()
    }

    fun badgeFor(rawPhase: String): String {
        val upper = rawPhase.uppercase()
        return when {
            upper.contains("LOAD") || upper.contains("BUNDLE") || upper.contains("WEIGHT") -> "MODEL LOAD"
            upper.contains("COMPILE") || upper.contains("DSP") || upper.contains("HTP") || upper.contains("NNAPI") -> "DSP COMPILE"
            upper.contains("WARMUP") || upper.contains("PLAN") -> "PLAN WARMUP"
            upper.contains("PREFILL") || upper.contains("PROMPT") -> "PREFILL"
            upper.contains("DECOD") || upper.contains("GENERAT") || upper.contains("TOKEN") -> "DECODING"
            upper.contains("TOOL") -> "TOOL"
            upper.contains("VLM") || upper.contains("VISION") -> "VISION"
            upper.contains("AUDIO") || upper.contains("WHISPER") -> "AUDIO"
            upper.contains("READY") || upper.contains("IDLE") -> "READY"
            else -> "STARTING"
        }
    }
}
