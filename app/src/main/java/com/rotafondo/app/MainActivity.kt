package com.rotafondo.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rotafondo.app.ui.MainViewModel
import com.rotafondo.app.ui.RotafondoRoot
import com.rotafondo.app.ui.theme.RotafondoTheme

class MainActivity : ComponentActivity() {

    private val tabRequest = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        tabRequest.value = parseTabRequest(intent)
        setContent {
            val app = application as RotafondoApp
            val vm: MainViewModel = viewModel(factory = MainViewModel.factory(app))
            val settings by vm.settings.collectAsState()
            RotafondoTheme(settings = settings) {
                RotafondoRoot(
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
        if (data != null && data.startsWith("rotafondo://tab/")) {
            return data.removePrefix("rotafondo://tab/").trim('/').lowercase()
        }
        if (intent.action == "com.rotafondo.app.action.OPEN_BACKUP") return "backup"
        return null
    }
}
