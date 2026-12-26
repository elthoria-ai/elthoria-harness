package ai.elthoria.mobile.diagnostics

import android.content.Context
import ai.elthoria.mobile.BuildConfig
import ai.elthoria.mobile.harness.ElthoriaHarnessNative
import ai.elthoria.mobile.model.SdxAndroidLlmNative
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList

data class NativeLibraryCheck(
    val libraryName: String,
    val present: Boolean,
    val sizeBytes: Long,
)

data class RuntimeHealthSnapshot(
    val flavor: String,
    val targetProfile: String,
    val remoteOnly: Boolean,
    val aarKind: String,
    val buildId: String,
    val nativeLibraryDir: String,
    val sdxLoaded: Boolean,
    val sdxLoadError: String?,
    val harnessLoaded: Boolean,
    val harnessLoadError: String?,
    val requiredChecks: List<NativeLibraryCheck>,
    val allBundledSos: List<String>,
) {
    val allRequiredPresent: Boolean get() = requiredChecks.all { it.present }
}

/**
 * Runtime self-diagnostics ported from Kompile's `NativeRuntimeLoadDiagnostics.kt` &
 * `ExecutionDiagnosticsTraceLog.kt`.
 */
object NativeRuntimeDiagnostics {

    private val events = CopyOnWriteArrayList<String>()
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun log(category: String, message: String) {
        val stamp = synchronized(fmt) { fmt.format(Date()) }
        events.add("[$stamp] [$category] $message")
        while (events.size > 150) {
            events.removeAt(0)
        }
    }

    fun recentLogs(): List<String> = events.toList().asReversed()

    fun clearLogs() {
        events.clear()
    }

    fun expectedLibrariesForFlavor(provider: String = BuildConfig.ACCELERATOR_PROVIDER): List<String> =
        when (provider) {
            "remote" -> emptyList()
            "vulkan-gpu" -> listOf(
                "libsdx_llm.so",
                "libjnisdx_llm.so",
                "libnd4jvulkan.so",
                "libjnisdx.so",
                "libjnitokenizers.so",
                "libnd4jcpu.so",
                "libopenblas.so",
                "libelthoria_harness_android.so",
                "libjnielthoria_harness.so",
            )
            "google-tensor-g3-nnapi" -> listOf(
                "libsdx_llm.so",
                "libjnisdx_llm.so",
                "libnd4jnnapi.so",
                "libarm_compute.so",
                "libjnisdx.so",
                "libjnitokenizers.so",
                "libnd4jcpu.so",
                "libopenblas.so",
                "libelthoria_harness_android.so",
                "libjnielthoria_harness.so",
            )
            "hexagon-htp" -> listOf(
                "libsdx_llm.so",
                "libjnisdx_llm.so",
                "libnd4jhexagon.so",
                "libsdx_hexagon_runtime_skel.so",
                "libjnisdx.so",
                "libjnitokenizers.so",
                "libnd4jcpu.so",
                "libelthoria_harness_android.so",
                "libjnielthoria_harness.so",
            )
            "google-tensor-g5" -> listOf(
                "libsdx_llm.so",
                "libjnisdx_llm.so",
                "liblitert-lm.so",
                "libLiteRtDispatch_GoogleTensor.so",
                "libGemmaModelConstraintProvider.so",
                "libnd4jcpu.so",
                "libelthoria_harness_android.so",
                "libjnielthoria_harness.so",
            )
            else -> listOf("libsdx_llm.so", "libjnisdx_llm.so")
        }

    fun inspect(context: Context): RuntimeHealthSnapshot {
        val dir = File(context.applicationInfo.nativeLibraryDir)
        val presentFiles = dir.listFiles().orEmpty().filter { it.isFile && it.name.endsWith(".so") }
        val byName = presentFiles.associateBy { it.name }
        val checks = expectedLibrariesForFlavor().map { name ->
            val f = byName[name]
            NativeLibraryCheck(libraryName = name, present = f != null, sizeBytes = f?.length() ?: 0L)
        }
        return RuntimeHealthSnapshot(
            flavor = BuildConfig.ACCELERATOR_PROVIDER,
            targetProfile = BuildConfig.SDX_TARGET_PROFILE,
            remoteOnly = BuildConfig.REMOTE_ONLY,
            aarKind = BuildConfig.SDX_AAR_KIND,
            buildId = BuildConfig.APK_BUILD_ID,
            nativeLibraryDir = dir.absolutePath,
            sdxLoaded = !BuildConfig.REMOTE_ONLY && SdxAndroidLlmNative.isLoaded(),
            sdxLoadError = if (BuildConfig.REMOTE_ONLY) null else SdxAndroidLlmNative.loadError()?.message,
            harnessLoaded = !BuildConfig.REMOTE_ONLY && ElthoriaHarnessNative.isLoaded(),
            harnessLoadError = if (BuildConfig.REMOTE_ONLY) null else ElthoriaHarnessNative.loadError()?.message,
            requiredChecks = checks,
            allBundledSos = presentFiles.map { it.name }.sorted(),
        )
    }
}
