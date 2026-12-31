package com.lichviet.app.data

import com.lichviet.app.core.LunarCalendar
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class CalendarType { SOLAR, LUNAR }

enum class RepeatMode(val label: String) {
    NONE("1 lần"),
    DAILY("Hàng ngày"),
    WEEKLY("Hàng tuần"),
    BIWEEKLY("2 tuần/lần"),
    WEEKDAYS_246("Thứ 2-4-6"),
    MONTHLY("Hàng tháng"),
    LAST_WORKDAY_MONTH("Ngày LV cuối tháng"),
    YEARLY("Hàng năm")
}

enum class ReminderCategory(val label: String, val icon: String, val colorHex: Long) {
    FAMILY("Gia đình / Giỗ", "🏠", 0xFFD97706),
    WORK("Công việc", "💼", 0xFF2563EB),
    BIRTHDAY("Sinh nhật", "🎂", 0xFFDB2777),
    HEALTH("Sức khỏe", "🩺", 0xFF059669),
    FINANCE("Tài chính", "💳", 0xFF7C3AED),
    OTHER("Khác", "📌", 0xFF475569)
}

data class Reminder(
    val id: String,
    val title: String,
    val calType: CalendarType,
    val solarDateIso: String? = null,
    val lunarDay: Int = 1,
    val lunarMonth: Int = 1,
    val lunarYear: Int = 2026,
    val time: String = "08:00",
    val repeat: RepeatMode = RepeatMode.NONE,
    val note: String = "",
    val category: ReminderCategory = ReminderCategory.OTHER,
    val leadDays: Int = 0, // 0, 1, 3, 7 days before event
    val isImportantAlarm: Boolean = false,
    val lunarShortMonthFallback: Boolean = true, // Day 30 triggers on day 29 if lunar month has 29 days
    val includeLeapMonth: Boolean = false
) {
    fun matchesDate(date: LocalDate): Boolean {
        return if (calType == CalendarType.SOLAR) {
            val iso = solarDateIso ?: return false
            val target = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return false
            if (date.isBefore(target) && repeat != RepeatMode.NONE) return false
            when (repeat) {
                RepeatMode.NONE -> target == date
                RepeatMode.DAILY -> !date.isBefore(target)
                RepeatMode.WEEKLY -> target.dayOfWeek == date.dayOfWeek
                RepeatMode.BIWEEKLY -> {
                    val days = ChronoUnit.DAYS.between(target, date)
                    days >= 0 && days % 14L == 0L
                }
                RepeatMode.WEEKDAYS_246 -> date.dayOfWeek in listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
                RepeatMode.MONTHLY -> target.dayOfMonth == date.dayOfMonth
                RepeatMode.LAST_WORKDAY_MONTH -> date == lastWorkdayOfMonth(date.year, date.monthValue)
                RepeatMode.YEARLY -> target.monthValue == date.monthValue && target.dayOfMonth == date.dayOfMonth
            }
        } else {
            val lunar = LunarCalendar.solarToLunar(date)
            if (lunar.isLeap && !includeLeapMonth) return false
            val dayMatches = (lunar.day == lunarDay) ||
                (lunarShortMonthFallback && lunarDay == 30 && lunar.day == 29 && LunarCalendar.isLastDayOfLunarMonth(date))
            when (repeat) {
                RepeatMode.NONE -> dayMatches && lunar.month == lunarMonth && lunar.year == lunarYear
                RepeatMode.MONTHLY -> dayMatches
                RepeatMode.YEARLY -> dayMatches && lunar.month == lunarMonth
                else -> dayMatches && lunar.month == lunarMonth
            }
        }
    }

    /** True if a lead-time notification should fire on [today] for this reminder. */
    fun shouldNotifyAdvanceOn(today: LocalDate): Boolean {
        if (leadDays <= 0) return false
        return matchesDate(today.plusDays(leadDays.toLong()))
    }

    companion object {
        fun lastWorkdayOfMonth(year: Int, month: Int): LocalDate {
            var d = LocalDate.of(year, month, LocalDate.of(year, month, 1).lengthOfMonth())
            while (d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY) {
                d = d.minusDays(1)
            }
            return d
        }
    }
}

data class DayTask(
    val id: String,
    val dateIso: String,
    val text: String,
    val isDone: Boolean = false
)

data class CustomCountdown(
    val id: String,
    val title: String,
    val dateIso: String,
    val icon: String = "🎯"
)

data class AppSettings(
    val themePref: String = "auto",
    val darkMode: String = "system", // system, light, dark
    val largeText: Boolean = false,
    val autoBackupEnabled: Boolean = true,
    val pinLockEnabled: Boolean = false,
    val pinCode: String = "",
    val biometricEnabled: Boolean = true,
    val weatherEnabled: Boolean = true,
    val weatherLocationName: String = "Xã Vạn An, Nghệ An",
    val weatherLat: Double = 18.6980,
    val weatherLon: Double = 105.5040,
    val lockScreenCalendarEnabled: Boolean = true
)

data class BackupPayload(
    val reminders: List<Reminder> = emptyList(),
    val customCountdowns: List<CustomCountdown> = emptyList(),
    val dayTasks: List<DayTask> = emptyList()
)
