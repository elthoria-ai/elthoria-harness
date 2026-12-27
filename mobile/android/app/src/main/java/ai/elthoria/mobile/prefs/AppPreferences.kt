package ai.elthoria.mobile.prefs

import android.content.Context
import ai.elthoria.mobile.BuildConfig

enum class InferenceRouteMode {
    LOCAL_SDX,
    REMOTE_SERVER,
}

enum class ModelDiagnosticMode(val wireValue: String, val label: String) {
    OFF("off", "Off"),
    LIVE_PHASE("live_phase", "Live Phase"),
    DSP_TRACE("dsp_trace", "DSP Trace"),
    ;

    companion object {
        fun fromWire(raw: String?): ModelDiagnosticMode =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: LIVE_PHASE
    }
}

/**
 * Persistent preferences mirroring Kompile's `AppPreferences.kt`, adapted to Elthoria's
 * dual-route architecture (`remote` small APK vs hardware-optimized local SDX flavors).
 */
class AppPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var routeMode: InferenceRouteMode
        get() {
            if (BuildConfig.REMOTE_ONLY) return InferenceRouteMode.REMOTE_SERVER
            val raw = prefs.getString(KEY_ROUTE_MODE, InferenceRouteMode.LOCAL_SDX.name)
            return runCatching { InferenceRouteMode.valueOf(raw ?: "") }
                .getOrDefault(InferenceRouteMode.LOCAL_SDX)
        }
        set(value) {
            val effective = if (BuildConfig.REMOTE_ONLY) InferenceRouteMode.REMOTE_SERVER else value
            prefs.edit().putString(KEY_ROUTE_MODE, effective.name).apply()
        }

    var activeModelPath: String
        get() = prefs.getString(KEY_ACTIVE_MODEL_PATH, "") ?: ""
        set(value) = prefs.edit().putString(KEY_ACTIVE_MODEL_PATH, value.trim()).apply()

    var remoteServerUrl: String
        get() = prefs.getString(KEY_REMOTE_SERVER_URL, "http://10.0.2.2:9181") ?: "http://10.0.2.2:9181"
        set(value) = prefs.edit().putString(KEY_REMOTE_SERVER_URL, value.trim()).apply()

    var remoteApiKey: String
        get() = prefs.getString(KEY_REMOTE_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_REMOTE_API_KEY, value.trim()).apply()

    var remoteModelId: String
        get() = prefs.getString(KEY_REMOTE_MODEL_ID, "elthoria-gm") ?: "elthoria-gm"
        set(value) = prefs.edit().putString(KEY_REMOTE_MODEL_ID, value.trim()).apply()

    var mcpServerUrl: String
        get() = prefs.getString(KEY_MCP_SERVER_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_MCP_SERVER_URL, value.trim()).apply()

    var modelStagingUrl: String
        get() = prefs.getString(KEY_MODEL_STAGING_URL, BuildConfig.MODEL_STAGING_URL) ?: ""
        set(value) = prefs.edit().putString(KEY_MODEL_STAGING_URL, value.trim()).apply()

    var huggingFaceToken: String
        get() = prefs.getString(KEY_HF_TOKEN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_HF_TOKEN, value.trim()).apply()

    var contextLength: Int
        get() = prefs.getInt(KEY_CONTEXT_LENGTH, 4096).coerceIn(1024, 32768)
        set(value) = prefs.edit().putInt(KEY_CONTEXT_LENGTH, value.coerceIn(1024, 32768)).apply()

    var maxTokens: Int
        get() = prefs.getInt(KEY_MAX_TOKENS, 512).coerceIn(64, 8192)
        set(value) = prefs.edit().putInt(KEY_MAX_TOKENS, value.coerceIn(64, 8192)).apply()

    var temperature: Float
        get() = prefs.getFloat(KEY_TEMPERATURE, 0.7f).coerceIn(0f, 2f)
        set(value) = prefs.edit().putFloat(KEY_TEMPERATURE, value.coerceIn(0f, 2f)).apply()

    var diagnosticMode: ModelDiagnosticMode
        get() = ModelDiagnosticMode.fromWire(prefs.getString(KEY_DIAGNOSTIC_MODE, ModelDiagnosticMode.LIVE_PHASE.wireValue))
        set(value) = prefs.edit().putString(KEY_DIAGNOSTIC_MODE, value.wireValue).apply()

    var activeWorldId: String
        get() = prefs.getString(KEY_WORLD_ID, "mobile-world-1") ?: "mobile-world-1"
        set(value) = prefs.edit().putString(KEY_WORLD_ID, value.trim().ifEmpty { "mobile-world-1" }).apply()

    var activeBoardId: String
        get() = prefs.getString(KEY_BOARD_ID, "tabletop-1") ?: "tabletop-1"
        set(value) = prefs.edit().putString(KEY_BOARD_ID, value.trim().ifEmpty { "tabletop-1" }).apply()

    companion object {
        private const val PREFS_NAME = "elthoria_mobile_prefs"
        private const val KEY_ROUTE_MODE = "route_mode"
        private const val KEY_ACTIVE_MODEL_PATH = "active_model_path"
        private const val KEY_REMOTE_SERVER_URL = "remote_server_url"
        private const val KEY_REMOTE_API_KEY = "remote_api_key"
        private const val KEY_REMOTE_MODEL_ID = "remote_model_id"
        private const val KEY_MCP_SERVER_URL = "mcp_server_url"
        private const val KEY_MODEL_STAGING_URL = "model_staging_url"
        private const val KEY_HF_TOKEN = "hf_token"
        private const val KEY_CONTEXT_LENGTH = "context_length"
        private const val KEY_MAX_TOKENS = "max_tokens"
        private const val KEY_TEMPERATURE = "temperature"
        private const val KEY_DIAGNOSTIC_MODE = "diagnostic_mode"
        private const val KEY_WORLD_ID = "world_id"
        private const val KEY_BOARD_ID = "board_id"
    }
}
