package app.localwall.hdanlabs.android.data

data class Album(
    val id: String,
    val name: String,
    val createdAt: Long
)

data class WallpaperImage(
    val id: String,
    val albumId: String,
    val fileName: String,
    val addedAt: Long,
    val width: Int = 0,
    val height: Int = 0
)

data class Library(
    val albums: List<Album> = emptyList(),
    val images: List<WallpaperImage> = emptyList()
) {
    fun album(id: String?): Album? = if (id == null) null else albums.firstOrNull { it.id == id }

    fun imagesOf(albumId: String): List<WallpaperImage> =
        images.filter { it.albumId == albumId }.sortedBy { it.addedAt }
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class CornerStyle { SOFT, ROUND, COMPACT }

enum class ScaleMode { FILL, FIT_BLUR }

data class AppSettings(
    // Interface
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val accentHue: Float = 160f,
    val amoled: Boolean = false,
    val cornerStyle: CornerStyle = CornerStyle.ROUND,
    val albumGridColumns: Int = 2,
    // Rotation
    val intervalMinutes: Int = 60,
    val shuffle: Boolean = false,
    val rotationEnabled: Boolean = true,
    val lockScreen: Boolean = true,
    val activeAlbumId: String? = null,
    val currentImageId: String? = null,
    val lastChangeAt: Long = 0L,
    // Effects
    val scaleMode: ScaleMode = ScaleMode.FILL,
    val dim: Float = 0f,
    val blur: Float = 0f,
    val vignette: Float = 0f,
    // Backup
    val lastBackupAt: Long = 0L
)

data class ImportSummary(val added: Int, val failed: Int)

data class ApplyOutcome(
    val success: Boolean,
    val message: String,
    val image: WallpaperImage? = null,
    val album: Album? = null
)

object IntervalOptions {
    val values = listOf(15, 30, 60, 180, 360, 720, 1440)

    fun label(minutes: Int): String = when (minutes) {
        15 -> "15 minutos"
        30 -> "30 minutos"
        60 -> "1 hora"
        180 -> "3 horas"
        360 -> "6 horas"
        720 -> "12 horas"
        1440 -> "24 horas"
        else -> if (minutes < 60) "$minutes minutos" else "${minutes / 60} horas"
    }
}
