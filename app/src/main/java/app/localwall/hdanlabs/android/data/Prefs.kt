package app.localwall.hdanlabs.android.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class Prefs(context: Context) {

    private val sp = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()
    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    private fun load(): AppSettings = AppSettings(
        themeMode = parseEnum(sp.getString(KEY_THEME_MODE, null), ThemeMode.SYSTEM),
        dynamicColor = sp.getBoolean(KEY_DYNAMIC_COLOR, true),
        accentHue = sp.getFloat(KEY_ACCENT_HUE, 160f),
        amoled = sp.getBoolean(KEY_AMOLED, false),
        cornerStyle = parseEnum(sp.getString(KEY_CORNER_STYLE, null), CornerStyle.ROUND),
        albumGridColumns = sp.getInt(KEY_GRID_COLUMNS, 2).coerceIn(2, 3),
        intervalMinutes = sp.getInt(KEY_INTERVAL, 60),
        shuffle = sp.getBoolean(KEY_SHUFFLE, false),
        rotationEnabled = sp.getBoolean(KEY_ROTATION_ENABLED, true),
        lockScreen = sp.getBoolean(KEY_LOCK_SCREEN, true),
        activeAlbumId = sp.getString(KEY_ACTIVE_ALBUM, null)?.takeIf { it.isNotBlank() },
        currentImageId = sp.getString(KEY_CURRENT_IMAGE, null)?.takeIf { it.isNotBlank() },
        lastChangeAt = sp.getLong(KEY_LAST_CHANGE, 0L),
        lastBackupAt = sp.getLong(KEY_LAST_BACKUP, 0L),
        scaleMode = parseEnum(sp.getString(KEY_SCALE_MODE, null), ScaleMode.FILL),
        dim = sp.getFloat(KEY_DIM, 0f),
        blur = sp.getFloat(KEY_BLUR, 0f),
        vignette = sp.getFloat(KEY_VIGNETTE, 0f)
    )

    fun update(transform: (AppSettings) -> AppSettings): AppSettings {
        synchronized(lock) {
            val current = _state.value
            val updated = transform(current)
            if (updated == current) return current
            _state.value = updated
            persist(updated)
            return updated
        }
    }

    fun reload() {
        synchronized(lock) { _state.value = load() }
    }

    fun flush() {
        synchronized(lock) { sp.edit().commit() }
    }

    fun resetAppearance() {
        update {
            it.copy(
                themeMode = ThemeMode.SYSTEM,
                dynamicColor = true,
                accentHue = 160f,
                amoled = false,
                cornerStyle = CornerStyle.ROUND,
                albumGridColumns = 2
            )
        }
    }

    private fun persist(s: AppSettings) {
        sp.edit()
            .putString(KEY_THEME_MODE, s.themeMode.name)
            .putBoolean(KEY_DYNAMIC_COLOR, s.dynamicColor)
            .putFloat(KEY_ACCENT_HUE, s.accentHue)
            .putBoolean(KEY_AMOLED, s.amoled)
            .putString(KEY_CORNER_STYLE, s.cornerStyle.name)
            .putInt(KEY_GRID_COLUMNS, s.albumGridColumns)
            .putInt(KEY_INTERVAL, s.intervalMinutes)
            .putBoolean(KEY_SHUFFLE, s.shuffle)
            .putBoolean(KEY_ROTATION_ENABLED, s.rotationEnabled)
            .putBoolean(KEY_LOCK_SCREEN, s.lockScreen)
            .putString(KEY_ACTIVE_ALBUM, s.activeAlbumId ?: "")
            .putString(KEY_CURRENT_IMAGE, s.currentImageId ?: "")
            .putLong(KEY_LAST_CHANGE, s.lastChangeAt)
            .putLong(KEY_LAST_BACKUP, s.lastBackupAt)
            .putString(KEY_SCALE_MODE, s.scaleMode.name)
            .putFloat(KEY_DIM, s.dim)
            .putFloat(KEY_BLUR, s.blur)
            .putFloat(KEY_VIGNETTE, s.vignette)
            .apply()
    }

    private inline fun <reified T : Enum<T>> parseEnum(name: String?, fallback: T): T {
        if (name == null) return fallback
        return runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)
    }

    companion object {
        const val PREFS_NAME = "localwall_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_ACCENT_HUE = "accent_hue"
        private const val KEY_AMOLED = "amoled"
        private const val KEY_CORNER_STYLE = "corner_style"
        private const val KEY_GRID_COLUMNS = "grid_columns"
        private const val KEY_INTERVAL = "interval_minutes"
        private const val KEY_SHUFFLE = "shuffle"
        private const val KEY_ROTATION_ENABLED = "rotation_enabled"
        private const val KEY_LOCK_SCREEN = "lock_screen"
        private const val KEY_ACTIVE_ALBUM = "active_album_id"
        private const val KEY_CURRENT_IMAGE = "current_image_id"
        private const val KEY_LAST_CHANGE = "last_change_at"
        private const val KEY_LAST_BACKUP = "last_backup_at"
        private const val KEY_SCALE_MODE = "scale_mode"
        private const val KEY_DIM = "dim"
        private const val KEY_BLUR = "blur"
        private const val KEY_VIGNETTE = "vignette"
    }
}
