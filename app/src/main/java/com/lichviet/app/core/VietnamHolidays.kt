package com.lichviet.app.core

import java.time.LocalDate

data class HolidayEvent(
    val name: String,
    val icon: String,
    val isLunar: Boolean,
    val isMajor: Boolean
)

data class OfficialBreak(
    val name: String,
    val icon: String,
    val startDate: LocalDate,
    val daysCount: Int,
    val note: String
)

object VietnamHolidays {

    private data class FixedHoliday(val month: Int, val day: Int, val name: String, val icon: String, val major: Boolean)

    private val solarHolidays = listOf(
        FixedHoliday(1, 1, "Tết Dương Lịch", "🎆", true),
        FixedHoliday(2, 14, "Lễ Tình Nhân (Valentine)", "💝", false),
        FixedHoliday(3, 8, "Quốc tế Phụ nữ 8/3", "💐", false),
        FixedHoliday(4, 30, "Ngày Giải phóng miền Nam 30/4", "🇻🇳", true),
        FixedHoliday(5, 1, "Quốc tế Lao động 1/5", "🎉", true),
        FixedHoliday(6, 1, "Quốc tế Thiếu nhi 1/6", "🎈", false),
        FixedHoliday(7, 27, "Ngày Thương binh - Liệt sĩ", "🕯️", false),
        FixedHoliday(9, 2, "Quốc khánh Việt Nam 2/9", "🇻🇳", true),
        FixedHoliday(10, 20, "Ngày Phụ nữ Việt Nam 20/10", "🌸", false),
        FixedHoliday(11, 20, "Ngày Nhà giáo Việt Nam 20/11", "📚", false),
        FixedHoliday(12, 24, "Đêm Giáng Sinh", "🎄", false),
        FixedHoliday(12, 25, "Lễ Giáng Sinh (Noel)", "🎅", true)
    )

    private val lunarHolidays = listOf(
        FixedHoliday(1, 1, "Mùng 1 Tết Nguyên Đán", "🧧", true),
        FixedHoliday(1, 2, "Mùng 2 Tết Nguyên Đán", "🏮", true),
        FixedHoliday(1, 3, "Mùng 3 Tết Nguyên Đán", "🌸", true),
        FixedHoliday(1, 15, "Tết Nguyên Tiêu (Rằm tháng Giêng)", "🌕", false),
        FixedHoliday(3, 3, "Tết Hàn Thực", "🍡", false),
        FixedHoliday(3, 10, "Giỗ Tổ Hùng Vương", "🏯", true),
        FixedHoliday(4, 15, "Lễ Phật Đản", "🪷", false),
        FixedHoliday(5, 5, "Tết Đoan Ngọ", "🌿", false),
        FixedHoliday(7, 15, "Lễ Vu Lan (Rằm tháng 7)", "🏮", true),
        FixedHoliday(8, 15, "Tết Trung Thu", "🥮", true),
        FixedHoliday(12, 23, "Ông Công Ông Táo chầu trời", "🐟", true)
    )

    fun getHolidaysForDate(date: LocalDate): List<HolidayEvent> {
        val result = mutableListOf<HolidayEvent>()
        val lunar = LunarCalendar.solarToLunar(date)

        solarHolidays.filter { it.month == date.monthValue && it.day == date.dayOfMonth }
            .forEach { result.add(HolidayEvent(it.name, it.icon, isLunar = false, isMajor = it.major)) }

        if (!lunar.isLeap) {
            lunarHolidays.filter { it.month == lunar.month && it.day == lunar.day }
                .forEach { result.add(HolidayEvent(it.name, it.icon, isLunar = true, isMajor = it.major)) }

            val tomorrowLunar = LunarCalendar.solarToLunar(date.plusDays(1))
            if (tomorrowLunar.month == 1 && tomorrowLunar.day == 1) {
                result.add(HolidayEvent("Đêm Giao Thừa (Tất Niên)", "🎇", isLunar = true, isMajor = true))
            }
        }
        return result
    }

    /** Official Vietnamese statutory holiday breaks for a given solar year. */
    fun getOfficialBreaksForYear(year: Int): List<OfficialBreak> {
        val list = mutableListOf<OfficialBreak>()
        list.add(OfficialBreak("Tết Dương Lịch", "🎆", LocalDate.of(year, 1, 1), 1, "Nghỉ 1 ngày (1/1 Dương lịch)"))
        val tet = LunarCalendar.lunarToSolar(1, 1, year, false)
        if (tet != null) {
            list.add(OfficialBreak("Tết Nguyên Đán", "🧧", tet.minusDays(1), 5, "Nghỉ tối thiểu 5 ngày (theo Bộ luật Lao động)"))
        }
        val hungVuong = LunarCalendar.lunarToSolar(10, 3, year, false)
        if (hungVuong != null) {
            list.add(OfficialBreak("Giỗ Tổ Hùng Vương", "🏯", hungVuong, 1, "10/3 Âm lịch"))
        }
        list.add(OfficialBreak("30/4 & Quốc tế Lao động 1/5", "🇻🇳", LocalDate.of(year, 4, 30), 2, "Nghỉ 2 ngày (30/4 và 1/5)"))
        list.add(OfficialBreak("Quốc Khánh 2/9", "🇻🇳", LocalDate.of(year, 9, 2), 2, "Nghỉ 2 ngày (2/9 và 1 ngày liền kề)"))
        return list.sortedBy { it.startDate }
    }

    fun nextOccurrenceSolar(from: LocalDate, month: Int, day: Int): LocalDate {
        var dt = LocalDate.of(from.year, month, day)
        if (dt.isBefore(from)) dt = LocalDate.of(from.year + 1, month, day)
        return dt
    }

    fun nextOccurrenceLunar(from: LocalDate, lunarMonth: Int, lunarDay: Int): LocalDate {
        for (yr in (from.year - 1)..(from.year + 2)) {
            val solar = LunarCalendar.lunarToSolar(lunarDay, lunarMonth, yr, false)
            if (solar != null && !solar.isBefore(from)) return solar
        }
        return from.plusYears(1)
    }
}
