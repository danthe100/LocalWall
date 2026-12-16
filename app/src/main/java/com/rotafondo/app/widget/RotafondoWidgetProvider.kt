package com.rotafondo.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.RemoteViews
import com.rotafondo.app.AlbumSwitchActivity
import com.rotafondo.app.R
import com.rotafondo.app.RotafondoApp
import com.rotafondo.app.wallpaper.WallpaperEngine
import java.io.File
import kotlin.math.max

class RotafondoWidgetProvider : AppWidgetProvider() {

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
        const val ACTION_NEXT = "com.rotafondo.app.action.WIDGET_NEXT"

        fun updateAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, RotafondoWidgetProvider::class.java)
            )
            ids.forEach { id -> updateWidget(appContext, manager, id) }
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget)
            val app = context.applicationContext as? RotafondoApp
            val currentId = app?.prefs?.state?.value?.currentImageId
            val cropped = currentId?.let { File(File(app.filesDir, "albums/cropped"), "$it.jpg") }
            val bmp = cropped?.takeIf { it.isFile }?.let { runCatching { decodeThumb(it) }.getOrNull() }
            if (bmp != null) {
                views.setImageViewBitmap(R.id.widget_thumb, bmp)
            } else {
                views.setImageViewResource(R.id.widget_thumb, R.drawable.ic_photo_placeholder)
            }

            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val nextIntent = Intent(context, RotafondoWidgetProvider::class.java).setAction(ACTION_NEXT)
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

        private fun decodeThumb(file: File): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 126 || bounds.outHeight <= 0) return null
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / sample > 192) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            return BitmapFactory.decodeFile(file.absolutePath, opts)
        }
    }
}
