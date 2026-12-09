package com.lichviet.app.core

import java.time.LocalDate

enum class FengShuiPurpose(val label: String, val icon: String, val desc: String) {
    WEDDING("Cưới hỏi", "💍", "Ăn hỏi, rước dâu, đăng ký kết hôn"),
    GRAND_OPENING("Khai trương / Mở hàng", "🏮", "Mở cửa hàng, ra mắt sản phẩm, mở bát đầu năm"),
    TRAVEL("Xuất hành / Du lịch", "✈️", "Đi xa, công tác, khởi hành đầu năm"),
    CONSTRUCTION("Động thổ / Sửa nhà", "🏗️", "Khởi công, sửa chữa, cất nóc"),
    MOVING_HOUSE("Nhập trạch / Về nhà mới", "🏠", "Chuyển nhà, dọn văn phòng mới"),
    CONTRACT("Ký kết / Giao dịch", "🤝", "Ký hợp đồng, mua bán tài sản lớn"),
    WORSHIP("Cúng lễ / Cầu tài", "🙏", "Cúng bái, cầu an, tạ lễ")
}

enum class NguxHanh(val label: String, val luckyNums: List<Int>, val avoidNums: List<Int>, val colors: String) {
    KIM("Kim", listOf(4, 9, 5, 0), listOf(2, 7), "Trắng, Vàng, Nâu đất"),
    MOC("Mộc", listOf(3, 8, 1, 6), listOf(4, 9), "Xanh lá, Xanh dương, Đen"),
    THUY("Thủy", listOf(1, 6, 4, 9), listOf(5, 0), "Xanh dương, Đen, Trắng"),
    HOA("Hỏa", listOf(2, 7, 3, 8), listOf(1, 6), "Đỏ, Cam, Tím, Xanh lá"),
    THO("Thổ", listOf(5, 0, 2, 7), listOf(3, 8), "Vàng, Nâu đất, Đỏ, Cam")
}

data class GoodDayResult(
    val date: LocalDate,
    val lunar: LunarDate,
    val canChi: CanChiInfo,
    val trucName: String,
    val isHoangDaoDay: Boolean,
    val score: Int,
    val ratingLabel: String,
    val hoangDaoHours: List<String>,
    val note: String
)

data class LuckyNumbersResult(
    val birthYear: Int,
    val canChiYear: String,
    val menh: NguxHanh,
    val napAmName: String,
    val ageLuckyNumbers: List<Int>,
    val ageAvoidNumbers: List<Int>,
    val dayElement: NguxHanh,
    val combinedTodayNumbers: List<Int>,
    val taiThanDir: String,
    val hyThanDir: String
)

object FengShuiEngine {

    private val TRUC_NAMES = arrayOf(
        "Kiến", "Trừ", "Mãn", "Bình", "Định", "Chấp",
        "Phá", "Nguy", "Thành", "Thu", "Khai", "Bế"
    )

    // 12 Chi starting at Tý=0..Hợi=11; Hoàng Đạo Chi indices by Lunar Month (1..12)
    private val HOANG_DAO_CHI_BY_MONTH = mapOf(
        1 to setOf(0, 1, 4, 5, 7, 10),   // Tháng Giêng, 7: Tý, Sửu, Thìn, Tỵ, Mùi, Tuất
        7 to setOf(0, 1, 4, 5, 7, 10),
        2 to setOf(2, 3, 6, 7, 9, 0),    // Tháng 2, 8: Dần, Mão, Ngọ, Mùi, Dậu, Tý
        8 to setOf(2, 3, 6, 7, 9, 0),
        3 to setOf(4, 5, 8, 9, 11, 2),   // Tháng 3, 9: Thìn, Tỵ, Thân, Dậu, Hợi, Dần
        9 to setOf(4, 5, 8, 9, 11, 2),
        4 to setOf(6, 7, 10, 11, 1, 4),  // Tháng 4, 10: Ngọ, Mùi, Tuất, Hợi, Sửu, Thìn
        10 to setOf(6, 7, 10, 11, 1, 4),
        5 to setOf(8, 9, 0, 1, 3, 6),    // Tháng 5, 11: Thân, Dậu, Tý, Sửu, Mão, Ngọ
        11 to setOf(8, 9, 0, 1, 3, 6),
        6 to setOf(10, 11, 2, 3, 5, 8),  // Tháng 6, 12: Tuất, Hợi, Dần, Mão, Tỵ, Thân
        12 to setOf(10, 11, 2, 3, 5, 8)
    )

    // Good Trực per purpose
    private val PURPOSE_GOOD_TRUC = mapOf(
        FengShuiPurpose.WEDDING to setOf("Thành", "Khai", "Định", "Mãn", "Bình"),
        FengShuiPurpose.GRAND_OPENING to setOf("Khai", "Thành", "Mãn", "Định", "Kiến"),
        FengShuiPurpose.TRAVEL to setOf("Khai", "Thành", "Mãn", "Bình", "Trừ"),
        FengShuiPurpose.CONSTRUCTION to setOf("Định", "Thành", "Khai", "Kiến", "Mãn"),
        FengShuiPurpose.MOVING_HOUSE to setOf("Thành", "Khai", "Định", "Mãn"),
        FengShuiPurpose.CONTRACT to setOf("Thành", "Khai", "Định", "Chấp", "Mãn"),
        FengShuiPurpose.WORSHIP to setOf("Thành", "Khai", "Định", "Mãn", "Trừ")
    )

    // Bad lunar days (Tam Nương & Nguyệt Kỵ)
    private val TAM_NUONG_DAYS = setOf(3, 7, 13, 18, 22, 27)
    private val NGUYET_KY_DAYS = setOf(5, 14, 23)

    private val NAP_AM_30 = arrayOf(
        "Hải Trung Kim" to NguxHanh.KIM,
        "Lư Trung Hỏa" to NguxHanh.HOA,
        "Đại Lâm Mộc" to NguxHanh.MOC,
        "Lộ Bàng Thổ" to NguxHanh.THO,
        "Kiếm Phong Kim" to NguxHanh.KIM,
        "Sơn Đầu Hỏa" to NguxHanh.HOA,
        "Giản Hạ Thủy" to NguxHanh.THUY,
        "Thành Đầu Thổ" to NguxHanh.THO,
        "Bạch Lạp Kim" to NguxHanh.KIM,
        "Dương Liễu Mộc" to NguxHanh.MOC,
        "Tuyền Trung Thủy" to NguxHanh.THUY,
        "Ốc Thượng Thổ" to NguxHanh.THO,
        "Tích Lịch Hỏa" to NguxHanh.HOA,
        "Tùng Bách Mộc" to NguxHanh.MOC,
        "Trường Lưu Thủy" to NguxHanh.THUY,
        "Sa Trung Kim" to NguxHanh.KIM,
        "Sơn Hạ Hỏa" to NguxHanh.HOA,
        "Bình Địa Mộc" to NguxHanh.MOC,
        "Bích Thượng Thổ" to NguxHanh.THO,
        "Kim Bạch Kim" to NguxHanh.KIM,
        "Phú Đăng Hỏa" to NguxHanh.HOA,
        "Thiên Hà Thủy" to NguxHanh.THUY,
        "Đại Trạch Thổ" to NguxHanh.THO,
        "Thoa Xuyến Kim" to NguxHanh.KIM,
        "Tang Đố Mộc" to NguxHanh.MOC,
        "Đại Khê Thủy" to NguxHanh.THUY,
        "Sa Trung Thổ" to NguxHanh.THO,
        "Thiên Thượng Hỏa" to NguxHanh.HOA,
        "Thạch Lựu Mộc" to NguxHanh.MOC,
        "Đại Hải Thủy" to NguxHanh.THUY
    )

    private val CAN = arrayOf("Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý")
    private val CHI = arrayOf("Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi")

    fun evaluateDay(date: LocalDate, purpose: FengShuiPurpose): GoodDayResult {
        val lunar = LunarCalendar.solarToLunar(date)
        val cc = LunarCalendar.getCanChi(date, lunar)
        val monthChiIdx = (lunar.month + 1) % 12 // Tháng 1 = Dần (2)
        val trucIdx = (cc.dayChiIndex - monthChiIdx + 12) % 12
        val trucName = TRUC_NAMES[trucIdx]

        val hoangDaoSet = HOANG_DAO_CHI_BY_MONTH[lunar.month] ?: emptySet()
        val isHoangDao = cc.dayChiIndex in hoangDaoSet

        var score = 50
        val notes = mutableListOf<String>()

        if (isHoangDao) {
            score += 25
            notes.add("Ngày Hoàng Đạo")
        } else {
            score -= 10
            notes.add("Ngày Hắc Đạo")
        }

        val goodTrucs = PURPOSE_GOOD_TRUC[purpose] ?: emptySet()
        if (trucName in goodTrucs) {
            score += 20
            notes.add("Trực $trucName hợp ${purpose.label.lowercase()}")
        } else if (trucName == "Phá" || trucName == "Bế") {
            score -= 20
            notes.add("Trực $trucName bất lợi")
        }

        if (lunar.day in TAM_NUONG_DAYS) {
            score -= 20
            notes.add("Ngày Tam Nương")
        }
        if (lunar.day in NGUYET_KY_DAYS) {
            score -= 15
            notes.add("Ngày Nguyệt Kỵ")
        }

        score = score.coerceIn(10, 100)
        val rating = when {
            score >= 85 -> "Rất tốt"
            score >= 70 -> "Tốt"
            score >= 50 -> "Trung bình"
            else -> "Nên tránh"
        }

        return GoodDayResult(
            date = date,
            lunar = lunar,
            canChi = cc,
            trucName = trucName,
            isHoangDaoDay = isHoangDao,
            score = score,
            ratingLabel = rating,
            hoangDaoHours = LunarCalendar.getHoangDaoHours(date),
            note = notes.joinToString(" • ")
        )
    }

    fun findGoodDays(start: LocalDate, end: LocalDate, purpose: FengShuiPurpose): List<GoodDayResult> {
        val from = if (start.isAfter(end)) end else start
        val to = if (start.isAfter(end)) start else end
        val list = mutableListOf<GoodDayResult>()
        var cur = from
        var guard = 0
        while (!cur.isAfter(to) && guard < 180) {
            list.add(evaluateDay(cur, purpose))
            cur = cur.plusDays(1)
            guard++
        }
        return list.sortedWith(compareByDescending<GoodDayResult> { it.score }.thenBy { it.date })
    }

    fun calculateLuckyNumbers(birthYear: Int, date: LocalDate): LuckyNumbersResult {
        val safeYear = birthYear.coerceIn(1920, 2026)
        val canIdx = (safeYear + 6) % 10
        val chiIdx = (safeYear + 8) % 12
        val canChiYear = "${CAN[canIdx]} ${CHI[chiIdx]}"

        // 60-year cycle index
        val cycleIdx = ((safeYear - 1924) % 60 + 60) % 60
        val (napAmName, menh) = NAP_AM_30[cycleIdx / 2]

        // Day element from JD (60-day cycle)
        val jd = LunarCalendar.jdFromDate(date.dayOfMonth, date.monthValue, date.year)
        val dayCycleIdx = ((jd + 49) % 60 + 60) % 60
        val (_, dayElement) = NAP_AM_30[dayCycleIdx / 2]

        val combined = (menh.luckyNums.intersect(dayElement.luckyNums.toSet())).toList()
            .ifEmpty { (menh.luckyNums.take(2) + dayElement.luckyNums.take(2)).distinct() }

        // Directions by Day Thiên Can
        val dayCanIdx = (jd + 9) % 10
        val taiThan = when (dayCanIdx) {
            0, 1 -> "Đông Nam"
            2, 3 -> "Đông"
            4, 5 -> "Bắc"
            6, 7 -> "Tây Nam"
            else -> "Tây"
        }
        val hyThan = when (dayCanIdx) {
            0, 5 -> "Đông Bắc"
            1, 6 -> "Tây Bắc"
            2, 7 -> "Tây Nam"
            3, 8 -> "Chính Nam"
            else -> "Đông Nam"
        }

        return LuckyNumbersResult(
            birthYear = safeYear,
            canChiYear = canChiYear,
            menh = menh,
            napAmName = napAmName,
            ageLuckyNumbers = menh.luckyNums,
            ageAvoidNumbers = menh.avoidNums,
            dayElement = dayElement,
            combinedTodayNumbers = combined,
            taiThanDir = taiThan,
            hyThanDir = hyThan
        )
    }
}
