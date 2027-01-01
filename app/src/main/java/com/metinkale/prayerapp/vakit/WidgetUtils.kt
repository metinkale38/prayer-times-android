package com.metinkale.prayerapp.vakit

import android.app.PendingIntent
import android.content.BroadcastReceiver.PendingResult
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import com.metinkale.prayer.App
import com.metinkale.prayer.CrashReporter.recordException
import com.metinkale.prayer.R
import com.metinkale.prayer.times.times.Times
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch


internal fun AppWidgetProvider.updateWidgetsAsync(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
    update: (Context, AppWidgetManager, Int) -> Unit
) {
    val pendingResult = goAsync()
    fun PendingResult.safeFinish() {
        // The broadcast may already be finished by the system (e.g. after a timeout).
        runCatching { finish() }
    }
    if (appWidgetIds.isEmpty()) {
        pendingResult.safeFinish()
        return
    }
    // A widget update is usually the only sign of life after the app process was
    // killed (for example after an app update). Make sure the ticking service
    // runs again, otherwise the countdowns freeze until the app is opened.
    WidgetService.ensureRunning(context)
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
            // Keep one broken widget from aborting the update of all other widgets.
            appWidgetIds.forEach {
                try {
                    update(context, appWidgetManager, it)
                } catch (e: Exception) {
                    recordException(e)
                }
            }
        } finally {
            pendingResult.safeFinish()
        }
    }
}

object WidgetUtils {

    // Stable request codes: the widgets are refreshed every minute, so using a
    // new request code for every update would leak PendingIntent records.
    const val REQUEST_CODE_ALARM = 0x1001
    const val REQUEST_CODE_CALENDAR = 0x1002
    const val REQUEST_CODE_HIJRI = 0x1003

    fun getTheme(widgetId: Int): Theme {
        val widgets = App.get().getSharedPreferences("widgets", 0)
        val t = widgets.getInt(widgetId.toString() + "_theme", 0)
        val theme: Theme = when (t) {
            1 -> Theme.Dark
            2 -> Theme.LightTrans
            3 -> Theme.Trans
            else -> Theme.Light
        }
        return theme
    }

    fun getTimes(widgetId: Int): Times? {
        val widgets = App.get().getSharedPreferences("widgets", 0)
        val id = runCatching {
            widgets.getInt(widgetId.toString(), 0).takeIf { it != 0 }
        }.getOrNull()
            ?: runCatching { widgets.getLong(widgetId.toString(), 0L).toInt() }.getOrNull()
            ?: 0
        if (id != 0) {
            Times.getTimesById(id).current?.let { return it }
        }

        // The city list can be empty for a moment (for example while the app is
        // starting after an update). Never delete the stored city id in that
        // case: doing so permanently turns the widget into the fallback icon.
        // If the configured city was really deleted, rebind the widget to the
        // ongoing city so it keeps showing times instead of the fallback icon.
        val fallback = Times.current.firstOrNull { it.ongoing } ?: Times.current.firstOrNull()
        if (fallback != null) {
            widgets.edit().putInt(widgetId.toString(), fallback.id).apply()
        }
        return fallback
    }

    fun showNoCityWidget(context: Context, appWidgetManager: AppWidgetManager, widgetId: Int) {
        val remoteViews = RemoteViews(context.packageName, R.layout.widget_city_removed)
        val i = Intent(context, WidgetConfigure::class.java)
        i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        i.putExtra(WidgetConfigure.ONLYCITY, true)
        remoteViews.setOnClickPendingIntent(
            R.id.image,
            PendingIntent.getActivity(
                context,
                widgetId,
                i,
                PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        appWidgetManager.updateAppWidget(widgetId, remoteViews)
    }

    fun getSize(
        context: Context,
        appWidgetManager: AppWidgetManager,
        widgetId: Int,
        aspectRatio: Float
    ): Size {
        val options = runCatching { appWidgetManager.getAppWidgetOptions(widgetId) }.getOrNull()
        val isPort = context.resources.getBoolean(R.bool.isPort)
        var w = options?.getInt(
            if (isPort) AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH
            else AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
        ) ?: 0
        var h = options?.getInt(
            if (isPort) AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT
            else AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
        ) ?: 0
        if (w <= 0 || h <= 0) {
            // Some launchers (e.g. Xiaomi/HyperOS) report no options right after
            // the widget is added. Fall back to the provider's minimum size so
            // the widget still receives its content instead of the placeholder.
            val info = runCatching { appWidgetManager.getAppWidgetInfo(widgetId) }.getOrNull()
            if (w <= 0) w = info?.minWidth ?: 0
            if (h <= 0) h = info?.minHeight ?: 0
            if (w <= 0 && h > 0) w = (h * aspectRatio).toInt()
            if (h <= 0 && w > 0) h = (w / aspectRatio).toInt()
        }
        return Size(w, h, aspectRatio)
    }

    class Size(w: Int, h: Int, aspectRatio: Float) {
        val width: Int
        val height: Int

        init {
            val r = App.get().resources
            val w = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                w.toFloat(),
                r.displayMetrics
            ).toInt()
            val h = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                h.toFloat(),
                r.displayMetrics
            ).toInt()
            val w1 = (h * aspectRatio).toInt()
            val h1 = (w / aspectRatio).toInt()
            width = Math.min(w, w1)
            height = Math.min(h, h1)
        }
    }


}