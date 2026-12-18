package app.localwall.hdanlabs.android.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import app.localwall.hdanlabs.android.AlbumSwitchActivity
import app.localwall.hdanlabs.android.R

enum class WidgetKind(val layoutRes: Int) {
    BOTH(R.layout.widget),
    NEXT(R.layout.widget_next),
    ALBUM(R.layout.widget_album)
}

object WidgetViews {

    fun updateAll(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        updateProvider(appContext, manager, LocalWallWidgetProvider::class.java, WidgetKind.BOTH)
        updateProvider(appContext, manager, WidgetNextProvider::class.java, WidgetKind.NEXT)
        updateProvider(appContext, manager, WidgetAlbumProvider::class.java, WidgetKind.ALBUM)
    }

    fun updateProvider(
        context: Context,
        manager: AppWidgetManager,
        providerClass: Class<out BaseLocalWallWidgetProvider>,
        kind: WidgetKind
    ) {
        val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
        ids.forEach { id -> updateWidget(context, manager, id, kind) }
    }

    fun kindForProvider(className: String?): WidgetKind? = when (className) {
        LocalWallWidgetProvider::class.java.name -> WidgetKind.BOTH
        WidgetNextProvider::class.java.name -> WidgetKind.NEXT
        WidgetAlbumProvider::class.java.name -> WidgetKind.ALBUM
        else -> null
    }

    fun updateById(context: Context, widgetId: Int) {
        val manager = AppWidgetManager.getInstance(context.applicationContext)
        val kind = kindForProvider(manager.getAppWidgetInfo(widgetId)?.provider?.className)
        if (kind != null) {
            updateWidget(context.applicationContext, manager, widgetId, kind)
        } else {
            updateAll(context)
        }
    }

    fun updateWidget(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int,
        kind: WidgetKind
    ) {
        val appContext = context.applicationContext
        val views = RemoteViews(appContext.packageName, kind.layoutRes)
        views.setFloat(R.id.widget_surface, "setAlpha", WidgetPrefs.alpha(appContext, widgetId))
        val textVisibility = if (WidgetPrefs.showText(appContext, widgetId)) View.VISIBLE else View.GONE

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        if (kind != WidgetKind.ALBUM) {
            views.setViewVisibility(R.id.widget_next_label, textVisibility)
            val nextIntent = Intent(appContext, LocalWallWidgetProvider::class.java)
                .setAction(LocalWallWidgetProvider.ACTION_NEXT)
            views.setOnClickPendingIntent(
                R.id.widget_next,
                PendingIntent.getBroadcast(appContext, widgetId * 10 + 1, nextIntent, flags)
            )
        }
        if (kind != WidgetKind.NEXT) {
            views.setViewVisibility(R.id.widget_album_label, textVisibility)
            val albumIntent = Intent(appContext, AlbumSwitchActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            views.setOnClickPendingIntent(
                R.id.widget_album,
                PendingIntent.getActivity(appContext, widgetId * 10 + 2, albumIntent, flags)
            )
        }
        manager.updateAppWidget(widgetId, views)
    }
}
