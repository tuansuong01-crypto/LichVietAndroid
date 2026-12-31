package com.lichviet.app.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.lichviet.app.core.AppUpdater
import com.lichviet.app.core.VietnamHolidays
import com.lichviet.app.data.ReminderRepository
import com.lichviet.app.widget.WidgetUpdater
import java.time.LocalDate

class DailyNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val today = LocalDate.now()
        val repo = ReminderRepository(applicationContext)
        val allReminders = repo.loadReminders()

        WidgetUpdater.updateAll(applicationContext)
        LockScreenCalendarHelper.update(applicationContext)

        // 1. Holidays today
        val holidays = VietnamHolidays.getHolidaysForDate(today)
        if (holidays.isNotEmpty()) {
            val names = holidays.joinToString(", ") { "${it.icon} ${it.name}" }
            NotificationHelper.showNotification(applicationContext, 1001, "Hôm nay có ngày lễ, Tết!", names, false)
        }

        // 2. Today's reminders (split normal vs important alarm)
        val todayRems = allReminders.filter { it.matchesDate(today) }
        val important = todayRems.filter { it.isImportantAlarm }
        val normal = todayRems.filterNot { it.isImportantAlarm }

        if (important.isNotEmpty()) {
            val text = important.joinToString("\n") { "⏰ ${it.time} - ${it.title}" }
            NotificationHelper.showNotification(applicationContext, 1002, "Nhắc nhở QUAN TRỌNG hôm nay", text, isAlarm = true)
        }
        if (normal.isNotEmpty()) {
            val text = normal.joinToString("\n") { "• ${it.time} - ${it.title}" }
            NotificationHelper.showNotification(applicationContext, 1003, "Bạn có ${normal.size} nhắc nhở hôm nay", text, isAlarm = false)
        }

        // 3. Lead-time advance reminders (1, 3, or 7 days before)
        val advanceRems = allReminders.filter { it.shouldNotifyAdvanceOn(today) }
        if (advanceRems.isNotEmpty()) {
            val text = advanceRems.joinToString("\n") { "📌 Còn ${it.leadDays} ngày nữa: ${it.title}" }
            NotificationHelper.showNotification(
                applicationContext,
                1004,
                "Nhắc trước sự kiện sắp tới",
                text,
                isAlarm = advanceRems.any { it.isImportantAlarm }
            )
        }
        // 4. Check for app update on GitHub Releases
        val update = AppUpdater.checkForUpdate()
        if (update != null) {
            NotificationHelper.showNotification(
                applicationContext,
                1005,
                "Có bản cập nhật mới v${update.versionName}",
                "Chạm để mở ứng dụng và tải về cập nhật trực tiếp.",
                isAlarm = false
            )
        }
        return Result.success()
    }
}
