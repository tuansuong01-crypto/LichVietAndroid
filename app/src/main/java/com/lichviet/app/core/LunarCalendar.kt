package com.lichviet.app.core

import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

data class LunarDate(
    val day: Int,
    val month: Int,
    val year: Int,
    val isLeap: Boolean
)

data class CanChiInfo(
    val year: String,
    val month: String,
    val day: String,
    val dayChiIndex: Int
)

/**
 * Vietnamese Lunar Calendar (Hồ Ngọc Đức algorithm, UTC+7) + 24 Tiết khí + Giờ Hoàng Đạo.
 */
object LunarCalendar {

    private val CAN = arrayOf("Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý")
    private val CHI = arrayOf("Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi")

    private val HOUR_RANGES = arrayOf(
        "Tý (23–01h)", "Sửu (01–03h)", "Dần (03–05h)", "Mão (05–07h)",
        "Thìn (07–09h)", "Tỵ (09–11h)", "Ngọ (11–13h)", "Mùi (13–15h)",
        "Thân (15–17h)", "Dậu (17–19h)", "Tuất (19–21h)", "Hợi (21–23h)"
    )

    // 24 Solar Terms indexed by floor(sunLongitudeDeg / 15) starting from 0 deg (Xuân Phân)
    private val SOLAR_TERMS = arrayOf(
        "Xuân Phân", "Thanh Minh", "Cốc Vũ", "Lập Hạ", "Tiểu Mãn", "Mang Chủng",
        "Hạ Chí", "Tiểu Thử", "Đại Thử", "Lập Thu", "Xử Thử", "Bạch Lộ",
        "Thu Phân", "Hàn Lộ", "Sương Giáng", "Lập Đông", "Tiểu Tuyết", "Đại Tuyết",
        "Đông Chí", "Tiểu Hàn", "Đại Hàn", "Lập Xuân", "Vũ Thủy", "Kinh Trập"
    )

    private fun intFloor(d: Double): Int = floor(d).toInt()

    fun jdFromDate(dd: Int, mm: Int, yy: Int): Int {
        val a = (14 - mm) / 12
        val y = yy + 4800 - a
        val m = mm + 12 * a - 3
        var jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        if (jd < 2299161) {
            jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - 32083
        }
        return jd
    }

    fun jdToDate(jd: Int): LocalDate {
        val a: Int
        val b: Int
        val c: Int
        if (jd > 2299160) {
            a = jd + 32044
            b = (4 * a + 3) / 146097
            c = a - (b * 146097) / 4
        } else {
            b = 0
            c = jd + 32082
        }
        val d = (4 * c + 3) / 1461
        val e = c - (1461 * d) / 4
        val m = (5 * e + 2) / 153
        val day = e - (153 * m + 2) / 5 + 1
        val month = m + 3 - 12 * (m / 10)
        val year = b * 100 + d - 4800 + m / 10
        return LocalDate.of(year, month, day)
    }

    private fun getNewMoonDay(k: Int, timeZone: Double = 7.0): Int {
        val t = k / 1236.85
        val t2 = t * t
        val t3 = t2 * t
        val dr = PI / 180.0
        var jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * t2 - 0.000000155 * t3
        jd1 += 0.00033 * sin((166.56 + 132.87 * t - 0.009173 * t2) * dr)
        val m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3
        val mpr = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3
        val f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3
        var c1 = (0.1734 - 0.000393 * t) * sin(m * dr) + 0.0021 * sin(2 * dr * m)
        c1 = c1 - 0.4068 * sin(mpr * dr) + 0.0161 * sin(dr * 2 * mpr)
        c1 -= 0.0004 * sin(dr * 3 * mpr)
        c1 = c1 + 0.0104 * sin(dr * 2 * f) - 0.0051 * sin(dr * (m + mpr))
        c1 = c1 - 0.0074 * sin(dr * (m - mpr)) + 0.0004 * sin(dr * (2 * f + m))
        c1 = c1 - 0.0004 * sin(dr * (2 * f - m)) - 0.0006 * sin(dr * (2 * f + mpr))
        c1 = c1 + 0.0010 * sin(dr * (2 * f - mpr)) + 0.0005 * sin(dr * (2 * mpr + m))
        val deltaT = if (t < -11) {
            0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t * t3
        } else {
            -0.000278 + 0.000265 * t + 0.000262 * t2
        }
        val jdNew = jd1 + c1 - deltaT
        return intFloor(jdNew + 0.5 + timeZone / 24.0)
    }

    private fun getSunLongitudeRad(jdn: Double, timeZone: Double = 7.0): Double {
        val t = (jdn - 2451545.5 - timeZone / 24.0) / 36525.0
        val t2 = t * t
        val dr = PI / 180.0
        val m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        var dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(dr * m)
        dl += (0.019993 - 0.000101 * t) * sin(dr * 2 * m) + 0.000290 * sin(dr * 3 * m)
        var l = (l0 + dl) * dr
        l -= PI * 2 * intFloor(l / (PI * 2))
        return l
    }

    private fun getSunLongitude(jdn: Int, timeZone: Double = 7.0): Int {
        val l = getSunLongitudeRad(jdn.toDouble(), timeZone)
        return intFloor(l / PI * 6)
    }

    private fun getLunarMonth11(yy: Int, timeZone: Double = 7.0): Int {
        val off = jdFromDate(31, 12, yy) - 2415021
        val k = intFloor(off / 29.530588853)
        var nm = getNewMoonDay(k, timeZone)
        if (getSunLongitude(nm, timeZone) >= 9) {
            nm = getNewMoonDay(k - 1, timeZone)
        }
        return nm
    }

    private fun getLeapMonthOffset(a11: Int, timeZone: Double = 7.0): Int {
        val k = intFloor((a11 - 2415021.076998695) / 29.530588853 + 0.5)
        var last: Int
        var i = 1
        var arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        do {
            last = arc
            i++
            arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        } while (arc != last && i < 14)
        return i - 1
    }

    fun solarToLunar(date: LocalDate, timeZone: Double = 7.0): LunarDate {
        val dayNumber = jdFromDate(date.dayOfMonth, date.monthValue, date.year)
        val k = intFloor((dayNumber - 2415021.076998695) / 29.530588853)
        var monthStart = getNewMoonDay(k + 1, timeZone)
        if (monthStart > dayNumber) monthStart = getNewMoonDay(k, timeZone)
        var a11 = getLunarMonth11(date.year, timeZone)
        var b11 = a11
        var lunarYear: Int
        if (a11 >= monthStart) {
            lunarYear = date.year
            a11 = getLunarMonth11(date.year - 1, timeZone)
        } else {
            lunarYear = date.year + 1
            b11 = getLunarMonth11(date.year + 1, timeZone)
        }
        val lunarDay = dayNumber - monthStart + 1
        val diff = intFloor((monthStart - a11) / 29.0)
        var lunarLeap = false
        var lunarMonth = diff + 11
        if (b11 - a11 > 365) {
            val leapMonthDiff = getLeapMonthOffset(a11, timeZone)
            if (diff >= leapMonthDiff) {
                lunarMonth = diff + 10
                if (diff == leapMonthDiff) lunarLeap = true
            }
        }
        if (lunarMonth > 12) lunarMonth -= 12
        if (lunarMonth >= 11 && diff < 4) lunarYear -= 1
        return LunarDate(lunarDay, lunarMonth, lunarYear, lunarLeap)
    }

    fun lunarToSolar(
        lunarDay: Int,
        lunarMonth: Int,
        lunarYear: Int,
        isLeap: Boolean = false,
        timeZone: Double = 7.0
    ): LocalDate? {
        if (lunarDay !in 1..30 || lunarMonth !in 1..12 || lunarYear !in 1900..2100) return null
        val a11: Int
        val b11: Int
        if (lunarMonth < 11) {
            a11 = getLunarMonth11(lunarYear - 1, timeZone)
            b11 = getLunarMonth11(lunarYear, timeZone)
        } else {
            a11 = getLunarMonth11(lunarYear, timeZone)
            b11 = getLunarMonth11(lunarYear + 1, timeZone)
        }
        val k = intFloor(0.5 + (a11 - 2415021.076998695) / 29.530588853)
        var off = lunarMonth - 11
        if (off < 0) off += 12
        if (b11 - a11 > 365) {
            val leapOff = getLeapMonthOffset(a11, timeZone)
            var leapMonth = leapOff - 2
            if (leapMonth < 0) leapMonth += 12
            if (isLeap && lunarMonth != leapMonth) return null
            if (isLeap || off >= leapOff) off += 1
        } else if (isLeap) {
            return null
        }
        val monthStart = getNewMoonDay(k + off, timeZone)
        val solar = jdToDate(monthStart + lunarDay - 1)
        val verify = solarToLunar(solar, timeZone)
        return if (verify.day == lunarDay && verify.month == lunarMonth && verify.year == lunarYear && verify.isLeap == isLeap) {
            solar
        } else {
            null
        }
    }

    fun isLastDayOfLunarMonth(date: LocalDate): Boolean {
        val next = solarToLunar(date.plusDays(1))
        return next.day == 1
    }

    fun getCanChi(solar: LocalDate, lunar: LunarDate): CanChiInfo {
        val jd = jdFromDate(solar.dayOfMonth, solar.monthValue, solar.year)
        val yStr = "${CAN[(lunar.year + 6) % 10]} ${CHI[(lunar.year + 8) % 12]}"
        val mStr = "${CAN[(lunar.year * 12 + lunar.month + 3) % 10]} ${CHI[(lunar.month + 1) % 12]}"
        val dayChiIdx = (jd + 1) % 12
        val dStr = "${CAN[(jd + 9) % 10]} ${CHI[dayChiIdx]}"
        return CanChiInfo(yStr, mStr, dStr, dayChiIdx)
    }

    /** Returns the current Solar Term (Tiết khí) name and whether it starts on this exact date. */
    fun getSolarTerm(date: LocalDate): Pair<String, Boolean> {
        val jd = jdFromDate(date.dayOfMonth, date.monthValue, date.year)
        val idxToday = intFloor(getSunLongitudeRad(jd + 0.5, 7.0) / PI * 12) % 24
        val idxPrev = intFloor(getSunLongitudeRad(jd - 0.5, 7.0) / PI * 12) % 24
        return SOLAR_TERMS[idxToday] to (idxToday != idxPrev)
    }

    /** Returns traditional Vietnamese Giờ Hoàng Đạo (6 auspicious 2-hour windows) for the given date. */
    fun getHoangDaoHours(date: LocalDate): List<String> {
        val jd = jdFromDate(date.dayOfMonth, date.monthValue, date.year)
        val dayChiIdx = (jd + 1) % 12
        val indices = when (dayChiIdx % 6) {
            0 -> listOf(0, 1, 3, 6, 8, 9)   // Tý, Ngọ
            1 -> listOf(2, 3, 5, 8, 10, 11) // Sửu, Mùi
            2 -> listOf(0, 1, 4, 5, 7, 10)  // Dần, Thân
            3 -> listOf(0, 2, 3, 6, 7, 9)   // Mão, Dậu
            4 -> listOf(2, 4, 5, 8, 9, 11)  // Thìn, Tuất
            else -> listOf(1, 4, 6, 7, 10, 11) // Tỵ, Hợi
        }
        return indices.map { HOUR_RANGES[it] }
    }

    fun weekdayVi(date: LocalDate): String = when (date.dayOfWeek.value) {
        1 -> "Thứ Hai"
        2 -> "Thứ Ba"
        3 -> "Thứ Tư"
        4 -> "Thứ Năm"
        5 -> "Thứ Sáu"
        6 -> "Thứ Bảy"
        else -> "Chủ Nhật"
    }
}
