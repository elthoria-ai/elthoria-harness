package ai.elthoria.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ai.elthoria.mobile.diagnostics.NativeRuntimeDiagnostics
import ai.elthoria.mobile.harness.ElthoriaHarnessRuntime
import ai.elthoria.mobile.harness.ElthoriaHybridToolDispatcher
import ai.elthoria.mobile.harness.ElthoriaMcpClient
import ai.elthoria.mobile.model.ElthoriaInferenceRouter
import ai.elthoria.mobile.model.LocalModelSession
import ai.elthoria.mobile.model.OptimizedModelCacheRepository
import ai.elthoria.mobile.model.RemoteChatClient
import ai.elthoria.mobile.model.RemoteServerConfig
import ai.elthoria.mobile.prefs.AppPreferences
import ai.elthoria.mobile.ui.ElthoriaMobileApp

class MainActivity : ComponentActivity() {

    private lateinit var prefs: AppPreferences
    private lateinit var cacheRepo: OptimizedModelCacheRepository
    private lateinit var modelSession: LocalModelSession
    private lateinit var remoteClient: RemoteChatClient
    private lateinit var router: ElthoriaInferenceRouter
    private lateinit var harnessRuntime: ElthoriaHarnessRuntime
    private lateinit var mcpClient: ElthoriaMcpClient
    private lateinit var toolDispatcher: ElthoriaHybridToolDispatcher

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = AppPreferences(this)
        cacheRepo = OptimizedModelCacheRepository(this)
        modelSession = LocalModelSession(this)
        remoteClient = RemoteChatClient {
            RemoteServerConfig(
                baseUrl = prefs.remoteServerUrl,
                apiKey = prefs.remoteApiKey,
                modelId = prefs.remoteModelId,
            )
        }
        router = ElthoriaInferenceRouter(
            prefs = prefs,
            localSession = modelSession,
            remoteClient = remoteClient,
        )
        harnessRuntime = ElthoriaHarnessRuntime(this)
        mcpClient = ElthoriaMcpClient(
            serverUrlProvider = { prefs.mcpServerUrl },
            apiKeyProvider = { prefs.remoteApiKey },
        )
        toolDispatcher = ElthoriaHybridToolDispatcher(
            embedded = harnessRuntime,
            remoteMcp = mcpClient,
        )

        NativeRuntimeDiagnostics.log(
            "BOOT",
            "Started Elthoria Mobile (${BuildConfig.ACCELERATOR_PROVIDER}, profile=${BuildConfig.SDX_TARGET_PROFILE}, remoteOnly=${BuildConfig.REMOTE_ONLY}, aarKind=${BuildConfig.SDX_AAR_KIND})",
        )

        setContent {
            ElthoriaMobileApp(
                prefs = prefs,
                cacheRepo = cacheRepo,
                router = router,
                toolDispatcher = toolDispatcher,
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            runCatching { modelSession.close() }
            runCatching { harnessRuntime.close() }
        }
    }
}
