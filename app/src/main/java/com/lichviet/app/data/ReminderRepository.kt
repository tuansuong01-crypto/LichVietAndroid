package com.lichviet.app.data

import android.content.Context
import android.os.Environment
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.lichviet.app.core.LunarCalendar
import java.io.File
import java.time.LocalDate

class ReminderRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("lich_viet_store_v2", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun loadReminders(): List<Reminder> {
        val raw = prefs.getString("reminders_json", null)
        if (raw == null) {
            val today = LocalDate.now()
            val todayLunar = LunarCalendar.solarToLunar(today)
            val defaults = listOf(
                Reminder(
                    id = "seed-1",
                    title = "Kiểm tra kế hoạch tuần",
                    calType = CalendarType.SOLAR,
                    solarDateIso = today.toString(),
                    time = "09:00",
                    repeat = RepeatMode.WEEKLY,
                    note = "Rà soát công việc ưu tiên",
                    category = ReminderCategory.WORK
                ),
                Reminder(
                    id = "seed-2",
                    title = "Thắp hương ngày Rằm",
                    calType = CalendarType.LUNAR,
                    lunarDay = 15,
                    lunarMonth = todayLunar.month,
                    lunarYear = todayLunar.year,
                    time = "07:00",
                    repeat = RepeatMode.MONTHLY,
                    note = "Chuẩn bị hoa quả tươi",
                    category = ReminderCategory.FAMILY,
                    leadDays = 1
                ),
                Reminder(
                    id = "seed-3",
                    title = "Cúng Ông Công Ông Táo",
                    calType = CalendarType.LUNAR,
                    lunarDay = 23,
                    lunarMonth = 12,
                    lunarYear = todayLunar.year,
                    time = "10:30",
                    repeat = RepeatMode.YEARLY,
                    note = "Chuẩn bị mâm cúng và cá chép",
                    category = ReminderCategory.FAMILY,
                    leadDays = 3,
                    isImportantAlarm = true
                )
            )
            saveReminders(defaults)
            return defaults
        }
        val type = object : TypeToken<List<Reminder>>() {}.type
        return runCatching { gson.fromJson<List<Reminder>>(raw, type) }.getOrDefault(emptyList())
    }

    fun saveReminders(items: List<Reminder>) {
        prefs.edit().putString("reminders_json", gson.toJson(items)).apply()
        maybeAutoBackup()
    }

    fun loadCountdowns(): List<CustomCountdown> {
        val raw = prefs.getString("countdowns_json", null) ?: return emptyList()
        val type = object : TypeToken<List<CustomCountdown>>() {}.type
        return runCatching { gson.fromJson<List<CustomCountdown>>(raw, type) }.getOrDefault(emptyList())
    }

    fun saveCountdowns(items: List<CustomCountdown>) {
        prefs.edit().putString("countdowns_json", gson.toJson(items)).apply()
        maybeAutoBackup()
    }

    fun loadDayTasks(): List<DayTask> {
        val raw = prefs.getString("day_tasks_json", null) ?: return emptyList()
        val type = object : TypeToken<List<DayTask>>() {}.type
        return runCatching { gson.fromJson<List<DayTask>>(raw, type) }.getOrDefault(emptyList())
    }

    fun saveDayTasks(items: List<DayTask>) {
        prefs.edit().putString("day_tasks_json", gson.toJson(items)).apply()
        maybeAutoBackup()
    }

    fun loadSettings(): AppSettings {
        val raw = prefs.getString("app_settings_json", null) ?: return AppSettings()
        return runCatching { gson.fromJson(raw, AppSettings::class.java) }.getOrDefault(AppSettings())
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit().putString("app_settings_json", gson.toJson(settings)).apply()
    }

    fun toJsonBackup(reminders: List<Reminder>, countdowns: List<CustomCountdown>, tasks: List<DayTask>): String {
        return gson.toJson(BackupPayload(reminders, countdowns, tasks))
    }

    fun parseJsonBackup(json: String): BackupPayload? {
        return runCatching { gson.fromJson(json, BackupPayload::class.java) }.getOrNull()
    }

    fun autoBackupFile(): File? {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: return null
        return File(dir, "lich_viet_auto_backup.json")
    }

    fun maybeAutoBackup() {
        val settings = loadSettings()
        if (!settings.autoBackupEnabled) return
        runCatching {
            val file = autoBackupFile() ?: return
            val payload = toJsonBackup(loadReminders(), loadCountdowns(), loadDayTasks())
            file.writeText(payload, Charsets.UTF_8)
        }
    }

    fun restoreFromAutoBackup(): BackupPayload? {
        val file = autoBackupFile() ?: return null
        if (!file.exists()) return null
        return runCatching { parseJsonBackup(file.readText(Charsets.UTF_8)) }.getOrNull()
    }
}
