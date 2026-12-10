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
import com.lichviet.app.core.VietnamHolidays
import com.lichviet.app.data.ReminderRepository
import java.time.LocalDate

object WidgetUpdater {
    fun updateAll(context: Context) {
        DynamicDateWidgetProvider.updateAllWidgets(context)
        TodayAgendaWidgetProvider.updateAllWidgets(context)
        MonthOverviewWidgetProvider.updateAllWidgets(context)
    }

    fun launchAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

/** Widget 1: Compact 1x1 Dynamic Date Icon (54dp) */
class DynamicDateWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_BOOT_COMPLETED -> updateAllWidgets(context)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, DynamicDateWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val today = LocalDate.now()
            val lunar = LunarCalendar.solarToLunar(today)
            val views = RemoteViews(context.packageName, R.layout.widget_dynamic_date)
            views.setTextViewText(R.id.widgetWeekday, LunarCalendar.weekdayVi(today).uppercase())
            views.setTextViewText(R.id.widgetDay, "%02d".format(today.dayOfMonth))
            views.setTextViewText(R.id.widgetSolarMonth, "-%02d".format(today.monthValue))
            views.setTextViewText(R.id.widgetLunar, "%02d/%02d AL".format(lunar.day, lunar.month))
            views.setOnClickPendingIntent(R.id.widgetRoot, WidgetUpdater.launchAppIntent(context))
            manager.updateAppWidget(widgetId, views)
        }
    }
}

/** Widget 2: 4x2 Today Solar/Lunar + Upcoming Reminders */
class TodayAgendaWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_BOOT_COMPLETED -> updateAllWidgets(context)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TodayAgendaWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val today = LocalDate.now()
            val lunar = LunarCalendar.solarToLunar(today)
            val cc = LunarCalendar.getCanChi(today, lunar)
            val (term, _) = LunarCalendar.getSolarTerm(today)
            val repo = ReminderRepository(context)
            val allRems = repo.loadReminders()

            val lines = mutableListOf<String>()
            VietnamHolidays.getHolidaysForDate(today).forEach { lines.add("${it.icon} ${it.name}") }
            allRems.filter { it.matchesDate(today) }.forEach { lines.add("${it.category.icon} ${it.time} ${it.title}") }
            if (lines.size < 3) {
                for (offset in 1L..14L) {
                    val d = today.plusDays(offset)
                    allRems.filter { it.matchesDate(d) }.forEach {
                        if (lines.size < 3) lines.add("• %02d/%02d: %s".format(d.dayOfMonth, d.monthValue, it.title))
                    }
                    if (lines.size >= 3) break
                }
            }
            if (lines.isEmpty()) lines.add("• Không có nhắc nhở trong 14 ngày tới")

            val views = RemoteViews(context.packageName, R.layout.widget_today_agenda)
            views.setTextViewText(R.id.agendaSolarTitle, "${LunarCalendar.weekdayVi(today)}, %02d/%02d/%04d".format(today.dayOfMonth, today.monthValue, today.year))
            views.setTextViewText(R.id.agendaLunarBadge, "Âm: %02d/%02d".format(lunar.day, lunar.month))
            views.setTextViewText(R.id.agendaSubInfo, "Năm ${cc.year} • Tiết $term")
            views.setTextViewText(R.id.agendaLine1, lines.getOrElse(0) { "" })
            views.setTextViewText(R.id.agendaLine2, lines.getOrElse(1) { "" })
            views.setTextViewText(R.id.agendaLine3, lines.getOrElse(2) { "" })
            views.setOnClickPendingIntent(R.id.agendaWidgetRoot, WidgetUpdater.launchAppIntent(context))
            manager.updateAppWidget(widgetId, views)
        }
    }
}

/** Widget 3: 4x4 Month Grid & Upcoming Events */
class MonthOverviewWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED, Intent.ACTION_BOOT_COMPLETED -> updateAllWidgets(context)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, MonthOverviewWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val today = LocalDate.now()
            val lunar = LunarCalendar.solarToLunar(today)
            val first = today.withDayOfMonth(1)
            val startOffset = first.dayOfWeek.value - 1
            val daysInMonth = today.lengthOfMonth()

            val grid = StringBuilder(" T2  T3  T4  T5  T6  T7  CN\n")
            var col = 0
            repeat(startOffset) {
                grid.append("    ")
                col++
            }
            for (d in 1..daysInMonth) {
                val cell = if (d == today.dayOfMonth) "[%02d]".format(d) else " %02d ".format(d)
                grid.append(cell)
                col++
                if (col == 7) {
                    grid.append("\n")
                    col = 0
                }
            }

            val upcoming = (0L..30L).mapNotNull { offset ->
                val dt = today.plusDays(offset)
                val h = VietnamHolidays.getHolidaysForDate(dt).firstOrNull()
                if (h != null) "${h.icon} %02d/%02d: ${h.name}".format(dt.dayOfMonth, dt.monthValue) else null
            }.take(3).joinToString("\n").ifEmpty { "Chạm để mở lịch chi tiết" }

            val views = RemoteViews(context.packageName, R.layout.widget_month_overview)
            views.setTextViewText(R.id.monthWidgetTitle, "Tháng ${today.monthValue} / ${today.year}")
            views.setTextViewText(R.id.monthWidgetToday, "Hôm nay: %02d (%02d/%02d ÂL)".format(today.dayOfMonth, lunar.day, lunar.month))
            views.setTextViewText(R.id.monthWidgetGridText, grid.toString().trimEnd())
            views.setTextViewText(R.id.monthWidgetUpcoming, upcoming)
            views.setOnClickPendingIntent(R.id.monthWidgetRoot, WidgetUpdater.launchAppIntent(context))
            manager.updateAppWidget(widgetId, views)
        }
    }
}
