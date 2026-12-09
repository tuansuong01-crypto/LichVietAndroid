package com.lichviet.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.lichviet.app.MainActivity
import com.lichviet.app.R
import com.lichviet.app.core.LunarCalendar
import java.time.LocalDate

/**
 * 1x1 Home Screen Dynamic Calendar Icon showing current Weekday, Day, and Month.
 */
class DynamicDateWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED -> updateAllWidgets(context)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, DynamicDateWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val today = LocalDate.now()
            val views = RemoteViews(context.packageName, R.layout.widget_dynamic_date)
            views.setTextViewText(R.id.widgetWeekday, LunarCalendar.weekdayVi(today).uppercase())
            views.setTextViewText(R.id.widgetDay, "%02d".format(today.dayOfMonth))
            views.setTextViewText(R.id.widgetMonth, "THG ${today.monthValue}")

            val openIntent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(
                context, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetRoot, pi)
            manager.updateAppWidget(widgetId, views)
        }
    }
}
