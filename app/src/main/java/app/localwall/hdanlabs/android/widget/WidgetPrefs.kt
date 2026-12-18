package app.localwall.hdanlabs.android.widget

import android.content.Context

/** Per-widget appearance settings. Currently stores the surface opacity. */
object WidgetPrefs {

    private const val PREFS_NAME = "localwall_widgets"
    private const val KEY_ALPHA_PREFIX = "alpha_"
    private const val KEY_SHOW_TEXT_PREFIX = "show_text_"

    const val DEFAULT_ALPHA = 0.82f

    private fun prefs(context: Context) = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun alpha(context: Context, widgetId: Int): Float =
        prefs(context)
            .getFloat(KEY_ALPHA_PREFIX + widgetId, DEFAULT_ALPHA)
            .coerceIn(0f, 1f)

    fun setAlpha(context: Context, widgetId: Int, alpha: Float) {
        prefs(context).edit()
            .putFloat(KEY_ALPHA_PREFIX + widgetId, alpha.coerceIn(0f, 1f))
            .apply()
    }

    fun showText(context: Context, widgetId: Int): Boolean =
        prefs(context).getBoolean(KEY_SHOW_TEXT_PREFIX + widgetId, true)

    fun setShowText(context: Context, widgetId: Int, show: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_SHOW_TEXT_PREFIX + widgetId, show)
            .apply()
    }

    fun remove(context: Context, widgetId: Int) {
        prefs(context).edit()
            .remove(KEY_ALPHA_PREFIX + widgetId)
            .remove(KEY_SHOW_TEXT_PREFIX + widgetId)
            .apply()
    }
}
