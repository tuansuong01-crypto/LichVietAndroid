package com.lichviet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lichviet.app.core.LunarCalendar
import com.lichviet.app.core.WeatherService
import com.lichviet.app.core.WeatherInfo
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.LocationOn
import com.lichviet.app.core.VietnamHolidays
import com.lichviet.app.data.CalendarType
import com.lichviet.app.data.DayTask
import com.lichviet.app.data.Reminder
import com.lichviet.app.ui.theme.SeasonalThemeSpec
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class CalendarViewMode { DAY, WEEK, MONTH }

@Composable
fun CalendarScreen(
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    viewMode: CalendarViewMode,
    onChangeViewMode: (CalendarViewMode) -> Unit,
    reminders: List<Reminder>,
    dayTasks: List<DayTask>,
    themeSpec: SeasonalThemeSpec,
    weatherEnabled: Boolean,
    weatherLocationName: String,
    weatherInfo: WeatherInfo?,
    weatherLoading: Boolean,
    onRefreshWeather: () -> Unit,
    onChangeWeatherLocation: () -> Unit,
    onQuickAddReminder: (LocalDate) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onAddTask: (LocalDate, String) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    var cursorDate by remember { mutableStateOf(selectedDate) }
    var newTaskText by remember { mutableStateOf("") }
    val today = remember { LocalDate.now() }

    LaunchedEffect(selectedDate) { cursorDate = selectedDate }

    val selectedLunar = remember(selectedDate) { LunarCalendar.solarToLunar(selectedDate) }
    val canChi = remember(selectedDate, selectedLunar) { LunarCalendar.getCanChi(selectedDate, selectedLunar) }
    val (solarTerm, isTermStart) = remember(selectedDate) { LunarCalendar.getSolarTerm(selectedDate) }
    val hoangDaoHours = remember(selectedDate) { LunarCalendar.getHoangDaoHours(selectedDate) }
    val dayHolidays = remember(selectedDate) { VietnamHolidays.getHolidaysForDate(selectedDate) }
    val dayReminders = remember(selectedDate, reminders) { reminders.filter { it.matchesDate(selectedDate) } }
    val tasksForDay = remember(selectedDate, dayTasks) { dayTasks.filter { it.dateIso == selectedDate.toString() } }

    val daysToRender = remember(cursorDate, viewMode) {
        when (viewMode) {
            CalendarViewMode.WEEK -> {
                val monday = cursorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                (0L..6L).map { monday.plusDays(it) to false }
            }
            CalendarViewMode.MONTH -> {
                val firstOfMonth = cursorDate.withDayOfMonth(1)
                val startOffset = firstOfMonth.dayOfWeek.value - 1
                val start = firstOfMonth.minusDays(startOffset.toLong())
                val totalCells = ((startOffset + cursorDate.lengthOfMonth() + 6) / 7) * 7
                (0 until totalCells).map { i ->
                    val d = start.plusDays(i.toLong())
                    d to (d.monthValue != cursorDate.monthValue)
                }
            }
            CalendarViewMode.DAY -> emptyList()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        // Mode Switcher Bar: Ngày (Mặc định) | Tuần | Tháng
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = viewMode == CalendarViewMode.DAY,
                        onClick = { onChangeViewMode(CalendarViewMode.DAY) },
                        label = { Text("Ngày", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = viewMode == CalendarViewMode.WEEK,
                        onClick = { onChangeViewMode(CalendarViewMode.WEEK) },
                        label = { Text("Tuần", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = viewMode == CalendarViewMode.MONTH,
                        onClick = { onChangeViewMode(CalendarViewMode.MONTH) },
                        label = { Text("Tháng", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // ==================== CHẾ ĐỘ XEM TỜ LỊCH NGÀY (MẶC ĐỊNH) ====================
        if (viewMode == CalendarViewMode.DAY) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Gáy tờ lịch truyền thống
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(themeSpec.accent)
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = { onSelectDate(selectedDate.minusDays(1)) }) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Ngày trước", tint = Color.White)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "THÁNG ${selectedDate.monthValue} • NĂM ${selectedDate.year}",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                                if (selectedDate != today) {
                                    Text(
                                        text = "Chạm để về Hôm nay",
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 10.sp,
                                        modifier = Modifier.clickable { onSelectDate(today) }
                                    )
                                }
                            }
                            IconButton(onClick = { onSelectDate(selectedDate.plusDays(1)) }) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Ngày sau", tint = Color.White)
                            }
                        }

                        // Thân tờ lịch: Số ngày Dương lớn + Thứ
                        val isSunday = selectedDate.dayOfWeek == DayOfWeek.SUNDAY
                        val isSaturday = selectedDate.dayOfWeek == DayOfWeek.SATURDAY
                        val dayColor = when {
                            isSunday -> Color(0xFFDC2626)
                            isSaturday -> Color(0xFF0284C7)
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "%02d".format(selectedDate.dayOfMonth),
                                fontSize = 76.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 80.sp,
                                color = dayColor
                            )
                            Text(
                                text = LunarCalendar.weekdayVi(selectedDate).uppercase(),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = dayColor
                            )
                            if (selectedDate == today) {
                                Spacer(Modifier.height(4.dp))
                                Surface(shape = RoundedCornerShape(20.dp), color = themeSpec.accent.copy(alpha = 0.14f)) {
                                    Text(
                                        "Hôm nay",
                                        color = themeSpec.accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (dayHolidays.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = dayHolidays.joinToString(" • ") { "${it.icon} ${it.name}" },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFDC2626),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        HorizontalDivider(color = Color(0xFFE2E8F0))

                        // Chân tờ lịch: 2 cột Âm lịch & Can Chi / Tiết khí
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("ÂM LỊCH", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                                Text(
                                    text = "%02d/%02d%s".format(
                                        selectedLunar.day,
                                        selectedLunar.month,
                                        if (selectedLunar.isLeap) "N" else ""
                                    ),
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFDC2626)
                                )
                                Text("Năm ${canChi.year}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(58.dp)
                                    .background(Color(0xFFE2E8F0))
                            )

                            Column(
                                modifier = Modifier.weight(1.3f).padding(start = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text("Ngày ${canChi.day}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                Text("Tháng ${canChi.month}", fontSize = 12.sp, color = Color(0xFF64748B))
                                Text(
                                    text = "Tiết: $solarTerm" + if (isTermStart) " (Khởi tiết)" else "",
                                    fontSize = 12.sp,
                                    color = themeSpec.accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (weatherEnabled) {
                            HorizontalDivider(color = Color(0xFFE2E8F0))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (weatherInfo != null) {
                                    val (wIcon, wDesc) = WeatherService.describeWeatherCode(weatherInfo.weatherCode)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "$wIcon ${weatherInfo.temperatureC}°C • $wDesc",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.clickable { onChangeWeatherLocation() }
                                        ) {
                                            Icon(
                                                Icons.Default.LocationOn,
                                                contentDescription = null,
                                                tint = themeSpec.accent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(Modifier.width(2.dp))
                                            Text(
                                                "${weatherInfo.locationName} (${weatherInfo.updatedTimeText})",
                                                fontSize = 11.sp,
                                                color = Color(0xFF475569)
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onChangeWeatherLocation() }
                                    ) {
                                        Text(
                                            if (weatherLoading) "🌤️ Đang cập nhật thời tiết..." else "🌤️ Chưa tải được thời tiết",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            "📍 $weatherLocationName (chạm để đổi vị trí)",
                                            fontSize = 11.sp,
                                            color = Color(0xFF64748B)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onRefreshWeather,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "Cập nhật thời tiết",
                                        tint = themeSpec.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // ==================== CHẾ ĐỘ XEM TUẦN / THÁNG ====================
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = {
                                    cursorDate = if (viewMode == CalendarViewMode.WEEK) cursorDate.minusWeeks(1) else cursorDate.minusMonths(1)
                                }) {
                                    Icon(Icons.Default.ChevronLeft, contentDescription = "Trước")
                                }
                                Text(
                                    text = if (viewMode == CalendarViewMode.WEEK) {
                                        val m = cursorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                                        val s = m.plusDays(6)
                                        "%02d/%02d - %02d/%02d".format(m.dayOfMonth, m.monthValue, s.dayOfMonth, s.monthValue)
                                    } else {
                                        "Tháng ${cursorDate.monthValue}/${cursorDate.year}"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                IconButton(onClick = {
                                    cursorDate = if (viewMode == CalendarViewMode.WEEK) cursorDate.plusWeeks(1) else cursorDate.plusMonths(1)
                                }) {
                                    Icon(Icons.Default.ChevronRight, contentDescription = "Sau")
                                }
                            }
                            TextButton(onClick = { cursorDate = today; onSelectDate(today) }) {
                                Text("Hôm nay", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEachIndexed { idx, label ->
                                Text(
                                    text = label,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = when (idx) {
                                        5 -> Color(0xFF0284C7)
                                        6 -> Color(0xFFDC2626)
                                        else -> Color(0xFF64748B)
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        daysToRender.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                week.forEach { (date, outside) ->
                                    val lunar = LunarCalendar.solarToLunar(date)
                                    val hasHoliday = VietnamHolidays.getHolidaysForDate(date).isNotEmpty()
                                    val dateRems = reminders.filter { it.matchesDate(date) }
                                    val isToday = date == today
                                    val isSelected = date == selectedDate

                                    val bg = when {
                                        isToday -> themeSpec.accent
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                        else -> Color.Transparent
                                    }
                                    val borderColor = if (isSelected && !isToday) themeSpec.accent else Color.Transparent

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(if (viewMode == CalendarViewMode.WEEK) 72.dp else 54.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(bg)
                                            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                            .clickable { onSelectDate(date) }
                                            .padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${date.dayOfMonth}",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                isToday -> Color.White
                                                outside -> Color(0xFF94A3B8).copy(alpha = 0.45f)
                                                date.dayOfWeek == DayOfWeek.SUNDAY -> Color(0xFFEF4444)
                                                date.dayOfWeek == DayOfWeek.SATURDAY -> Color(0xFF0EA5E9)
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        val lunarLabel = if (lunar.day == 1) "${lunar.day}/${lunar.month}" else "${lunar.day}"
                                        Text(
                                            text = lunarLabel,
                                            fontSize = 10.sp,
                                            fontWeight = if (lunar.day == 1 || lunar.day == 15) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                isToday -> Color.White.copy(alpha = 0.9f)
                                                outside -> Color(0xFF94A3B8).copy(alpha = 0.45f)
                                                lunar.day == 1 || lunar.day == 15 -> Color(0xFFEF4444)
                                                else -> Color(0xFF64748B)
                                            }
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            if (hasHoliday) Box(Modifier.size(5.dp).clip(CircleShape).background(if (isToday) Color(0xFFFDE047) else Color(0xFFEF4444)))
                                            dateRems.take(3).forEach { r ->
                                                Box(Modifier.size(5.dp).clip(CircleShape).background(if (isToday) Color.White else Color(r.category.colorHex)))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==================== GIỜ HOÀNG ĐẠO & NHẮC NHỞ TRONG NGÀY ====================
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("✨ Giờ Hoàng Đạo trong ngày:", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        Text(hoangDaoHours.joinToString("  •  "), fontSize = 11.5.sp, color = Color(0xFF64748B))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Nhắc nhở (${dayReminders.size})", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Button(
                            onClick = { onQuickAddReminder(selectedDate) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Thêm nhắc", fontSize = 12.sp)
                        }
                    }

                    if (dayReminders.isEmpty()) {
                        Text("Không có nhắc nhở trong ngày này.", fontSize = 12.sp, color = Color(0xFF94A3B8))
                    }

                    dayReminders.forEach { rem ->
                        val catColor = Color(rem.category.colorHex)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(catColor.copy(alpha = 0.1f))
                                .border(1.dp, catColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(rem.category.icon, fontSize = 18.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(rem.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    if (rem.isImportantAlarm) {
                                        Icon(Icons.Default.Alarm, contentDescription = "Báo thức", tint = Color(0xFFDC2626), modifier = Modifier.size(14.dp))
                                    }
                                }
                                Text(
                                    "${rem.time} • ${if (rem.calType == CalendarType.LUNAR) "Âm lịch" else "Dương lịch"} • ${rem.repeat.label}" +
                                        if (rem.leadDays > 0) " • Nhắc trước ${rem.leadDays} ngày" else "",
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                                if (rem.note.isNotBlank()) Text(rem.note, fontSize = 11.sp, color = Color(0xFF64748B))
                            }
                            IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = Color(0xFF94A3B8))
                            }
                        }
                    }
                }
            }
        }

        // ==================== CHECKLIST VIỆC CẦN LÀM TRONG NGÀY ====================
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("✅ Việc cần làm (${tasksForDay.count { it.isDone }}/${tasksForDay.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newTaskText,
                            onValueChange = { newTaskText = it },
                            placeholder = { Text("Thêm việc nhanh...", fontSize = 13.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newTaskText.isNotBlank()) {
                                    onAddTask(selectedDate, newTaskText.trim())
                                    newTaskText = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Thêm") }
                    }

                    tasksForDay.forEach { task ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = task.isDone, onCheckedChange = { onToggleTask(task.id) })
                            Text(
                                text = task.text,
                                modifier = Modifier.weight(1f),
                                fontSize = 13.sp,
                                textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (task.isDone) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(onClick = { onDeleteTask(task.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
