package app.localwall.hdanlabs.android

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import app.localwall.hdanlabs.android.data.ApplyOutcome
import app.localwall.hdanlabs.android.wallpaper.WallpaperEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Invisible entry point used by the "Siguiente fondo" shortcut.
 * Applies the next wallpaper and finishes immediately.
 */
class ShortcutNextActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as LocalWallApp
        lifecycleScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching { WallpaperEngine.applyNext(app) }
                    .getOrElse { ApplyOutcome(false, "No se pudo aplicar el fondo") }
            }
            Toast.makeText(app, outcome.message, Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
