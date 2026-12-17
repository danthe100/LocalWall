package app.localwall.hdanlabs.android.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import app.localwall.hdanlabs.android.AlbumSwitchActivity
import app.localwall.hdanlabs.android.R
import app.localwall.hdanlabs.android.wallpaper.WallpaperEngine

class LocalWallWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> updateWidget(context, appWidgetManager, id) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT) {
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

    companion object {
        const val ACTION_NEXT = "app.localwall.hdanlabs.android.action.WIDGET_NEXT"

        fun updateAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, LocalWallWidgetProvider::class.java)
            )
            ids.forEach { id -> updateWidget(appContext, manager, id) }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val nextIntent = Intent(context, LocalWallWidgetProvider::class.java).setAction(ACTION_NEXT)
            views.setOnClickPendingIntent(
                R.id.widget_next,
                PendingIntent.getBroadcast(context, 1, nextIntent, flags)
            )
            val albumIntent = Intent(context, AlbumSwitchActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            views.setOnClickPendingIntent(
                R.id.widget_album,
                PendingIntent.getActivity(context, 2, albumIntent, flags)
            )
            manager.updateAppWidget(widgetId, views)
        }
    }
}
