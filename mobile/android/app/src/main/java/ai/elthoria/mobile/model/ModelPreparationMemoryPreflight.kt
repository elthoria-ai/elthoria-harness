package ai.elthoria.mobile.model

import android.app.ActivityManager
import android.content.Context
import ai.elthoria.mobile.prefs.ModelDiagnosticMode
import java.io.File

data class ModelPreparationOptions(
    val contextLength: Int = 4096,
    val maxPrefillLength: Int = 2048,
    val diagnosticMode: ModelDiagnosticMode = ModelDiagnosticMode.LIVE_PHASE,
    val kvPrefixCacheEnabled: Boolean = true,
)

data class MemoryPreflightReport(
    val totalRamBytes: Long,
    val availableRamBytes: Long,
    val lowMemory: Boolean,
    val modelBytes: Long,
    val status: Status,
    val message: String,
) {
    enum class Status { OK, WARNING, BLOCKED }
}

/**
 * Memory preflight ported from Kompile's `ModelPreparationMemoryPreflight.kt`: inspects
 * device RAM before importing a `.gguf` or loading a compiled `.sdz` bundle so the user
 * gets a clear warning instead of an unexplained Android LMK kill.
 */
object ModelPreparationMemoryPreflight {

    fun inspect(context: Context, modelFile: File): MemoryPreflightReport {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        val total = info.totalMem
        val avail = info.availMem
        val size = if (modelFile.isFile) modelFile.length() else 0L
        return evaluate(totalRamBytes = total, availableRamBytes = avail, lowMemory = info.lowMemory, modelBytes = size)
    }

    internal fun evaluate(
        totalRamBytes: Long,
        availableRamBytes: Long,
        lowMemory: Boolean,
        modelBytes: Long,
    ): MemoryPreflightReport {
        if (totalRamBytes <= 0L) {
            return MemoryPreflightReport(
                totalRamBytes = totalRamBytes,
                availableRamBytes = availableRamBytes,
                lowMemory = lowMemory,
                modelBytes = modelBytes,
                status = MemoryPreflightReport.Status.OK,
                message = "RAM telemetry unavailable; proceeding.",
            )
        }
        val estimatedPeak = (modelBytes * 1.45).toLong() + 384L * 1024L * 1024L
        return when {
            lowMemory || (modelBytes > 0L && estimatedPeak > totalRamBytes) -> MemoryPreflightReport(
                totalRamBytes = totalRamBytes,
                availableRamBytes = availableRamBytes,
                lowMemory = lowMemory,
                modelBytes = modelBytes,
                status = MemoryPreflightReport.Status.BLOCKED,
                message = "Model (${formatMb(modelBytes)}) exceeds safe RAM envelope on this device " +
                    "(avail ${formatMb(availableRamBytes)} / total ${formatMb(totalRamBytes)}).",
            )
            modelBytes > 0L && estimatedPeak > availableRamBytes -> MemoryPreflightReport(
                totalRamBytes = totalRamBytes,
                availableRamBytes = availableRamBytes,
                lowMemory = lowMemory,
                modelBytes = modelBytes,
                status = MemoryPreflightReport.Status.WARNING,
                message = "Tight RAM headroom (avail ${formatMb(availableRamBytes)}, model ${formatMb(modelBytes)}). " +
                    "Close background apps for best speed.",
            )
            else -> MemoryPreflightReport(
                totalRamBytes = totalRamBytes,
                availableRamBytes = availableRamBytes,
                lowMemory = lowMemory,
                modelBytes = modelBytes,
                status = MemoryPreflightReport.Status.OK,
                message = "RAM preflight OK (avail ${formatMb(availableRamBytes)} / total ${formatMb(totalRamBytes)}).",
            )
        }
    }

    private fun formatMb(bytes: Long): String = "%.0f MB".format(bytes / (1024.0 * 1024.0))
}
