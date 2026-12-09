package com.lichviet.app.data

import com.lichviet.app.core.LunarCalendar
import java.time.LocalDate

object IcsManager {

    fun exportToIcs(reminders: List<Reminder>): String {
        val sb = StringBuilder()
        sb.appendLine("BEGIN:VCALENDAR")
        sb.appendLine("VERSION:2.0")
        sb.appendLine("PRODID:-//Lich Viet Ca Nhan//Android//VN")
        sb.appendLine("CALSCALE:GREGORIAN")
        sb.appendLine("X-WR-CALNAME:Lịch Việt Cá Nhân")

        reminders.forEach { r ->
            val date: LocalDate? = if (r.calType == CalendarType.SOLAR) {
                r.solarDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            } else {
                LunarCalendar.lunarToSolar(r.lunarDay, r.lunarMonth, r.lunarYear, false)
            }
            if (date != null) {
                val parts = r.time.split(":")
                val hh = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
                val mm = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                val ymd = "%04d%02d%02d".format(date.year, date.monthValue, date.dayOfMonth)
                val dtStart = "${ymd}T%02d%02d00".format(hh, mm)
                val dtEnd = "${ymd}T%02d%02d00".format((hh + 1).coerceAtMost(23), mm)

                sb.appendLine("BEGIN:VEVENT")
                sb.appendLine("UID:${r.id}@lichviet.app")
                sb.appendLine("DTSTART:$dtStart")
                sb.appendLine("DTEND:$dtEnd")
                sb.appendLine("SUMMARY:${r.title.replace("\n", " ")}")
                val desc = buildString {
                    if (r.calType == CalendarType.LUNAR) append("[Âm lịch ${r.lunarDay}/${r.lunarMonth}] ")
                    append(r.note)
                }.trim()
                if (desc.isNotEmpty()) sb.appendLine("DESCRIPTION:${desc.replace("\n", " ")}")
                if (r.calType == CalendarType.SOLAR) {
                    when (r.repeat) {
                        RepeatMode.YEARLY -> sb.appendLine("RRULE:FREQ=YEARLY")
                        RepeatMode.MONTHLY -> sb.appendLine("RRULE:FREQ=MONTHLY")
                        RepeatMode.WEEKLY -> sb.appendLine("RRULE:FREQ=WEEKLY")
                        RepeatMode.DAILY -> sb.appendLine("RRULE:FREQ=DAILY")
                        else -> Unit
                    }
                }
                sb.appendLine("END:VEVENT")
            }
        }
        sb.appendLine("END:VCALENDAR")
        return sb.toString()
    }

    fun parseFromIcs(content: String): List<Reminder> {
        val result = mutableListOf<Reminder>()
        val blocks = content.split("BEGIN:VEVENT").drop(1)
        val summaryRegex = Regex("""SUMMARY[^:]*:([^\r\n]+)""", RegexOption.IGNORE_CASE)
        val dtRegex = Regex("""DTSTART[^:]*:(\d{4})(\d{2})(\d{2})(?:T(\d{2})(\d{2}))?""", RegexOption.IGNORE_CASE)
        val descRegex = Regex("""DESCRIPTION[^:]*:([^\r\n]+)""", RegexOption.IGNORE_CASE)
        val rruleRegex = Regex("""RRULE:[^\r\n]*FREQ=(YEARLY|MONTHLY|WEEKLY|DAILY)""", RegexOption.IGNORE_CASE)

        blocks.forEachIndexed { idx, block ->
            val summary = summaryRegex.find(block)?.groupValues?.get(1)?.trim()
            val dt = dtRegex.find(block)
            if (summary != null && dt != null) {
                val y = dt.groupValues[1]
                val m = dt.groupValues[2]
                val d = dt.groupValues[3]
                val hh = dt.groupValues[4].ifEmpty { "08" }
                val mm = dt.groupValues[5].ifEmpty { "00" }
                val desc = descRegex.find(block)?.groupValues?.get(1)?.trim() ?: "Nhập từ file .ics"
                val repeat = when (rruleRegex.find(block)?.groupValues?.get(1)?.uppercase()) {
                    "YEARLY" -> RepeatMode.YEARLY
                    "MONTHLY" -> RepeatMode.MONTHLY
                    "WEEKLY" -> RepeatMode.WEEKLY
                    "DAILY" -> RepeatMode.DAILY
                    else -> RepeatMode.NONE
                }
                result.add(
                    Reminder(
                        id = "ics-${System.currentTimeMillis()}-$idx",
                        title = summary,
                        calType = CalendarType.SOLAR,
                        solarDateIso = "$y-$m-$d",
                        time = "$hh:$mm",
                        repeat = repeat,
                        note = desc
                    )
                )
            }
        }
        return result
    }
}
