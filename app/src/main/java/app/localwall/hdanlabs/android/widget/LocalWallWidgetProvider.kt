package app.localwall.hdanlabs.android.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import app.localwall.hdanlabs.android.wallpaper.WallpaperEngine

abstract class BaseLocalWallWidgetProvider : AppWidgetProvider() {

    protected abstract val kind: WidgetKind

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id -> WidgetViews.updateWidget(context, appWidgetManager, id, kind) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetPrefs.remove(context, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == LocalWallWidgetProvider.ACTION_NEXT) {
            val pending = goAsync()
            Thread {
                try {
                    WallpaperEngine.applyNext(context.applicationContext)
                } finally {
                    pending.finish()
                }
            }.start()
        }
    }
}

/** Combined widget with both actions. */
class LocalWallWidgetProvider : BaseLocalWallWidgetProvider() {

    override val kind: WidgetKind = WidgetKind.BOTH

    companion object {
        const val ACTION_NEXT = "app.localwall.hdanlabs.android.action.WIDGET_NEXT"

        fun updateAll(context: Context) {
            WidgetViews.updateAll(context)
        }
    }
}

/** 1x1 widget that applies the next wallpaper. */
class WidgetNextProvider : BaseLocalWallWidgetProvider() {
    override val kind: WidgetKind = WidgetKind.NEXT
}

/** 1x1 widget that opens the album chooser. */
class WidgetAlbumProvider : BaseLocalWallWidgetProvider() {
    override val kind: WidgetKind = WidgetKind.ALBUM
}
