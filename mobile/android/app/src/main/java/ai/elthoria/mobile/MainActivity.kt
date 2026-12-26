package ai.elthoria.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ai.elthoria.mobile.harness.ElthoriaHarnessRuntime
import ai.elthoria.mobile.model.LocalModelSession
import ai.elthoria.mobile.ui.ElthoriaMobileApp

class MainActivity : ComponentActivity() {

    private lateinit var modelSession: LocalModelSession
    private lateinit var harnessRuntime: ElthoriaHarnessRuntime

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        modelSession = LocalModelSession(this)
        harnessRuntime = ElthoriaHarnessRuntime(this)

        setContent {
            ElthoriaMobileApp(
                modelSession = modelSession,
                harnessRuntime = harnessRuntime,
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
