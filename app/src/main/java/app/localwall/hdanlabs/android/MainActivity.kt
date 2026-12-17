package app.localwall.hdanlabs.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewmodel.compose.viewModel
import app.localwall.hdanlabs.android.ui.MainViewModel
import app.localwall.hdanlabs.android.ui.LocalWallRoot
import app.localwall.hdanlabs.android.ui.theme.LocalWallTheme

class MainActivity : ComponentActivity() {

    private val tabRequest = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        tabRequest.value = parseTabRequest(intent)
        setContent {
            val app = application as LocalWallApp
            val vm: MainViewModel = viewModel(factory = MainViewModel.factory(app))
            val settings by vm.settings.collectAsState()
            LocalWallTheme(settings = settings) {
                LocalWallRoot(
                    vm = vm,
                    tabRequest = tabRequest.value,
                    onTabRequestConsumed = { tabRequest.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        tabRequest.value = parseTabRequest(intent)
    }

    private fun parseTabRequest(intent: Intent?): String? {
        if (intent == null) return null
        val data = intent.data?.toString()
        if (data != null && data.startsWith("localwall://tab/")) {
            return data.removePrefix("localwall://tab/").trim('/').lowercase()
        }
        if (intent.action == "app.localwall.hdanlabs.android.action.OPEN_BACKUP") return "backup"
        return null
    }
}
