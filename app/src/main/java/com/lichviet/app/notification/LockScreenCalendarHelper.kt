package com.lichviet.app.notification

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.lichviet.app.MainActivity
import com.lichviet.app.R
import com.lichviet.app.core.LunarCalendar
import com.lichviet.app.core.VietnamHolidays
import com.lichviet.app.core.WeatherService
import com.lichviet.app.data.ReminderRepository
import java.time.DayOfWeek
import java.time.LocalDate

object LockScreenCalendarHelper {
    const val NOTIFICATION_ID = 2026
    const val ACTION_PREV_DAY = "com.lichviet.app.LOCK_CAL_PREV"
    const val ACTION_TODAY = "com.lichviet.app.LOCK_CAL_TODAY"
    const val ACTION_NEXT_DAY = "com.lichviet.app.LOCK_CAL_NEXT"

    private const val PREF_NAME = "lich_viet_lockscreen_state"
    private const val KEY_OFFSET_DAYS = "offset_days"
    private const val KEY_ANCHOR_DATE = "anchor_date_iso"

    private fun loadOffsetDays(context: Context, today: LocalDate): Int {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val anchor = prefs.getString(KEY_ANCHOR_DATE, null)
        val todayIso = today.toString()
        if (anchor != todayIso) {
            // Auto reset to today when date rolls over
            prefs.edit()
                .putString(KEY_ANCHOR_DATE, todayIso)
                .putInt(KEY_OFFSET_DAYS, 0)
                .apply()
            return 0
        }
        return prefs.getInt(KEY_OFFSET_DAYS, 0)
    }

    private fun saveOffsetDays(context: Context, today: LocalDate, offset: Int) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ANCHOR_DATE, today.toString())
            .putInt(KEY_OFFSET_DAYS, offset)
            .apply()
    }

    fun shiftDay(context: Context, deltaDays: Int) {
        val today = LocalDate.now()
        val current = loadOffsetDays(context, today)
        saveOffsetDays(context, today, current + deltaDays)
        update(context, resetToToday = false)
    }

    fun resetToToday(context: Context) {
        val today = LocalDate.now()
        saveOffsetDays(context, today, 0)
        update(context, resetToToday = false)
    }

    fun update(context: Context, resetToToday: Boolean = false) {
        val repo = ReminderRepository(context)
        val settings = repo.loadSettings()
        val manager = NotificationManagerCompat.from(context)

        if (!settings.lockScreenCalendarEnabled) {
            manager.cancel(NOTIFICATION_ID)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        NotificationHelper.ensureChannels(context)

        val today = LocalDate.now()
        val offsetDays = if (resetToToday) {
            saveOffsetDays(context, today, 0)
            0
        } else {
            loadOffsetDays(context, today)
        }
        val targetDate = today.plusDays(offsetDays.toLong())

        val lunar = LunarCalendar.solarToLunar(targetDate)
        val canChi = LunarCalendar.getCanChi(targetDate, lunar)
        val (solarTerm, isTermStart) = LunarCalendar.getSolarTerm(targetDate)
        val holidays = VietnamHolidays.getHolidaysForDate(targetDate)
        val hoangDao = LunarCalendar.getHoangDaoHours(targetDate)
        val dayReminders = repo.loadReminders().filter { it.matchesDate(targetDate) }

        // Show live cached weather only when viewing today
        val cachedWeather = if (offsetDays == 0 && settings.weatherEnabled) {
            WeatherService.getCachedWeather(
                context, settings.weatherLat, settings.weatherLon, settings.weatherLocationName
            )
        } else null

        val shortWeekday = when (targetDate.dayOfWeek) {
            DayOfWeek.MONDAY -> "T2"
            DayOfWeek.TUESDAY -> "T3"
            DayOfWeek.WEDNESDAY -> "T4"
            DayOfWeek.THURSDAY -> "T5"
            DayOfWeek.FRIDAY -> "T6"
            DayOfWeek.SATURDAY -> "T7"
            DayOfWeek.SUNDAY -> "CN"
        }
        val dayStr = "%02d".format(targetDate.dayOfMonth)
        val weekdayFull = LunarCalendar.weekdayVi(targetDate)
        val offsetTag = when {
            offsetDays == 0 -> ""
            offsetDays > 0 -> " (+${offsetDays}n)"
            else -> " (${offsetDays}n)"
        }
        val solarLine = "$weekdayFull, %02d/%02d/%04d$offsetTag".format(
            targetDate.dayOfMonth, targetDate.monthValue, targetDate.year
        )
        val leapMark = if (lunar.isLeap) "N" else ""
        val lunarLine = "Âm: %02d/%02d%s ${canChi.year} • $solarTerm".format(lunar.day, lunar.month, leapMark)

        val weatherTextShort = cachedWeather?.let {
            val (icon, _) = WeatherService.describeWeatherCode(it.weatherCode)
            "$icon ${it.temperatureC}°C"
        } ?: if (offsetDays != 0) {
            if (offsetDays > 0) "+$offsetDays ngày" else "$offsetDays ngày"
        } else ""

        val subLine = buildString {
            if (cachedWeather != null) {
                val (icon, desc) = WeatherService.describeWeatherCode(cachedWeather.weatherCode)
                append("$icon ${cachedWeather.temperatureC}°C • $desc")
            } else if (holidays.isNotEmpty()) {
                append(holidays.joinToString(" • ") { "${it.icon} ${it.name}" })
            } else if (dayReminders.isNotEmpty()) {
                append("📌 ${dayReminders.first().time} ${dayReminders.first().title}")
            } else {
                append("Ngày ${canChi.day} • Giờ tốt: ${hoangDao.take(2).joinToString(", ")}")
            }
        }

        // Compact RemoteViews
        val compact = RemoteViews(context.packageName, R.layout.notification_lockscreen_calendar)
        compact.setTextViewText(R.id.lockBadgeWeekday, shortWeekday)
        compact.setTextViewText(R.id.lockBadgeDay, dayStr)
        compact.setTextViewText(R.id.lockSolarLine, solarLine)
        compact.setTextViewText(R.id.lockLunarLine, lunarLine)
        compact.setTextViewText(R.id.lockSubLine, subLine)

        val dayColor = when (targetDate.dayOfWeek) {
            DayOfWeek.SUNDAY -> Color.parseColor("#DC2626")
            DayOfWeek.SATURDAY -> Color.parseColor("#0284C7")
            else -> Color.parseColor("#0F172A")
        }
        compact.setTextColor(R.id.lockBadgeDay, dayColor)

        // Expanded RemoteViews (tờ lịch ngày đầy đủ + nút lật tay)
        val expanded = RemoteViews(context.packageName, R.layout.notification_lockscreen_calendar_expanded)
        expanded.setTextViewText(R.id.lockExpHeader, "THÁNG ${targetDate.monthValue} • NĂM ${targetDate.year}")
        if (weatherTextShort.isNotEmpty()) {
            expanded.setViewVisibility(R.id.lockExpWeather, View.VISIBLE)
            expanded.setTextViewText(R.id.lockExpWeather, weatherTextShort)
        } else {
            expanded.setViewVisibility(R.id.lockExpWeather, View.GONE)
        }
        expanded.setTextViewText(R.id.lockExpDay, dayStr)
        expanded.setTextColor(R.id.lockExpDay, dayColor)
        expanded.setTextViewText(R.id.lockExpWeekday, weekdayFull.uppercase())
        expanded.setTextColor(R.id.lockExpWeekday, dayColor)
        expanded.setTextViewText(
            R.id.lockExpLunarDate,
            "Âm lịch: %02d/%02d%s (${canChi.year})".format(lunar.day, lunar.month, leapMark)
        )
        expanded.setTextViewText(R.id.lockExpCanChi, "Ngày ${canChi.day} • Tháng ${canChi.month}")
        expanded.setTextViewText(
            R.id.lockExpTerm,
            "Tiết: $solarTerm" + if (isTermStart) " (Khởi tiết)" else ""
        )

        val extraLines = mutableListOf<String>()
        if (holidays.isNotEmpty()) {
            extraLines.add(holidays.joinToString(" • ") { "${it.icon} ${it.name}" })
        }
        if (dayReminders.isNotEmpty()) {
            extraLines.add("Nhắc: ${dayReminders.first().time} ${dayReminders.first().title}")
        } else {
            extraLines.add("Giờ tốt: ${hoangDao.take(3).joinToString(", ")}")
        }
        expanded.setTextViewText(R.id.lockExpExtra, extraLines.joinToString("\n"))

        // Manual flip buttons via internal Broadcast PendingIntents (no unlock needed)
        val prevPi = actionBroadcast(context, ACTION_PREV_DAY, 2027)
        val todayPi = actionBroadcast(context, ACTION_TODAY, 2028)
        val nextPi = actionBroadcast(context, ACTION_NEXT_DAY, 2029)
        expanded.setOnClickPendingIntent(R.id.lockBtnPrev, prevPi)
        expanded.setOnClickPendingIntent(R.id.lockBtnToday, todayPi)
        expanded.setOnClickPendingIntent(R.id.lockBtnNext, nextPi)

        expanded.setTextViewText(
            R.id.lockBtnToday,
            if (offsetDays == 0) "• Hôm nay •" else "Về hôm nay"
        )

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, NotificationHelper.CHANNEL_LOCKSCREEN)
            .setSmallIcon(R.drawable.ic_launcher_calendar)
            .setContentTitle("$weekdayFull, %02d/%02d/%04d$offsetTag".format(targetDate.dayOfMonth, targetDate.monthValue, targetDate.year))
            .setContentText("Âm: %02d/%02d%s ${canChi.year}".format(lunar.day, lunar.month, leapMark))
            .setCustomContentView(compact)
            .setCustomBigContentView(expanded)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setSilent(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setContentIntent(contentPendingIntent)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun actionBroadcast(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, LockScreenCalendarReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }
}
